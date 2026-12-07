// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto.kms;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 *
 * @author Loc Ha
 *
 */
public class DefaultSecretKeyManagerTest {

  private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

  @Test
  public void constructor_duplicateFamilies_throwsIllegalArgumentException() {
    var repo = new MemSecretKeyRepository(new KmsTestSupport.MutableClock(T0));
    var cfg = KmsTestSupport.config(2);

    Assertions.assertThrows(IllegalArgumentException.class,
        () -> new DefaultSecretKeyManager(repo, List.of(cfg, cfg), MemoryKeyProtection.NONE, null));
  }

  @Test
  public void constructor_wrappedProtectionWithoutProtector_throwsIllegalArgumentException() {
    var repo = new MemSecretKeyRepository(new KmsTestSupport.MutableClock(T0));

    Assertions.assertThrows(IllegalArgumentException.class,
        () -> new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(1)), MemoryKeyProtection.WRAPPED, null));
  }

  @Test
  public void lazyInitialization_firstOperation_createsConfiguredCurrentPool() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new KmsTestSupport.CountingMemSecretKeyRepository(clock);
    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(5)), MemoryKeyProtection.NONE, null,
        clock);

    Assertions.assertEquals(0, KmsTestSupport.keyCount(repo, KmsTestSupport.FAMILY));

    var status = manager.getStatus(KmsTestSupport.FAMILY);

    Assertions.assertEquals(5, status.currentActiveKeys());
    Assertions.assertEquals(5, status.totalRetainedKeys());
    Assertions.assertEquals(5, status.lastIssuedSequence());
    Assertions.assertEquals(List.of(1L, 2L, 3L, 4L, 5L), KmsTestSupport.sequences(repo, KmsTestSupport.FAMILY));
    Assertions.assertEquals(1, repo.persistCalls.size());
    Assertions.assertEquals(5, repo.persistCalls.get(0).keyCount());

    manager.destroy();
  }

  @Test
  public void getFamilies_multipleFamilies_returnsSortedNames() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new MemSecretKeyRepository(clock);
    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config("zeta", 1),
        KmsTestSupport.config("alpha", 1), KmsTestSupport.config("middle", 1)), MemoryKeyProtection.NONE, null, clock);

    Assertions.assertEquals(List.of("alpha", "middle", "zeta"), manager.getFamilies());
    manager.destroy();
  }

  @Test
  public void startup_incompleteCurrentPool_replenishesExactDeficit() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new KmsTestSupport.CountingMemSecretKeyRepository(clock);
    KmsTestSupport.seed(repo, KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 2, 0,
        List.of(
            KmsTestSupport.stored(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 1, "k1", KmsTestSupport.AES_128,
                T0.minusSeconds(10), T0.plusSeconds(300), (byte) 1),
            KmsTestSupport.stored(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 2, "k2", KmsTestSupport.AES_128,
                T0.minusSeconds(10), T0.plusSeconds(300), (byte) 2)));

    repo.persistCalls.clear();

    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(3)), MemoryKeyProtection.NONE, null,
        clock);

    var status = manager.getStatus(KmsTestSupport.FAMILY);

    Assertions.assertEquals(3, status.currentActiveKeys());
    Assertions.assertEquals(3, status.lastIssuedSequence());
    Assertions.assertEquals(1, repo.persistCalls.size());
    Assertions.assertEquals(1, repo.persistCalls.get(0).keyCount());
    manager.destroy();
  }

  @Test
  public void startup_activeKeyCountIncrease_keepsCurrentKeysAndGeneratesMissingKeys() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new KmsTestSupport.CountingMemSecretKeyRepository(clock);

    var first = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(2)), MemoryKeyProtection.NONE, null,
        clock);
    var oldIds = first.getKeys(KmsTestSupport.FAMILY).stream().map(v -> v.key().keyId())
        .collect(java.util.stream.Collectors.toSet());
    first.destroy();
    repo.persistCalls.clear();

    var second = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(5)), MemoryKeyProtection.NONE, null,
        clock);
    var keys = second.getKeys(KmsTestSupport.FAMILY);

    Assertions.assertEquals(5, keys.stream().filter(v -> v.status() == KeyStatus.CURRENT).count());
    Assertions.assertTrue(
        keys.stream().map(v -> v.key().keyId()).collect(java.util.stream.Collectors.toSet()).containsAll(oldIds));
    Assertions.assertEquals(1, repo.persistCalls.size());
    Assertions.assertEquals(3, repo.persistCalls.get(0).keyCount());
    second.destroy();
  }

  @Test
  public void startup_activeKeyCountDecrease_keepsNewestKeysAndPersistsLegacyBoundary() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new MemSecretKeyRepository(clock);

    var first = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(5)), MemoryKeyProtection.NONE, null,
        clock);
    first.getStatus(KmsTestSupport.FAMILY);
    first.destroy();

    var second = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(3)), MemoryKeyProtection.NONE, null,
        clock);
    var keys = KmsTestSupport.sorted(second.getKeys(KmsTestSupport.FAMILY));

    Assertions.assertEquals(
        List.of(KeyStatus.LEGACY, KeyStatus.LEGACY, KeyStatus.CURRENT, KeyStatus.CURRENT, KeyStatus.CURRENT),
        keys.stream().map(ManagedSecretKeyStatus::status).toList());
    Assertions.assertEquals(2, KmsTestSupport.familyMetadata(repo, KmsTestSupport.FAMILY).legacyThroughSequence());
    Assertions.assertEquals(5, KmsTestSupport.familyMetadata(repo, KmsTestSupport.FAMILY).lastIssuedSequence());
    Assertions.assertEquals(5, KmsTestSupport.keyCount(repo, KmsTestSupport.FAMILY)); // metadata-only change
    second.destroy();

    var third = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(3)), MemoryKeyProtection.NONE, null,
        clock);
    var afterRestart = KmsTestSupport.sorted(third.getKeys(KmsTestSupport.FAMILY));
    Assertions.assertEquals(
        List.of(KeyStatus.LEGACY, KeyStatus.LEGACY, KeyStatus.CURRENT, KeyStatus.CURRENT, KeyStatus.CURRENT),
        afterRestart.stream().map(ManagedSecretKeyStatus::status).toList());
    third.destroy();
  }

  @Test
  public void startup_activeKeyCountDecreaseWithSequenceGaps_advancesCorrectLegacyBoundary() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new MemSecretKeyRepository(clock);
    var keys = new ArrayList<StoredSecretKey>();
    var retainedSequences = java.util.Set.of(11L, 14L, 17L, 20L, 23L);
    var idsToRemove = new ArrayList<String>();
    for (long seq = 1; seq <= 23; seq++) {
      keys.add(KmsTestSupport.stored(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, seq, "k" + seq,
          KmsTestSupport.AES_128, T0.minusSeconds(10), T0.plusSeconds(300), (byte) seq));
      if (!retainedSequences.contains(seq)) {
        idsToRemove.add("k" + seq);
      }
    }
    KmsTestSupport.seed(repo, KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 23, 0, keys);
    repo.removeKeys(KmsTestSupport.FAMILY, idsToRemove);

    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(3)), MemoryKeyProtection.NONE, null,
        clock);
    var statuses = KmsTestSupport.sorted(manager.getKeys(KmsTestSupport.FAMILY));

    Assertions.assertEquals(14, KmsTestSupport.familyMetadata(repo, KmsTestSupport.FAMILY).legacyThroughSequence());
    Assertions.assertEquals(
        List.of(KeyStatus.LEGACY, KeyStatus.LEGACY, KeyStatus.CURRENT, KeyStatus.CURRENT, KeyStatus.CURRENT),
        statuses.stream().map(ManagedSecretKeyStatus::status).toList());
    manager.destroy();
  }

  @Test
  public void startup_disableThenReenable_doesNotReactivateOldKeys() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new MemSecretKeyRepository(clock);

    var enabled = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(3)), MemoryKeyProtection.NONE, null,
        clock);
    enabled.getStatus(KmsTestSupport.FAMILY);
    enabled.destroy();

    var disabledConfig = KmsTestSupport.config(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 3, KmsTestSupport.AES_128,
        false);
    var disabled = new DefaultSecretKeyManager(repo, List.of(disabledConfig), MemoryKeyProtection.NONE, null, clock);
    var disabledStatus = disabled.getStatus(KmsTestSupport.FAMILY);
    Assertions.assertEquals(0, disabledStatus.currentActiveKeys());
    Assertions.assertEquals(3, disabledStatus.legacyActiveKeys());
    Assertions.assertEquals(3, KmsTestSupport.familyMetadata(repo, KmsTestSupport.FAMILY).legacyThroughSequence());
    Assertions.assertThrows(SecretKeyManagementException.class, () -> disabled.acquire(KmsTestSupport.FAMILY));
    disabled.destroy();

    var reenabled = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(3)), MemoryKeyProtection.NONE, null,
        clock);
    var statuses = KmsTestSupport.sorted(reenabled.getKeys(KmsTestSupport.FAMILY));
    Assertions.assertEquals(6, statuses.size());
    Assertions.assertEquals(3, statuses.stream().filter(v -> v.status() == KeyStatus.LEGACY).count());
    Assertions.assertEquals(3, statuses.stream().filter(v -> v.status() == KeyStatus.CURRENT).count());
    Assertions.assertEquals(List.of(4L, 5L, 6L),
        statuses.stream().filter(v -> v.status() == KeyStatus.CURRENT).map(v -> v.key().sequence()).toList());
    reenabled.destroy();
  }

  @Test
  public void rotate_enabledFamily_retiresOldPoolAndCreatesFreshPool() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new MemSecretKeyRepository(clock);
    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(3)), MemoryKeyProtection.NONE, null,
        clock);

    manager.getStatus(KmsTestSupport.FAMILY);
    var newest = manager.rotate(KmsTestSupport.FAMILY);
    var statuses = KmsTestSupport.sorted(manager.getKeys(KmsTestSupport.FAMILY));

    Assertions.assertEquals(6, statuses.size());
    Assertions.assertEquals(List.of(KeyStatus.LEGACY, KeyStatus.LEGACY, KeyStatus.LEGACY, KeyStatus.CURRENT,
        KeyStatus.CURRENT, KeyStatus.CURRENT), statuses.stream().map(ManagedSecretKeyStatus::status).toList());
    Assertions.assertEquals(6, newest.sequence());
    Assertions.assertEquals(3, KmsTestSupport.familyMetadata(repo, KmsTestSupport.FAMILY).legacyThroughSequence());
    manager.destroy();
  }

  @Test
  public void changeKeySpec_newSpec_retiresOldPoolAndCreatesFreshPool() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new MemSecretKeyRepository(clock);
    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(3)), MemoryKeyProtection.NONE, null,
        clock);
    manager.getStatus(KmsTestSupport.FAMILY);

    manager.changeKeySpec(KmsTestSupport.FAMILY, KmsTestSupport.AES_256);

    var statuses = KmsTestSupport.sorted(manager.getKeys(KmsTestSupport.FAMILY));

    Assertions.assertEquals(6, statuses.size());
    Assertions.assertTrue(statuses.subList(0, 3).stream().allMatch(v -> v.status() == KeyStatus.LEGACY));
    Assertions.assertTrue(statuses.subList(0, 3).stream().allMatch(v -> v.key().matches(KmsTestSupport.AES_128)));
    Assertions.assertTrue(statuses.subList(3, 6).stream().allMatch(v -> v.status() == KeyStatus.CURRENT));
    Assertions.assertTrue(statuses.subList(3, 6).stream().allMatch(v -> v.key().matches(KmsTestSupport.AES_256)));
    Assertions.assertEquals(3, KmsTestSupport.familyMetadata(repo, KmsTestSupport.FAMILY).legacyThroughSequence());
    manager.destroy();
  }

  @Test
  public void changeKeySpec_sameSpec_isNoOp() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new KmsTestSupport.CountingMemSecretKeyRepository(clock);
    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(2)), MemoryKeyProtection.NONE, null,
        clock);
    manager.getStatus(KmsTestSupport.FAMILY);
    var before = manager.getKeys(KmsTestSupport.FAMILY);
    var calls = repo.persistCalls.size();

    manager.changeKeySpec(KmsTestSupport.FAMILY, new SecretKeySpec(16, "aes"));

    Assertions.assertEquals(before, manager.getKeys(KmsTestSupport.FAMILY));
    Assertions.assertEquals(calls, repo.persistCalls.size());
    manager.destroy();
  }

  @Test
  public void startup_revertedSpec_doesNotReactivateHistoricalMatchingKeys() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new MemSecretKeyRepository(clock);

    var manager1 = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(2)), MemoryKeyProtection.NONE, null,
        clock);
    manager1.getStatus(KmsTestSupport.FAMILY);
    manager1.changeKeySpec(KmsTestSupport.FAMILY, KmsTestSupport.AES_256);
    manager1.destroy();

    var manager2 = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(2)), MemoryKeyProtection.NONE, null,
        clock);
    var statuses = KmsTestSupport.sorted(manager2.getKeys(KmsTestSupport.FAMILY));

    Assertions.assertEquals(6, statuses.size());
    Assertions.assertTrue(statuses.subList(0, 4).stream().allMatch(v -> v.status() == KeyStatus.LEGACY));
    Assertions.assertTrue(statuses.subList(4, 6).stream().allMatch(v -> v.status() == KeyStatus.CURRENT));
    Assertions.assertTrue(statuses.subList(4, 6).stream().allMatch(v -> v.key().matches(KmsTestSupport.AES_128)));
    Assertions.assertEquals(List.of(5L, 6L), statuses.subList(4, 6).stream().map(v -> v.key().sequence()).toList());
    manager2.destroy();
  }

  @Test
  public void startup_specChangeAndCountDecrease_specChangeTakesPrecedence() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new MemSecretKeyRepository(clock);
    var first = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(5)), MemoryKeyProtection.NONE, null,
        clock);
    first.getStatus(KmsTestSupport.FAMILY);
    first.destroy();

    var changed = KmsTestSupport.config(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 3, KmsTestSupport.AES_256, true);
    var second = new DefaultSecretKeyManager(repo, List.of(changed), MemoryKeyProtection.NONE, null, clock);
    var statuses = KmsTestSupport.sorted(second.getKeys(KmsTestSupport.FAMILY));

    Assertions.assertEquals(8, statuses.size());
    Assertions.assertEquals(5, statuses.stream().filter(v -> v.status() == KeyStatus.LEGACY).count());
    Assertions.assertEquals(3, statuses.stream().filter(v -> v.status() == KeyStatus.CURRENT).count());
    Assertions.assertEquals(5, KmsTestSupport.familyMetadata(repo, KmsTestSupport.FAMILY).legacyThroughSequence());
    Assertions.assertEquals(List.of(6L, 7L, 8L),
        statuses.stream().filter(v -> v.status() == KeyStatus.CURRENT).map(v -> v.key().sequence()).toList());
    second.destroy();
  }

  @Test
  public void acquire_completePool_returnsOnlyCurrentActiveKey() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new MemSecretKeyRepository(clock);
    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(4)), MemoryKeyProtection.NONE, null,
        clock);
    var currentIds = manager.getKeys(KmsTestSupport.FAMILY).stream().filter(v -> v.status() == KeyStatus.CURRENT)
        .map(v -> v.key().keyId()).collect(java.util.stream.Collectors.toSet());

    for (int i = 0; i < 200; i++) {
      var key = manager.acquire(KmsTestSupport.FAMILY);
      Assertions.assertTrue(currentIds.contains(key.keyId()));
      Assertions.assertEquals(KeyPurpose.ENCRYPTION, key.purpose());
      Assertions.assertTrue(key.isActive(clock.instant()));
      Assertions.assertTrue(key.matches(KmsTestSupport.AES_128));
    }
    manager.destroy();
  }

  @Test
  public void acquire_inactiveButRetainedCurrentPool_replenishesBeforeSelection() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var shortConfig = new KeyFamilyConfig(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 2, Duration.ofMinutes(10),
        Duration.ofMinutes(5), KmsTestSupport.AES_128, true);
    var repo = new MemSecretKeyRepository(clock);
    var manager = new DefaultSecretKeyManager(repo, List.of(shortConfig), MemoryKeyProtection.NONE, null, clock);
    manager.getStatus(KmsTestSupport.FAMILY);

    clock.advance(Duration.ofMinutes(10));

    // Acquisition must replenish the full current pool first.
    var key = manager.acquire(KmsTestSupport.FAMILY);

    Assertions.assertTrue(key.sequence() == 3 || key.sequence() == 4);
    var status = manager.getStatus(KmsTestSupport.FAMILY);
    Assertions.assertEquals(2, status.currentActiveKeys());
    Assertions.assertEquals(2, status.legacyActiveKeys());
    Assertions.assertEquals(0, status.expiredKeys());
    Assertions.assertEquals(4, status.totalRetainedKeys());

    var currentSequences = manager.getKeys(KmsTestSupport.FAMILY).stream().filter(v -> v.status() == KeyStatus.CURRENT)
        .map(v -> v.key().sequence()).collect(java.util.stream.Collectors.toSet());
    Assertions.assertEquals(java.util.Set.of(3L, 4L), currentSequences);
    manager.destroy();
  }

  @Test
  public void historicalLookup_inactiveKey_remainsUsableUntilRetainUntil() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var shortConfig = new KeyFamilyConfig(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 1, Duration.ofMinutes(5),
        Duration.ofMinutes(5), KmsTestSupport.AES_128, true);
    var repo = new MemSecretKeyRepository(clock);
    var manager = new DefaultSecretKeyManager(repo, List.of(shortConfig), MemoryKeyProtection.NONE, null, clock);
    var original = manager.acquire(KmsTestSupport.FAMILY);

    clock.advance(Duration.ofMinutes(5));

    // activeUntil has been reached, so the key is LEGACY for new operations but still retained for historical use.
    Assertions.assertEquals(original, manager.require(KmsTestSupport.FAMILY, original.keyId()));
    Assertions.assertEquals(original, manager.requireBySequence(KmsTestSupport.FAMILY, original.sequence()));
    long sequenceById = manager.withKey(KmsTestSupport.FAMILY, original.keyId(),
        (metadata, key) -> metadata.sequence());
    long sequenceBySequence = manager.withKeyBySequence(KmsTestSupport.FAMILY, original.sequence(),
        (metadata, key) -> metadata.sequence());

    Assertions.assertEquals(original.sequence(), sequenceById);
    Assertions.assertEquals(original.sequence(), sequenceBySequence);

    clock.advance(Duration.ofMinutes(5));

    // retainUntil has now been reached, so historical key use is rejected and the key is cryptographically expired.
    Assertions.assertThrows(SecretKeyManagementException.class,
        () -> manager.withKey(KmsTestSupport.FAMILY, original.keyId(), (metadata, key) -> null));
    Assertions.assertThrows(SecretKeyManagementException.class,
        () -> manager.withKeyBySequence(KmsTestSupport.FAMILY, original.sequence(), (metadata, key) -> null));
    Assertions.assertEquals(1, manager.getStatus(KmsTestSupport.FAMILY).expiredKeys());
    manager.destroy();
  }

  @Test
  public void purgeExpiredKeys_zeroLeeway_removesAtRetainUntilWithoutImmediateReplenishment() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var shortConfig = new KeyFamilyConfig(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 2, Duration.ofMinutes(5),
        Duration.ofMinutes(5), KmsTestSupport.AES_128, true);
    var repo = new MemSecretKeyRepository(clock);
    var manager = new DefaultSecretKeyManager(repo, List.of(shortConfig), MemoryKeyProtection.NONE, null, clock);
    manager.getStatus(KmsTestSupport.FAMILY);
    clock.advance(Duration.ofMinutes(5));

    // activeUntil alone does not qualify the keys for deletion.
    Assertions.assertEquals(0, manager.purgeExpiredKeys(KmsTestSupport.FAMILY));
    Assertions.assertEquals(2, manager.getStatus(KmsTestSupport.FAMILY).legacyActiveKeys());

    clock.advance(Duration.ofMinutes(5));

    // With zero deletion leeway, retainUntil is also the physical-removal boundary.
    Assertions.assertEquals(2, manager.purgeExpiredKeys(KmsTestSupport.FAMILY));
    var afterPurge = manager.getStatus(KmsTestSupport.FAMILY);
    Assertions.assertEquals(0, afterPurge.totalRetainedKeys());
    Assertions.assertEquals(0, afterPurge.currentActiveKeys());
    Assertions.assertEquals(0, KmsTestSupport.keyCount(repo, KmsTestSupport.FAMILY));
    Assertions.assertEquals(2, KmsTestSupport.familyMetadata(repo, KmsTestSupport.FAMILY).lastIssuedSequence());

    // Replenishment happens only when a later acquisition requires a key.
    var replacement = manager.acquire(KmsTestSupport.FAMILY);

    Assertions.assertTrue(replacement.sequence() == 3 || replacement.sequence() == 4);
    Assertions.assertEquals(2, manager.getStatus(KmsTestSupport.FAMILY).currentActiveKeys());

    var currentSequences = manager.getKeys(KmsTestSupport.FAMILY).stream().filter(v -> v.status() == KeyStatus.CURRENT)
        .map(v -> v.key().sequence()).collect(java.util.stream.Collectors.toSet());
    Assertions.assertEquals(java.util.Set.of(3L, 4L), currentSequences);
    manager.destroy();
  }

  @Test
  public void withKey_normalUse_providesIndependentKeyAndDestroysAfterCallback() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new MemSecretKeyRepository(clock);
    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(1)), MemoryKeyProtection.NONE, null,
        clock);
    var ref = new AtomicReference<SecretKey>();

    var result = manager.withKey(KmsTestSupport.FAMILY, (metadata, key) -> {
      ref.set(key);
      Assertions.assertFalse(key.isDestroyed());
      return metadata.sequence();
    });

    Assertions.assertEquals(1L, result);
    Assertions.assertNotNull(ref.get());
    Assertions.assertTrue(ref.get().isDestroyed());
    manager.destroy();
  }

  @Test
  public void withKey_checkedCallbackException_wrapsException() throws Exception {
    var manager = new DefaultSecretKeyManager(new MemSecretKeyRepository(new KmsTestSupport.MutableClock(T0)),
        List.of(KmsTestSupport.config(1)), MemoryKeyProtection.NONE, null, new KmsTestSupport.MutableClock(T0));

    var ex = Assertions.assertThrows(SecretKeyManagementException.class,
        () -> manager.withKey(KmsTestSupport.FAMILY, (metadata, key) -> {
          throw new Exception("checked");
        }));

    Assertions.assertNotNull(ex.getCause());
    Assertions.assertEquals("checked", ex.getCause().getMessage());
    manager.destroy();
  }

  @Test
  public void withKey_runtimeCallbackException_propagatesUnwrapped() throws Exception {
    var manager = new DefaultSecretKeyManager(new MemSecretKeyRepository(new KmsTestSupport.MutableClock(T0)),
        List.of(KmsTestSupport.config(1)), MemoryKeyProtection.NONE, null, new KmsTestSupport.MutableClock(T0));
    var expected = new IllegalStateException("boom");

    var actual = Assertions.assertThrows(IllegalStateException.class,
        () -> manager.withKey(KmsTestSupport.FAMILY, (metadata, key) -> {
          throw expected;
        }));

    Assertions.assertSame(expected, actual);
    manager.destroy();
  }

  @Test
  public void withKey_interruptedCallback_preservesInterruptFlag() throws Exception {
    var manager = new DefaultSecretKeyManager(new MemSecretKeyRepository(new KmsTestSupport.MutableClock(T0)),
        List.of(KmsTestSupport.config(1)), MemoryKeyProtection.NONE, null, new KmsTestSupport.MutableClock(T0));
    Thread.interrupted();

    Assertions.assertThrows(SecretKeyManagementException.class,
        () -> manager.withKey(KmsTestSupport.FAMILY, (metadata, key) -> {
          throw new InterruptedException("stop");
        }));

    Assertions.assertTrue(Thread.currentThread().isInterrupted());
    Thread.interrupted();
    manager.destroy();
  }

  @Test
  public void getConfig_unknownFamily_returnsNull() throws Exception {
    var manager = new DefaultSecretKeyManager(new MemSecretKeyRepository(new KmsTestSupport.MutableClock(T0)),
        List.of(KmsTestSupport.config(1)), MemoryKeyProtection.NONE, null, new KmsTestSupport.MutableClock(T0));

    Assertions.assertNull(manager.getConfig("missing"));
    manager.destroy();
  }

  @Test
  public void getStatus_unknownFamily_returnsNull() throws Exception {
    var manager = new DefaultSecretKeyManager(new MemSecretKeyRepository(new KmsTestSupport.MutableClock(T0)),
        List.of(KmsTestSupport.config(1)), MemoryKeyProtection.NONE, null, new KmsTestSupport.MutableClock(T0));

    Assertions.assertNull(manager.getStatus("missing"));
    manager.destroy();
  }

  @Test
  public void familyLookup_nullFamily_remainsInvalidArgument() throws Exception {
    var manager = new DefaultSecretKeyManager(new MemSecretKeyRepository(new KmsTestSupport.MutableClock(T0)),
        List.of(KmsTestSupport.config(1)), MemoryKeyProtection.NONE, null, new KmsTestSupport.MutableClock(T0));

    Assertions.assertThrows(IllegalArgumentException.class, () -> manager.getConfig(null));
    Assertions.assertThrows(IllegalArgumentException.class, () -> manager.getStatus(null));
    manager.destroy();
  }

  @Test
  public void familyLookup_unknownFamily_doesNotHideInitializationFailure() {
    var repo = new KmsTestSupport.FailingMemSecretKeyRepository(new KmsTestSupport.MutableClock(T0));
    repo.failLoad.set(true);
    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(1)), MemoryKeyProtection.NONE, null,
        new KmsTestSupport.MutableClock(T0));

    Assertions.assertThrows(SecretKeyManagementException.class, () -> manager.getConfig("missing"));
    Assertions.assertThrows(SecretKeyManagementException.class, () -> manager.getStatus("missing"));
  }

  @Test
  public void strictOperations_unknownFamily_stillThrowSecretKeyManagementException() throws Exception {
    var manager = new DefaultSecretKeyManager(new MemSecretKeyRepository(new KmsTestSupport.MutableClock(T0)),
        List.of(KmsTestSupport.config(1)), MemoryKeyProtection.NONE, null, new KmsTestSupport.MutableClock(T0));

    // Initialize successfully first so these assertions exercise only unknown-family behavior.
    manager.getStatus(KmsTestSupport.FAMILY);

    Assertions.assertThrows(SecretKeyManagementException.class, () -> manager.acquire("missing"));
    Assertions.assertThrows(SecretKeyManagementException.class, () -> manager.require("missing", "key-id"));
    Assertions.assertThrows(SecretKeyManagementException.class, () -> manager.requireBySequence("missing", 1));
    Assertions.assertThrows(SecretKeyManagementException.class,
        () -> manager.withKey("missing", (metadata, key) -> null));
    Assertions.assertThrows(SecretKeyManagementException.class,
        () -> manager.withKey("missing", "key-id", (metadata, key) -> null));
    Assertions.assertThrows(SecretKeyManagementException.class,
        () -> manager.withKeyBySequence("missing", 1, (metadata, key) -> null));
    Assertions.assertThrows(SecretKeyManagementException.class, () -> manager.rotate("missing"));
    Assertions.assertThrows(SecretKeyManagementException.class,
        () -> manager.changeKeySpec("missing", KmsTestSupport.AES_256));
    Assertions.assertThrows(SecretKeyManagementException.class, () -> manager.purgeExpiredKeys("missing"));
    Assertions.assertThrows(SecretKeyManagementException.class, () -> manager.getKeys("missing"));

    manager.destroy();
  }

  @Test
  public void lookup_unknownKeyInConfiguredFamily_throwsUnknownSecretKeyException() throws Exception {
    var manager = new DefaultSecretKeyManager(new MemSecretKeyRepository(new KmsTestSupport.MutableClock(T0)),
        List.of(KmsTestSupport.config(1)), MemoryKeyProtection.NONE, null, new KmsTestSupport.MutableClock(T0));
    manager.getStatus(KmsTestSupport.FAMILY);

    Assertions.assertThrows(UnknownSecretKeyException.class, () -> manager.require(KmsTestSupport.FAMILY, "missing"));
    Assertions.assertThrows(UnknownSecretKeyException.class,
        () -> manager.requireBySequence(KmsTestSupport.FAMILY, 999));
    manager.destroy();
  }

  @Test
  public void startup_purposeMismatch_failsInitialization() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new MemSecretKeyRepository(clock);
    var first = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(1)), MemoryKeyProtection.NONE, null,
        clock);
    first.getStatus(KmsTestSupport.FAMILY);
    first.destroy();

    var wrongPurpose = KmsTestSupport.config(KmsTestSupport.FAMILY, KeyPurpose.MAC, 1, KmsTestSupport.AES_128, true);
    var second = new DefaultSecretKeyManager(repo, List.of(wrongPurpose), MemoryKeyProtection.NONE, null, clock);

    Assertions.assertThrows(SecretKeyManagementException.class, () -> second.getStatus(KmsTestSupport.FAMILY));
    Assertions.assertThrows(SecretKeyManagementException.class, () -> second.acquire(KmsTestSupport.FAMILY));
  }

  @Test
  public void startup_unconfiguredPersistedFamily_failsInitialization() {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new MemSecretKeyRepository(clock);
    KmsTestSupport.seed(repo, "other", KeyPurpose.ENCRYPTION, 1, 0,
        List.of(KmsTestSupport.stored("other", KeyPurpose.ENCRYPTION, 1, "other-1", KmsTestSupport.AES_128,
            T0.minusSeconds(1), T0.plusSeconds(60), (byte) 1)));

    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(1)), MemoryKeyProtection.NONE, null,
        clock);

    Assertions.assertThrows(SecretKeyManagementException.class, () -> manager.getStatus(KmsTestSupport.FAMILY));
  }

  @Test
  public void startup_lastIssuedSequenceBehindRetainedKey_failsInitialization() {
    // FamilyPersistentMetadata itself forbids legacy > lastIssued but allows lastIssued lower than a retained key.
    var clock = new KmsTestSupport.MutableClock(T0);
    var badKey = KmsTestSupport.stored(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 6, "k6", KmsTestSupport.AES_128,
        T0.minusSeconds(1), T0.plusSeconds(60), (byte) 6);
    var invalidMetadata = new SecretKeyRepository.FamilyPersistentMetadata(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION,
        5, 0);
    var repo = new KmsTestSupport.FixedSnapshotRepository(new SecretKeyRepository.RepositorySnapshot(List.of(badKey),
        java.util.Map.of(KmsTestSupport.FAMILY, invalidMetadata)));

    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(1)), MemoryKeyProtection.NONE, null,
        clock);
    Assertions.assertThrows(SecretKeyManagementException.class, () -> manager.getStatus(KmsTestSupport.FAMILY));
  }

  @Test
  public void startup_clockRollback_preservesMonotonicObservedTime() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new MemSecretKeyRepository(clock);
    var first = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(1)), MemoryKeyProtection.NONE, null,
        clock);
    var original = first.acquire(KmsTestSupport.FAMILY);
    first.destroy();

    clock.set(T0.minus(Duration.ofDays(3)));
    var increasedConfig = KmsTestSupport.config(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 2, KmsTestSupport.AES_128,
        true);
    var second = new DefaultSecretKeyManager(repo, List.of(increasedConfig), MemoryKeyProtection.NONE, null, clock);
    var all = KmsTestSupport.sorted(second.getKeys(KmsTestSupport.FAMILY));
    var generated = all.stream().map(ManagedSecretKeyStatus::key).filter(k -> k.sequence() > original.sequence())
        .findFirst().orElseThrow();

    Assertions.assertFalse(generated.createdAt().isBefore(original.createdAt()));
    second.destroy();
  }

  @Test
  public void replenishment_persistenceFailure_failsManagerClosed() {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new KmsTestSupport.FailingMemSecretKeyRepository(clock);
    repo.failPersist.set(true);
    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(1)), MemoryKeyProtection.NONE, null,
        clock);

    Assertions.assertThrows(SecretKeyManagementException.class, () -> manager.acquire(KmsTestSupport.FAMILY));
    Assertions.assertThrows(SecretKeyManagementException.class, () -> manager.getFamilies());
  }

  @Test
  public void purgeExpiredKeys_removalFailure_failsManagerAndRepository() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var shortConfig = new KeyFamilyConfig(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 1, Duration.ofMinutes(1),
        Duration.ofMinutes(1), KmsTestSupport.AES_128, true);
    var repo = new KmsTestSupport.FailingMemSecretKeyRepository(clock);
    var manager = new DefaultSecretKeyManager(repo, List.of(shortConfig), MemoryKeyProtection.NONE, null, clock);
    manager.acquire(KmsTestSupport.FAMILY);
    clock.advance(Duration.ofMinutes(2));
    repo.failRemove.set(true);

    Assertions.assertThrows(SecretKeyManagementException.class, () -> manager.purgeExpiredKeys(KmsTestSupport.FAMILY));
    Assertions.assertThrows(SecretKeyManagementException.class, () -> manager.getStatus(KmsTestSupport.FAMILY));
    Assertions.assertThrows(SecretKeyManagementException.class, () -> repo.loadSnapshot());
  }

  @Test
  public void destroy_initializedManager_isIdempotentAndPreventsFutureOperations() throws Exception {
    var manager = new DefaultSecretKeyManager(new MemSecretKeyRepository(new KmsTestSupport.MutableClock(T0)),
        List.of(KmsTestSupport.config(1)), MemoryKeyProtection.NONE, null, new KmsTestSupport.MutableClock(T0));
    manager.getStatus(KmsTestSupport.FAMILY);

    manager.destroy();
    manager.destroy();

    Assertions.assertThrows(SecretKeyManagementException.class, () -> manager.acquire(KmsTestSupport.FAMILY));
    Assertions.assertThrows(SecretKeyManagementException.class, () -> manager.getStatus(KmsTestSupport.FAMILY));
    Assertions.assertThrows(SecretKeyManagementException.class, manager::getFamilies);
  }

  @Test
  public void destroy_beforeInitialization_isAllowedAndPermanent() throws Exception {
    var repo = new MemSecretKeyRepository(new KmsTestSupport.MutableClock(T0));
    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(1)), MemoryKeyProtection.NONE, null,
        new KmsTestSupport.MutableClock(T0));

    manager.destroy();

    Assertions.assertEquals(0, KmsTestSupport.keyCount(repo, KmsTestSupport.FAMILY));
    Assertions.assertThrows(SecretKeyManagementException.class, () -> manager.getStatus(KmsTestSupport.FAMILY));
  }

  @Test
  public void getKeys_retainedKeys_returnsSequenceOrderAndConsistentCounts() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new MemSecretKeyRepository(clock);
    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(3)), MemoryKeyProtection.NONE, null,
        clock);
    manager.getStatus(KmsTestSupport.FAMILY);
    manager.rotate(KmsTestSupport.FAMILY);

    var keys = manager.getKeys(KmsTestSupport.FAMILY);
    var sequences = keys.stream().map(v -> v.key().sequence()).toList();
    Assertions.assertEquals(new ArrayList<>(new java.util.TreeSet<>(sequences)), sequences);

    var status = manager.getStatus(KmsTestSupport.FAMILY);
    Assertions.assertEquals(status.totalRetainedKeys(), status.currentActiveKeys() + status.legacyActiveKeys());
    manager.destroy();
  }

  @Test
  public void generation_currentPool_assignsUniqueKeyIds() throws Exception {
    var manager = new DefaultSecretKeyManager(new MemSecretKeyRepository(new KmsTestSupport.MutableClock(T0)),
        List.of(KmsTestSupport.config(20)), MemoryKeyProtection.NONE, null, new KmsTestSupport.MutableClock(T0));
    var keys = manager.getKeys(KmsTestSupport.FAMILY);
    var ids = new HashSet<String>();
    for (var value : keys) {
      Assertions.assertTrue(ids.add(value.key().keyId()));
    }
    manager.destroy();
  }

  @Test
  public void generation_activeAndRetainTtls_defineBothBoundaries() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var cfg = new KeyFamilyConfig(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 1, Duration.ofDays(90),
        Duration.ofDays(7), KmsTestSupport.AES_128, true);
    var manager = new DefaultSecretKeyManager(new MemSecretKeyRepository(clock), List.of(cfg), MemoryKeyProtection.NONE,
        null, clock);

    var key = manager.acquire(KmsTestSupport.FAMILY);

    Assertions.assertEquals(T0, key.createdAt());
    Assertions.assertEquals(T0.plus(Duration.ofDays(90)), key.activeUntil());
    Assertions.assertEquals(T0.plus(Duration.ofDays(97)), key.retainUntil());
    manager.destroy();
  }

  @Test
  public void historicalLookup_legacyRetainedKey_remainsUsable() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new MemSecretKeyRepository(clock);
    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(2)), MemoryKeyProtection.NONE, null,
        clock);
    var original = manager.acquire(KmsTestSupport.FAMILY);
    manager.rotate(KmsTestSupport.FAMILY);

    // The retired key must still be usable for historical work.
    var sequence = manager.withKey(KmsTestSupport.FAMILY, original.keyId(), (metadata, key) -> {
      Assertions.assertEquals(KeyStatus.LEGACY, manager.getKeys(KmsTestSupport.FAMILY).stream()
          .filter(v -> v.key().keyId().equals(metadata.keyId())).findFirst().orElseThrow().status());
      Assertions.assertEquals(metadata.keySize(), key.getEncoded().length);
      return metadata.sequence();
    });

    Assertions.assertEquals(original.sequence(), sequence);
    manager.destroy();
  }

  @Test
  public void disabledFamily_rotationAndSpecChange_areRejected() throws Exception {
    var cfg = KmsTestSupport.config(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 2, KmsTestSupport.AES_128, false);
    var manager = new DefaultSecretKeyManager(new MemSecretKeyRepository(new KmsTestSupport.MutableClock(T0)),
        List.of(cfg), MemoryKeyProtection.NONE, null, new KmsTestSupport.MutableClock(T0));
    manager.getStatus(KmsTestSupport.FAMILY);

    Assertions.assertThrows(SecretKeyManagementException.class, () -> manager.rotate(KmsTestSupport.FAMILY));
    Assertions.assertThrows(SecretKeyManagementException.class,
        () -> manager.changeKeySpec(KmsTestSupport.FAMILY, KmsTestSupport.AES_256));
    manager.destroy();
  }

  @Test
  public void generation_sequenceOverflow_failsClosed() {
    var clock = new KmsTestSupport.MutableClock(T0);
    var metadata = new SecretKeyRepository.FamilyPersistentMetadata(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION,
        Long.MAX_VALUE, 0);
    var repo = new KmsTestSupport.FixedSnapshotRepository(
        new SecretKeyRepository.RepositorySnapshot(List.of(), java.util.Map.of(KmsTestSupport.FAMILY, metadata)));
    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(1)), MemoryKeyProtection.NONE, null,
        clock);

    Assertions.assertThrows(SecretKeyManagementException.class, () -> manager.acquire(KmsTestSupport.FAMILY));
    Assertions.assertThrows(SecretKeyManagementException.class, () -> manager.getFamilies());
  }

  @Test
  public void startup_repositoryLoadFailure_leavesManagerFailed() {
    var repo = new KmsTestSupport.FailingMemSecretKeyRepository(new KmsTestSupport.MutableClock(T0));
    repo.failLoad.set(true);
    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(1)), MemoryKeyProtection.NONE, null,
        new KmsTestSupport.MutableClock(T0));

    Assertions.assertThrows(SecretKeyManagementException.class, () -> manager.getStatus(KmsTestSupport.FAMILY));
    Assertions.assertThrows(SecretKeyManagementException.class, () -> manager.acquire(KmsTestSupport.FAMILY));
  }

  @Test
  public void acquire_persistentlyIncompletePool_failsInsteadOfSelectingKey() {
    var clock = new KmsTestSupport.MutableClock(T0);
    var cfg = new KeyFamilyConfig(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 2, Duration.ofSeconds(1), Duration.ZERO,
        KmsTestSupport.AES_128, true);
    var repo = new MemSecretKeyRepository(clock) {
      @Override
      protected synchronized void persistNewKeysInternal(String family, KeyPurpose purpose,
          List<StoredSecretKey> newKeys, long newLastIssuedSequence, long legacyThroughSequence) {
        super.persistNewKeysInternal(family, purpose, newKeys, newLastIssuedSequence, legacyThroughSequence);
        clock.advance(Duration.ofSeconds(2));
      }
    };
    var manager = new DefaultSecretKeyManager(repo, List.of(cfg), MemoryKeyProtection.NONE, null, clock);

    Assertions.assertThrows(SecretKeyManagementException.class, () -> manager.acquire(KmsTestSupport.FAMILY));
  }
}
