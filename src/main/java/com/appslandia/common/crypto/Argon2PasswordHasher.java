// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import java.security.MessageDigest;
import java.util.Arrays;

import org.bouncycastle.crypto.generators.Argon2BytesGenerator;
import org.bouncycastle.crypto.params.Argon2Parameters;

import com.appslandia.common.base.BaseEncoder;
import com.appslandia.common.base.InitializingObject;
import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.ArrayUtils;
import com.appslandia.common.utils.Asserts;
import com.appslandia.common.utils.SecureRandoms;

/**
 *
 * @author Loc Ha
 *
 */
public class Argon2PasswordHasher extends InitializingObject implements PasswordHasher {
  static final BaseEncoder ENCODER = BaseEncoder.BASE64_URL_NP;
  static final int MAX_LENGTH_HASH = 1024;

  protected int version = Argon2Parameters.ARGON2_VERSION_13;
  protected Integer saltSize;
  protected Integer iterationCount;
  protected Integer memorySizeKb;
  protected Integer parallelism;
  protected Integer keySize;

  @Override
  protected void init() throws Exception {
    Asserts.isTrue(version == Argon2Parameters.ARGON2_VERSION_10 || version >= Argon2Parameters.ARGON2_VERSION_13,
        "Argon2 version is invalid.");

    Asserts.notNull(saltSize, "saltSize is required.");
    Asserts.notNull(iterationCount, "iterationCount is required.");
    Asserts.notNull(memorySizeKb, "memorySizeKb is required.");
    Asserts.notNull(parallelism, "parallelism is required.");
    Asserts.notNull(keySize, "keySize is required.");

    Asserts.isTrue(saltSize >= 16, "saltSize must be at least 16 bytes.");
    Asserts.isTrue(iterationCount > 0, "iterationCount must be greater than 0.");
    Asserts.isTrue(parallelism > 0, "parallelism must be greater than 0.");
    Asserts.isTrue(memorySizeKb >= 8L * parallelism, "memorySizeKb must be at least 8 times parallelism.");
    Asserts.isTrue(memorySizeKb % (4L * parallelism) == 0, "memorySizeKb must be divisible by 4 times parallelism.");
    Asserts.isTrue(keySize >= 16, "keySize must be at least 16 bytes.");
  }

  @Override
  public String hash(char[] password) throws CryptoException {
    initialize();

    Arguments.notNull(password, "password is required.");

    var salt = new byte[saltSize];
    SecureRandoms.nextBytes(salt);

    var derived = derive(password, salt);
    var hash = ArrayUtils.append(salt, derived);

    return ENCODER.encode(hash);
  }

  @Override
  public boolean verify(char[] password, String hash) throws CryptoException {
    initialize();

    Arguments.notNull(password, "password is required.");
    Arguments.notNull(hash, "hash is required.");

    if (hash.length() > MAX_LENGTH_HASH) {
      return false;
    }

    final byte[] hashBytes;
    try {
      hashBytes = ENCODER.decode(hash);
    } catch (IllegalArgumentException ex) {
      return false;
    }

    if (hashBytes.length != saltSize + keySize) {
      return false;
    }

    var salt = Arrays.copyOfRange(hashBytes, 0, saltSize);
    var inputDerived = Arrays.copyOfRange(hashBytes, saltSize, hashBytes.length);

    var derived = derive(password, salt);
    return MessageDigest.isEqual(inputDerived, derived);
  }

  private byte[] derive(char[] password, byte[] salt) {
    var pwd = password.clone();
    Argon2Parameters parameters = null;

    try {
      parameters = new Argon2Parameters.Builder(Argon2Parameters.ARGON2_id).withVersion(version).withSalt(salt)
          .withIterations(iterationCount).withMemoryAsKB(memorySizeKb).withParallelism(parallelism).build();

      var generator = new Argon2BytesGenerator();
      generator.init(parameters);

      var hash = new byte[keySize];
      generator.generateBytes(pwd, hash);
      return hash;

    } finally {
      CryptoUtils.clear(pwd);

      if (parameters != null) {
        parameters.clear();
      }
    }
  }

  public Argon2PasswordHasher setVersion(int version) {
    assertNotInitialized();
    this.version = version;
    return this;
  }

  public Argon2PasswordHasher setSaltSize(int saltSize) {
    assertNotInitialized();
    this.saltSize = saltSize;
    return this;
  }

  public Argon2PasswordHasher setIterationCount(int iterationCount) {
    assertNotInitialized();
    this.iterationCount = iterationCount;
    return this;
  }

  public Argon2PasswordHasher setMemorySizeKb(int memorySizeKb) {
    assertNotInitialized();
    this.memorySizeKb = memorySizeKb;
    return this;
  }

  public Argon2PasswordHasher setParallelism(int parallelism) {
    assertNotInitialized();
    this.parallelism = parallelism;
    return this;
  }

  public Argon2PasswordHasher setKeySize(int keySize) {
    assertNotInitialized();
    this.keySize = keySize;
    return this;
  }
}
