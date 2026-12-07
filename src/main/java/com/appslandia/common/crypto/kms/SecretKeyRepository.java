// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto.kms;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import com.appslandia.common.base.InitializingObject;
import com.appslandia.common.utils.Arguments;

/**
 * Application-scoped secret-key repository for storing and retrieving managed secret keys.
 * <p>
 * This class defines the storage-neutral repository contract. Concrete implementations may use a file keystore,
 * relational database, or another durable store.
 * <p>
 * A repository may contain multiple key families. One repository instance is intended to be shared by one
 * application-scoped secret-key manager within one JVM.
 *
 * @author Loc Ha
 */
public abstract class SecretKeyRepository extends InitializingObject {

  private final AtomicReference<Throwable> failure = new AtomicReference<>();

  protected SecretKeyRepository() {
  }

  protected void checkUsable() {
    var cause = failure.get();
    if (cause != null) {
      throw new SecretKeyManagementException(
          "Secret-key repository is in a failed state. A new repository instance and recovery are required.", cause);
    }
  }

  protected void markFailed(Throwable cause) {
    Arguments.notNull(cause, "cause is required.");
    failure.compareAndSet(null, cause);
  }

  /**
   * Loads keys and family metadata.
   * <p>
   * Repository implementations may remove expired keys (now >= retainUntil) durably before returning the snapshot.
   * Ownership of each returned {@link StoredSecretKey} is transferred to the caller. The caller may destroy the
   * returned secret-key objects after it has copied them into runtime state.
   * <p>
   * Snapshots must include valid family metadata for every represented family, including families whose keys became
   * removal-eligible. A last-issued sequence behind any returned key is invalid. Implementations must validate
   * duplicate IDs/sequences before removing removal-eligible keys. Initialization failures must call {@code markFailed}
   * before initialization returns. Mutation failures must call {@code markFailed} before releasing the repository
   * transaction lock; later operations must call {@code checkUsable} while holding that lock.
   *
   * @return the repository snapshot
   */
  public RepositorySnapshot loadSnapshot() {
    initialize();
    return loadSnapshotInternal();
  }

  protected abstract RepositorySnapshot loadSnapshotInternal();

  /**
   * Persists newly generated keys and family purpose/sequence/legacy state.
   * <p>
   * The implementation must complete persistence atomically from the manager's perspective: on success all supplied
   * keys, {@code purpose}, {@code newLastIssuedSequence}, and {@code legacyThroughSequence} are durable; on failure the
   * manager must treat the durable outcome as uncertain and fail closed.
   * <p>
   * Application callers must share one application-scoped manager for this repository. Implementations must enforce
   * uniqueness of family/sequence and key ID and reject conflicting durable state. Direct out-of-band mutation while a
   * manager is active is unsupported because cached state would become stale.
   * <p>
   * The repository must not retain the supplied {@link StoredSecretKey} object references after this method returns
   * because the manager destroys them.
   */
  public void persistNewKeys(String family, KeyPurpose purpose, List<StoredSecretKey> newKeys,
      long newLastIssuedSequence, long legacyThroughSequence) {
    initialize();
    persistNewKeysInternal(family, purpose, newKeys, newLastIssuedSequence, legacyThroughSequence);
  }

  protected abstract void persistNewKeysInternal(String family, KeyPurpose purpose, List<StoredSecretKey> newKeys,
      long newLastIssuedSequence, long legacyThroughSequence);

  /**
   * Persists family metadata without adding or removing key material.
   */
  public void persistFamilyMetadata(String family, KeyPurpose purpose, long lastIssuedSequence,
      long legacyThroughSequence) {
    initialize();
    persistFamilyMetadataInternal(family, purpose, lastIssuedSequence, legacyThroughSequence);
  }

  protected abstract void persistFamilyMetadataInternal(String family, KeyPurpose purpose, long lastIssuedSequence,
      long legacyThroughSequence);

  /**
   * Removes retained keys from a family in one durable operation while preserving family sequence/legacy metadata.
   */
  public void removeKeys(String family, List<String> keyIds) {
    initialize();
    removeKeysInternal(family, keyIds);
  }

  protected abstract void removeKeysInternal(String family, List<String> keyIds);

  public record RepositorySnapshot(List<StoredSecretKey> keys, Map<String, FamilyPersistentMetadata> familyMetadata) {

    public RepositorySnapshot {
      Arguments.notNull(keys, "keys is required.");
      Arguments.notNull(familyMetadata, "familyMetadata is required.");

      keys = List.copyOf(keys);
      familyMetadata = Map.copyOf(familyMetadata);
    }
  }

  public record FamilyPersistentMetadata(String family, KeyPurpose purpose, long lastIssuedSequence,
      long legacyThroughSequence) {

    public FamilyPersistentMetadata {
      Arguments.notNull(family, "family is required.");
      Arguments.notNull(purpose, "purpose is required.");
      Arguments.isTrue(lastIssuedSequence >= 0, "lastIssuedSequence must be >= 0.");
      Arguments.isTrue(legacyThroughSequence >= 0, "legacyThroughSequence must be >= 0.");
      Arguments.isTrue(legacyThroughSequence <= lastIssuedSequence,
          "legacyThroughSequence must be <= lastIssuedSequence.");
    }
  }
}
