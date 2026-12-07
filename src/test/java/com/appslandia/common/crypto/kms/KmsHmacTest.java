// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto.kms;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import javax.crypto.Mac;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 *
 * @author Loc Ha
 *
 */
public class KmsHmacTest {

  private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

  @Test
  public void withKey_macFamily_providesUsableHmacSha256Key() throws Exception {
    var manager = newManager();

    try {
      var data = "hello world".getBytes(StandardCharsets.UTF_8);

      var tag = manager.withKey(KmsTestSupport.MAC_FAMILY, (metadata, key) -> {
        Assertions.assertEquals(KeyPurpose.MAC, manager.getStatus(KmsTestSupport.MAC_FAMILY).purpose());
        Assertions.assertEquals(KeyPurpose.MAC, metadata.purpose());
        Assertions.assertEquals("HmacSHA256", metadata.algorithm());
        Assertions.assertEquals(32, metadata.keySize());
        Assertions.assertEquals("HmacSHA256", key.getAlgorithm());
        Assertions.assertEquals(32, key.getEncoded().length);

        var mac = Mac.getInstance(metadata.algorithm());
        mac.init(key);
        return mac.doFinal(data);
      });

      Assertions.assertEquals(32, tag.length);
    } finally {
      manager.destroy();
    }
  }

  @Test
  public void withKey_sameKeyAndMessage_producesSameMac() throws Exception {
    var manager = newManager();

    try {
      var data = "message to authenticate".getBytes(StandardCharsets.UTF_8);
      var metadata = manager.acquire(KmsTestSupport.MAC_FAMILY);

      var tag1 = hmac(manager, metadata.keyId(), data);
      var tag2 = hmac(manager, metadata.keyId(), data);

      Assertions.assertArrayEquals(tag1, tag2);
    } finally {
      manager.destroy();
    }
  }

  @Test
  public void withKey_differentMessage_producesDifferentMac() throws Exception {
    var manager = newManager();

    try {
      var metadata = manager.acquire(KmsTestSupport.MAC_FAMILY);
      var tag1 = hmac(manager, metadata.keyId(), "message-1".getBytes(StandardCharsets.UTF_8));
      var tag2 = hmac(manager, metadata.keyId(), "message-2".getBytes(StandardCharsets.UTF_8));

      Assertions.assertFalse(MessageDigest.isEqual(tag1, tag2));
    } finally {
      manager.destroy();
    }
  }

  @Test
  public void rotate_oldMacKey_remainsUsableForHistoricalVerification() throws Exception {
    var manager = newManager();

    try {
      var data = "protected message".getBytes(StandardCharsets.UTF_8);
      var metadataRef = new AtomicReference<ManagedSecretKey>();

      var originalTag = manager.withKey(KmsTestSupport.MAC_FAMILY, (metadata, key) -> {
        metadataRef.set(metadata);
        var mac = Mac.getInstance(metadata.algorithm());
        mac.init(key);
        return mac.doFinal(data);
      });

      var original = metadataRef.get();
      manager.rotate(KmsTestSupport.MAC_FAMILY);

      var status = manager.getKeys(KmsTestSupport.MAC_FAMILY).stream()
          .filter(v -> v.key().keyId().equals(original.keyId())).findFirst().orElseThrow();

      Assertions.assertEquals(KeyStatus.LEGACY, status.status());

      var historicalTag = hmac(manager, original.keyId(), data);
      Assertions.assertArrayEquals(originalTag, historicalTag);
    } finally {
      manager.destroy();
    }
  }

  @Test
  public void rotate_newMacKey_producesDifferentMac() throws Exception {
    var manager = newManager();

    try {
      var data = "same message".getBytes(StandardCharsets.UTF_8);
      var before = new AtomicReference<ManagedSecretKey>();

      var tag1 = manager.withKey(KmsTestSupport.MAC_FAMILY, (metadata, key) -> {
        before.set(metadata);
        var mac = Mac.getInstance(metadata.algorithm());
        mac.init(key);
        return mac.doFinal(data);
      });

      manager.rotate(KmsTestSupport.MAC_FAMILY);

      var after = new AtomicReference<ManagedSecretKey>();
      var tag2 = manager.withKey(KmsTestSupport.MAC_FAMILY, (metadata, key) -> {
        after.set(metadata);
        var mac = Mac.getInstance(metadata.algorithm());
        mac.init(key);
        return mac.doFinal(data);
      });

      Assertions.assertNotEquals(before.get().keyId(), after.get().keyId());
      Assertions.assertFalse(MessageDigest.isEqual(tag1, tag2));
    } finally {
      manager.destroy();
    }
  }

  @Test
  public void restart_macKey_remainsUsableForHistoricalVerification() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new MemSecretKeyRepository(clock);
    var config = KmsTestSupport.macConfig(1);

    var manager1 = new DefaultSecretKeyManager(repo, List.of(config), MemoryKeyProtection.NONE, null, clock);
    var data = "persisted authenticated data".getBytes(StandardCharsets.UTF_8);
    var metadataRef = new AtomicReference<ManagedSecretKey>();

    byte[] originalTag;
    try {
      originalTag = manager1.withKey(KmsTestSupport.MAC_FAMILY, (metadata, key) -> {
        metadataRef.set(metadata);
        var mac = Mac.getInstance(metadata.algorithm());
        mac.init(key);
        return mac.doFinal(data);
      });
    } finally {
      manager1.destroy();
    }

    var manager2 = new DefaultSecretKeyManager(repo, List.of(config), MemoryKeyProtection.NONE, null, clock);
    try {
      var metadata = metadataRef.get();
      var restoredTag = manager2.withKey(KmsTestSupport.MAC_FAMILY, metadata.keyId(), (restoredMetadata, key) -> {
        Assertions.assertEquals(KeyPurpose.MAC, restoredMetadata.purpose());
        Assertions.assertEquals("HmacSHA256", restoredMetadata.algorithm());
        Assertions.assertEquals(32, restoredMetadata.keySize());
        Assertions.assertEquals("HmacSHA256", key.getAlgorithm());

        var mac = Mac.getInstance(restoredMetadata.algorithm());
        mac.init(key);
        return mac.doFinal(data);
      });

      Assertions.assertArrayEquals(originalTag, restoredTag);
    } finally {
      manager2.destroy();
    }
  }

  private static DefaultSecretKeyManager newManager() {
    var clock = new KmsTestSupport.MutableClock(T0);
    return new DefaultSecretKeyManager(new MemSecretKeyRepository(clock), List.of(KmsTestSupport.macConfig(1)),
        MemoryKeyProtection.NONE, null, clock);
  }

  private static byte[] hmac(DefaultSecretKeyManager manager, String keyId, byte[] data) {
    return manager.withKey(KmsTestSupport.MAC_FAMILY, keyId, (metadata, key) -> {
      var mac = Mac.getInstance(metadata.algorithm());
      mac.init(key);
      return mac.doFinal(data);
    });
  }
}
