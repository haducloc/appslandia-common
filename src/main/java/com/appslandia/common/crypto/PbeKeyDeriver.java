// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import java.security.GeneralSecurityException;

import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import com.appslandia.common.base.InitializingObject;
import com.appslandia.common.base.Out;
import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.Asserts;
import com.appslandia.common.utils.STR;
import com.appslandia.common.utils.SecureRandoms;
import com.appslandia.common.utils.ValueUtils;

/**
 *
 * @author Loc Ha
 *
 */
public class PbeKeyDeriver extends InitializingObject {

  public static final String PARAM_KDF_ALGORITHM = "kdfAlgorithm";
  public static final String PARAM_KDF_PROVIDER = "kdfProvider";
  public static final String PARAM_SALT_SIZE = "saltSize";
  public static final String PARAM_ITERATION_COUNT = "iterationCount";
  public static final String PARAM_KEY_SIZE = "keySize";

  protected String kdfAlgorithm;
  protected String kdfProvider;

  protected Integer saltSize;
  protected Integer iterationCount;
  protected Integer keySize;

  public PbeKeyDeriver() {
  }

  public PbeKeyDeriver(String kdfAlgorithm) {
    this.kdfAlgorithm = kdfAlgorithm;
  }

  public PbeKeyDeriver(String kdfAlgorithm, String kdfProvider) {
    this.kdfAlgorithm = kdfAlgorithm;
    this.kdfProvider = kdfProvider;
  }

  @Override
  protected void init() throws Exception {
    Asserts.notNull(kdfAlgorithm, "kdfAlgorithm is required.");
    Asserts.notNull(saltSize, "saltSize is required.");
    Asserts.notNull(iterationCount, "iterationCount is required.");
    Asserts.notNull(keySize, "keySize is required.");

    Asserts.isTrue(saltSize > 0, "saltSize must be greater than 0.");
    Asserts.isTrue(iterationCount > 0, "iterationCount must be greater than 0.");
    Asserts.isTrue(keySize > 0, "keySize must be greater than 0.");
  }

  protected SecretKeyFactory getImpl(String kdfAlgorithm, String kdfProvider) throws GeneralSecurityException {
    if (kdfProvider == null) {
      return SecretKeyFactory.getInstance(kdfAlgorithm);
    }
    return SecretKeyFactory.getInstance(kdfAlgorithm, kdfProvider);
  }

  protected void release(SecretKeyFactory impl) {
  }

  public byte[] derive(PasswordProvider password, Out<byte[]> genSalt) throws CryptoException {
    initialize();

    Arguments.notNull(password, "password is required.");
    Arguments.notNull(genSalt, "genSalt is required.");

    genSalt.value = SecureRandoms.nextBytes(saltSize);
    return deriveInternal(password, genSalt.value);
  }

  public byte[] derive(PasswordProvider password, byte[] salt) throws CryptoException {
    initialize();

    Arguments.notNull(password, "password is required.");
    Arguments.notNull(salt, "salt is required.");

    return deriveInternal(password, salt);
  }

  public SecretKey generate(String keyAlgorithm, PasswordProvider password, Out<byte[]> genSalt)
      throws CryptoException {
    initialize();

    Arguments.notNull(keyAlgorithm, "keyAlgorithm is required.");
    Arguments.notNull(password, "password is required.");
    Arguments.notNull(genSalt, "genSalt is required.");

    var kBytes = derive(password, genSalt);
    try {
      return new DSecretKeySpec(kBytes, keyAlgorithm);
    } finally {
      CryptoUtils.clear(kBytes);
    }
  }

  public SecretKey generate(String keyAlgorithm, PasswordProvider password, byte[] salt) throws CryptoException {
    initialize();

    Arguments.notNull(keyAlgorithm, "keyAlgorithm is required.");
    Arguments.notNull(password, "password is required.");
    Arguments.notNull(salt, "salt is required.");

    var kBytes = derive(password, salt);
    try {
      return new DSecretKeySpec(kBytes, keyAlgorithm);
    } finally {
      CryptoUtils.clear(kBytes);
    }
  }

  private byte[] deriveInternal(PasswordProvider password, byte[] salt) throws CryptoException {
    char[] pwdChars = null;
    PBEKeySpec keySpec = null;
    SecretKeyFactory impl = null;
    SecretKey secret = null;

    try {
      pwdChars = password.getPassword();
      Arguments.notNull(pwdChars, "password.getPassword() returned null.");

      keySpec = new PBEKeySpec(pwdChars, salt, iterationCount, keySize * 8);

      impl = getImpl(kdfAlgorithm, kdfProvider);
      secret = impl.generateSecret(keySpec);

      var kBytes = secret.getEncoded();
      Arguments.notNull(kBytes, "derived key bytes are unavailable.");
      return kBytes;

    } catch (GeneralSecurityException ex) {
      throw new CryptoException(ex);

    } finally {
      CryptoUtils.destroy(secret);

      if (keySpec != null) {
        keySpec.clearPassword();
      }
      if (impl != null) {
        release(impl);
      }
      CryptoUtils.clear(pwdChars);
    }
  }

  public String getKdfAlgorithm() {
    initialize();
    return kdfAlgorithm;
  }

  public PbeKeyDeriver setKdfAlgorithm(String kdfAlgorithm) {
    assertNotInitialized();
    this.kdfAlgorithm = kdfAlgorithm;
    return this;
  }

  public String getKdfProvider() {
    initialize();
    return kdfProvider;
  }

  public PbeKeyDeriver setKdfProvider(String kdfProvider) {
    assertNotInitialized();
    this.kdfProvider = kdfProvider;
    return this;
  }

  public int getSaltSize() {
    initialize();
    return saltSize;
  }

  public PbeKeyDeriver setSaltSize(Integer saltSize) {
    assertNotInitialized();
    this.saltSize = saltSize;
    return this;
  }

  public int getIterationCount() {
    initialize();
    return iterationCount;
  }

  public PbeKeyDeriver setIterationCount(Integer iterationCount) {
    assertNotInitialized();
    this.iterationCount = iterationCount;
    return this;
  }

  public int getKeySize() {
    initialize();
    return keySize;
  }

  public PbeKeyDeriver setKeySize(Integer keySize) {
    assertNotInitialized();
    this.keySize = keySize;
    return this;
  }

  @Override
  public String toString() {
    initialize();

    var provider = ValueUtils.valueOrAlt(kdfProvider, "");
    return STR.fmt("kdfAlgorithm={},kdfProvider={},saltSize={},iterationCount={},keySize={}", kdfAlgorithm, provider,
        saltSize, iterationCount, keySize);
  }
}
