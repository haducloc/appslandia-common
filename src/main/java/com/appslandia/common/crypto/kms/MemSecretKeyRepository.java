// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto.kms;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.appslandia.common.base.DestroyingException;
import com.appslandia.common.base.DestroyingSupport;
import com.appslandia.common.crypto.CryptoUtils;
import com.appslandia.common.crypto.DSecretKeySpec;
import com.appslandia.common.utils.Arguments;

/**
 * In-memory secret-key repository. All keys are generated and managed by the {@link SecretKeyManager}; no manual
 * registration, external keystore, or repository password is required.
 * <p>
 * The repository keeps independent copies of key material, which are destroyed on removal or shutdown. All state is
 * lost when the JVM exits. An instance is intended for one application-scoped manager.
 *
 * @author Loc Ha
 */
public class MemSecretKeyRepository extends SecretKeyRepositoryBase implements DestroyingSupport {

  private final Map<String, TreeMap<Long, MemoryKey>> keysByFamily = new HashMap<>();
  private final Map<String, FamilyPersistentMetadata> familyMetadata = new HashMap<>();
  private final Set<String> keyIds = new HashSet<>();
  private boolean destroyed;

  public MemSecretKeyRepository() {
    super();
  }

  MemSecretKeyRepository(Clock clock) {
    super(clock);
  }

  @Override
  protected void init() throws Exception {
  }

  @Override
  protected synchronized RepositorySnapshot loadSnapshotInternal() {
    checkOpen();
    var result = new ArrayList<StoredSecretKey>();

    try {
      var now = currentInstant();
      var observedIds = new HashSet<String>();
      for (var family : keysByFamily.entrySet()) {
        var state = familyMetadata.get(family.getKey());
        if (state == null) {
          throw new SecretKeyManagementException("Missing family metadata: " + family.getKey());
        }

        for (var entry : family.getValue().entrySet()) {
          var key = entry.getValue().metadata;
          if (!family.getKey().equals(key.family()) || entry.getKey() != key.sequence()
              || key.sequence() > state.lastIssuedSequence() || key.purpose() != state.purpose()
              || !observedIds.add(key.keyId())) {
            throw new SecretKeyManagementException(
                "Invalid retained key metadata: " + key.family() + "/" + key.keyId());
          }

          // Validate every key, including expired ones, before making any removals.
          var stored = new StoredSecretKey(key, new DSecretKeySpec(entry.getValue().encoded, key.algorithm()));
          var retained = false;
          try {
            validateStoredKey(stored);
            if (!isRemovalEligible(key.retainUntil(), now)) {
              result.add(stored);
              retained = true;
            }
          } finally {
            if (!retained) {
              stored.destroy();
            }
          }
        }
      }
      if (!observedIds.equals(keyIds)) {
        throw new SecretKeyManagementException("Repository key ID index is inconsistent.");
      }

      // Remove only after full validation, retaining family metadata/sequence history.
      for (var familyKeys : keysByFamily.values()) {
        var iterator = familyKeys.values().iterator();
        while (iterator.hasNext()) {
          var entry = iterator.next();
          if (isRemovalEligible(entry.metadata.retainUntil(), now)) {
            iterator.remove();
            keyIds.remove(entry.metadata.keyId());
            entry.destroy();
          }
        }
      }
      return new RepositorySnapshot(result, Map.copyOf(familyMetadata));
    } catch (RuntimeException | Error ex) {
      destroyStoredKeys(result);
      markFailed(ex);
      throw ex;
    }
  }

  @Override
  protected synchronized void persistNewKeysInternal(String family, KeyPurpose purpose, List<StoredSecretKey> newKeys,
      long newLastIssuedSequence, long legacyThroughSequence) {
    checkOpen();
    var staged = new TreeMap<Long, MemoryKey>();
    var committed = false;

    try {
      var previous = familyMetadata.get(family);
      var lastSequence = previous == null ? 0L : previous.lastIssuedSequence();
      var previousLegacy = previous == null ? 0L : previous.legacyThroughSequence();
      if (previous != null && previous.purpose() != purpose) {
        throw new SecretKeyManagementException("Key purpose does not match family purpose: " + family);
      }

      var existing = keysByFamily.get(family);
      if (existing != null && previous == null) {
        throw new SecretKeyManagementException("Missing family metadata: " + family);
      }
      validateNewKeyBatch(family, purpose, newKeys, lastSequence, previousLegacy, newLastIssuedSequence,
          legacyThroughSequence, keyIds, existing == null ? Set.of() : existing.keySet());

      for (var stored : newKeys) {
        staged.put(stored.metadata().sequence(), copyKey(stored));
      }

      var combined = (existing == null) ? new TreeMap<Long, MemoryKey>() : new TreeMap<>(existing);
      combined.putAll(staged);
      var updated = new FamilyPersistentMetadata(family, purpose, newLastIssuedSequence, legacyThroughSequence);

      // Publish key material and family metadata only after preparation succeeds.
      keysByFamily.put(family, combined);
      familyMetadata.put(family, updated);
      for (var stored : newKeys) {
        keyIds.add(stored.metadata().keyId());
      }
      committed = true;
    } catch (RuntimeException | Error ex) {
      markFailed(ex);
      throw ex;
    } finally {
      if (!committed) {
        destroyKeys(staged.values());
      }
    }
  }

  @Override
  protected synchronized void persistFamilyMetadataInternal(String family, KeyPurpose purpose, long lastIssuedSequence,
      long legacyThroughSequence) {
    checkOpen();
    try {
      Arguments.notNull(family, "family is required.");
      var previous = familyMetadata.get(family);
      if (previous == null) {
        throw new SecretKeyManagementException("Missing family metadata: " + family);
      }
      validateFamilyMetadataUpdate(previous, purpose, lastIssuedSequence, legacyThroughSequence);
      familyMetadata.put(family,
          new FamilyPersistentMetadata(family, purpose, lastIssuedSequence, legacyThroughSequence));
    } catch (RuntimeException | Error ex) {
      markFailed(ex);
      throw ex;
    }
  }

  @Override
  protected synchronized void removeKeysInternal(String family, List<String> keyIdsToRemove) {
    checkOpen();
    try {
      Arguments.notNull(family, "family is required.");
      Arguments.hasElements(keyIdsToRemove, "keyIds are required.");
      var current = keysByFamily.get(family);
      if (current == null) {
        throw new SecretKeyManagementException("Unknown family: " + family);
      }

      var requested = new HashSet<String>();
      for (var keyId : keyIdsToRemove) {
        Arguments.notNull(keyId, "keyIds must not contain null.");
        if (!requested.add(keyId)) {
          throw new IllegalArgumentException("Duplicate key ID in removal request: " + keyId);
        }
      }

      var remaining = new TreeMap<>(current);
      var removed = new ArrayList<MemoryKey>();
      for (var entry : current.entrySet()) {
        if (requested.contains(entry.getValue().metadata.keyId())) {
          remaining.remove(entry.getKey());
          removed.add(entry.getValue());
        }
      }
      if (removed.size() != requested.size()) {
        throw new SecretKeyManagementException("One or more keys were not found in family: " + family);
      }

      // Preserve family metadata even if no keys remain.
      keysByFamily.put(family, remaining);
      for (var key : removed) {
        keyIds.remove(key.metadata.keyId());
        key.destroy();
      }
    } catch (RuntimeException | Error ex) {
      markFailed(ex);
      throw ex;
    }
  }

  @Override
  public synchronized void destroy() throws DestroyingException {
    if (destroyed) {
      return;
    }
    destroyed = true;
    // The manager calls repository.checkUsable() even when using cached keys.
    markFailed(new SecretKeyManagementException("In-memory secret-key repository is destroyed."));
    for (var familyKeys : keysByFamily.values()) {
      destroyKeys(familyKeys.values());
      familyKeys.clear();
    }
    keysByFamily.clear();
    familyMetadata.clear();
    keyIds.clear();
  }

  private void checkOpen() {
    checkUsable();
    if (destroyed) {
      throw new SecretKeyManagementException("In-memory secret-key repository is destroyed.");
    }
  }

  private static MemoryKey copyKey(StoredSecretKey stored) {
    var key = stored.metadata();
    byte[] bytes = null;
    try {
      bytes = stored.secretKey().getEncoded();
      if (bytes == null || bytes.length != key.keySize()
          || !key.algorithm().equalsIgnoreCase(stored.secretKey().getAlgorithm())) {
        throw new SecretKeyManagementException(
            "Key material disagrees with metadata: " + key.family() + "/" + key.keyId());
      }
      return new MemoryKey(key, bytes.clone());
    } finally {
      CryptoUtils.clear(bytes);
    }
  }

  private static void destroyKeys(Collection<MemoryKey> keys) {
    for (var key : keys) {
      key.destroy();
    }
  }

  private static final class MemoryKey {
    private final ManagedSecretKey metadata;
    private final byte[] encoded;

    private MemoryKey(ManagedSecretKey metadata, byte[] encoded) {
      this.metadata = metadata;
      this.encoded = encoded;
    }

    private void destroy() {
      CryptoUtils.clear(encoded);
    }
  }
}
