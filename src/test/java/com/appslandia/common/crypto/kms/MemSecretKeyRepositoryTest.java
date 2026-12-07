// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto.kms;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.appslandia.common.crypto.DSecretKeySpec;

/**
 *
 * @author Loc Ha
 *
 */
public class MemSecretKeyRepositoryTest {

  private static final Instant NOW = Instant.parse("2026-11-12T00:00:00Z");

  private static MemSecretKeyRepository repository() {
    return new MemSecretKeyRepository(Clock.fixed(NOW, ZoneOffset.UTC));
  }

  private static StoredSecretKey key(String family, long sequence, String keyId, Instant retainUntil) {
    var metadata = new ManagedSecretKey(family, KeyPurpose.MAC, sequence, keyId, "HmacSHA256", 32,
        Instant.parse("2020-01-01T00:00:00Z"), Instant.parse("2030-01-01T00:00:00Z"), retainUntil);
    return new StoredSecretKey(metadata, new DSecretKeySpec(new byte[32], metadata.algorithm()));
  }

  private static void destroySnapshot(SecretKeyRepository.RepositorySnapshot snapshot) {
    snapshot.keys().forEach(StoredSecretKey::destroy);
  }

  @Test
  public void usesBaseValidationWithoutRequiringRepositoryPassword() throws Exception {
    var repository = repository();
    try {
      Assertions.assertTrue(repository instanceof SecretKeyRepositoryBase);
      Assertions.assertThrows(IllegalStateException.class, repository::getRepositoryPassword);
      var snapshot = repository.loadSnapshot();
      destroySnapshot(snapshot);
      Assertions.assertTrue(snapshot.keys().isEmpty());
    } finally {
      repository.destroy();
    }
  }

  @Test
  public void retainsIndependentKeyCopiesAfterCallerAndSnapshotDestruction() throws Exception {
    var repository = repository();
    var source = key("mac", 1, "k1", Instant.MAX);
    try {
      repository.persistNewKeys("mac", KeyPurpose.MAC, List.of(source), 1, 0);
      source.destroy();
      var firstSnapshot = repository.loadSnapshot();
      firstSnapshot.keys().get(0).destroy();
      var secondSnapshot = repository.loadSnapshot();
      try {
        Assertions.assertEquals(1, secondSnapshot.keys().size());
        Assertions.assertEquals(32, secondSnapshot.keys().get(0).secretKey().getEncoded().length);
      } finally {
        destroySnapshot(secondSnapshot);
      }
    } finally {
      source.destroy();
      repository.destroy();
    }
  }

  @Test
  public void sequenceRemainsMonotonicAfterRemovingAllKeys() throws Exception {
    var repository = repository();
    var first = key("mac", 1, "k1", Instant.MAX);
    var second = key("mac", 2, "k2", Instant.MAX);
    try {
      repository.persistNewKeys("mac", KeyPurpose.MAC, List.of(first), 1, 0);
      repository.removeKeys("mac", List.of("k1"));
      repository.persistNewKeys("mac", KeyPurpose.MAC, List.of(second), 2, 1);
      var snapshot = repository.loadSnapshot();
      try {
        Assertions.assertEquals(1, snapshot.keys().size());
        Assertions.assertEquals("k2", snapshot.keys().get(0).metadata().keyId());
        Assertions.assertEquals(2, snapshot.familyMetadata().get("mac").lastIssuedSequence());
      } finally {
        destroySnapshot(snapshot);
      }
    } finally {
      first.destroy();
      second.destroy();
      repository.destroy();
    }
  }

  @Test
  public void startsEmptyAndCreatesFamilyOnFirstPersistence() throws Exception {
    var repository = repository();
    try {
      var empty = repository.loadSnapshot();
      Assertions.assertTrue(empty.keys().isEmpty());
      Assertions.assertTrue(empty.familyMetadata().isEmpty());

      var original = key("mac", 1, "k1", Instant.MAX);
      try {
        repository.persistNewKeys("mac", KeyPurpose.MAC, List.of(original), 1, 0);
      } finally {
        original.destroy();
      }
      var snapshot = repository.loadSnapshot();
      try {
        Assertions.assertEquals(1, snapshot.keys().size());
        Assertions.assertEquals("k1", snapshot.keys().get(0).metadata().keyId());
        Assertions.assertEquals(32, snapshot.keys().get(0).secretKey().getEncoded().length);
        Assertions.assertEquals(1, snapshot.familyMetadata().get("mac").lastIssuedSequence());
      } finally {
        destroySnapshot(snapshot);
      }
    } finally {
      repository.destroy();
    }
  }

  @Test
  public void supportsManagerPersistenceMetadataAndRemoval() throws Exception {
    var repository = repository();
    try {
      var first = key("mac", 1, "k1", Instant.MAX);
      var second = key("mac", 2, "k2", Instant.MAX);
      try {
        repository.persistNewKeys("mac", KeyPurpose.MAC, List.of(first, second), 2, 0);
      } finally {
        first.destroy();
        second.destroy();
      }

      repository.persistFamilyMetadata("mac", KeyPurpose.MAC, 2, 1);
      var snapshot = repository.loadSnapshot();
      try {
        Assertions.assertEquals(2, snapshot.keys().size());
        Assertions.assertEquals(2, snapshot.familyMetadata().get("mac").lastIssuedSequence());
        Assertions.assertEquals(1, snapshot.familyMetadata().get("mac").legacyThroughSequence());
      } finally {
        destroySnapshot(snapshot);
      }

      repository.removeKeys("mac", List.of("k1"));
      snapshot = repository.loadSnapshot();
      try {
        Assertions.assertEquals(1, snapshot.keys().size());
        Assertions.assertEquals("k2", snapshot.keys().get(0).metadata().keyId());
        Assertions.assertEquals(2, snapshot.familyMetadata().get("mac").lastIssuedSequence());
      } finally {
        destroySnapshot(snapshot);
      }
    } finally {
      repository.destroy();
    }
  }

  @Test
  public void expiredPersistedKeysAreRemovedButMetadataIsPreserved() throws Exception {
    var repository = repository();
    var expired = new ManagedSecretKey("mac", KeyPurpose.MAC, 1, "expired", "HmacSHA256", 32,
        Instant.parse("2020-01-01T00:00:00Z"), Instant.parse("2020-02-01T00:00:00Z"),
        Instant.parse("2021-01-01T00:00:00Z"));
    var source = new StoredSecretKey(expired, new DSecretKeySpec(new byte[32], expired.algorithm()));
    try {
      repository.persistNewKeys("mac", KeyPurpose.MAC, List.of(source), 1, 0);
      source.destroy();
      var snapshot = repository.loadSnapshot();
      Assertions.assertTrue(snapshot.keys().isEmpty());
      Assertions.assertEquals(1, snapshot.familyMetadata().get("mac").lastIssuedSequence());
    } finally {
      source.destroy();
      repository.destroy();
    }
  }

  @Test
  public void rejectsDuplicateIdsAcrossAutomaticallyCreatedFamilies() throws Exception {
    var repository = repository();
    var a = key("first", 1, "shared", Instant.MAX);
    var b = key("second", 1, "shared", Instant.MAX);
    try {
      repository.persistNewKeys("first", KeyPurpose.MAC, List.of(a), 1, 0);
      Assertions.assertThrows(SecretKeyManagementException.class,
          () -> repository.persistNewKeys("second", KeyPurpose.MAC, List.of(b), 1, 0));
      Assertions.assertThrows(SecretKeyManagementException.class, repository::loadSnapshot);
    } finally {
      a.destroy();
      b.destroy();
      repository.destroy();
    }
  }

  @Test
  public void mutationFailureFailsClosed() throws Exception {
    var repository = repository();
    try {
      Assertions.assertThrows(SecretKeyManagementException.class,
          () -> repository.persistFamilyMetadata("mac", KeyPurpose.MAC, 1, 0));
      Assertions.assertThrows(SecretKeyManagementException.class, repository::loadSnapshot);
    } finally {
      repository.destroy();
    }
  }

  @Test
  public void destroyIsIdempotentAndDisablesAccess() throws Exception {
    var repository = repository();
    destroySnapshot(repository.loadSnapshot());
    repository.destroy();
    repository.destroy();
    Assertions.assertThrows(SecretKeyManagementException.class, repository::loadSnapshot);
    Assertions.assertThrows(SecretKeyManagementException.class, repository::checkUsable);
  }
}
