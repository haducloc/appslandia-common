// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto.kms;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.PosixFilePermission;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;

import javax.crypto.SecretKey;

import com.appslandia.common.base.BaseEncoder;
import com.appslandia.common.crypto.CryptoUtils;
import com.appslandia.common.crypto.DSecretKeySpec;
import com.appslandia.common.crypto.KeyStoreUtil;
import com.appslandia.common.crypto.PasswordProvider;
import com.appslandia.common.utils.Arguments;

/**
 * PKCS12-backed secret-key repository for storing and retrieving managed secret keys.
 * <p>
 * This implementation is intended to be application-scoped and used by one secret-key manager within one JVM. Multiple
 * repository instances or JVM processes must not concurrently mutate the same repository files.
 * <p>
 *
 * @author Loc Ha
 */
public class DefaultSecretKeyRepository extends SecretKeyRepositoryBase {

  private static final String KEY_PREFIX = "skm2.";
  private static final String META_PREFIX = "skm3meta.";

  private final Path keyStoreFile;
  private final Path backupFile;
  private final ReentrantLock writeLock = new ReentrantLock();

  public DefaultSecretKeyRepository(Path keyStoreFile, PasswordProvider storePassword) {
    this(keyStoreFile, storePassword, Clock.systemUTC());
  }

  DefaultSecretKeyRepository(Path keyStoreFile, PasswordProvider storePassword, Clock clock) {
    super(storePassword, clock);

    Arguments.notNull(keyStoreFile, "keyStoreFile is required.");
    this.keyStoreFile = keyStoreFile.toAbsolutePath().normalize();
    this.backupFile = this.keyStoreFile.resolveSibling(this.keyStoreFile.getFileName() + ".bak");
  }

  @Override
  protected void init() throws Exception {
    checkUsable();

    try {
      initializeRepository();
    } catch (Exception | Error ex) {
      markFailed(ex);
      throw ex;
    }
  }

  private void initializeRepository() throws Exception {
    var password = getRepositoryPassword();
    try {
      Files.createDirectories(parentDirectory());

      // Detect available repository copies.
      var primaryExists = repositoryFileExists(keyStoreFile);
      var backupExists = repositoryFileExists(backupFile);

      // Harden existing repository copies before opening them.
      if (primaryExists) {
        hardenPermissions(keyStoreFile);
      }
      if (backupExists) {
        hardenPermissions(backupFile);
      }

      KeyStoreUtil primary = null;
      KeyStoreUtil backup = null;
      Exception primaryFailure = null;
      Exception backupFailure = null;

      // Load primary and backup independently.
      if (primaryExists) {
        try {
          primary = loadKeyStore(keyStoreFile, password);
        } catch (Exception ex) {
          primary = null;
          primaryFailure = ex;
        }
      }

      if (backupExists) {
        try {
          backup = loadKeyStore(backupFile, password);
        } catch (Exception ex) {
          backup = null;
          backupFailure = ex;
        }
      }

      // Validate each readable copy before recovery.
      // A readable/authenticated copy with invalid managed state is not a physical-corruption recovery case.
      // Preserve the files and fail initialization rather than silently repairing duplicate/inconsistent metadata.
      if (primary != null) {
        repositoryState(primary, currentInstant(), password);
      }
      if (backup != null) {
        repositoryState(backup, currentInstant(), password);
      }

      // Reconcile to the newest valid durable state.
      if (primary != null && backup != null) {
        // A crash can leave backup newer than primary because backup is published first. Never roll state backward.
        var comparison = compareRepositoryState(primary, backup, password);

        if (comparison < 0) {
          restorePrimaryFromBackup();
        } else if (comparison > 0) {
          refreshBackupFromPrimary();
        }
        return;
      }

      if (primary != null) {
        // Primary is valid but backup is missing or corrupt. Rebuild the backup from the known-good primary.
        refreshBackupFromPrimary();
        return;
      }

      if (backup != null) {
        // Primary is missing or corrupt, so restore it from the known-good backup.
        restorePrimaryFromBackup();
        return;
      }

      if (!primaryExists && !backupExists) {
        // First use: create a new empty repository.
        var empty = new KeyStoreUtil(KeyStoreUtil.TYPE_PKCS12);
        saveAtomically(empty, password);
        return;
      }

      // Neither existing repository copy could be loaded. Preserve both failures when possible.
      if (primaryFailure != null) {
        if (backupFailure != null) {
          primaryFailure.addSuppressed(backupFailure);
        }
        throw primaryFailure;
      }
      throw backupFailure;

    } catch (Exception ex) {
      throw wrapRepositoryException("Unable to initialize secret-key repository.", ex);
    } finally {
      CryptoUtils.clear(password);
    }
  }

  @Override
  protected RepositorySnapshot loadSnapshotInternal() {

    writeLock.lock();
    try {
      checkUsable();
      char[] password = null;
      var keys = new ArrayList<StoredSecretKey>();
      var completed = false;

      try {
        // Reconcile and load the current primary.
        // Reconcile backup/primary for every new snapshot, not only for one-time initialize().
        initializeRepository();
        password = getRepositoryPassword();
        var keyStore = loadKeyStore(keyStoreFile, password);
        var now = currentInstant();

        var metadata = new HashMap<String, FamilyPersistentMetadata>();
        var keyIds = new HashSet<String>();
        var sequencesByFamily = new HashMap<String, Set<Long>>();
        var maxSequenceByFamily = new HashMap<String, Long>();
        var keyPurposeByFamily = new HashMap<String, KeyPurpose>();
        var removalEligibleAliases = new ArrayList<String>();

        // Collect keys, metadata, and removal-eligible aliases.
        Enumeration<String> aliases = keyStore.getEntries();
        while (aliases.hasMoreElements()) {
          var alias = aliases.nextElement();

          if (isKeyAlias(alias)) {
            var parsed = parseKeyAlias(alias);

            if (!keyIds.add(parsed.keyId())) {
              throw new SecretKeyManagementException("Duplicate keyId in keystore: " + parsed.keyId());
            }

            var sequences = sequencesByFamily.computeIfAbsent(parsed.family(), k -> new HashSet<>());
            if (!sequences.add(parsed.sequence())) {
              throw new SecretKeyManagementException(
                  "Duplicate sequence in family " + parsed.family() + ": " + parsed.sequence());
            }

            maxSequenceByFamily.merge(parsed.family(), parsed.sequence(), Math::max);

            var previousPurpose = keyPurposeByFamily.putIfAbsent(parsed.family(), parsed.purpose());
            if (previousPurpose != null && previousPurpose != parsed.purpose()) {
              throw new SecretKeyManagementException(
                  "Managed keys have inconsistent purposes for family: " + parsed.family());
            }

            KeyStore.SecretKeyEntry entry = keyStore.getEntry(alias, password);
            if (entry == null) {
              throw new SecretKeyManagementException("Missing SecretKeyEntry for alias: " + alias);
            }

            var secretKey = entry.getSecretKey();
            if (secretKey == null) {
              throw new SecretKeyManagementException("Missing secret key for alias: " + alias);
            }

            byte[] encoded = null;

            // Validate key material before deciding retention.
            try {
              encoded = secretKey.getEncoded();
              if (encoded == null || encoded.length == 0) {
                throw new SecretKeyManagementException("Secret key is not encodable: " + alias);
              }

              var keyMetadata = new ManagedSecretKey(parsed.family(), parsed.purpose(), parsed.sequence(),
                  parsed.keyId(), secretKey.getAlgorithm(), encoded.length, parsed.createdAt(), parsed.activeUntil(),
                  parsed.retainUntil());

              // Validate every managed key entry before retention cleanup can remove it.
              // Retention determines cleanup only; it must not conceal malformed or inconsistent key material.
              if (isRemovalEligible(parsed.retainUntil(), now)) {
                removalEligibleAliases.add(alias);
              } else {
                var stored = new StoredSecretKey(keyMetadata, new DSecretKeySpec(encoded, secretKey.getAlgorithm()));
                keys.add(stored);
              }
            } finally {
              CryptoUtils.clear(encoded);
              CryptoUtils.destroy(secretKey);
            }

          } else if (isMetaAlias(alias)) {
            var meta = parseMetaAlias(alias);
            var previous = metadata.put(meta.family(), meta);
            if (previous != null) {
              throw new SecretKeyManagementException("Multiple metadata entries exist for family: " + meta.family());
            }
          }
        }

        // Validate family metadata before removing removal-eligible keys.
        // Family metadata is required before removal-eligible keys can be removed because it preserves sequence/legacy
        // state.
        for (var entry : maxSequenceByFamily.entrySet()) {
          var family = entry.getKey();
          var meta = metadata.get(family);

          if (meta == null) {
            throw new SecretKeyManagementException("Missing family metadata in keystore: " + family);
          }
          if (meta.lastIssuedSequence() < entry.getValue()) {
            throw new SecretKeyManagementException(
                "Family metadata lastIssuedSequence is behind persisted key sequences: " + family);
          }

          var keyPurpose = keyPurposeByFamily.get(family);
          if (keyPurpose != null && keyPurpose != meta.purpose()) {
            throw new SecretKeyManagementException(
                "Managed key purpose does not match persisted family purpose: " + family);
          }
        }

        // Remove removal-eligible keys durably before returning the snapshot.
        if (!removalEligibleAliases.isEmpty()) {
          for (var alias : removalEligibleAliases) {
            keyStore.removeEntry(alias);
          }

          // Persist retention cleanup before exposing the snapshot to the manager.
          saveAtomically(keyStore, password);
        }

        var result = new RepositorySnapshot(List.copyOf(keys), Map.copyOf(metadata));
        completed = true;
        return result;

      } catch (Exception ex) {
        var wrapped = wrapRepositoryException("Unable to load secret-key repository snapshot.", ex);
        markFailed(wrapped);
        throw wrapped;
      } catch (Error ex) {
        markFailed(ex);
        throw ex;
      } finally {
        if (!completed) {
          destroyStoredKeys(keys);
        }
        CryptoUtils.clear(password);
      }
    } finally {
      writeLock.unlock();
    }
  }

  /**
   * Persists new keys and family sequence/legacy metadata in one durable replacement. Callers must publish/cache the
   * new keys only after this method succeeds.
   */
  @Override
  protected void persistNewKeysInternal(String family, KeyPurpose purpose, List<StoredSecretKey> newKeys,
      long newLastIssuedSequence, long legacyThroughSequence) {
    Arguments.notNull(family);
    Arguments.notNull(purpose);
    Arguments.hasElements(newKeys);

    Arguments.isTrue(newLastIssuedSequence > 0);
    Arguments.isTrue(legacyThroughSequence >= 0 && legacyThroughSequence <= newLastIssuedSequence);

    writeLock.lock();
    try {
      checkUsable();
      char[] password = null;
      SecretKey metadataMarkerKey = null;

      try {
        // Load and validate the current durable state.
        password = getRepositoryPassword();
        var keyStore = loadKeyStore(keyStoreFile, password);
        repositoryState(keyStore, currentInstant(), password);

        // Validate the full batch before mutation.
        validateNewKeys(keyStore, family, purpose, newKeys, newLastIssuedSequence, legacyThroughSequence);

        // Replace metadata and add the new keys.
        var existingMetaAlias = findMetaAlias(keyStore, family);
        if (existingMetaAlias != null) {
          keyStore.removeEntry(existingMetaAlias);
        }

        for (var stored : newKeys) {
          keyStore.setEntry(toKeyAlias(stored.metadata()), stored.secretKey(), Collections.emptySet(), password);
        }

        metadataMarkerKey = generateMetadataMarkerKey();
        keyStore.setEntry(toMetaAlias(family, purpose, newLastIssuedSequence, legacyThroughSequence), metadataMarkerKey,
            Collections.emptySet(), password);

        // Commit the complete state atomically.
        saveAtomically(keyStore, password);

      } catch (Exception ex) {
        var wrapped = wrapRepositoryException("Unable to persist new secret key(s) for family: " + family, ex);
        markFailed(wrapped);
        throw wrapped;
      } catch (Error ex) {
        markFailed(ex);
        throw ex;
      } finally {
        CryptoUtils.destroy(metadataMarkerKey);
        CryptoUtils.clear(password);
      }
    } finally {
      writeLock.unlock();
    }
  }

  @Override
  protected void persistFamilyMetadataInternal(String family, KeyPurpose purpose, long lastIssuedSequence,
      long legacyThroughSequence) {
    Arguments.notNull(family);
    Arguments.notNull(purpose);
    Arguments.isTrue(legacyThroughSequence >= 0 && legacyThroughSequence <= lastIssuedSequence);

    writeLock.lock();
    try {
      checkUsable();
      char[] password = null;
      SecretKey metadataMarkerKey = null;

      try {
        // Load and validate the current durable state.
        password = getRepositoryPassword();
        var keyStore = loadKeyStore(keyStoreFile, password);
        repositoryState(keyStore, currentInstant(), password);

        // Verify the persisted family state.
        var existingMetaAlias = findMetaAlias(keyStore, family);
        if (existingMetaAlias == null) {
          throw new SecretKeyManagementException("Family metadata does not exist in repository: " + family);
        }

        var existing = parseMetaAlias(existingMetaAlias);
        validateFamilyMetadataUpdate(existing, purpose, lastIssuedSequence, legacyThroughSequence);

        // Replace only the family metadata marker.
        keyStore.removeEntry(existingMetaAlias);

        metadataMarkerKey = generateMetadataMarkerKey();
        keyStore.setEntry(toMetaAlias(family, purpose, lastIssuedSequence, legacyThroughSequence), metadataMarkerKey,
            Collections.emptySet(), password);

        saveAtomically(keyStore, password);

      } catch (Exception ex) {
        var wrapped = wrapRepositoryException("Unable to persist secret-key family metadata: " + family, ex);
        markFailed(wrapped);
        throw wrapped;
      } catch (Error ex) {
        markFailed(ex);
        throw ex;
      } finally {
        CryptoUtils.destroy(metadataMarkerKey);
        CryptoUtils.clear(password);
      }
    } finally {
      writeLock.unlock();
    }
  }

  @Override
  protected void removeKeysInternal(String family, List<String> keyIds) {
    Arguments.notNull(family);
    Arguments.hasElements(keyIds);

    writeLock.lock();
    try {
      checkUsable();
      char[] password = null;

      try {
        password = getRepositoryPassword();
        var keyStore = loadKeyStore(keyStoreFile, password);
        repositoryState(keyStore, currentInstant(), password);
        var requested = new HashSet<String>();

        // Validate the requested key IDs.
        for (var keyId : keyIds) {
          if (keyId == null) {
            throw new IllegalArgumentException("keyIds must not contain null keyId.");
          }
          if (!requested.add(keyId)) {
            throw new IllegalArgumentException("keyIds must not contain duplicates: " + keyId);
          }
        }

        var aliasesByKeyId = new HashMap<String, String>();

        // Resolve requested IDs to durable aliases.
        Enumeration<String> aliases = keyStore.getEntries();

        while (aliases.hasMoreElements()) {
          var alias = aliases.nextElement();
          if (!isKeyAlias(alias)) {
            continue;
          }

          var parsed = parseKeyAlias(alias);
          if (!requested.contains(parsed.keyId())) {
            continue;
          }

          if (!family.equals(parsed.family())) {
            throw new SecretKeyManagementException(
                "Key ID belongs to a different family: " + parsed.family() + "/" + parsed.keyId());
          }

          var previous = aliasesByKeyId.put(parsed.keyId(), alias);
          if (previous != null) {
            throw new SecretKeyManagementException("Duplicate keyId in keystore: " + parsed.keyId());
          }
        }

        // Refuse partial removal if runtime and durable state do not agree on the complete removal set.
        for (var keyId : requested) {
          if (!aliasesByKeyId.containsKey(keyId)) {
            throw new SecretKeyManagementException("Secret key does not exist in repository: " + family + "/" + keyId);
          }
        }

        // Remove keys but preserve family metadata.
        for (var alias : aliasesByKeyId.values()) {
          keyStore.removeEntry(alias);
        }

        // Family metadata is intentionally preserved so sequence/legacy state can never move backward.
        saveAtomically(keyStore, password);

      } catch (Exception ex) {
        markFailed(ex);
        throw wrapRepositoryException("Unable to remove secret key(s) for family: " + family, ex);
      } catch (Error ex) {
        markFailed(ex);
        throw ex;
      } finally {
        CryptoUtils.clear(password);
      }
    } finally {
      writeLock.unlock();
    }
  }

  public Path getKeyStoreFile() {
    return keyStoreFile;
  }

  private KeyStoreUtil loadKeyStore(Path file, char[] password) throws Exception {
    var result = new KeyStoreUtil(KeyStoreUtil.TYPE_PKCS12);
    result.load(file.toString(), password);
    return result;
  }

  /**
   * Compares monotonic family sequence/legacy state. A positive value means primary is newer; a negative value means
   * backup is newer.
   */
  private int compareRepositoryState(KeyStoreUtil primary, KeyStoreUtil backup, char[] password) throws Exception {
    var now = currentInstant();
    var primaryState = repositoryState(primary, now, password);
    var backupState = repositoryState(backup, now, password);
    var families = new HashSet<String>(primaryState.keySet());
    families.addAll(backupState.keySet());

    var primaryAhead = false;
    var backupAhead = false;

    // Compare each family independently.
    for (var family : families) {
      var primaryValue = primaryState.getOrDefault(family, RepositoryFamilyState.EMPTY);
      var backupValue = backupState.getOrDefault(family, RepositoryFamilyState.EMPTY);
      var comparison = primaryValue.compareMonotonic(backupValue);

      if (comparison > 0) {
        // A newer durable state must not have lost any key that is still retained in the older state.
        if (!primaryValue.retainedKeys().containsAll(backupValue.retainedKeys())) {
          throw new SecretKeyManagementException(
              "Primary repository is newer but is missing retained key material for family: " + family);
        }
        primaryAhead = true;

      } else if (comparison < 0) {
        // A newer durable state must not have lost any key that is still retained in the older state.
        if (!backupValue.retainedKeys().containsAll(primaryValue.retainedKeys())) {
          throw new SecretKeyManagementException(
              "Backup repository is newer but is missing retained key material for family: " + family);
        }
        backupAhead = true;

      } else if (!primaryValue.retainedKeys().equals(backupValue.retainedKeys())) {
        throw new SecretKeyManagementException(
            "Primary and backup repository key contents have diverged for family: " + family);
      }
    }

    if (primaryAhead && backupAhead) {
      throw new SecretKeyManagementException("Primary and backup repository states have diverged.");
    }
    if (primaryAhead) {
      return 1;
    }
    if (backupAhead) {
      return -1;
    }
    return 0;
  }

  private static Map<String, RepositoryFamilyState> repositoryState(KeyStoreUtil keyStore, Instant now, char[] password)
      throws Exception {
    var metadata = new HashMap<String, FamilyPersistentMetadata>();
    var keyIds = new HashSet<String>();
    var sequencesByFamily = new HashMap<String, Set<Long>>();
    var maxSequenceByFamily = new HashMap<String, Long>();
    var keyPurposeByFamily = new HashMap<String, KeyPurpose>();
    var retainedKeysByFamily = new HashMap<String, Set<RepositoryKeyIdentity>>();

    // Scan and validate every managed alias.
    Enumeration<String> aliases = keyStore.getEntries();
    while (aliases.hasMoreElements()) {
      var alias = aliases.nextElement();

      if (isKeyAlias(alias)) {
        var key = parseKeyAlias(alias);

        if (!keyIds.add(key.keyId())) {
          throw new SecretKeyManagementException("Duplicate keyId in keystore: " + key.keyId());
        }

        var sequences = sequencesByFamily.computeIfAbsent(key.family(), k -> new HashSet<>());
        if (!sequences.add(key.sequence())) {
          throw new SecretKeyManagementException(
              "Duplicate sequence in family " + key.family() + ": " + key.sequence());
        }

        maxSequenceByFamily.merge(key.family(), key.sequence(), Math::max);

        var previousPurpose = keyPurposeByFamily.putIfAbsent(key.family(), key.purpose());
        if (previousPurpose != null && previousPurpose != key.purpose()) {
          throw new SecretKeyManagementException("Managed keys have inconsistent purposes for family: " + key.family());
        }

        // Validate every managed key entry, including removal-eligible entries. Retention affects retained-state
        // comparison but
        // must not conceal invalid key material.
        var identity = readKeyIdentity(keyStore, alias, key, password);
        if (!isRemovalEligible(key.retainUntil(), now)) {
          retainedKeysByFamily.computeIfAbsent(key.family(), k -> new HashSet<>()).add(identity);
        }

      } else if (isMetaAlias(alias)) {
        var meta = parseMetaAlias(alias);
        var previous = metadata.put(meta.family(), meta);
        if (previous != null) {
          throw new SecretKeyManagementException("Multiple metadata entries exist for family: " + meta.family());
        }
      }
    }

    for (var entry : maxSequenceByFamily.entrySet()) {
      var family = entry.getKey();
      var meta = metadata.get(family);

      if (meta == null) {
        throw new SecretKeyManagementException("Missing family metadata in keystore: " + family);
      }
      if (meta.lastIssuedSequence() < entry.getValue()) {
        throw new SecretKeyManagementException(
            "Family metadata lastIssuedSequence is behind persisted key sequences: " + family);
      }

      var keyPurpose = keyPurposeByFamily.get(family);
      if (keyPurpose != null && keyPurpose != meta.purpose()) {
        throw new SecretKeyManagementException(
            "Managed key purpose does not match persisted family purpose: " + family);
      }
    }

    var result = new HashMap<String, RepositoryFamilyState>();
    for (var entry : metadata.entrySet()) {
      var family = entry.getKey();
      var meta = entry.getValue();
      var retainedKeys = retainedKeysByFamily.getOrDefault(family, Set.of());

      result.put(family, new RepositoryFamilyState(meta.purpose(), meta.lastIssuedSequence(),
          meta.legacyThroughSequence(), Set.copyOf(retainedKeys)));
    }
    return result;
  }

  private static RepositoryKeyIdentity readKeyIdentity(KeyStoreUtil keyStore, String alias, ParsedKeyAlias key,
      char[] password) throws Exception {
    KeyStore.SecretKeyEntry entry = keyStore.getEntry(alias, password);
    if (entry == null) {
      throw new SecretKeyManagementException("Missing SecretKeyEntry for alias: " + alias);
    }

    var secretKey = entry.getSecretKey();
    if (secretKey == null) {
      throw new SecretKeyManagementException("Missing secret key for alias: " + alias);
    }

    byte[] encoded = null;

    try {
      // Validate the stored key material.
      encoded = secretKey.getEncoded();
      if (encoded == null || encoded.length == 0) {
        throw new SecretKeyManagementException("Secret key is not encodable: " + alias);
      }

      var algorithm = secretKey.getAlgorithm();
      if (algorithm == null) {
        throw new SecretKeyManagementException("Secret key algorithm is missing: " + alias);
      }

      var metadata = new ManagedSecretKey(key.family(), key.purpose(), key.sequence(), key.keyId(), algorithm,
          encoded.length, key.createdAt(), key.activeUntil(), key.retainUntil());

      // Fingerprint bytes to compare repository copies.
      var fingerprint = toFingerprint(encoded);

      return new RepositoryKeyIdentity(metadata.sequence(), metadata.keyId(),
          metadata.algorithm().toLowerCase(Locale.ROOT), metadata.keySize(), metadata.createdAt(),
          metadata.activeUntil(), metadata.retainUntil(), fingerprint);
    } finally {
      CryptoUtils.clear(encoded);
      CryptoUtils.destroy(secretKey);
    }
  }

  private void validateNewKeys(KeyStoreUtil keyStore, String family, KeyPurpose purpose, List<StoredSecretKey> newKeys,
      long newLastIssuedSequence, long legacyThroughSequence) throws Exception {

    var existingKeyIds = new HashSet<String>();
    var familySequences = new HashSet<Long>();
    var metadataFamilies = new HashSet<String>();
    var maxSequence = 0L;
    FamilyPersistentMetadata familyMetadata = null;

    // Scan storage-specific aliases, then delegate storage-neutral batch rules to the base class.
    Enumeration<String> aliases = keyStore.getEntries();
    while (aliases.hasMoreElements()) {
      var alias = aliases.nextElement();

      if (isKeyAlias(alias)) {
        var parsed = parseKeyAlias(alias);

        if (!existingKeyIds.add(parsed.keyId())) {
          throw new SecretKeyManagementException("Duplicate keyId in keystore: " + parsed.keyId());
        }

        if (family.equals(parsed.family())) {
          if (!familySequences.add(parsed.sequence())) {
            throw new SecretKeyManagementException("Duplicate sequence in family " + family + ": " + parsed.sequence());
          }
          maxSequence = Math.max(maxSequence, parsed.sequence());
        }

      } else if (isMetaAlias(alias)) {
        var metadata = parseMetaAlias(alias);

        if (!metadataFamilies.add(metadata.family())) {
          throw new SecretKeyManagementException("Multiple metadata entries exist for family: " + metadata.family());
        }
        if (family.equals(metadata.family())) {
          familyMetadata = metadata;
        }
      }
    }

    if (maxSequence > 0 && familyMetadata == null) {
      throw new SecretKeyManagementException("Missing family metadata in keystore: " + family);
    }

    var currentLastIssuedSequence = maxSequence;
    var currentLegacyThroughSequence = 0L;

    if (familyMetadata != null) {
      if (familyMetadata.purpose() != purpose) {
        throw new SecretKeyManagementException("Key purpose does not match persisted family purpose: " + family);
      }
      if (familyMetadata.lastIssuedSequence() < maxSequence) {
        throw new SecretKeyManagementException(
            "Family metadata lastIssuedSequence is behind persisted key sequences: " + family);
      }

      currentLastIssuedSequence = familyMetadata.lastIssuedSequence();
      currentLegacyThroughSequence = familyMetadata.legacyThroughSequence();
    }

    validateNewKeyBatch(family, purpose, newKeys, currentLastIssuedSequence, currentLegacyThroughSequence,
        newLastIssuedSequence, legacyThroughSequence, existingKeyIds, familySequences);
  }

  private void restorePrimaryFromBackup() throws Exception {
    var temp = Files.createTempFile(parentDirectory(), keyStoreFile.getFileName() + ".restore-", ".tmp");
    Throwable failure = null;
    try {
      hardenPermissions(temp);
      Files.copy(backupFile, temp, StandardCopyOption.REPLACE_EXISTING);
      forceFile(temp);
      hardenPermissions(temp);
      atomicReplace(temp, keyStoreFile);
      forceDirectory(parentDirectory());
    } catch (Exception | Error ex) {
      failure = ex;
      throw ex;
    } finally {
      try {
        deleteTemporaryFile(temp);
      } catch (RuntimeException | Error cleanupEx) {
        if (failure == null) {
          throw cleanupEx;
        }
        if (failure != cleanupEx) {
          failure.addSuppressed(cleanupEx);
        }
      }
    }
  }

  private void refreshBackupFromPrimary() throws Exception {
    var temp = Files.createTempFile(parentDirectory(), backupFile.getFileName() + ".refresh-", ".tmp");
    Throwable failure = null;
    try {
      hardenPermissions(temp);
      Files.copy(keyStoreFile, temp, StandardCopyOption.REPLACE_EXISTING);
      forceFile(temp);
      hardenPermissions(temp);
      atomicReplace(temp, backupFile);
      forceDirectory(parentDirectory());
    } catch (Exception | Error ex) {
      failure = ex;
      throw ex;
    } finally {
      try {
        deleteTemporaryFile(temp);
      } catch (RuntimeException | Error cleanupEx) {
        if (failure == null) {
          throw cleanupEx;
        }
        if (failure != cleanupEx) {
          failure.addSuppressed(cleanupEx);
        }
      }
    }
  }

  private void saveAtomically(KeyStoreUtil keyStore, char[] password) throws Exception {
    var parent = parentDirectory();
    var temp = Files.createTempFile(parent, keyStoreFile.getFileName() + ".", ".tmp");
    Path backupTemp = null;
    Throwable failure = null;

    try {
      // Build and validate the replacement file.
      // Write and validate the complete new state before either durable copy is replaced.
      hardenPermissions(temp);
      writeKeyStoreFile(keyStore, temp, password);
      hardenPermissions(temp);
      repositoryState(loadKeyStore(temp, password), currentInstant(), password); // validation only

      // Publish backup first. Initialization can detect and recover from a newer backup after a crash.
      backupTemp = Files.createTempFile(parent, backupFile.getFileName() + ".", ".tmp");
      hardenPermissions(backupTemp);
      Files.copy(temp, backupTemp, StandardCopyOption.REPLACE_EXISTING);
      forceFile(backupTemp);
      hardenPermissions(backupTemp);
      atomicReplace(backupTemp, backupFile);
      backupTemp = null;
      forceDirectory(parent);

      // Publish the same validated state as the primary, then force the directory metadata.
      atomicReplace(temp, keyStoreFile);
      forceDirectory(parent);

    } catch (Exception | Error ex) {
      failure = ex;
      throw ex;
    } finally {
      // Always clean temporary files.
      var cleanupFailure = failure;
      try {
        deleteTemporaryFile(temp);
      } catch (RuntimeException | Error cleanupEx) {
        if (cleanupFailure == null) {
          cleanupFailure = cleanupEx;
        } else if (cleanupFailure != cleanupEx) {
          cleanupFailure.addSuppressed(cleanupEx);
        }
      }
      if (backupTemp != null) {
        try {
          deleteTemporaryFile(backupTemp);
        } catch (RuntimeException | Error cleanupEx) {
          if (cleanupFailure == null) {
            cleanupFailure = cleanupEx;
          } else if (cleanupFailure != cleanupEx) {
            cleanupFailure.addSuppressed(cleanupEx);
          }
        }
      }
      if (failure == null) {
        if (cleanupFailure instanceof Error error) {
          throw error;
        }
        if (cleanupFailure instanceof RuntimeException ex) {
          throw ex;
        }
      }
    }
  }

  private static void deleteTemporaryFile(Path path) {
    try {
      Files.deleteIfExists(path);
    } catch (IOException ex) {
      throw new SecretKeyManagementException("Unable to remove temporary repository file: " + path, ex);
    }
  }

  private static void writeKeyStoreFile(KeyStoreUtil keyStore, Path destination, char[] password) throws Exception {
    try (var out = new FileOutputStream(destination.toFile())) {
      keyStore.save(out, password);
      out.flush();
      out.getFD().sync();
    }
  }

  private static void forceFile(Path file) throws IOException {
    try (var channel = java.nio.channels.FileChannel.open(file, StandardOpenOption.WRITE)) {
      channel.force(true);
    }
  }

  private static void forceDirectory(Path directory) throws IOException {
    // Best effort. Some platforms do not allow opening directories this way.
    // On POSIX stores, do not swallow real I/O failures after a repository copy has been published.
    if (!Files.getFileStore(directory).supportsFileAttributeView("posix")) {
      return;
    }
    try (var channel = java.nio.channels.FileChannel.open(directory, StandardOpenOption.READ)) {
      channel.force(true);
    } catch (UnsupportedOperationException ignored) {
      // Directory forcing is unavailable on this provider; file forcing is still mandatory.
    }
  }

  private static void atomicReplace(Path source, Path destination) throws IOException {
    try {
      Files.move(source, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    } catch (AtomicMoveNotSupportedException ex) {
      throw new IOException("Atomic file replacement is not supported for repository path: " + destination, ex);
    }
  }

  private static void hardenPermissions(Path file) throws IOException {
    try {
      Set<PosixFilePermission> permissions = new HashSet<>();
      permissions.add(PosixFilePermission.OWNER_READ);
      permissions.add(PosixFilePermission.OWNER_WRITE);
      Files.setPosixFilePermissions(file, permissions);
    } catch (UnsupportedOperationException ignored) {
      // Non-POSIX platforms are allowed. Rely on OS/container ACLs there.
    }
  }

  private static SecretKey generateMetadataMarkerKey() {
    return CryptoUtils.randomSecretKey(32, "HmacSHA256");
  }

  private static String findMetaAlias(KeyStoreUtil keyStore, String family) throws Exception {
    String result = null;
    Enumeration<String> aliases = keyStore.getEntries();

    while (aliases.hasMoreElements()) {
      var alias = aliases.nextElement();
      if (!isMetaAlias(alias)) {
        continue;
      }

      var meta = parseMetaAlias(alias);
      if (!family.equals(meta.family())) {
        continue;
      }

      if (result != null) {
        throw new SecretKeyManagementException("Multiple metadata entries exist for family: " + family);
      }
      result = alias;
    }
    return result;
  }

  private static String toFingerprint(byte[] secretKey) throws Exception {
    return Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(secretKey));
  }

  private static boolean isKeyAlias(String alias) {
    return alias.startsWith(KEY_PREFIX);
  }

  private static boolean isMetaAlias(String alias) {
    return alias.startsWith(META_PREFIX);
  }

  private static String toKeyAlias(ManagedSecretKey key) {
    var hexFamily = BaseEncoder.HEX.encodeStringUtf8(key.family());

    return KEY_PREFIX + hexFamily + "." + key.purpose().name() + "." + key.sequence() + "."
        + formatInstant(key.createdAt()) + "." + formatInstant(key.activeUntil()) + "."
        + formatInstant(key.retainUntil()) + "." + key.keyId();
  }

  private static ParsedKeyAlias parseKeyAlias(String alias) {
    var parts = alias.split("\\.", -1);

    try {
      if (parts.length != 8 || !"skm2".equals(parts[0])) {
        throw new SecretKeyManagementException("Invalid managed-key alias: " + alias);
      }

      var family = BaseEncoder.HEX.decodeToStringUtf8(parts[1]);
      var purpose = KeyPurpose.valueOf(parts[2].toUpperCase(Locale.ROOT));
      var sequence = Long.parseLong(parts[3]);
      var createdAt = parseInstant(parts[4]);
      var activeUntil = parseInstant(parts[5]);
      var retainUntil = parseInstant(parts[6]);
      var keyId = parts[7];

      return new ParsedKeyAlias(family, purpose, sequence, createdAt, activeUntil, retainUntil, keyId);

    } catch (SecretKeyManagementException ex) {
      throw ex;
    } catch (RuntimeException ex) {
      throw new SecretKeyManagementException("Invalid managed-key alias: " + alias, ex);
    }
  }

  private static String formatInstant(Instant value) {
    return value.getEpochSecond() + "_" + value.getNano();
  }

  private static Instant parseInstant(String value) {
    var separator = value.indexOf('_');
    if (separator <= 0 || separator == value.length() - 1) {
      throw new IllegalArgumentException("Invalid instant field: " + value);
    }

    var epochSecond = Long.parseLong(value.substring(0, separator));
    var nano = Integer.parseInt(value.substring(separator + 1));
    if (nano < 0 || nano > 999_999_999) {
      throw new IllegalArgumentException("Invalid nanosecond field: " + value);
    }
    return Instant.ofEpochSecond(epochSecond, nano);
  }

  private static String toMetaAlias(String family, KeyPurpose purpose, long lastIssuedSequence,
      long legacyThroughSequence) {
    var hexFamily = BaseEncoder.HEX.encodeStringUtf8(family);
    return META_PREFIX + hexFamily + "." + purpose.name() + "." + lastIssuedSequence + "." + legacyThroughSequence;
  }

  private static FamilyPersistentMetadata parseMetaAlias(String alias) {
    var parts = alias.split("\\.", -1);

    try {
      if (parts.length != 5 || !"skm3meta".equals(parts[0])) {
        throw new SecretKeyManagementException("Invalid metadata alias: " + alias);
      }

      var family = BaseEncoder.HEX.decodeToStringUtf8(parts[1]);
      var purpose = KeyPurpose.valueOf(parts[2].toUpperCase(Locale.ROOT));
      return new FamilyPersistentMetadata(family, purpose, Long.parseLong(parts[3]), Long.parseLong(parts[4]));

    } catch (SecretKeyManagementException ex) {
      throw ex;
    } catch (RuntimeException ex) {
      throw new SecretKeyManagementException("Invalid metadata alias: " + alias, ex);
    }
  }

  private static boolean repositoryFileExists(Path file) throws IOException {
    try {
      var attributes = Files.readAttributes(file, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
      if (!attributes.isRegularFile()) {
        throw new IOException("Repository path must be a regular file, not a directory or symbolic link: " + file);
      }
      return true;
    } catch (NoSuchFileException ex) {
      return false;
    }
  }

  private Path parentDirectory() {
    var parent = keyStoreFile.getParent();
    if (parent == null) {
      throw new SecretKeyManagementException("Keystore path has no parent: " + keyStoreFile);
    }
    return parent;
  }

  private record ParsedKeyAlias(String family, KeyPurpose purpose, long sequence, Instant createdAt,
      Instant activeUntil, Instant retainUntil, String keyId) {
  }

  private record RepositoryKeyIdentity(long sequence, String keyId, String algorithm, int keySize, Instant createdAt,
      Instant activeUntil, Instant retainUntil, String fingerprint) {
  }

  private record RepositoryFamilyState(KeyPurpose purpose, long lastIssuedSequence, long legacyThroughSequence,
      Set<RepositoryKeyIdentity> retainedKeys) {

    private static final RepositoryFamilyState EMPTY = new RepositoryFamilyState(null, 0, 0, Set.of());

    int compareMonotonic(RepositoryFamilyState other) {
      if (purpose != null && other.purpose != null && purpose != other.purpose) {
        throw new SecretKeyManagementException("Repository family purposes have diverged.");
      }

      var thisAhead = lastIssuedSequence > other.lastIssuedSequence
          || legacyThroughSequence > other.legacyThroughSequence || (purpose != null && other.purpose == null);
      var otherAhead = other.lastIssuedSequence > lastIssuedSequence
          || other.legacyThroughSequence > legacyThroughSequence || (other.purpose != null && purpose == null);

      if (thisAhead && otherAhead) {
        throw new SecretKeyManagementException("Repository family purpose/sequence/legacy state has diverged.");
      }
      if (thisAhead) {
        return 1;
      }
      if (otherAhead) {
        return -1;
      }
      return 0;
    }
  }
}
