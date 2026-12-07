// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto.kms;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Supplier;

import javax.crypto.SecretKey;

import com.appslandia.common.base.DestroyingException;
import com.appslandia.common.crypto.CryptoUtils;
import com.appslandia.common.crypto.DSecretKeySpec;
import com.appslandia.common.crypto.MemoryDataProtector;
import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.Asserts;
import com.appslandia.common.utils.SecureRandoms;

/**
 * Application-scoped secret-key manager for managing and using configured key families.
 * <p>
 * This implementation is intended to be shared by all application callers within one JVM.
 * <p>
 *
 * @author Loc Ha
 */
public class DefaultSecretKeyManager implements SecretKeyManager {

  private static final String AAD_DOMAIN = "appslandia-kms-memory-key-v1";

  private enum LifecycleState {
    NEW, INITIALIZED, FAILED, DESTROYED
  }

  private final SecretKeyRepository repository;
  private final ConcurrentHashMap<String, KeyFamilyState> families = new ConcurrentHashMap<>();
  private final Set<String> issuedKeyIds = ConcurrentHashMap.newKeySet();
  private final ReentrantReadWriteLock lifecycleLock = new ReentrantReadWriteLock();
  private final ReentrantLock mutationLock = new ReentrantLock();
  private final ReentrantLock initializationLock = new ReentrantLock();
  private final AtomicReference<Instant> lastObservedTime = new AtomicReference<>(Instant.MIN);
  private final AtomicReference<Throwable> failureCause = new AtomicReference<>();

  private final Clock clock;
  private final MemoryKeyProtection memoryKeyProtection;
  private final MemoryDataProtector memoryKeyProtector;

  private volatile LifecycleState lifecycleState = LifecycleState.NEW;

  public DefaultSecretKeyManager(SecretKeyRepository repository, Collection<KeyFamilyConfig> familyConfigs,
      MemoryKeyProtection memoryKeyProtection, MemoryDataProtector memoryKeyProtector) {
    this(repository, familyConfigs, memoryKeyProtection, memoryKeyProtector, Clock.systemUTC());
  }

  DefaultSecretKeyManager(SecretKeyRepository repository, Collection<KeyFamilyConfig> familyConfigs,
      MemoryKeyProtection memoryKeyProtection, MemoryDataProtector memoryKeyProtector, Clock clock) {

    this.repository = Arguments.notNull(repository, "repository is required.");
    Arguments.hasElements(familyConfigs, "familyConfigs is required.");

    this.memoryKeyProtection = Arguments.notNull(memoryKeyProtection, "memoryKeyProtection is required.");
    if (memoryKeyProtection == MemoryKeyProtection.WRAPPED) {
      this.memoryKeyProtector = Arguments.notNull(memoryKeyProtector,
          "memoryKeyProtector is required when memoryKeyProtection=WRAPPED.");
    } else {
      Arguments.isTrue(memoryKeyProtector == null, "memoryKeyProtector must be null when memoryKeyProtection=NONE.");
      this.memoryKeyProtector = null;
    }

    this.clock = Arguments.notNull(clock, "clock is required.");

    // Register configured key families.
    for (var familyConfig : familyConfigs) {
      Arguments.notNull(familyConfig, "familyConfig is required.");

      var previous = families.putIfAbsent(familyConfig.family(), new KeyFamilyState(familyConfig, 0));
      Arguments.isTrue(previous == null, "Duplicate key family: " + familyConfig.family());
    }
  }

  @Override
  public ManagedSecretKey acquire(String family) throws SecretKeyManagementException {
    return executeOperation(() -> acquireEntry(family).metadata());
  }

  @Override
  public ManagedSecretKey require(String family, String keyId) throws SecretKeyManagementException {
    return executeOperation(() -> requireEntry(family, keyId).metadata());
  }

  @Override
  public ManagedSecretKey requireBySequence(String family, long sequence) throws SecretKeyManagementException {
    Arguments.isTrue(sequence > 0, "sequence must be > 0.");

    return executeOperation(() -> requireEntryBySequence(family, sequence).metadata());
  }

  @Override
  public <R> R withKey(String family, SecretKeyFunction<R> function) throws SecretKeyManagementException {
    Arguments.notNull(function, "function is required.");
    return executeKeyOperation(() -> acquireEntry(family), false, function);
  }

  @Override
  public <R> R withKey(String family, String keyId, SecretKeyFunction<R> function) throws SecretKeyManagementException {
    Arguments.notNull(function, "function is required.");
    return executeKeyOperation(() -> requireEntry(family, keyId), true, function);
  }

  @Override
  public <R> R withKeyBySequence(String family, long sequence, SecretKeyFunction<R> function)
      throws SecretKeyManagementException {
    Arguments.isTrue(sequence > 0, "sequence must be > 0.");
    Arguments.notNull(function, "function is required.");

    return executeKeyOperation(() -> requireEntryBySequence(family, sequence), true, function);
  }

  @Override
  public ManagedSecretKey rotate(String family) throws SecretKeyManagementException {
    return executeExclusiveOperation(() -> {
      var state = requireFamily(family);
      state.writeLock.lock();

      try {
        var config = state.config();
        requireEnabled(config);
        var now = currentInstant();

        // Everything issued before this rotation becomes permanently legacy for new operations.
        var legacyThroughSequence = state.lastIssuedSequence();
        var keys = generateKeys(state, config, config.activeKeyCount(), now);
        var entries = persistProtectAndPublishLocked(state, keys, config, legacyThroughSequence);
        var newestEntry = entries.get(entries.size() - 1);

        var replenishedEntry = ensureActivePoolLocked(state, currentInstant());
        if (replenishedEntry != null) {
          newestEntry = replenishedEntry;
        }
        return newestEntry.metadata();
      } finally {
        state.writeLock.unlock();
      }
    });
  }

  @Override
  public void changeKeySpec(String family, SecretKeySpec keySpec) throws SecretKeyManagementException {
    Arguments.notNull(keySpec, "keySpec is required.");

    executeExclusiveOperation(() -> {
      var state = requireFamily(family);
      state.writeLock.lock();

      try {
        var oldConfig = state.config();
        requireEnabled(oldConfig);
        if (sameKeySpec(oldConfig.keySpec(), keySpec)) {
          return null;
        }

        var newConfig = oldConfig.withKeySpec(keySpec);
        var now = currentInstant();

        // A key-spec change is also a permanent legacy boundary for all previously issued keys.
        var legacyThroughSequence = state.lastIssuedSequence();
        var keys = generateKeys(state, newConfig, newConfig.activeKeyCount(), now);
        persistProtectAndPublishLocked(state, keys, newConfig, legacyThroughSequence);
        ensureActivePoolLocked(state, currentInstant());
        return null;
      } finally {
        state.writeLock.unlock();
      }
    });
  }

  @Override
  public int purgeExpiredKeys(String family) throws SecretKeyManagementException {
    return executeExclusiveOperation(() -> {
      var state = requireFamily(family);
      state.writeLock.lock();

      try {
        var now = currentInstant();
        var entries = new ArrayList<KeyEntry>();

        // Keys are removable as soon as retainUntil is reached.
        for (var entry : state.allEntries()) {
          if (isRemovalEligible(entry.metadata(), now)) {
            entries.add(entry);
          }
        }

        // Nothing to remove; just refresh the active snapshot.
        if (entries.isEmpty()) {
          state.rebuildCurrentActiveSnapshot(now);
          return 0;
        }

        // Build the durable removal set.
        var keyIds = new ArrayList<String>(entries.size());
        for (var entry : entries) {
          keyIds.add(entry.metadata().keyId());
        }

        // Remove durably first. Runtime key material is destroyed only after repository removal succeeds.
        try {
          repository.removeKeys(family, List.copyOf(keyIds));
        } catch (RuntimeException | Error ex) {
          failureCause.compareAndSet(null, ex);
          lifecycleState = LifecycleState.FAILED;
          repository.markFailed(ex);
          throw ex;
        }

        // Apply the durable removal to runtime state.
        try {
          state.removePersistedEntries(entries);
          state.rebuildCurrentActiveSnapshot(currentInstant());
        } catch (RuntimeException | Error ex) {
          // Durable removal succeeded but runtime publication did not complete.
          failureCause.compareAndSet(null, ex);
          lifecycleState = LifecycleState.FAILED;
          // repository.markFailed(ex);
          throw ex;
        }

        // Keep issuedKeyIds reserved for this manager lifetime so a purged ID cannot be reused.
        return entries.size();
      } finally {
        state.writeLock.unlock();
      }
    });
  }

  @Override
  public KeyFamilyConfig getConfig(String family) throws SecretKeyManagementException {
    return executeOperation(() -> {
      var state = findFamily(family);
      return (state != null) ? state.config() : null;
    });
  }

  @Override
  public KeyFamilyStatus getStatus(String family) throws SecretKeyManagementException {
    return executeOperation(() -> {
      var state = findFamily(family);
      if (state == null) {
        return null;
      }
      state.writeLock.lock();

      try {
        var now = currentInstant();
        state.rebuildCurrentActiveSnapshot(now);

        var config = state.config();
        var keySpec = config.keySpec();
        var legacyThroughSequence = state.legacyThroughSequence();
        var currentActive = 0;
        var legacyActive = 0;
        var expired = 0;

        // Classify cryptographic usability. Expired keys have reached retainUntil and may remain in runtime state
        // until cleanup runs.
        for (var entry : state.allEntries()) {
          var key = entry.metadata();

          if (key.isExpired(now)) {
            expired++;
          } else if (config.enabled() && key.sequence() > legacyThroughSequence && key.isActive(now)
              && key.matches(keySpec)) {
            currentActive++;
          } else {
            legacyActive++;
          }
        }

        var totalRetained = currentActive + legacyActive;
        return new KeyFamilyStatus(family, config.purpose(), config.enabled(), keySpec, state.lastIssuedSequence(),
            totalRetained, currentActive, legacyActive, expired);
      } finally {
        state.writeLock.unlock();
      }
    });
  }

  @Override
  public List<String> getFamilies() throws SecretKeyManagementException {
    return executeOperation(() -> {
      var result = new ArrayList<String>(families.keySet());
      result.sort(String::compareTo);
      return List.copyOf(result);
    });
  }

  @Override
  public List<ManagedSecretKeyStatus> getKeys(String family) throws SecretKeyManagementException {
    return executeOperation(() -> {
      var state = requireFamily(family);
      state.writeLock.lock();

      try {
        var now = currentInstant();
        var config = state.config();
        var keySpec = config.keySpec();
        var legacyThroughSequence = state.legacyThroughSequence();
        var result = new ArrayList<ManagedSecretKeyStatus>();

        // Report cryptographically retained usable keys only. Expired entries are not a lifecycle status.
        for (var entry : state.allEntries()) {
          var key = entry.metadata();
          if (key.isExpired(now)) {
            continue;
          }

          var status = (config.enabled() && key.sequence() > legacyThroughSequence && key.isActive(now)
              && key.matches(keySpec)) ? KeyStatus.CURRENT : KeyStatus.LEGACY;

          result.add(new ManagedSecretKeyStatus(key, status));
        }

        result.sort((left, right) -> Long.compare(left.key().sequence(), right.key().sequence()));
        return List.copyOf(result);
      } finally {
        state.writeLock.unlock();
      }
    });
  }

  @Override
  public void destroy() throws DestroyingException {
    if (lifecycleState == LifecycleState.DESTROYED) {
      return;
    }

    if (lifecycleLock.getReadHoldCount() > 0) {
      throw new IllegalStateException("Cannot destroy SecretKeyManager from an active manager operation.");
    }

    if (lifecycleLock.isWriteLockedByCurrentThread()) {
      throw new IllegalStateException("Cannot destroy SecretKeyManager during manager initialization.");
    }

    var writeLock = lifecycleLock.writeLock();
    writeLock.lock();

    try {
      if (lifecycleState == LifecycleState.DESTROYED) {
        return;
      }

      try {
        // Clear cached family keys.
        resetFamilies();

        // Destroy the memory-wrapping key.
        destroyMemoryProtector();

        lifecycleState = LifecycleState.DESTROYED;
      } catch (RuntimeException | Error ex) {
        failureCause.compareAndSet(null, ex);
        lifecycleState = LifecycleState.FAILED;
        throw ex;
      }
    } finally {
      writeLock.unlock();
    }
  }

  /**
   * Lazily initializes the manager before its first operation.
   */
  private void ensureInitialized() {
    var state = lifecycleState;

    if (state == LifecycleState.INITIALIZED) {
      return;
    }
    if (state == LifecycleState.DESTROYED) {
      throw destroyedException();
    }
    if (state == LifecycleState.FAILED) {
      throw failedException();
    }

    if (lifecycleLock.isWriteLockedByCurrentThread()) {
      throw new SecretKeyManagementException("Recursive secret-key manager initialization is not allowed.");
    }

    // Waiting first-use callers must not queue for the lifecycle write lock after callbacks have started.
    // Otherwise a callback waiting for another first-use caller could wait on its own lifecycle read lock.
    // Serialize first-use initialization.
    initializationLock.lock();
    try {
      state = lifecycleState;
      if (state == LifecycleState.INITIALIZED) {
        return;
      }
      if (state == LifecycleState.DESTROYED) {
        throw destroyedException();
      }
      if (state == LifecycleState.FAILED) {
        throw failedException();
      }
      initializeExclusively();
    } finally {
      initializationLock.unlock();
    }
  }

  private void initializeExclusively() {
    var writeLock = lifecycleLock.writeLock();
    writeLock.lock();

    try {
      var state = lifecycleState;

      if (state == LifecycleState.INITIALIZED) {
        return;
      }
      if (state == LifecycleState.DESTROYED) {
        throw destroyedException();
      }
      if (state == LifecycleState.FAILED) {
        throw failedException();
      }

      // Initialize under the lifecycle write lock.
      try {
        initializeInternal();
        lifecycleState = LifecycleState.INITIALIZED;
      } catch (RuntimeException | Error ex) {
        failureCause.compareAndSet(null, ex);
        lifecycleState = LifecycleState.FAILED;
        cleanupAfterInitializationFailure(ex);
        throw ex;
      }
    } finally {
      writeLock.unlock();
    }
  }

  /**
   * Loads persisted keys and prepares current active pools.
   */
  private void initializeInternal() {
    SecretKeyRepository.RepositorySnapshot snapshot = null;
    var processedStoredKeys = 0;

    try {
      // Load and validate durable state.
      snapshot = repository.loadSnapshot();
      validateFamilyMetadata(snapshot);

      var maxSequenceByFamily = new HashMap<String, Long>();
      var freshPoolRequired = new HashMap<String, Boolean>();
      var storedKeys = snapshot.keys();

      // Restore retained keys into runtime state.
      while (processedStoredKeys < storedKeys.size()) {
        var stored = storedKeys.get(processedStoredKeys);

        try {
          restoreStoredKey(stored, maxSequenceByFamily);
        } finally {
          processedStoredKeys++;
          stored.destroy();
        }
      }

      // Rebuild sequence, legacy, and family state.
      for (var entry : families.entrySet()) {
        var family = entry.getKey();
        var state = entry.getValue();

        var lastIssuedSequence = maxSequenceByFamily.getOrDefault(family, 0L);
        var legacyThroughSequence = 0L;
        var persistedMeta = snapshot.familyMetadata().get(family);

        if (persistedMeta != null) {
          // Snapshot validation has already rejected missing or behind-sequence metadata.
          lastIssuedSequence = persistedMeta.lastIssuedSequence();
          legacyThroughSequence = persistedMeta.legacyThroughSequence();
        }

        if (legacyThroughSequence > lastIssuedSequence) {
          throw new SecretKeyManagementException("Family legacyThroughSequence exceeds lastIssuedSequence: " + family);
        }

        var config = state.config();
        var metadataUpdateRequired = false;

        // A disabled family retains historical keys but has no keys eligible for new operations.
        // Persist the boundary so re-enabling the family later cannot reactivate keys that were current before
        // decommissioning.
        if (!config.enabled() && legacyThroughSequence < lastIssuedSequence) {
          legacyThroughSequence = lastIssuedSequence;
          metadataUpdateRequired = true;
        }

        state.setLastIssuedSequence(lastIssuedSequence);
        state.setLegacyThroughSequence(legacyThroughSequence);

        var now = currentInstant();
        var requiresFreshPool = hasCurrentSpecMismatch(state, now);

        // If activeKeyCount was reduced while the application was stopped, retire the oldest excess current keys so the
        // newest configured number remain current. Detect a key-spec change first because a spec change must retire the
        // entire previous current pool rather than preserve a subset of it.
        if (!requiresFreshPool && config.enabled()) {
          var adjustedLegacyThroughSequence = legacyBoundaryForActiveKeyCount(state, now);
          if (adjustedLegacyThroughSequence > legacyThroughSequence) {
            legacyThroughSequence = adjustedLegacyThroughSequence;
            state.setLegacyThroughSequence(legacyThroughSequence);
            metadataUpdateRequired = true;
          }
        }

        if (metadataUpdateRequired) {
          persistFamilyMetadataFailClosed(config, lastIssuedSequence, legacyThroughSequence);
        }

        freshPoolRequired.put(family, requiresFreshPool);

        if (!requiresFreshPool) {
          state.rebuildCurrentActiveSnapshot(now);
        }
      }

      // Replenish each current active pool.
      for (var entry : families.entrySet()) {
        var family = entry.getKey();
        var state = entry.getValue();
        state.writeLock.lock();

        try {
          var now = currentInstant();

          if (freshPoolRequired.getOrDefault(family, false)) {
            var config = state.config();

            // A specification change that happened while the application was stopped is equivalent to changeKeySpec().
            // Permanently retire every previously issued sequence before publishing a fresh current pool.
            var legacyThroughSequence = state.lastIssuedSequence();
            var keys = generateKeys(state, config, config.activeKeyCount(), now);
            persistProtectAndPublishLocked(state, keys, config, legacyThroughSequence);
            ensureActivePoolLocked(state, currentInstant());
          } else {
            ensureActivePoolLocked(state, now);
          }
        } finally {
          state.writeLock.unlock();
        }
      }
    } finally {
      if (snapshot != null) {
        // Destroy snapshot keys not yet processed.
        var remaining = snapshot.keys().subList(processedStoredKeys, snapshot.keys().size());
        destroyStoredKeys(remaining);
      }
    }
  }

  /**
   * Selects a current active key, replenishing the pool when needed.
   */
  private KeyEntry acquireEntry(String family) {
    var state = requireFamily(family);
    requireEnabled(state.config());
    var now = currentInstant();

    // Fast path: select from the current snapshot.
    var selected = selectFromCurrentSnapshot(state, now);
    if (selected != null) {
      return selected;
    }

    // Slow path: replenish under the family lock.
    state.writeLock.lock();

    try {
      if (lifecycleState == LifecycleState.FAILED) {
        throw failedException();
      }

      now = currentInstant();
      ensureActivePoolLocked(state, now);

      var selectedAfterReplenishment = selectFromCurrentSnapshot(state, currentInstant());
      if (selectedAfterReplenishment == null) {
        throw new SecretKeyManagementException("No complete active key pool is available for family: " + family
            + ". Check the key lifetime and repository latency.");
      }
      return selectedAfterReplenishment;
    } finally {
      state.writeLock.unlock();
    }
  }

  /**
   * Performs the lock-free acquisition fast path.
   */
  private KeyEntry selectFromCurrentSnapshot(KeyFamilyState state, Instant now) {
    var config = state.config();
    var legacyThroughSequence = state.legacyThroughSequence();
    var keySpec = config.keySpec();
    var snapshot = state.currentActiveSnapshot();

    if (snapshot.size() < config.activeKeyCount()) {
      return null;
    }

    // Keep only keys eligible for new operations.
    var usable = new ArrayList<KeyEntry>(snapshot.size());

    for (var entry : snapshot) {
      var metadata = entry.metadata();

      if (metadata.sequence() > legacyThroughSequence && metadata.isActive(now) && metadata.matches(keySpec)) {
        usable.add(entry);
      }
    }

    if (usable.size() < config.activeKeyCount()) {
      return null;
    }
    // Randomly distribute new operations across the usable pool.
    return randomEntry(usable);
  }

  private KeyEntry requireEntry(String family, String keyId) {
    Arguments.notNull(keyId, "keyId is required.");

    var state = requireFamily(family);
    state.writeLock.lock();
    try {
      // Do not observe an index insertion until publication (or rollback and cleanup) has completed.
      if (lifecycleState == LifecycleState.FAILED) {
        throw failedException();
      }
      repository.checkUsable();
      var entry = state.getById(keyId);
      if (entry == null || entry.metadata().isExpired(currentInstant())) {
        throw new UnknownSecretKeyException(family, keyId);
      }
      return entry;
    } finally {
      state.writeLock.unlock();
    }
  }

  private KeyEntry requireEntryBySequence(String family, long sequence) {
    var state = requireFamily(family);
    state.writeLock.lock();
    try {
      if (lifecycleState == LifecycleState.FAILED) {
        throw failedException();
      }
      repository.checkUsable();
      var entry = state.getBySequence(sequence);
      if (entry == null || entry.metadata().isExpired(currentInstant())) {
        throw new UnknownSecretKeyException(family, sequence);
      }
      return entry;
    } finally {
      state.writeLock.unlock();
    }
  }

  /**
   * Creates an independently owned temporary usable copy of the secret key. The caller must hold the lifecycle read
   * lock while this method executes so cached key material cannot be destroyed concurrently.
   */
  private SecretKey createTemporaryKey(KeyEntry entry) {
    if (lifecycleState == LifecycleState.FAILED) {
      throw failedException();
    }
    repository.checkUsable();
    if (entry.metadata().isExpired(currentInstant())) {
      throw new SecretKeyManagementException(
          "Secret key is no longer retained: " + entry.metadata().family() + "/" + entry.metadata().keyId());
    }

    if (memoryKeyProtection == MemoryKeyProtection.NONE) {
      return copySecretKey(entry.metadata(), entry.plainKey());
    }

    var aad = entry.metadata().toAad(AAD_DOMAIN);
    var key = memoryKeyProtector.unprotect(entry.wrappedKey(), aad);

    try {
      return new DSecretKeySpec(key, entry.metadata().algorithm());
    } finally {
      CryptoUtils.clear(key);
    }
  }

  /**
   * Runs a function with an independently owned temporary secret key. Application code executes without holding the
   * manager lifecycle lock so it cannot deadlock a queued maintenance operation through another manager caller.
   */
  private <R> R useTemporaryKey(ManagedSecretKey metadata, SecretKey temporaryKey, boolean historical,
      SecretKeyFunction<R> function) {
    try {
      // Recheck the applicable time boundary immediately before application use.
      var now = currentInstant();
      if (historical) {
        if (metadata.isExpired(now)) {
          throw new SecretKeyManagementException(
              "Secret key is no longer retained: " + metadata.family() + "/" + metadata.keyId());
        }
      } else if (!metadata.isActive(now)) {
        throw new SecretKeyManagementException(
            "Secret key is no longer active for new operations: " + metadata.family() + "/" + metadata.keyId());
      }
      return function.apply(metadata, temporaryKey);
    } catch (RuntimeException | Error ex) {
      throw ex;
    } catch (Exception ex) {
      if (ex instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }

      var wrapped = operationException(metadata, ex);
      throw wrapped;
    } finally {
      // Destroy the per-operation key copy.
      CryptoUtils.destroy(temporaryKey);
    }
  }

  /**
   * Replenishes the current active-key pool to its configured size.
   */
  private KeyEntry ensureActivePoolLocked(KeyFamilyState state, Instant now) {
    Asserts.notNull(state, "state is required.");
    Asserts.notNull(now, "now is required.");

    var config = state.config();
    KeyEntry newestGenerated = null;

    // Re-evaluate after every durable publication because keys that were active
    // before persistence began may leave their active window while the repository is being updated.
    // Bound the number of attempts so an unrealistically short key lifetime cannot
    // cause an infinite replenishment loop.
    for (var attempt = 0; attempt < config.activeKeyCount(); attempt++) {
      state.rebuildCurrentActiveSnapshot(now);

      if (!config.enabled()) {
        return newestGenerated;
      }

      // Calculate the current pool deficit.
      var currentActive = state.currentActiveSnapshot().size();
      var missing = config.activeKeyCount() - currentActive;

      if (missing <= 0) {
        return newestGenerated;
      }

      // Generate and durably publish the missing keys.
      var entries = persistProtectAndPublishLocked(state, generateKeys(state, config, missing, now), config,
          state.legacyThroughSequence());
      newestGenerated = entries.get(entries.size() - 1);
      now = currentInstant();
    }

    state.rebuildCurrentActiveSnapshot(now);
    if (state.currentActiveSnapshot().size() < config.activeKeyCount()) {
      throw new SecretKeyManagementException("Unable to maintain the complete active key pool for family: "
          + config.family() + ". Increase the key lifetime or reduce repository latency.");
    }
    return newestGenerated;
  }

  /**
   * Generates new keys for a family. The caller must hold the family write lock.
   */
  private List<StoredSecretKey> generateKeys(KeyFamilyState state, KeyFamilyConfig config, int count, Instant now) {
    Asserts.notNull(state, "state is required.");
    Asserts.notNull(config, "config is required.");
    Asserts.isTrue(count > 0, "count must be > 0.");
    Asserts.notNull(now, "now is required.");

    var keySpec = config.keySpec();
    var result = new ArrayList<StoredSecretKey>(count);
    var reservedKeyIds = new ArrayList<String>(count);
    var sequence = state.lastIssuedSequence();

    try {
      // Generate each key independently.
      for (var i = 0; i < count; i++) {
        byte[] rdKey = null;

        try {
          if (sequence == Long.MAX_VALUE) {
            throw new SecretKeyManagementException("Key sequence space is exhausted for family: " + config.family());
          }

          // Reserve the next sequence and unique key ID.
          sequence++;

          var keyId = reserveUniqueKeyId();
          try {
            reservedKeyIds.add(keyId);
          } catch (RuntimeException | Error ex) {
            issuedKeyIds.remove(keyId);
            throw ex;
          }

          // Persist explicit active and retention boundaries in metadata.
          var activeUntil = now.plus(config.keyActiveTtl());
          var retainUntil = activeUntil.plus(config.keyRetainTtl());
          var metadata = new ManagedSecretKey(config.family(), config.purpose(), sequence, keyId, keySpec.algorithm(),
              keySpec.keySize(), now, activeUntil, retainUntil);

          rdKey = SecureRandoms.nextBytes(keySpec.keySize());
          var stored = new StoredSecretKey(metadata, new DSecretKeySpec(rdKey, keySpec.algorithm()));

          try {
            result.add(stored);
          } catch (RuntimeException | Error ex) {
            stored.destroy();
            throw ex;
          }
        } finally {
          CryptoUtils.clear(rdKey);
        }
      }

      return List.copyOf(result);
    } catch (RuntimeException | Error ex) {
      destroyStoredKeys(result);
      releaseKeyIds(reservedKeyIds);
      throw ex;
    } catch (Exception ex) {
      var failure = new SecretKeyManagementException("Unable to generate secret key for family: " + config.family(),
          ex);
      destroyStoredKeys(result);
      releaseKeyIds(reservedKeyIds);
      throw failure;
    }
  }

  /**
   * Persists and then publishes newly generated key entries.
   */
  private List<KeyEntry> persistProtectAndPublishLocked(KeyFamilyState state, List<StoredSecretKey> keys,
      KeyFamilyConfig config, long legacyThroughSequence) {
    if (keys.isEmpty()) {
      return List.of();
    }

    var lastSequence = keys.get(keys.size() - 1).metadata().sequence();
    var entries = new ArrayList<KeyEntry>(keys.size());
    var persisted = false;
    var runtimeAdded = false;
    var published = false;

    mutationLock.lock();
    try {
      if (lifecycleState == LifecycleState.FAILED) {
        throw failedException();
      }
      repository.checkUsable();

      // Prepare independent runtime cache entries.
      for (var stored : keys) {
        if (!stored.metadata().matches(config.keySpec())) {
          throw new SecretKeyManagementException(
              "Generated key specification does not match family configuration: " + config.family());
        }
        var entry = toCacheEntry(stored);
        try {
          entries.add(entry);
        } catch (RuntimeException | Error ex) {
          entry.destroy();
          throw ex;
        }
      }

      // Validate runtime indexes before touching durable state.
      state.validateCanAddEntries(entries);

      // Persist keys and family metadata together before changing runtime state. Any repository mutation failure has an
      // uncertain durable outcome because backup publication precedes primary publication, so fail closed.
      try {
        repository.persistNewKeys(config.family(), config.purpose(), keys, lastSequence, legacyThroughSequence);
        persisted = true;
      } catch (RuntimeException | Error ex) {
        failureCause.compareAndSet(null, ex);
        lifecycleState = LifecycleState.FAILED;
        repository.markFailed(ex);
        throw ex;
      }

      // Publish runtime state only after persistence succeeds.
      try {
        state.addPersistedEntries(entries);
        runtimeAdded = true;

        state.setLastIssuedSequence(lastSequence);
        state.setConfig(config);
        state.setLegacyThroughSequence(legacyThroughSequence);
        state.rebuildCurrentActiveSnapshot(currentInstant());
        published = true;

        return List.copyOf(entries);
      } catch (RuntimeException | Error ex) {
        failureCause.compareAndSet(null, ex);
        lifecycleState = LifecycleState.FAILED;
        throw ex;
      }
    } finally {
      try {
        if (persisted && !published) {
          // Durable state has moved forward but runtime publication did not complete.
          // The publication failure was recorded before control reached this cleanup block.
          lifecycleState = LifecycleState.FAILED;
        }

        // Always clean temporary generated material.
        destroyStoredKeys(keys);
        if (!runtimeAdded) {
          destroyEntries(entries);
        }
        if (!persisted) {
          releaseKeyIdsFromStoredKeys(keys);
        }
      } finally {
        mutationLock.unlock();
      }
    }
  }

  /**
   * Converts a temporary stored key to an independently owned runtime entry.
   */
  private KeyEntry toCacheEntry(StoredSecretKey stored) {
    var metadata = stored.metadata();
    byte[] encoded = null;

    try {
      encoded = validatedEncoding(stored);

      if (memoryKeyProtection == MemoryKeyProtection.NONE) {
        return KeyEntry.plain(metadata, new DSecretKeySpec(encoded, metadata.algorithm()));
      }

      var aad = metadata.toAad(AAD_DOMAIN);
      var key = memoryKeyProtector.protect(encoded, aad);
      return KeyEntry.wrapped(metadata, key);

    } finally {
      CryptoUtils.clear(encoded);
    }
  }

  private DSecretKeySpec copySecretKey(ManagedSecretKey metadata, SecretKey source) {
    byte[] encoded = null;

    try {
      encoded = source.getEncoded();

      if (encoded == null || encoded.length == 0) {
        throw new SecretKeyManagementException(
            "Cached key is not encodable: " + metadata.family() + "/" + metadata.keyId());
      }
      if (!metadata.algorithm().equalsIgnoreCase(source.getAlgorithm())) {
        throw new SecretKeyManagementException(
            "Cached key algorithm does not match metadata: " + metadata.family() + "/" + metadata.keyId());
      }
      if (encoded.length != metadata.keySize()) {
        throw new SecretKeyManagementException(
            "Cached key size does not match metadata: " + metadata.family() + "/" + metadata.keyId());
      }

      return new DSecretKeySpec(encoded, metadata.algorithm());
    } finally {
      CryptoUtils.clear(encoded);
    }
  }

  private byte[] validatedEncoding(StoredSecretKey stored) {
    var metadata = stored.metadata();
    var secretKey = stored.secretKey();
    var encoded = secretKey.getEncoded();
    var validated = false;

    try {
      if (encoded == null || encoded.length == 0) {
        throw new SecretKeyManagementException(
            "Persisted key is not encodable: " + metadata.family() + "/" + metadata.keyId());
      }

      if (!metadata.algorithm().equalsIgnoreCase(secretKey.getAlgorithm())) {
        throw new SecretKeyManagementException(
            "Persisted key algorithm " + secretKey.getAlgorithm() + " does not match metadata algorithm "
                + metadata.algorithm() + ": " + metadata.family() + "/" + metadata.keyId());
      }

      if (encoded.length != metadata.keySize()) {
        throw new SecretKeyManagementException(
            "Persisted key size " + encoded.length + " does not match metadata key size " + metadata.keySize() + ": "
                + metadata.family() + "/" + metadata.keyId());
      }

      validated = true;
      return encoded;
    } finally {
      if (!validated) {
        CryptoUtils.clear(encoded);
      }
    }
  }

  private void restoreStoredKey(StoredSecretKey stored, HashMap<String, Long> maxSequenceByFamily) {
    var key = stored.metadata();
    var state = families.get(key.family());

    if (state == null) {
      throw new SecretKeyManagementException("Keystore contains an unconfigured key family: " + key.family());
    }

    // Reserve restored identity and sequence.
    if (!issuedKeyIds.add(key.keyId())) {
      throw new SecretKeyManagementException("Duplicate keyId in keystore: " + key.keyId());
    }

    maxSequenceByFamily.merge(key.family(), key.sequence(), Math::max);

    // Ignore keys once their retention boundary has been reached.
    if (isRemovalEligible(key, currentInstant())) {
      // Do not let retention cutoff conceal invalid material supplied by a custom repository.
      var encoded = validatedEncoding(stored);
      CryptoUtils.clear(encoded);
      return;
    }

    KeyEntry entry = null;
    var restored = false;

    try {
      // Restore the protected runtime representation.
      entry = toCacheEntry(stored);
      if (isRemovalEligible(key, currentInstant())) {
        return;
      }
      state.restore(entry);
      restored = true;
    } finally {
      if (!restored && entry != null) {
        entry.destroy();
      }
    }
  }

  private void validateFamilyMetadata(SecretKeyRepository.RepositorySnapshot snapshot) {
    // Validate persisted family metadata.
    for (var entry : snapshot.familyMetadata().entrySet()) {
      var family = entry.getKey();
      var metadata = entry.getValue();

      if (!family.equals(metadata.family())) {
        throw new SecretKeyManagementException(
            "Family metadata map key does not match metadata family: " + family + " != " + metadata.family());
      }

      var state = families.get(family);
      if (state == null) {
        throw new SecretKeyManagementException("Keystore contains metadata for an unconfigured key family: " + family);
      }

      if (metadata.purpose() != state.config().purpose()) {
        throw new SecretKeyManagementException("Configured key purpose " + state.config().purpose()
            + " does not match persisted purpose " + metadata.purpose() + " for family: " + family);
      }
    }

    // Validate retained key identities and sequence bounds.
    var keyIds = new HashSet<String>();
    var sequencesByFamily = new HashMap<String, Set<Long>>();
    for (var stored : snapshot.keys()) {
      var key = stored.metadata();
      if (!families.containsKey(key.family())) {
        throw new SecretKeyManagementException("Keystore contains an unconfigured key family: " + key.family());
      }
      var metadata = snapshot.familyMetadata().get(key.family());
      if (metadata == null) {
        throw new SecretKeyManagementException("Missing family metadata in keystore: " + key.family());
      }
      if (metadata.lastIssuedSequence() < key.sequence()) {
        throw new SecretKeyManagementException(
            "Family metadata lastIssuedSequence is behind persisted key sequences: " + key.family());
      }
      if (key.purpose() != metadata.purpose()) {
        throw new SecretKeyManagementException(
            "Managed key purpose does not match persisted family purpose: " + key.family());
      }
      if (!keyIds.add(key.keyId())) {
        throw new SecretKeyManagementException("Duplicate keyId in keystore: " + key.keyId());
      }
      if (!sequencesByFamily.computeIfAbsent(key.family(), k -> new HashSet<>()).add(key.sequence())) {
        throw new SecretKeyManagementException("Duplicate sequence in family " + key.family() + ": " + key.sequence());
      }
    }

    // Retained creation times supply a lower bound after a restart with a rolled-back wall clock. This does not
    // replace an external trusted clock or protect against rolling back both repository files.
    for (var stored : snapshot.keys()) {
      observeTime(stored.metadata().createdAt());
    }
  }

  /**
   * Returns the legacy boundary required to keep at most activeKeyCount newest current keys after a configuration
   * change. The caller must first rule out a current key-spec mismatch.
   */
  private long legacyBoundaryForActiveKeyCount(KeyFamilyState state, Instant now) {
    var config = state.config();
    var legacyBoundary = state.legacyThroughSequence();
    var currentSequences = new ArrayList<Long>();

    for (var entry : state.allEntries()) {
      var key = entry.metadata();
      if (key.sequence() > legacyBoundary && key.isActive(now) && key.matches(config.keySpec())) {
        currentSequences.add(key.sequence());
      }
    }

    if (currentSequences.size() <= config.activeKeyCount()) {
      return legacyBoundary;
    }

    currentSequences.sort(Long::compare);
    return currentSequences.get(currentSequences.size() - config.activeKeyCount() - 1);
  }

  private boolean hasCurrentSpecMismatch(KeyFamilyState state, Instant now) {
    // Detect startup spec changes requiring a fresh pool.
    if (!state.config().enabled()) {
      return false;
    }

    var legacyThroughSequence = state.legacyThroughSequence();
    var keySpec = state.config().keySpec();

    for (var entry : state.allEntries()) {
      var key = entry.metadata();

      if (key.sequence() > legacyThroughSequence && key.isActive(now) && !key.matches(keySpec)) {
        return true;
      }
    }
    return false;
  }

  private boolean isRemovalEligible(ManagedSecretKey key, Instant now) {
    Asserts.notNull(key, "key is required.");
    Asserts.notNull(now, "now is required.");
    return key.isExpired(now);
  }

  private static boolean sameKeySpec(SecretKeySpec left, SecretKeySpec right) {
    return left.keySize() == right.keySize() && left.algorithm().equalsIgnoreCase(right.algorithm());
  }

  // Persist metadata-only changes with the same fail-closed policy.
  private void persistFamilyMetadataFailClosed(KeyFamilyConfig config, long lastIssuedSequence,
      long legacyThroughSequence) {
    try {
      repository.persistFamilyMetadata(config.family(), config.purpose(), lastIssuedSequence, legacyThroughSequence);
    } catch (RuntimeException | Error ex) {
      failureCause.compareAndSet(null, ex);
      lifecycleState = LifecycleState.FAILED;
      repository.markFailed(ex);
      throw ex;
    }
  }

  private static void requireEnabled(KeyFamilyConfig config) {
    if (!config.enabled()) {
      throw new SecretKeyManagementException("Key family is disabled: " + config.family());
    }
  }

  private KeyFamilyState findFamily(String family) {
    Arguments.notNull(family, "family is required.");
    return families.get(family);
  }

  private KeyFamilyState requireFamily(String family) {
    var state = findFamily(family);
    if (state == null) {
      throw new SecretKeyManagementException("Unknown key family: " + family);
    }
    return state;
  }

  // Reserve a collision-resistant ID for this manager lifetime.
  private String reserveUniqueKeyId() {
    String keyId;

    do {
      keyId = UUID.randomUUID().toString();
    } while (!issuedKeyIds.add(keyId));

    return keyId;
  }

  private void releaseKeyIds(Collection<String> keyIds) {
    for (var keyId : keyIds) {
      issuedKeyIds.remove(keyId);
    }
  }

  private void releaseKeyIdsFromStoredKeys(Collection<StoredSecretKey> keys) {
    for (var key : keys) {
      issuedKeyIds.remove(key.metadata().keyId());
    }
  }

  private static KeyEntry randomEntry(List<KeyEntry> entries) {
    return entries.get(SecureRandoms.getInstance().nextInt(entries.size()));
  }

  /**
   * Acquires an independently owned temporary key while holding the lifecycle read lock, then invokes application code
   * after releasing that lock. Once the temporary key has been acquired, the admitted operation may complete even if a
   * concurrent destroy or maintenance operation begins.
   */
  private <R> R executeKeyOperation(Supplier<KeyEntry> entrySupplier, boolean historical,
      SecretKeyFunction<R> function) {
    ensureInitialized();

    ManagedSecretKey metadata;
    SecretKey temporaryKey;

    // Hold the lifecycle lock only while creating the temporary copy.
    var readLock = lifecycleLock.readLock();
    readLock.lock();

    try {
      if (lifecycleState == LifecycleState.DESTROYED) {
        throw destroyedException();
      }
      if (lifecycleState == LifecycleState.FAILED) {
        throw failedException();
      }
      if (lifecycleState != LifecycleState.INITIALIZED) {
        throw new SecretKeyManagementException("Secret-key manager is not initialized.");
      }
      repository.checkUsable();

      // Resolve the key and create an owned temporary copy.
      var entry = entrySupplier.get();
      metadata = entry.metadata();

      var now = currentInstant();
      if (historical) {
        if (metadata.isExpired(now)) {
          throw new SecretKeyManagementException(
              "Secret key is no longer retained: " + metadata.family() + "/" + metadata.keyId());
        }
      } else if (!metadata.isActive(now)) {
        throw new SecretKeyManagementException(
            "Secret key is no longer active for new operations: " + metadata.family() + "/" + metadata.keyId());
      }

      temporaryKey = createTemporaryKey(entry);
    } finally {
      readLock.unlock();
    }

    // Run application code outside the lifecycle lock.
    return useTemporaryKey(metadata, temporaryKey, historical, function);
  }

  /**
   * Executes a maintenance operation exclusively so cached key material cannot be destroyed while another operation is
   * using it.
   */
  private <R> R executeExclusiveOperation(Supplier<R> operation) {
    ensureInitialized();

    if (lifecycleLock.getReadHoldCount() > 0) {
      throw new IllegalStateException(
          "Cannot execute an exclusive manager operation from an active manager operation.");
    }

    var writeLock = lifecycleLock.writeLock();
    writeLock.lock();

    try {
      if (lifecycleState == LifecycleState.DESTROYED) {
        throw destroyedException();
      }
      if (lifecycleState == LifecycleState.FAILED) {
        throw failedException();
      }
      if (lifecycleState != LifecycleState.INITIALIZED) {
        throw new SecretKeyManagementException("Secret-key manager is not initialized.");
      }
      repository.checkUsable();
      return operation.get();
    } finally {
      writeLock.unlock();
    }
  }

  /**
   * Lazily initializes the manager and prevents destruction while the operation is executing.
   */
  private <R> R executeOperation(Supplier<R> operation) {
    ensureInitialized();

    var readLock = lifecycleLock.readLock();
    readLock.lock();

    try {
      if (lifecycleState == LifecycleState.DESTROYED) {
        throw destroyedException();
      }
      if (lifecycleState == LifecycleState.FAILED) {
        throw failedException();
      }
      if (lifecycleState != LifecycleState.INITIALIZED) {
        throw new SecretKeyManagementException("Secret-key manager is not initialized.");
      }
      repository.checkUsable();
      return operation.get();
    } finally {
      readLock.unlock();
    }
  }

  private void cleanupAfterInitializationFailure(Throwable failure) {
    // Clear partially initialized runtime state.
    resetFamilies();

    try {
      destroyMemoryProtector();
    } catch (RuntimeException | Error cleanupEx) {
      if (failure != cleanupEx) {
        failure.addSuppressed(cleanupEx);
      }
    }
  }

  private SecretKeyManagementException destroyedException() {
    return new SecretKeyManagementException("Secret-key manager is destroyed.");
  }

  private SecretKeyManagementException failedException() {
    return new SecretKeyManagementException(
        "Secret-key manager initialization or state transition failed. A new manager instance is required; "
            + "an uncertain repository outcome also requires a new repository instance.",
        failureCause.get());
  }

  // Destroy temporary stored-key objects.
  private static void destroyStoredKeys(Collection<StoredSecretKey> keys) {
    for (var stored : keys) {
      stored.destroy();
    }
  }

  // Destroy temporary runtime entries.
  private static void destroyEntries(Collection<KeyEntry> entries) {
    for (var entry : entries) {
      entry.destroy();
    }
  }

  private static SecretKeyManagementException operationException(ManagedSecretKey metadata, Exception ex) {
    return new SecretKeyManagementException(
        "Secret-key operation failed for " + metadata.family() + "/" + metadata.keyId(), ex);
  }

  // Destroy all cached family entries.
  private void resetFamilies() {
    for (var state : families.values()) {
      state.reset();
    }
    issuedKeyIds.clear();
  }

  private Instant currentInstant() {
    return observeTime(clock.instant());
  }

  private Instant observeTime(Instant instant) {
    return lastObservedTime.accumulateAndGet(instant,
        (previous, current) -> previous.isAfter(current) ? previous : current);
  }

  private void destroyMemoryProtector() {
    if (memoryKeyProtection == MemoryKeyProtection.WRAPPED) {
      memoryKeyProtector.destroy();
    }
  }
}
