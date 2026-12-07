// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto.kms;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.List;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.appslandia.common.base.InitializingException;
import com.appslandia.common.crypto.DSecretKeySpec;
import com.appslandia.common.crypto.PasswordProvider;

/**
 *
 * @author Loc Ha
 *
 */
public class DefaultSecretKeyRepositoryTest {

  private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");
  private static final char[] PASSWORD = "test-password-123".toCharArray();

  @TempDir
  Path tempDir;

  @Test
  public void loadSnapshot_firstUse_createsPrimaryAndBackup() {
    var path = path("keys.p12");
    var repo = repo(path, PASSWORD, new KmsTestSupport.MutableClock(T0));

    var snapshot = repo.loadSnapshot();

    Assertions.assertTrue(Files.isRegularFile(path));
    Assertions.assertTrue(Files.isRegularFile(backup(path)));
    Assertions.assertTrue(snapshot.keys().isEmpty());
    Assertions.assertTrue(snapshot.familyMetadata().isEmpty());
  }

  @Test
  public void loadSnapshot_afterRestart_restoresKeysAndFamilyMetadata() {
    var path = path("keys.p12");
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo1 = repo(path, PASSWORD, clock);
    persist(repo1, KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 1, 0, KmsTestSupport.stored(KmsTestSupport.FAMILY,
        KeyPurpose.ENCRYPTION, 1, "k1", KmsTestSupport.AES_128, T0, T0.plus(KmsTestSupport.TTL), (byte) 7));

    var repo2 = repo(path, PASSWORD, clock);
    var snapshot = repo2.loadSnapshot();

    Assertions.assertEquals(1, snapshot.keys().size());
    Assertions.assertEquals(KeyPurpose.ENCRYPTION, snapshot.keys().get(0).metadata().purpose());
    Assertions.assertEquals(1, snapshot.familyMetadata().get(KmsTestSupport.FAMILY).lastIssuedSequence());
    Assertions.assertEquals(0, snapshot.familyMetadata().get(KmsTestSupport.FAMILY).legacyThroughSequence());
    Assertions.assertEquals(KeyPurpose.ENCRYPTION, snapshot.familyMetadata().get(KmsTestSupport.FAMILY).purpose());
    destroy(snapshot.keys());
  }

  @Test
  public void loadSnapshot_removalEligibleKeys_removesKeysButPreservesMetadata() {
    var path = path("keys.p12");
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo1 = repo(path, PASSWORD, clock);
    persist(repo1, KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 1, 0, KmsTestSupport.stored(KmsTestSupport.FAMILY,
        KeyPurpose.ENCRYPTION, 1, "k1", KmsTestSupport.AES_128, T0, T0.plus(Duration.ofMinutes(5)), (byte) 1));

    clock.advance(Duration.ofMinutes(5));
    var repo2 = repo(path, PASSWORD, clock);
    var snapshot = repo2.loadSnapshot();

    Assertions.assertTrue(snapshot.keys().isEmpty());
    var meta = snapshot.familyMetadata().get(KmsTestSupport.FAMILY);
    Assertions.assertNotNull(meta);
    Assertions.assertEquals(1, meta.lastIssuedSequence());
    Assertions.assertEquals(0, meta.legacyThroughSequence());

    // Sequence 1 must remain consumed even though its key material was deleted.
    persist(repo2, KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 2, 0,
        KmsTestSupport.stored(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 2, "k2", KmsTestSupport.AES_128,
            clock.instant(), clock.instant().plus(KmsTestSupport.TTL), (byte) 2));
    var after = repo(path, PASSWORD, clock).loadSnapshot();
    Assertions.assertEquals(List.of(2L), after.keys().stream().map(k -> k.metadata().sequence()).toList());
    Assertions.assertEquals(2, after.familyMetadata().get(KmsTestSupport.FAMILY).lastIssuedSequence());
    destroy(after.keys());
  }

  @Test
  public void loadSnapshot_inactiveButRetainedKey_keepsKeyUntilRetainUntil() {
    var path = path("keys.p12");
    var clock = new KmsTestSupport.MutableClock(T0);
    var activeUntil = T0.plus(Duration.ofMinutes(5));
    var retainUntil = T0.plus(Duration.ofMinutes(10));
    var repo1 = repo(path, PASSWORD, clock);

    persist(repo1, KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 1, 0, KmsTestSupport.stored(KmsTestSupport.FAMILY,
        KeyPurpose.ENCRYPTION, 1, "k1", KmsTestSupport.AES_128, T0, activeUntil, retainUntil, (byte) 1));

    clock.advance(Duration.ofMinutes(5));
    var retained = repo(path, PASSWORD, clock).loadSnapshot();
    Assertions.assertEquals(1, retained.keys().size());
    Assertions.assertFalse(retained.keys().get(0).metadata().isActive(clock.instant()));
    Assertions.assertTrue(retained.keys().get(0).metadata().isRetained(clock.instant()));
    destroy(retained.keys());

    clock.advance(Duration.ofMinutes(5));
    var removed = repo(path, PASSWORD, clock).loadSnapshot();
    Assertions.assertTrue(removed.keys().isEmpty());
    Assertions.assertEquals(1, removed.familyMetadata().get(KmsTestSupport.FAMILY).lastIssuedSequence());
  }

  @Test
  public void removeKeys_existingKey_preservesSequenceAndLegacyMetadata() {
    var path = path("keys.p12");
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = repo(path, PASSWORD, clock);
    persist(repo, KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 1, 0, KmsTestSupport.stored(KmsTestSupport.FAMILY,
        KeyPurpose.ENCRYPTION, 1, "k1", KmsTestSupport.AES_128, T0, T0.plus(KmsTestSupport.TTL), (byte) 1));
    repo.persistFamilyMetadata(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 1, 1);

    repo.removeKeys(KmsTestSupport.FAMILY, List.of("k1"));
    var snapshot = repo(path, PASSWORD, clock).loadSnapshot();

    Assertions.assertTrue(snapshot.keys().isEmpty());
    Assertions.assertEquals(1, snapshot.familyMetadata().get(KmsTestSupport.FAMILY).lastIssuedSequence());
    Assertions.assertEquals(1, snapshot.familyMetadata().get(KmsTestSupport.FAMILY).legacyThroughSequence());
  }

  @Test
  public void initialize_missingPrimary_restoresFromValidBackup() throws Exception {
    var path = path("keys.p12");
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo1 = repo(path, PASSWORD, clock);
    persist(repo1, KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 1, 0, KmsTestSupport.stored(KmsTestSupport.FAMILY,
        KeyPurpose.ENCRYPTION, 1, "k1", KmsTestSupport.AES_128, T0, T0.plus(KmsTestSupport.TTL), (byte) 1));

    Files.delete(path);
    Assertions.assertFalse(Files.exists(path));

    var snapshot = repo(path, PASSWORD, clock).loadSnapshot();
    Assertions.assertEquals(1, snapshot.keys().size());
    Assertions.assertTrue(Files.isRegularFile(path));
    destroy(snapshot.keys());
  }

  @Test
  public void initialize_missingBackup_rebuildsFromValidPrimary() throws Exception {
    var path = path("keys.p12");
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo1 = repo(path, PASSWORD, clock);
    persist(repo1, KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 1, 0, KmsTestSupport.stored(KmsTestSupport.FAMILY,
        KeyPurpose.ENCRYPTION, 1, "k1", KmsTestSupport.AES_128, T0, T0.plus(KmsTestSupport.TTL), (byte) 1));

    Files.delete(backup(path));
    Assertions.assertFalse(Files.exists(backup(path)));

    var snapshot = repo(path, PASSWORD, clock).loadSnapshot();
    Assertions.assertEquals(1, snapshot.keys().size());
    Assertions.assertTrue(Files.isRegularFile(backup(path)));
    destroy(snapshot.keys());
  }

  @Test
  public void initialize_newerBackup_restoresOlderPrimary() throws Exception {
    var path = path("keys.p12");
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = repo(path, PASSWORD, clock);
    persist(repo, KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 1, 0, KmsTestSupport.stored(KmsTestSupport.FAMILY,
        KeyPurpose.ENCRYPTION, 1, "k1", KmsTestSupport.AES_128, T0, T0.plus(KmsTestSupport.TTL), (byte) 1));

    var state1Primary = tempDir.resolve("state1-primary.p12");
    Files.copy(path, state1Primary);

    persist(repo, KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 2, 0,
        KmsTestSupport.stored(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 2, "k2", KmsTestSupport.AES_128,
            T0.plusSeconds(1), T0.plus(KmsTestSupport.TTL), (byte) 2));
    var state2BackupBytes = Files.readAllBytes(backup(path));

    Files.copy(state1Primary, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);

    var snapshot = repo(path, PASSWORD, clock).loadSnapshot();
    Assertions.assertEquals(List.of(1L, 2L),
        snapshot.keys().stream().map(k -> k.metadata().sequence()).sorted().toList());
    Assertions.assertArrayEquals(state2BackupBytes, Files.readAllBytes(path));
    destroy(snapshot.keys());
  }

  @Test
  public void initialize_newerPrimary_refreshesOlderBackup() throws Exception {
    var path = path("keys.p12");
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = repo(path, PASSWORD, clock);
    persist(repo, KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 1, 0, KmsTestSupport.stored(KmsTestSupport.FAMILY,
        KeyPurpose.ENCRYPTION, 1, "k1", KmsTestSupport.AES_128, T0, T0.plus(KmsTestSupport.TTL), (byte) 1));

    var state1Backup = tempDir.resolve("state1-backup.p12");
    Files.copy(backup(path), state1Backup);

    persist(repo, KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 2, 0,
        KmsTestSupport.stored(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 2, "k2", KmsTestSupport.AES_128,
            T0.plusSeconds(1), T0.plus(KmsTestSupport.TTL), (byte) 2));
    var state2PrimaryBytes = Files.readAllBytes(path);

    Files.copy(state1Backup, backup(path), java.nio.file.StandardCopyOption.REPLACE_EXISTING);

    var snapshot = repo(path, PASSWORD, clock).loadSnapshot();
    Assertions.assertEquals(2, snapshot.keys().size());
    Assertions.assertArrayEquals(state2PrimaryBytes, Files.readAllBytes(backup(path)));
    destroy(snapshot.keys());
  }

  @Test
  public void initialize_equalMonotonicStateWithDifferentContents_failsAsDivergence() throws Exception {
    var path = path("keys.p12");
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = repo(path, PASSWORD, clock);
    persist(repo, KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 1, 0, KmsTestSupport.stored(KmsTestSupport.FAMILY,
        KeyPurpose.ENCRYPTION, 1, "k1", KmsTestSupport.AES_128, T0, T0.plus(KmsTestSupport.TTL), (byte) 1));

    // Keep metadata equal while changing retained key material.
    mutateFirstManagedKeyBytes(backup(path), PASSWORD);

    var fresh = repo(path, PASSWORD, clock);
    var ex = Assertions.assertThrows(InitializingException.class, () -> fresh.loadSnapshot());
    assertCause(ex, SecretKeyManagementException.class);
  }

  @Test
  public void initialize_contradictoryFamilyProgress_failsAsDivergence() throws Exception {
    var path = path("keys.p12");
    var clock = new KmsTestSupport.MutableClock(T0);
    var baseRepo = repo(path, PASSWORD, clock);
    persist(baseRepo, "a", KeyPurpose.ENCRYPTION, 1, 0, KmsTestSupport.stored("a", KeyPurpose.ENCRYPTION, 1, "a1",
        KmsTestSupport.AES_128, T0, T0.plus(KmsTestSupport.TTL), (byte) 1));
    persist(baseRepo, "b", KeyPurpose.ENCRYPTION, 1, 0, KmsTestSupport.stored("b", KeyPurpose.ENCRYPTION, 1, "b1",
        KmsTestSupport.AES_128, T0, T0.plus(KmsTestSupport.TTL), (byte) 2));

    var basePrimary = tempDir.resolve("base-primary.p12");
    var baseBackup = tempDir.resolve("base-backup.p12");
    Files.copy(path, basePrimary);
    Files.copy(backup(path), baseBackup);

    // Branch A: family a advances, family b stays at 1.
    persist(baseRepo, "a", KeyPurpose.ENCRYPTION, 2, 0, KmsTestSupport.stored("a", KeyPurpose.ENCRYPTION, 2, "a2",
        KmsTestSupport.AES_128, T0.plusSeconds(1), T0.plus(KmsTestSupport.TTL), (byte) 3));
    var branchA = tempDir.resolve("branch-a.p12");
    Files.copy(path, branchA);

    // Restore base and create branch B independently.
    Files.copy(basePrimary, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    Files.copy(baseBackup, backup(path), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    var branchRepo = repo(path, PASSWORD, clock);
    persist(branchRepo, "b", KeyPurpose.ENCRYPTION, 2, 0, KmsTestSupport.stored("b", KeyPurpose.ENCRYPTION, 2, "b2",
        KmsTestSupport.AES_128, T0.plusSeconds(1), T0.plus(KmsTestSupport.TTL), (byte) 4));
    var branchB = tempDir.resolve("branch-b.p12");
    Files.copy(path, branchB);

    // Primary and backup now advance different families.
    Files.copy(branchA, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    Files.copy(branchB, backup(path), java.nio.file.StandardCopyOption.REPLACE_EXISTING);

    var ex = Assertions.assertThrows(InitializingException.class, () -> repo(path, PASSWORD, clock).loadSnapshot());
    assertCause(ex, SecretKeyManagementException.class);
  }

  @Test
  public void initialize_wrongPasswordForBothCopies_failsWithoutReplacingFiles() throws Exception {
    var path = path("keys.p12");
    var clock = new KmsTestSupport.MutableClock(T0);
    var good = repo(path, PASSWORD, clock);
    persist(good, KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 1, 0, KmsTestSupport.stored(KmsTestSupport.FAMILY,
        KeyPurpose.ENCRYPTION, 1, "k1", KmsTestSupport.AES_128, T0, T0.plus(KmsTestSupport.TTL), (byte) 1));

    var primaryHash = sha256(path);
    var backupHash = sha256(backup(path));

    var wrong = repo(path, "wrong-password".toCharArray(), clock);
    Assertions.assertThrows(RuntimeException.class, () -> wrong.loadSnapshot());

    Assertions.assertArrayEquals(primaryHash, sha256(path));
    Assertions.assertArrayEquals(backupHash, sha256(backup(path)));
  }

  @Test
  public void persistNewKeys_changedPurpose_isRejected() {
    var path = path("keys.p12");
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo = repo(path, PASSWORD, clock);
    persist(repo, KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 1, 0, KmsTestSupport.stored(KmsTestSupport.FAMILY,
        KeyPurpose.ENCRYPTION, 1, "k1", KmsTestSupport.AES_128, T0, T0.plus(KmsTestSupport.TTL), (byte) 1));

    var k2 = KmsTestSupport.stored(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 2, "k2", KmsTestSupport.AES_128,
        T0.plusSeconds(1), T0.plus(KmsTestSupport.TTL), (byte) 2);
    try {
      Assertions.assertThrows(SecretKeyManagementException.class,
          () -> repo.persistNewKeys(KmsTestSupport.FAMILY, KeyPurpose.MAC, List.of(k2), 2, 0));
    } finally {
      k2.destroy();
    }
  }

  @Test
  public void persistNewKeys_keyPurposeMismatch_isRejected() {
    var repo = repo(path("keys.p12"), PASSWORD, new KmsTestSupport.MutableClock(T0));
    var key = KmsTestSupport.stored(KmsTestSupport.FAMILY, KeyPurpose.MAC, 1, "k1", KmsTestSupport.AES_128, T0,
        T0.plus(KmsTestSupport.TTL), (byte) 1);
    try {
      Assertions.assertThrows(SecretKeyManagementException.class,
          () -> repo.persistNewKeys(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, List.of(key), 1, 0));
    } finally {
      key.destroy();
    }
  }

  @Test
  public void persistNewKeys_nonSequentialBatch_isRejected() {
    var repo = repo(path("keys.p12"), PASSWORD, new KmsTestSupport.MutableClock(T0));
    var k2 = KmsTestSupport.stored(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 2, "k2", KmsTestSupport.AES_128, T0,
        T0.plus(KmsTestSupport.TTL), (byte) 2);
    try {
      Assertions.assertThrows(SecretKeyManagementException.class,
          () -> repo.persistNewKeys(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, List.of(k2), 2, 0));
    } finally {
      k2.destroy();
    }
  }

  @Test
  public void persistNewKeys_duplicateKeyIds_isRejected() {
    var repo = repo(path("keys.p12"), PASSWORD, new KmsTestSupport.MutableClock(T0));
    var k1 = KmsTestSupport.stored(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 1, "same", KmsTestSupport.AES_128, T0,
        T0.plus(KmsTestSupport.TTL), (byte) 1);
    var k2 = KmsTestSupport.stored(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 2, "same", KmsTestSupport.AES_128, T0,
        T0.plus(KmsTestSupport.TTL), (byte) 2);
    try {
      Assertions.assertThrows(SecretKeyManagementException.class,
          () -> repo.persistNewKeys(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, List.of(k1, k2), 2, 0));
    } finally {
      k1.destroy();
      k2.destroy();
    }
  }

  @Test
  public void persistNewKeys_duplicateSequences_isRejected() {
    var repo = repo(path("keys.p12"), PASSWORD, new KmsTestSupport.MutableClock(T0));
    var k1 = KmsTestSupport.stored(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 1, "k1", KmsTestSupport.AES_128, T0,
        T0.plus(KmsTestSupport.TTL), (byte) 1);
    var duplicate = KmsTestSupport.stored(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 1, "k2", KmsTestSupport.AES_128,
        T0, T0.plus(KmsTestSupport.TTL), (byte) 2);
    try {
      Assertions.assertThrows(SecretKeyManagementException.class,
          () -> repo.persistNewKeys(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, List.of(k1, duplicate), 1, 0));
    } finally {
      k1.destroy();
      duplicate.destroy();
    }
  }

  @Test
  public void persistNewKeys_inconsistentKeySpecs_isRejected() {
    var repo = repo(path("keys.p12"), PASSWORD, new KmsTestSupport.MutableClock(T0));
    var k1 = KmsTestSupport.stored(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 1, "k1", KmsTestSupport.AES_128, T0,
        T0.plus(KmsTestSupport.TTL), (byte) 1);
    var k2 = KmsTestSupport.stored(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 2, "k2", KmsTestSupport.AES_256, T0,
        T0.plus(KmsTestSupport.TTL), (byte) 2);
    try {
      Assertions.assertThrows(SecretKeyManagementException.class,
          () -> repo.persistNewKeys(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, List.of(k1, k2), 2, 0));
    } finally {
      k1.destroy();
      k2.destroy();
    }
  }

  @Test
  public void persistNewKeys_keyMaterialLengthMismatch_isRejected() {
    var repo = repo(path("keys.p12"), PASSWORD, new KmsTestSupport.MutableClock(T0));
    var metadata = new ManagedSecretKey(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 1, "k1", "AES", 16, T0,
        T0.plus(KmsTestSupport.TTL), T0.plus(KmsTestSupport.TTL).plus(KmsTestSupport.RETAIN_TTL));
    var bytes = new byte[32];
    var bad = new StoredSecretKey(metadata, new DSecretKeySpec(bytes, "AES"));
    try {
      Assertions.assertThrows(SecretKeyManagementException.class,
          () -> repo.persistNewKeys(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, List.of(bad), 1, 0));
    } finally {
      Arrays.fill(bytes, (byte) 0);
      bad.destroy();
    }
  }

  @Test
  public void persistNewKeys_backwardLegacyBoundary_isRejected() {
    var repo = repo(path("keys.p12"), PASSWORD, new KmsTestSupport.MutableClock(T0));
    persist(repo, KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 1, 0, KmsTestSupport.stored(KmsTestSupport.FAMILY,
        KeyPurpose.ENCRYPTION, 1, "k1", KmsTestSupport.AES_128, T0, T0.plus(KmsTestSupport.TTL), (byte) 1));
    repo.persistFamilyMetadata(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 1, 1);

    var k2 = KmsTestSupport.stored(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 2, "k2", KmsTestSupport.AES_128,
        T0.plusSeconds(1), T0.plus(KmsTestSupport.TTL), (byte) 2);
    try {
      Assertions.assertThrows(SecretKeyManagementException.class,
          () -> repo.persistNewKeys(KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, List.of(k2), 2, 0));
    } finally {
      k2.destroy();
    }
  }

  @Test
  public void removeKeys_incompleteRequestedSet_isRejected() {
    var repo = repo(path("keys.p12"), PASSWORD, new KmsTestSupport.MutableClock(T0));
    persist(repo, KmsTestSupport.FAMILY, KeyPurpose.ENCRYPTION, 1, 0, KmsTestSupport.stored(KmsTestSupport.FAMILY,
        KeyPurpose.ENCRYPTION, 1, "k1", KmsTestSupport.AES_128, T0, T0.plus(KmsTestSupport.TTL), (byte) 1));

    Assertions.assertThrows(SecretKeyManagementException.class,
        () -> repo.removeKeys(KmsTestSupport.FAMILY, List.of("k1", "missing")));
  }

  @Test
  public void initialize_repositoryPathIsDirectory_isRejected() throws Exception {
    var path = path("not-a-file.p12");
    Files.createDirectories(path);
    var repo = repo(path, PASSWORD, new KmsTestSupport.MutableClock(T0));

    Assertions.assertThrows(RuntimeException.class, () -> repo.loadSnapshot());
    Assertions.assertTrue(Files.isDirectory(path));
  }

  @Test
  public void initialize_repositoryPathIsSymbolicLink_isRejectedWhereSupported() throws Exception {
    var target = path("target.p12");
    Files.write(target, new byte[] { 1, 2, 3 });
    var link = path("link.p12");
    try {
      Files.createSymbolicLink(link, target.getFileName());
    } catch (UnsupportedOperationException | java.io.IOException | SecurityException ex) {
      Assumptions.abort("Symbolic links are not available in this test environment: " + ex);
    }

    Assertions.assertThrows(RuntimeException.class,
        () -> repo(link, PASSWORD, new KmsTestSupport.MutableClock(T0)).loadSnapshot());
  }

  @Test
  public void loadSnapshot_hmacSha256_preservesAlgorithmAndKeyMaterial() {
    var path = path("keys.p12");
    var clock = new KmsTestSupport.MutableClock(T0);
    var repo1 = repo(path, PASSWORD, clock);

    var original = KmsTestSupport.stored(KmsTestSupport.MAC_FAMILY, KeyPurpose.MAC, 1, "mac-1",
        KmsTestSupport.HMAC_SHA256, T0, T0.plus(KmsTestSupport.TTL), (byte) 7);
    var expected = original.secretKey().getEncoded();

    try {
      repo1.persistNewKeys(KmsTestSupport.MAC_FAMILY, KeyPurpose.MAC, List.of(original), 1, 0);
    } finally {
      original.destroy();
    }

    var repo2 = repo(path, PASSWORD, clock);
    var snapshot = repo2.loadSnapshot();

    try {
      Assertions.assertEquals(1, snapshot.keys().size());
      Assertions.assertEquals(KeyPurpose.MAC, snapshot.familyMetadata().get(KmsTestSupport.MAC_FAMILY).purpose());

      var restored = snapshot.keys().get(0);
      Assertions.assertEquals(KeyPurpose.MAC, restored.metadata().purpose());
      Assertions.assertEquals("HmacSHA256", restored.metadata().algorithm());
      Assertions.assertEquals(32, restored.metadata().keySize());
      Assertions.assertEquals("HmacSHA256", restored.secretKey().getAlgorithm());
      Assertions.assertArrayEquals(expected, restored.secretKey().getEncoded());
    } finally {
      Arrays.fill(expected, (byte) 0);
      destroy(snapshot.keys());
    }
  }

  private DefaultSecretKeyRepository repo(Path path, char[] password, KmsTestSupport.MutableClock clock) {
    PasswordProvider provider = () -> password.clone();
    return new DefaultSecretKeyRepository(path, provider, clock);
  }

  private Path path(String name) {
    return tempDir.resolve(name);
  }

  private static Path backup(Path primary) {
    return primary.resolveSibling(primary.getFileName() + ".bak");
  }

  private static void persist(DefaultSecretKeyRepository repo, String family, KeyPurpose purpose, long last,
      long legacy, StoredSecretKey... keys) {
    try {
      repo.persistNewKeys(family, purpose, List.of(keys), last, legacy);
    } finally {
      for (var key : keys) {
        key.destroy();
      }
    }
  }

  private static void destroy(List<StoredSecretKey> keys) {
    for (var key : keys) {
      key.destroy();
    }
  }

  private static <T extends Throwable> T assertCause(Throwable error, Class<T> expectedType) {
    var cause = error.getCause();
    while (cause != null) {
      if (expectedType.isInstance(cause)) {
        return expectedType.cast(cause);
      }
      cause = cause.getCause();
    }
    return Assertions.fail("Expected cause of type " + expectedType.getName() + " but none was found.");
  }

  private static byte[] sha256(Path path) throws Exception {
    return MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(path));
  }

  private static void mutateFirstManagedKeyBytes(Path file, char[] password) throws Exception {
    var ks = KeyStore.getInstance("PKCS12");
    try (InputStream in = Files.newInputStream(file)) {
      ks.load(in, password);
    }

    String keyAlias = null;
    Enumeration<String> aliases = ks.aliases();
    while (aliases.hasMoreElements()) {
      var alias = aliases.nextElement();
      if (alias.startsWith("skm2.")) {
        keyAlias = alias;
        break;
      }
    }
    Assertions.assertNotNull(keyAlias);

    var protection = new KeyStore.PasswordProtection(password);
    var oldEntry = (KeyStore.SecretKeyEntry) ks.getEntry(keyAlias, protection);
    Assertions.assertNotNull(oldEntry);
    SecretKey oldKey = oldEntry.getSecretKey();
    var bytes = oldKey.getEncoded();
    try {
      bytes[0] ^= (byte) 0x5a;
      var replacement = new javax.crypto.spec.SecretKeySpec(bytes, oldKey.getAlgorithm());
      ks.setEntry(keyAlias, new KeyStore.SecretKeyEntry(replacement), protection);
    } finally {
      Arrays.fill(bytes, (byte) 0);
    }

    try (OutputStream out = Files.newOutputStream(file)) {
      ks.store(out, password);
    }
  }
}
