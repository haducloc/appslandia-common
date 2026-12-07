// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;

import javax.crypto.Mac;
import javax.crypto.SecretKey;

import com.appslandia.common.base.BaseEncoder;
import com.appslandia.common.base.DestroyingException;
import com.appslandia.common.base.DestroyingSupport;
import com.appslandia.common.base.InitializingObject;
import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.Asserts;
import com.appslandia.common.utils.SYS;

/**
 *
 * @author Loc Ha
 *
 */
public class MacSigner extends InitializingObject implements Signer, DestroyingSupport {
  static final BaseEncoder ENCODER = BaseEncoder.BASE64_URL_NP;
  static final int MAX_LENGTH_SIGNATURE = 128;

  protected String algorithm, provider;
  protected SecretKey secretKey;

  @Override
  protected void init() throws Exception {
    Asserts.notNull(algorithm, "algorithm is required.");
    Asserts.notNull(secretKey, "secretKey is required.");
  }

  @Override
  public void destroy() throws DestroyingException {
    CryptoUtils.destroy(secretKey);
    secretKey = null;
  }

  protected Mac getImpl(String algorithm, String provider) throws GeneralSecurityException {
    if (provider == null) {
      return Mac.getInstance(algorithm);
    }
    return Mac.getInstance(algorithm, provider);
  }

  protected void release(Mac impl) {
  }

  @Override
  public String sign(byte[] message) throws CryptoException {
    initialize();
    Arguments.notNull(message, "message is required.");
    Asserts.notNull(secretKey, "secretKey is required.");

    Mac impl = null;
    try {
      impl = getImpl(algorithm, provider);
      impl.init(secretKey);

      var sig = impl.doFinal(message);
      return ENCODER.encode(sig);

    } catch (GeneralSecurityException ex) {
      throw new CryptoException(ex.getMessage(), ex);
    } finally {
      if (impl != null) {
        release(impl);
      }
    }
  }

  @Override
  public boolean verify(byte[] message, String signature) throws CryptoException {
    initialize();

    Arguments.notNull(message, "message is required.");
    Arguments.notNull(signature, "signature is required.");
    Asserts.notNull(secretKey, "secretKey is required.");

    if (signature.length() > MAX_LENGTH_SIGNATURE) {
      return false;
    }

    final byte[] inputSig;
    try {
      inputSig = ENCODER.decode(signature);
    } catch (IllegalArgumentException ex) {
      return false;
    }

    Mac impl = null;
    try {
      impl = getImpl(algorithm, provider);
      impl.init(secretKey);

      var computedSig = impl.doFinal(message);

      if (inputSig.length != computedSig.length) {
        return false;
      }
      return MessageDigest.isEqual(inputSig, computedSig);

    } catch (GeneralSecurityException ex) {
      throw new CryptoException(ex.getMessage(), ex);
    } finally {
      if (impl != null) {
        release(impl);
      }
    }
  }

  public MacSigner setAlgorithm(String algorithm) {
    assertNotInitialized();
    this.algorithm = algorithm;
    return this;
  }

  public MacSigner setProvider(String provider) {
    assertNotInitialized();
    this.provider = provider;
    return this;
  }

  public MacSigner setSecret(SecretProvider secret) {
    assertNotInitialized();

    if (secret == null) {
      doSetSecret(null);
      return this;
    }
    Asserts.notNull(algorithm, "algorithm is required.");

    var kBytes = secret.getSecret();
    try {
      doSetSecret(new DSecretKeySpec(kBytes, algorithm));
      return this;

    } finally {
      CryptoUtils.clear(kBytes);
    }
  }

  public MacSigner setSecret(String secretExpression) {
    assertNotInitialized();

    if (secretExpression == null) {
      doSetSecret(null);
      return this;
    }

    var resolvedValue = SYS.resolve(secretExpression);
    if (resolvedValue == null) {
      throw new IllegalArgumentException("Failed to resolve expression: " + secretExpression);
    }
    Asserts.notNull(algorithm, "algorithm is required.");

    var kBytes = resolvedValue.getBytes(StandardCharsets.UTF_8);
    try {
      doSetSecret(new DSecretKeySpec(kBytes, algorithm));
    } finally {
      CryptoUtils.clear(kBytes);
    }
    return this;
  }

  public MacSigner setSecret(SecretKey secretKey) {
    assertNotInitialized();

    if (secretKey == null) {
      doSetSecret(null);
      return this;
    }

    Arguments.notNull(algorithm, "algorithm is required.");
    Arguments.isTrue(algorithm.equalsIgnoreCase(secretKey.getAlgorithm()),
        "secretKey algorithm must match configured algorithm.");

    var newKey = CryptoUtils.copy(secretKey);
    doSetSecret(newKey);
    return this;
  }

  private void doSetSecret(SecretKey newKey) {
    CryptoUtils.destroy(this.secretKey);
    this.secretKey = newKey;
  }
}
