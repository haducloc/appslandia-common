// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto.kms;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Assertions;

import com.appslandia.common.crypto.DSecretKeySpec;

/**
 *
 * @author Loc Ha
 *
 */
public class KmsTestSupport {

  static final String FAMILY = "data";
  static final String MAC_FAMILY = "mac";

  static final SecretKeySpec AES_128 = new SecretKeySpec(16, "AES");
  static final SecretKeySpec AES_256 = new SecretKeySpec(32, "AES");
  static final SecretKeySpec HMAC_SHA256 = new SecretKeySpec(32, "HmacSHA256");

  static final Duration TTL = Duration.ofHours(1);
  static final Duration RETAIN_TTL = Duration.ofMinutes(15);

  static KeyFamilyConfig config(int activeKeyCount) {
    return new KeyFamilyConfig(FAMILY, KeyPurpose.ENCRYPTION, activeKeyCount, TTL, RETAIN_TTL, AES_128, true);
  }

  static KeyFamilyConfig config(String family, int activeKeyCount) {
    return new KeyFamilyConfig(family, KeyPurpose.ENCRYPTION, activeKeyCount, TTL, RETAIN_TTL, AES_128, true);
  }

  static KeyFamilyConfig macConfig(int activeKeyCount) {
    return new KeyFamilyConfig(MAC_FAMILY, KeyPurpose.MAC, activeKeyCount, TTL, RETAIN_TTL, HMAC_SHA256, true);
  }

  static KeyFamilyConfig config(String family, KeyPurpose purpose, int activeKeyCount, SecretKeySpec spec,
      boolean enabled) {
    return new KeyFamilyConfig(family, purpose, activeKeyCount, TTL, RETAIN_TTL, spec, enabled);
  }

  static ManagedSecretKey metadata(String family, KeyPurpose purpose, long sequence, String keyId, SecretKeySpec spec,
      Instant createdAt, Instant activeUntil, Instant retainUntil) {
    return new ManagedSecretKey(family, purpose, sequence, keyId, spec.algorithm(), spec.keySize(), createdAt,
        activeUntil, retainUntil);
  }

  // Convenience for tests where no legacy-retention window is needed.
  static ManagedSecretKey metadata(String family, KeyPurpose purpose, long sequence, String keyId, SecretKeySpec spec,
      Instant createdAt, Instant activeUntil) {
    return metadata(family, purpose, sequence, keyId, spec, createdAt, activeUntil, activeUntil);
  }

  static StoredSecretKey stored(String family, KeyPurpose purpose, long sequence, String keyId, SecretKeySpec spec,
      Instant createdAt, Instant activeUntil, Instant retainUntil, byte fill) {
    var bytes = new byte[spec.keySize()];
    Arrays.fill(bytes, fill);
    try {
      return new StoredSecretKey(metadata(family, purpose, sequence, keyId, spec, createdAt, activeUntil, retainUntil),
          new DSecretKeySpec(bytes, spec.algorithm()));
    } finally {
      Arrays.fill(bytes, (byte) 0);
    }
  }

  // Convenience for tests where no legacy-retention window is needed.
  static StoredSecretKey stored(String family, KeyPurpose purpose, long sequence, String keyId, SecretKeySpec spec,
      Instant createdAt, Instant activeUntil, byte fill) {
    return stored(family, purpose, sequence, keyId, spec, createdAt, activeUntil, activeUntil, fill);
  }

  static byte[] encoded(StoredSecretKey key) {
    return key.secretKey().getEncoded();
  }

  static void assertStoredKeyEquals(StoredSecretKey expected, StoredSecretKey actual) {
    Assertions.assertArrayEquals(encoded(expected), encoded(actual));
  }

  static final class MutableClock extends Clock {
    private volatile Instant instant;
    private final ZoneId zone;

    MutableClock(Instant instant) {
      this(instant, ZoneOffset.UTC);
    }

    MutableClock(Instant instant, ZoneId zone) {
      this.instant = instant;
      this.zone = zone;
    }

    void set(Instant value) {
      this.instant = value;
    }

    void advance(Duration duration) {
      this.instant = this.instant.plus(duration);
    }

    @Override
    public ZoneId getZone() {
      return zone;
    }

    @Override
    public Clock withZone(ZoneId zone) {
      return new MutableClock(instant, zone);
    }

    @Override
    public Instant instant() {
      return instant;
    }
  }

  /**
   * Read the public repository snapshot and destroy the returned, caller-owned key copies.
   */
  static <T> T inspectSnapshot(SecretKeyRepository repository,
      java.util.function.Function<SecretKeyRepository.RepositorySnapshot, T> reader) {
    var snapshot = repository.loadSnapshot();
    try {
      return reader.apply(snapshot);
    } finally {
      destroyStoredKeys(snapshot.keys());
    }
  }

  static int keyCount(SecretKeyRepository repository, String family) {
    return inspectSnapshot(repository,
        snapshot -> (int) snapshot.keys().stream().filter(key -> family.equals(key.metadata().family())).count());
  }

  static List<Long> sequences(SecretKeyRepository repository, String family) {
    return inspectSnapshot(repository, snapshot -> snapshot.keys().stream()
        .filter(key -> family.equals(key.metadata().family())).map(key -> key.metadata().sequence()).sorted().toList());
  }

  static SecretKeyRepository.FamilyPersistentMetadata familyMetadata(SecretKeyRepository repository, String family) {
    return inspectSnapshot(repository, snapshot -> snapshot.familyMetadata().get(family));
  }

  /** Seed valid prior state through the actual repository contract, not by modifying internal maps. */
  static void seed(SecretKeyRepository repository, String family, KeyPurpose purpose, long lastIssuedSequence,
      long legacyThroughSequence, Collection<StoredSecretKey> keys) {
    var batch = List.copyOf(keys);
    try {
      repository.persistNewKeys(family, purpose, batch, lastIssuedSequence, legacyThroughSequence);
    } finally {
      destroyStoredKeys(batch);
    }
  }

  private static void destroyStoredKeys(Collection<StoredSecretKey> keys) {
    for (var key : keys) {
      key.destroy();
    }
  }

  /**
   * Only for tests that assert how many persistence batches were issued. All storage, validation, and key lifecycle
   * behavior comes from the production memory repository.
   */
  static class CountingMemSecretKeyRepository extends MemSecretKeyRepository {
    record PersistCall(String family, int keyCount, long lastIssuedSequence, long legacyThroughSequence) {
    }

    final List<PersistCall> persistCalls = new CopyOnWriteArrayList<>();

    CountingMemSecretKeyRepository(MutableClock clock) {
      super(clock);
    }

    @Override
    protected synchronized void persistNewKeysInternal(String family, KeyPurpose purpose, List<StoredSecretKey> newKeys,
        long newLastIssuedSequence, long legacyThroughSequence) {
      super.persistNewKeysInternal(family, purpose, newKeys, newLastIssuedSequence, legacyThroughSequence);

      persistCalls.add(new PersistCall(family, newKeys.size(), newLastIssuedSequence, legacyThroughSequence));
    }
  }

  /** Only for deliberate fail-closed tests; successful operations use the real implementation. */
  static class FailingMemSecretKeyRepository extends MemSecretKeyRepository {
    final AtomicBoolean failLoad = new AtomicBoolean();
    final AtomicBoolean failPersist = new AtomicBoolean();
    final AtomicBoolean failRemove = new AtomicBoolean();

    FailingMemSecretKeyRepository(MutableClock clock) {
      super(clock);
    }

    @Override
    protected synchronized RepositorySnapshot loadSnapshotInternal() {
      if (failLoad.get()) {
        throw fail("synthetic load failure");
      }
      return super.loadSnapshotInternal();
    }

    @Override
    protected synchronized void persistNewKeysInternal(String family, KeyPurpose purpose, List<StoredSecretKey> newKeys,
        long newLastIssuedSequence, long legacyThroughSequence) {
      if (failPersist.get()) {
        throw fail("synthetic persist failure");
      }
      super.persistNewKeysInternal(family, purpose, newKeys, newLastIssuedSequence, legacyThroughSequence);
    }

    @Override
    protected synchronized void removeKeysInternal(String family, List<String> keyIds) {
      if (failRemove.get()) {
        throw fail("synthetic remove failure");
      }
      super.removeKeysInternal(family, keyIds);
    }

    private SecretKeyManagementException fail(String message) {
      var ex = new SecretKeyManagementException(message);
      markFailed(ex);
      return ex;
    }
  }

  /**
   * A deliberately invalid snapshot cannot be created through MemSecretKeyRepository's validated public API. This
   * minimal stub is restricted to manager corruption tests.
   */
  static class FixedSnapshotRepository extends SecretKeyRepository {
    private final RepositorySnapshot snapshot;

    FixedSnapshotRepository(RepositorySnapshot snapshot) {
      this.snapshot = snapshot;
    }

    @Override
    protected void init() throws Exception {
    }

    @Override
    protected RepositorySnapshot loadSnapshotInternal() {
      return snapshot;
    }

    @Override
    protected void persistNewKeysInternal(String family, KeyPurpose purpose, List<StoredSecretKey> keys,
        long lastIssuedSequence, long legacyThroughSequence) {
      throw new UnsupportedOperationException("Not used by malformed snapshot tests.");
    }

    @Override
    protected void persistFamilyMetadataInternal(String family, KeyPurpose purpose, long lastIssuedSequence,
        long legacyThroughSequence) {
      throw new UnsupportedOperationException("Not used by malformed snapshot tests.");
    }

    @Override
    protected void removeKeysInternal(String family, List<String> keyIds) {
      throw new UnsupportedOperationException("Not used by malformed snapshot tests.");
    }
  }

  static List<ManagedSecretKeyStatus> sorted(List<ManagedSecretKeyStatus> values) {
    return values.stream().sorted(Comparator.comparingLong(v -> v.key().sequence())).toList();
  }
}
