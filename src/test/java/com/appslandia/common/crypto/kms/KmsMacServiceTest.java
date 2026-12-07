// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto.kms;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import javax.crypto.Mac;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.appslandia.common.base.BaseEncoder;
import com.appslandia.common.base.ValueMap;
import com.appslandia.common.jose.JoseGson;
import com.appslandia.common.json.JsonProcessor;

/**
 *
 * @author Loc Ha
 * 
 */
public class KmsMacServiceTest {

  private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");
  private static final BaseEncoder ENCODER = BaseEncoder.BASE64_URL_NP;

  @Test
  public void sign_verify_roundTripAndHeaderMetadata_areCorrect() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new MemSecretKeyRepository(clock);
    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.macConfig(1)), MemoryKeyProtection.NONE,
        null, clock);
    var service = new TestKmsMacService(manager);

    try {
      var message = "hello-kms".getBytes(StandardCharsets.UTF_8);
      var signature = service.sign(KmsTestSupport.MAC_FAMILY, message);
      var parts = signatureParts(signature);
      var header = decodeHeader(parts[0]);

      var current = manager.getKeys(KmsTestSupport.MAC_FAMILY).stream().filter(v -> v.status() == KeyStatus.CURRENT)
          .map(ManagedSecretKeyStatus::key).findFirst().orElseThrow();

      Assertions.assertEquals(KmsTestSupport.MAC_FAMILY, header.getStringReq(KmsMacService.PARAM_FAMILY));
      Assertions.assertEquals(current.keyId(), header.getStringReq(KmsMacService.PARAM_KEY_ID));
      Assertions.assertEquals(current.algorithm(), header.getStringReq(KmsMacService.PARAM_ALGORITHM));
      Assertions.assertEquals(current.keySize(), header.getInt(KmsMacService.PARAM_KEY_SIZE));

      Assertions.assertTrue(service.verify(KmsTestSupport.MAC_FAMILY, message, signature));
    } finally {
      manager.destroy();
    }
  }

  @Test
  public void sign_usesDetachedJwsStyleSigningInput() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new MemSecretKeyRepository(clock);
    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.macConfig(1)), MemoryKeyProtection.NONE,
        null, clock);
    var service = new TestKmsMacService(manager);

    try {
      var message = "detached-payload".getBytes(StandardCharsets.UTF_8);
      var signature = service.sign(KmsTestSupport.MAC_FAMILY, message);
      var parts = signatureParts(signature);
      var header = decodeHeader(parts[0]);
      var keyId = header.getStringReq(KmsMacService.PARAM_KEY_ID);

      var base64Message = ENCODER.encode(message);
      var signingInput = (parts[0] + "." + base64Message).getBytes(StandardCharsets.US_ASCII);

      byte[] expectedMac = manager.withKey(KmsTestSupport.MAC_FAMILY, keyId, (metadata, key) -> {
        var mac = Mac.getInstance(metadata.algorithm());
        mac.init(key);
        return mac.doFinal(signingInput);
      });

      Assertions.assertArrayEquals(expectedMac, ENCODER.decode(parts[1]));
    } finally {
      manager.destroy();
    }
  }

  @Test
  public void verify_modifiedMessage_returnsFalse() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var manager = new DefaultSecretKeyManager(new MemSecretKeyRepository(clock), List.of(KmsTestSupport.macConfig(1)),
        MemoryKeyProtection.NONE, null, clock);
    var service = new TestKmsMacService(manager);

    try {
      var message = "original".getBytes(StandardCharsets.UTF_8);
      var signature = service.sign(KmsTestSupport.MAC_FAMILY, message);

      Assertions.assertFalse(
          service.verify(KmsTestSupport.MAC_FAMILY, "modified".getBytes(StandardCharsets.UTF_8), signature));
    } finally {
      manager.destroy();
    }
  }

  @Test
  public void verify_modifiedAuthenticatedHeader_returnsFalse() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var manager = new DefaultSecretKeyManager(new MemSecretKeyRepository(clock), List.of(KmsTestSupport.macConfig(1)),
        MemoryKeyProtection.NONE, null, clock);
    var service = new TestKmsMacService(manager);

    try {
      var message = "header-protected".getBytes(StandardCharsets.UTF_8);
      var signature = service.sign(KmsTestSupport.MAC_FAMILY, message);
      var tampered = mutateHeader(signature, header -> header.set(KmsMacService.PARAM_ALGORITHM, "HmacSHA512"));

      Assertions.assertFalse(service.verify(KmsTestSupport.MAC_FAMILY, message, tampered));
    } finally {
      manager.destroy();
    }
  }

  @Test
  public void verify_modifiedKeyIdToAnotherExistingKey_returnsFalse() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var manager = new DefaultSecretKeyManager(new MemSecretKeyRepository(clock), List.of(KmsTestSupport.macConfig(2)),
        MemoryKeyProtection.NONE, null, clock);
    var service = new TestKmsMacService(manager);

    try {
      var message = "kid-protected".getBytes(StandardCharsets.UTF_8);
      var signature = service.sign(KmsTestSupport.MAC_FAMILY, message);
      var parts = signatureParts(signature);
      var originalHeader = decodeHeader(parts[0]);
      var originalKeyId = originalHeader.getStringReq(KmsMacService.PARAM_KEY_ID);

      var otherKeyId = manager.getKeys(KmsTestSupport.MAC_FAMILY).stream().map(v -> v.key().keyId())
          .filter(id -> !id.equals(originalKeyId)).findFirst().orElseThrow();

      var tampered = mutateHeader(signature, header -> header.set(KmsMacService.PARAM_KEY_ID, otherKeyId));

      Assertions.assertFalse(service.verify(KmsTestSupport.MAC_FAMILY, message, tampered));
    } finally {
      manager.destroy();
    }
  }

  @Test
  public void verify_modifiedMac_returnsFalse() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var manager = new DefaultSecretKeyManager(new MemSecretKeyRepository(clock), List.of(KmsTestSupport.macConfig(1)),
        MemoryKeyProtection.NONE, null, clock);
    var service = new TestKmsMacService(manager);

    try {
      var message = "mac-protected".getBytes(StandardCharsets.UTF_8);
      var signature = service.sign(KmsTestSupport.MAC_FAMILY, message);
      var parts = signatureParts(signature);
      var mac = ENCODER.decode(parts[1]);
      mac[0] ^= (byte) 0x01;

      var tampered = parts[0] + "." + ENCODER.encode(mac);

      Assertions.assertFalse(service.verify(KmsTestSupport.MAC_FAMILY, message, tampered));
    } finally {
      manager.destroy();
    }
  }

  @Test
  public void verify_wrongExpectedFamily_returnsFalse() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var manager = new DefaultSecretKeyManager(new MemSecretKeyRepository(clock), List.of(KmsTestSupport.macConfig(1)),
        MemoryKeyProtection.NONE, null, clock);
    var service = new TestKmsMacService(manager);

    try {
      var message = "family-bound".getBytes(StandardCharsets.UTF_8);
      var signature = service.sign(KmsTestSupport.MAC_FAMILY, message);

      Assertions.assertFalse(service.verify("other-family", message, signature));
    } finally {
      manager.destroy();
    }
  }

  @Test
  public void verify_rotatedLegacyKey_remainsUsableDuringRetentionWindow() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new MemSecretKeyRepository(clock);
    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.macConfig(1)), MemoryKeyProtection.NONE,
        null, clock);
    var service = new TestKmsMacService(manager);

    try {
      var message = "legacy-verification".getBytes(StandardCharsets.UTF_8);
      var signature = service.sign(KmsTestSupport.MAC_FAMILY, message);
      var originalKeyId = decodeHeader(signatureParts(signature)[0]).getStringReq(KmsMacService.PARAM_KEY_ID);

      manager.rotate(KmsTestSupport.MAC_FAMILY);

      var status = manager.getKeys(KmsTestSupport.MAC_FAMILY).stream()
          .filter(v -> v.key().keyId().equals(originalKeyId)).findFirst().orElseThrow();

      Assertions.assertEquals(KeyStatus.LEGACY, status.status());
      Assertions.assertTrue(service.verify(KmsTestSupport.MAC_FAMILY, message, signature));
    } finally {
      manager.destroy();
    }
  }

  @Test
  public void verify_keyAtRetainUntil_returnsFalse() throws Exception {
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = new MemSecretKeyRepository(clock);
    var manager = new DefaultSecretKeyManager(repo, List.of(KmsTestSupport.macConfig(1)), MemoryKeyProtection.NONE,
        null, clock);
    var service = new TestKmsMacService(manager);

    try {
      var message = "retention-boundary".getBytes(StandardCharsets.UTF_8);
      var signature = service.sign(KmsTestSupport.MAC_FAMILY, message);

      clock.advance(KmsTestSupport.TTL.plus(KmsTestSupport.RETAIN_TTL));

      Assertions.assertFalse(service.verify(KmsTestSupport.MAC_FAMILY, message, signature));

    } finally {
      manager.destroy();
    }
  }

  @Test
  public void verify_malformedSignature_returnsFalse() throws Exception {
    var manager = new DefaultSecretKeyManager(new MemSecretKeyRepository(new KmsTestSupport.MutableClock(T0)),
        List.of(KmsTestSupport.macConfig(1)), MemoryKeyProtection.NONE, null, new KmsTestSupport.MutableClock(T0));
    var service = new TestKmsMacService(manager);

    try {
      var message = "message".getBytes(StandardCharsets.UTF_8);

      Assertions.assertFalse(service.verify(KmsTestSupport.MAC_FAMILY, message, "not-a-signature"));
      Assertions.assertFalse(service.verify(KmsTestSupport.MAC_FAMILY, message, "a.b.c"));
      Assertions.assertFalse(service.verify(KmsTestSupport.MAC_FAMILY, message, "."));
    } finally {
      manager.destroy();
    }
  }

  private static String[] signatureParts(String signature) {
    var parts = signature.split("\\.", -1);
    Assertions.assertEquals(2, parts.length);
    Assertions.assertFalse(parts[0].isEmpty());
    Assertions.assertFalse(parts[1].isEmpty());
    return parts;
  }

  private static ValueMap decodeHeader(String base64Header) throws Exception {
    var json = JoseGson.newJsonProcessor();
    return json.read(ENCODER.decodeToStringUtf8(base64Header), ValueMap.class);
  }

  private static String mutateHeader(String signature, HeaderMutation mutation) throws Exception {
    var parts = signatureParts(signature);
    var json = JoseGson.newJsonProcessor();
    var header = json.read(ENCODER.decodeToStringUtf8(parts[0]), ValueMap.class);

    mutation.apply(header);

    var modifiedHeader = ENCODER.encode(json.toByteArray(header));
    return modifiedHeader + "." + parts[1];
  }

  @FunctionalInterface
  private interface HeaderMutation {
    void apply(ValueMap header) throws Exception;
  }

  private static final class TestKmsMacService extends KmsMacService {
    private final SecretKeyManager secretKeyManager;
    private final JsonProcessor jsonProcessor = JoseGson.newJsonProcessor();

    TestKmsMacService(SecretKeyManager secretKeyManager) {
      this.secretKeyManager = secretKeyManager;
    }

    @Override
    protected JsonProcessor getJsonProcessor() {
      return jsonProcessor;
    }

    @Override
    protected SecretKeyManager getSecretKeyManager() {
      return secretKeyManager;
    }
  }
}
