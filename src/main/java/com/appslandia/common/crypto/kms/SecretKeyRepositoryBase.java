// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto.kms;

import java.time.Clock;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import com.appslandia.common.crypto.CryptoUtils;
import com.appslandia.common.crypto.PasswordProvider;
import com.appslandia.common.utils.Arguments;

/**
 * Common storage-neutral implementation support for secret-key repositories.
 * <p>
 * This base provides optional repository password access, monotonic wall-clock observation, retention-boundary
 * calculation, and storage-neutral key/family validation. File-backed repositories may require a password; in-memory
 * repositories do not. Concrete repositories remain responsible for storage, transactions, and key material.
 *
 * @author Loc Ha
 */
public abstract class SecretKeyRepositoryBase extends SecretKeyRepository {

  private final PasswordProvider repositoryPassword;
  private final Clock clock;
  private final AtomicReference<Instant> lastObservedTime = new AtomicReference<>(Instant.MIN);

  /** Creates a repository without password support (for example, an in-memory repository). */
  protected SecretKeyRepositoryBase() {
    this(Clock.systemUTC());
  }

  /** Creates a repository without password support, using the given clock. */
  protected SecretKeyRepositoryBase(Clock clock) {
    this.repositoryPassword = null;
    this.clock = Arguments.notNull(clock, "clock is required.");
  }

  /** Creates a password-protected repository. */
  protected SecretKeyRepositoryBase(PasswordProvider repositoryPassword) {
    this(repositoryPassword, Clock.systemUTC());
  }

  /** Creates a password-protected repository with the given clock. */
  protected SecretKeyRepositoryBase(PasswordProvider repositoryPassword, Clock clock) {
    this.repositoryPassword = Arguments.notNull(repositoryPassword, "repositoryPassword is required.");
    this.clock = Arguments.notNull(clock, "clock is required.");
  }

  /**
   * Returns a caller-owned password copy. The caller must clear it in a finally block.
   */
  protected char[] getRepositoryPassword() {
    if (repositoryPassword == null) {
      throw new IllegalStateException("Repository password is not configured.");
    }
    var password = repositoryPassword.getPassword();
    if (password == null || password.length == 0) {
      throw new SecretKeyManagementException("Repository password must not be null or empty.");
    }
    return password;
  }

  /**
   * Returns time monotonically within this repository instance even when the underlying wall clock moves backwards.
   */
  protected Instant currentInstant() {
    var now = clock.instant();
    return lastObservedTime.accumulateAndGet(now,
        (previous, current) -> previous.isAfter(current) ? previous : current);
  }

  /**
   * Returns whether a key has reached the physical-removal boundary.
   */
  protected static boolean isRemovalEligible(Instant retainUntil, Instant now) {
    Arguments.notNull(retainUntil, "retainUntil is required.");
    Arguments.notNull(now, "now is required.");
    return !now.isBefore(retainUntil);
  }

  /**
   * Validates that a stored key's encoded material agrees with its metadata.
   */
  protected static void validateStoredKey(StoredSecretKey stored) {
    Arguments.notNull(stored, "stored is required.");

    var metadata = stored.metadata();
    var secretKey = stored.secretKey();
    byte[] encoded = null;

    try {
      encoded = secretKey.getEncoded();

      if (encoded == null || encoded.length == 0) {
        throw new SecretKeyManagementException(
            "Secret key is not encodable: " + metadata.family() + "/" + metadata.keyId());
      }
      if (!metadata.algorithm().equalsIgnoreCase(secretKey.getAlgorithm())) {
        throw new SecretKeyManagementException(
            "Secret key algorithm does not match metadata: " + metadata.family() + "/" + metadata.keyId());
      }
      if (encoded.length != metadata.keySize()) {
        throw new SecretKeyManagementException(
            "Secret key size does not match metadata: " + metadata.family() + "/" + metadata.keyId());
      }
    } finally {
      CryptoUtils.clear(encoded);
    }
  }

  /**
   * Validates storage-neutral invariants for a newly persisted batch.
   */
  protected static void validateNewKeyBatch(String family, KeyPurpose purpose, List<StoredSecretKey> newKeys,
      long currentLastIssuedSequence, long currentLegacyThroughSequence, long newLastIssuedSequence,
      long legacyThroughSequence, Set<String> existingKeyIds, Set<Long> existingFamilySequences) {

    Arguments.notNull(family, "family is required.");
    Arguments.notNull(purpose, "purpose is required.");
    Arguments.hasElements(newKeys, "newKeys is required.");
    Arguments.isTrue(currentLastIssuedSequence >= 0, "currentLastIssuedSequence must be >= 0.");
    Arguments.isTrue(currentLegacyThroughSequence >= 0, "currentLegacyThroughSequence must be >= 0.");
    Arguments.isTrue(currentLegacyThroughSequence <= currentLastIssuedSequence,
        "currentLegacyThroughSequence must be <= currentLastIssuedSequence.");
    Arguments.isTrue(legacyThroughSequence >= currentLegacyThroughSequence,
        "legacyThroughSequence must not move backwards.");
    Arguments.isTrue(legacyThroughSequence <= currentLastIssuedSequence,
        "legacyThroughSequence cannot exceed the previously issued sequence.");

    var knownKeyIds = (existingKeyIds != null) ? existingKeyIds : Set.<String>of();
    var knownSequences = (existingFamilySequences != null) ? existingFamilySequences : Set.<Long>of();
    var newKeyIds = new HashSet<String>();
    var newSequences = new HashSet<Long>();
    var expectedSequence = currentLastIssuedSequence;
    String batchAlgorithm = null;
    var batchKeySize = 0;

    for (var stored : newKeys) {
      Arguments.notNull(stored, "newKeys must not contain null entries.");
      var key = stored.metadata();

      if (!family.equals(key.family())) {
        throw new IllegalArgumentException("All new keys must belong to family: " + family);
      }
      if (key.purpose() != purpose) {
        throw new SecretKeyManagementException("Key purpose does not match family purpose: " + family);
      }

      if (batchAlgorithm == null) {
        batchAlgorithm = key.algorithm();
        batchKeySize = key.keySize();
      } else if (!batchAlgorithm.equalsIgnoreCase(key.algorithm()) || batchKeySize != key.keySize()) {
        throw new SecretKeyManagementException("New keys do not use one consistent key specification: " + family);
      }

      if (knownKeyIds.contains(key.keyId()) || !newKeyIds.add(key.keyId())) {
        throw new SecretKeyManagementException("Duplicate keyId in repository: " + key.keyId());
      }
      if (knownSequences.contains(key.sequence()) || !newSequences.add(key.sequence())) {
        throw new SecretKeyManagementException("Duplicate sequence in family " + family + ": " + key.sequence());
      }

      if (expectedSequence == Long.MAX_VALUE) {
        throw new SecretKeyManagementException("Key sequence space is exhausted for family: " + family);
      }
      expectedSequence++;

      if (key.sequence() != expectedSequence) {
        throw new SecretKeyManagementException("Non-sequential key sequence in family " + family + ": expected "
            + expectedSequence + " but was " + key.sequence());
      }

      validateStoredKey(stored);
    }

    if (newLastIssuedSequence != expectedSequence) {
      throw new SecretKeyManagementException(
          "newLastIssuedSequence does not match the last persisted key sequence for family " + family + ": expected "
              + expectedSequence + " but was " + newLastIssuedSequence);
    }
  }

  protected static void validateFamilyMetadataUpdate(FamilyPersistentMetadata existing, KeyPurpose purpose,
      long lastIssuedSequence, long legacyThroughSequence) {
    Arguments.notNull(existing, "existing is required.");
    Arguments.notNull(purpose, "purpose is required.");

    if (existing.purpose() != purpose) {
      throw new SecretKeyManagementException(
          "Key purpose does not match persisted family purpose: " + existing.family());
    }
    if (existing.lastIssuedSequence() != lastIssuedSequence) {
      throw new SecretKeyManagementException(
          "lastIssuedSequence does not match persisted family state: " + existing.family());
    }
    if (legacyThroughSequence < existing.legacyThroughSequence()) {
      throw new SecretKeyManagementException(
          "legacyThroughSequence must not move backwards for family: " + existing.family());
    }
    if (legacyThroughSequence > lastIssuedSequence) {
      throw new SecretKeyManagementException(
          "legacyThroughSequence exceeds lastIssuedSequence for family: " + existing.family());
    }
  }

  protected static void destroyStoredKeys(List<StoredSecretKey> keys) {
    if (keys == null) {
      return;
    }
    for (var stored : keys) {
      if (stored != null) {
        stored.destroy();
      }
    }
  }

  protected static SecretKeyManagementException wrapRepositoryException(String message, Exception ex) {
    if (ex instanceof SecretKeyManagementException skme) {
      return skme;
    }
    return new SecretKeyManagementException(message, ex);
  }
}
