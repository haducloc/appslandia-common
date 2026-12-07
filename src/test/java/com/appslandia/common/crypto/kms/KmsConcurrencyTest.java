// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto.kms;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 *
 * @author Loc Ha
 *
 */
public class KmsConcurrencyTest {

  private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

  @Test
  public void withKey_admittedCallback_canFinishDuringRotation() throws Exception {
    var repo = new MemSecretKeyRepository(new KmsTestSupport.MutableClock(T0));
    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(3)), MemoryKeyProtection.NONE, null,
        new KmsTestSupport.MutableClock(T0));
    manager.getStatus(KmsTestSupport.FAMILY);

    var callbackStarted = new CountDownLatch(1);
    var allowCallbackToFinish = new CountDownLatch(1);
    var callbackKeyDestroyed = new AtomicBoolean(true);
    var callbackSequence = new AtomicReference<Long>();
    var executor = Executors.newFixedThreadPool(2);

    try {
      var callbackFuture = executor.submit(() -> manager.withKey(KmsTestSupport.FAMILY, (metadata, key) -> {
        callbackSequence.set(metadata.sequence());
        callbackKeyDestroyed.set(key.isDestroyed());
        callbackStarted.countDown();
        Assertions.assertTrue(allowCallbackToFinish.await(10, TimeUnit.SECONDS));
        Assertions.assertFalse(key.isDestroyed(), "rotation must not revoke an already admitted temporary key");
        return metadata.keyId();
      }));

      Assertions.assertTrue(callbackStarted.await(10, TimeUnit.SECONDS));

      var rotated = manager.rotate(KmsTestSupport.FAMILY);
      Assertions.assertTrue(rotated.sequence() > callbackSequence.get());

      allowCallbackToFinish.countDown();
      Assertions.assertNotNull(callbackFuture.get(10, TimeUnit.SECONDS));
      Assertions.assertFalse(callbackKeyDestroyed.get());
    } finally {
      executor.shutdownNow();
      manager.destroy();
    }
  }

  @Test
  public void withKey_admittedCallback_canFinishDuringManagerDestruction() throws Exception {
    var repo = new MemSecretKeyRepository(new KmsTestSupport.MutableClock(T0));
    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(1)), MemoryKeyProtection.NONE, null,
        new KmsTestSupport.MutableClock(T0));

    var callbackStarted = new CountDownLatch(1);
    var allowCallbackToFinish = new CountDownLatch(1);
    var keyRef = new AtomicReference<SecretKey>();
    var executor = Executors.newFixedThreadPool(2);

    try {
      var callbackFuture = executor.submit(() -> manager.withKey(KmsTestSupport.FAMILY, (metadata, key) -> {
        keyRef.set(key);
        callbackStarted.countDown();
        Assertions.assertTrue(allowCallbackToFinish.await(10, TimeUnit.SECONDS));
        Assertions.assertFalse(key.isDestroyed(),
            "manager destruction must not destroy the callback's independent key copy");
        return metadata.sequence();
      }));

      Assertions.assertTrue(callbackStarted.await(10, TimeUnit.SECONDS));

      manager.destroy();
      Assertions.assertThrows(SecretKeyManagementException.class, () -> manager.acquire(KmsTestSupport.FAMILY));

      allowCallbackToFinish.countDown();
      Assertions.assertEquals(1L, callbackFuture.get(10, TimeUnit.SECONDS));
      Assertions.assertTrue(keyRef.get().isDestroyed(), "callback key must be destroyed when callback returns");
    } finally {
      executor.shutdownNow();
    }
  }

  @Test
  public void lazyInitialization_concurrentFirstUse_initializesOnlyOnce() throws Exception {
    var repo = new KmsTestSupport.CountingMemSecretKeyRepository(new KmsTestSupport.MutableClock(T0));
    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(5)), MemoryKeyProtection.NONE, null,
        new KmsTestSupport.MutableClock(T0));
    var executor = Executors.newFixedThreadPool(16);

    try {
      var start = new CountDownLatch(1);
      var futures = new java.util.ArrayList<java.util.concurrent.Future<ManagedSecretKey>>();
      for (int i = 0; i < 50; i++) {
        futures.add(executor.submit(() -> {
          start.await();
          return manager.acquire(KmsTestSupport.FAMILY);
        }));
      }
      start.countDown();

      for (var future : futures) {
        Assertions.assertNotNull(future.get(10, TimeUnit.SECONDS));
      }

      Assertions.assertEquals(5, KmsTestSupport.keyCount(repo, KmsTestSupport.FAMILY));
      Assertions.assertEquals(1, repo.persistCalls.size(),
          "serialized lazy initialization should create one initial batch");
    } finally {
      executor.shutdownNow();
      manager.destroy();
    }
  }

  @Test
  public void acquire_manyConcurrentCalls_neverReturnNonCurrentOrInactiveKey() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new MemSecretKeyRepository(clock);
    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(8)), MemoryKeyProtection.NONE, null,
        clock);
    var current = manager.getKeys(KmsTestSupport.FAMILY).stream().filter(v -> v.status() == KeyStatus.CURRENT)
        .map(v -> v.key().keyId()).collect(java.util.stream.Collectors.toUnmodifiableSet());
    var seen = ConcurrentHashMap.<String>newKeySet();
    var executor = Executors.newFixedThreadPool(16);

    try {
      var futures = new java.util.ArrayList<java.util.concurrent.Future<?>>();
      for (int t = 0; t < 16; t++) {
        futures.add(executor.submit(() -> {
          for (int i = 0; i < 500; i++) {
            var key = manager.acquire(KmsTestSupport.FAMILY);
            Assertions.assertTrue(current.contains(key.keyId()));
            Assertions.assertTrue(key.isActive(clock.instant()));
            seen.add(key.keyId());
          }
        }));
      }
      for (var future : futures) {
        future.get(20, TimeUnit.SECONDS);
      }

      Assertions.assertFalse(seen.isEmpty());
    } finally {
      executor.shutdownNow();
      manager.destroy();
    }
  }

  @Test
  public void rotate_concurrentAcquisition_preservesCurrentPoolInvariant() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new MemSecretKeyRepository(clock);
    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(5)), MemoryKeyProtection.NONE, null,
        clock);
    manager.getStatus(KmsTestSupport.FAMILY);
    var failures = ConcurrentHashMap.<Throwable>newKeySet();
    var executor = Executors.newFixedThreadPool(18);

    try {
      var start = new CountDownLatch(1);
      var futures = new java.util.ArrayList<java.util.concurrent.Future<?>>();

      for (int t = 0; t < 16; t++) {
        futures.add(executor.submit(() -> {
          try {
            start.await();
            for (int i = 0; i < 300; i++) {
              manager.withKey(KmsTestSupport.FAMILY, (metadata, key) -> {
                Assertions.assertTrue(metadata.isActive(clock.instant()));
                Assertions.assertFalse(key.isDestroyed());
                return null;
              });
            }
          } catch (Throwable ex) {
            failures.add(ex);
          }
        }));
      }

      futures.add(executor.submit(() -> {
        try {
          start.await();
          for (int i = 0; i < 20; i++) {
            manager.rotate(KmsTestSupport.FAMILY);
          }
        } catch (Throwable ex) {
          failures.add(ex);
        }
      }));

      start.countDown();

      for (var future : futures) {
        future.get(30, TimeUnit.SECONDS);
      }

      if (!failures.isEmpty()) {
        Assertions.fail("Concurrent operation failed", failures.iterator().next());
      }
      Assertions.assertEquals(5, manager.getStatus(KmsTestSupport.FAMILY).currentActiveKeys());
    } finally {
      executor.shutdownNow();
      manager.destroy();
    }
  }

  @Test
  public void purgeExpiredKeys_concurrentHistoricalCallback_doesNotRevokeAdmittedKey() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var shortConfig = new KeyFamilyConfig(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 1,
        java.time.Duration.ofMinutes(5), java.time.Duration.ofMinutes(5), KmsTestSupport.AES_128, true);
    var repo = new MemSecretKeyRepository(clock);
    var manager = new DefaultSecretKeyManager(repo, List.of(shortConfig), MemoryKeyProtection.NONE, null, clock);
    var metadata = manager.acquire(KmsTestSupport.FAMILY);

    var callbackStarted = new CountDownLatch(1);
    var release = new CountDownLatch(1);
    var executor = Executors.newFixedThreadPool(2);

    try {
      var future = executor.submit(() -> manager.withKey(KmsTestSupport.FAMILY, metadata.keyId(), (m, key) -> {
        callbackStarted.countDown();
        Assertions.assertTrue(release.await(10, TimeUnit.SECONDS));
        Assertions.assertFalse(key.isDestroyed());
        return m.sequence();
      }));

      Assertions.assertTrue(callbackStarted.await(10, TimeUnit.SECONDS));
      clock.advance(java.time.Duration.ofMinutes(10));
      Assertions.assertEquals(1, manager.purgeExpiredKeys(KmsTestSupport.FAMILY));

      release.countDown();
      Assertions.assertEquals(metadata.sequence(), future.get(10, TimeUnit.SECONDS));
    } finally {
      executor.shutdownNow();
      manager.destroy();
    }
  }

  @Test
  public void rotate_concurrentCalls_keepSequencesUnique() throws Exception {
    var repo = new MemSecretKeyRepository(new KmsTestSupport.MutableClock(T0));
    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.config(4)), MemoryKeyProtection.NONE, null,
        new KmsTestSupport.MutableClock(T0));
    manager.getStatus(KmsTestSupport.FAMILY);
    var executor = Executors.newFixedThreadPool(8);

    try {
      var futures = new java.util.ArrayList<java.util.concurrent.Future<?>>();
      for (int i = 0; i < 25; i++) {
        futures.add(executor.submit(() -> manager.rotate(KmsTestSupport.FAMILY)));
      }
      for (var future : futures) {
        future.get(30, TimeUnit.SECONDS);
      }

      var keys = manager.getKeys(KmsTestSupport.FAMILY);
      var sequences = keys.stream().map(v -> v.key().sequence()).toList();
      Assertions.assertEquals(sequences.size(), Set.copyOf(sequences).size());
      Assertions.assertEquals(4 + 25 * 4, keys.size());
    } finally {
      executor.shutdownNow();
      manager.destroy();
    }
  }
}
