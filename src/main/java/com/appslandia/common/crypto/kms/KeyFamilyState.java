// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto.kms;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

import com.appslandia.common.utils.Arguments;

/**
 *
 * @author Loc Ha
 *
 */
final class KeyFamilyState {

  final ReentrantLock writeLock = new ReentrantLock();

  private final ConcurrentHashMap<String, KeyEntry> byId = new ConcurrentHashMap<>();
  private final ConcurrentHashMap<Long, KeyEntry> bySequence = new ConcurrentHashMap<>();

  private volatile KeyFamilyConfig config;
  private volatile List<KeyEntry> currentActiveSnapshot = List.of();
  private volatile long lastIssuedSequence;
  private volatile long legacyThroughSequence;

  KeyFamilyState(KeyFamilyConfig config, long lastIssuedSequence) {
    this(config, lastIssuedSequence, 0);
  }

  KeyFamilyState(KeyFamilyConfig config, long lastIssuedSequence, long legacyThroughSequence) {
    Arguments.notNull(config, "config is required.");
    Arguments.isTrue(lastIssuedSequence >= 0, "lastIssuedSequence must be >= 0.");
    Arguments.isTrue(legacyThroughSequence >= 0, "legacyThroughSequence must be >= 0.");
    Arguments.isTrue(legacyThroughSequence <= lastIssuedSequence,
        "legacyThroughSequence must be <= lastIssuedSequence.");

    this.config = config;
    this.lastIssuedSequence = lastIssuedSequence;
    this.legacyThroughSequence = legacyThroughSequence;
  }

  KeyFamilyConfig config() {
    return config;
  }

  void setConfig(KeyFamilyConfig config) {
    Arguments.notNull(config, "config is required.");
    this.config = config;
  }

  long lastIssuedSequence() {
    return lastIssuedSequence;
  }

  void setLastIssuedSequence(long value) {
    Arguments.isTrue(value >= 0, "lastIssuedSequence must be >= 0.");
    Arguments.isTrue(value >= legacyThroughSequence, "lastIssuedSequence must be >= legacyThroughSequence.");
    this.lastIssuedSequence = value;
  }

  long legacyThroughSequence() {
    return legacyThroughSequence;
  }

  void setLegacyThroughSequence(long value) {
    Arguments.isTrue(value >= 0, "legacyThroughSequence must be >= 0.");
    Arguments.isTrue(value <= lastIssuedSequence, "legacyThroughSequence must be <= lastIssuedSequence.");
    Arguments.isTrue(value >= legacyThroughSequence, "legacyThroughSequence must not move backwards.");
    this.legacyThroughSequence = value;
  }

  KeyEntry getById(String keyId) {
    return byId.get(keyId);
  }

  KeyEntry getBySequence(long sequence) {
    return bySequence.get(sequence);
  }

  List<KeyEntry> currentActiveSnapshot() {
    return currentActiveSnapshot;
  }

  List<KeyEntry> allEntries() {
    return List.copyOf(byId.values());
  }

  /**
   * Restores an entry into the family state.
   *
   * @param entry the key entry
   */
  void restore(KeyEntry entry) {
    Arguments.notNull(entry, "entry is required.");

    var key = entry.metadata();
    validateFamily(key);

    var previousById = byId.putIfAbsent(key.keyId(), entry);
    if (previousById != null) {
      throw new SecretKeyManagementException("Duplicate keyId in family " + config.family() + ": " + key.keyId());
    }

    try {
      var previousBySequence = bySequence.putIfAbsent(key.sequence(), entry);
      if (previousBySequence != null) {
        throw new SecretKeyManagementException(
            "Duplicate sequence in family " + config.family() + ": " + key.sequence());
      }
    } catch (RuntimeException | Error ex) {
      byId.remove(key.keyId(), entry);
      bySequence.remove(key.sequence(), entry);
      throw ex;
    }
  }

  /**
   * Validates newly generated entries before persistence.
   *
   * @param entries the entries to validate
   */
  void validateCanAddEntries(List<KeyEntry> entries) {
    Arguments.hasElements(entries, "entries is required.");

    var keyIds = new HashSet<String>();
    var sequences = new HashSet<Long>();
    var expectedSequence = lastIssuedSequence;

    for (var entry : entries) {
      var key = entry.metadata();
      validateFamily(key);

      if (byId.containsKey(key.keyId()) || !keyIds.add(key.keyId())) {
        throw new SecretKeyManagementException("Duplicate keyId in family " + config.family() + ": " + key.keyId());
      }
      if (bySequence.containsKey(key.sequence()) || !sequences.add(key.sequence())) {
        throw new SecretKeyManagementException(
            "Duplicate sequence in family " + config.family() + ": " + key.sequence());
      }

      if (expectedSequence == Long.MAX_VALUE) {
        throw new SecretKeyManagementException("Key sequence space is exhausted for family: " + config.family());
      }
      expectedSequence++;

      if (key.sequence() != expectedSequence) {
        throw new SecretKeyManagementException("Non-sequential key sequence in family " + config.family()
            + ": expected " + expectedSequence + " but was " + key.sequence());
      }
    }
  }

  void addPersistedEntries(List<KeyEntry> entries) {
    Arguments.hasElements(entries, "entries is required.");

    validateCanAddEntries(entries);

    try {
      for (var entry : entries) {
        restore(entry);
      }
    } catch (RuntimeException | Error ex) {
      for (var entry : entries) {
        var key = entry.metadata();
        byId.remove(key.keyId(), entry);
        bySequence.remove(key.sequence(), entry);
      }
      throw ex;
    }
  }

  /**
   * Removes persisted entries from runtime state after durable repository removal has succeeded.
   *
   * @param entries the entries to remove
   */
  void removePersistedEntries(List<KeyEntry> entries) {
    Arguments.hasElements(entries, "entries is required.");

    // Validate the complete removal set before mutating either index.
    for (var entry : entries) {
      var key = entry.metadata();
      validateFamily(key);

      if (byId.get(key.keyId()) != entry || bySequence.get(key.sequence()) != entry) {
        throw new SecretKeyManagementException(
            "Key entry is not present in family state: " + config.family() + "/" + key.keyId());
      }
    }

    // Remove both indexes first, then destroy any cached plaintext key representation.
    for (var entry : entries) {
      var key = entry.metadata();
      byId.remove(key.keyId(), entry);
      bySequence.remove(key.sequence(), entry);
    }

    // Do not leave a snapshot referring to removed entries while cached key material is being destroyed.
    currentActiveSnapshot = List.of();
    for (var entry : entries) {
      entry.destroy();
    }
  }

  void reset() {
    for (var entry : byId.values()) {
      entry.destroy();
    }
    byId.clear();
    bySequence.clear();
    currentActiveSnapshot = List.of();
    lastIssuedSequence = 0;
    legacyThroughSequence = 0;
  }

  /**
   * Rebuilds the current active-key snapshot.
   *
   * @param now the current time
   */
  void rebuildCurrentActiveSnapshot(Instant now) {
    Arguments.notNull(now, "now is required.");

    var currentConfig = config;
    if (!currentConfig.enabled()) {
      currentActiveSnapshot = List.of();
      return;
    }

    var keySpec = currentConfig.keySpec();
    var legacyBoundary = legacyThroughSequence;
    var active = new ArrayList<KeyEntry>();

    // Rotated keys stay legacy permanently. Key-spec mismatches are also legacy for new operations.
    for (var entry : byId.values()) {
      var key = entry.metadata();
      if (key.sequence() > legacyBoundary && key.isActive(now) && key.matches(keySpec)) {
        active.add(entry);
      }
    }

    if (active.size() > currentConfig.activeKeyCount()) {
      throw new SecretKeyManagementException(
          "Family has " + active.size() + " current active keys, exceeding activeKeyCount="
              + currentConfig.activeKeyCount() + ": " + currentConfig.family());
    }

    active.sort(Comparator.comparingLong(e -> e.metadata().sequence()));
    currentActiveSnapshot = List.copyOf(active);
  }

  private void validateFamily(ManagedSecretKey key) {
    if (!config.family().equals(key.family())) {
      throw new SecretKeyManagementException(
          "Key belongs to family " + key.family() + " but was added to family " + config.family());
    }
  }
}
