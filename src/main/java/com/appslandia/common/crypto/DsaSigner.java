// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import java.security.GeneralSecurityException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;

import com.appslandia.common.base.BaseEncoder;
import com.appslandia.common.base.DestroyingException;
import com.appslandia.common.base.DestroyingSupport;
import com.appslandia.common.base.InitializingObject;
import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.Asserts;

/**
 *
 * @author Loc Ha
 *
 */
public class DsaSigner extends InitializingObject implements Signer, DestroyingSupport {
  static final BaseEncoder ENCODER = BaseEncoder.BASE64_URL_NP;
  static final int MAX_LENGTH_SIGNATURE = 1024;

  protected String algorithm, provider;

  protected PrivateKey privateKey;
  protected PublicKey publicKey;

  @Override
  protected void init() throws Exception {
    Asserts.notNull(algorithm, "algorithm is required.");
    Asserts.isTrue((privateKey != null) || (publicKey != null), "No key is provided.");
  }

  @Override
  public void destroy() throws DestroyingException {
    CryptoUtils.destroy(privateKey);
    privateKey = null;
  }

  protected Signature getImpl(String algorithm, String provider) throws GeneralSecurityException {
    if (provider == null) {
      return Signature.getInstance(algorithm);
    }
    return Signature.getInstance(algorithm, provider);
  }

  protected void release(Signature impl) {
  }

  @Override
  public String sign(byte[] message) throws CryptoException {
    initialize();

    Arguments.notNull(message, "message is required.");
    Asserts.notNull(privateKey, "privateKey is required.");

    Signature impl = null;
    try {
      impl = getImpl(algorithm, provider);

      impl.initSign(privateKey);
      impl.update(message);

      var sig = impl.sign();
      return ENCODER.encode(sig);

    } catch (GeneralSecurityException ex) {
      throw new CryptoException(ex);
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
    Asserts.notNull(publicKey, "publicKey is required.");

    if (signature.length() > MAX_LENGTH_SIGNATURE) {
      return false;
    }

    final byte[] inputSig;
    try {
      inputSig = ENCODER.decode(signature);
    } catch (IllegalArgumentException ex) {
      return false;
    }

    Signature impl = null;
    try {
      impl = getImpl(algorithm, provider);

      impl.initVerify(publicKey);
      impl.update(message);

      return impl.verify(inputSig);

    } catch (GeneralSecurityException ex) {
      throw new CryptoException(ex);
    } finally {
      if (impl != null) {
        release(impl);
      }
    }
  }

  public DsaSigner setAlgorithm(String algorithm) {
    assertNotInitialized();
    this.algorithm = algorithm;
    return this;
  }

  public DsaSigner setProvider(String provider) {
    assertNotInitialized();
    this.provider = provider;
    return this;
  }

  public DsaSigner setPrivateKey(PrivateKey privateKey) {
    assertNotInitialized();

    if (privateKey == null) {
      doSetPrivateKey(null);
      return this;
    }

    var newKey = new KeyFactoryUtil(privateKey.getAlgorithm()).copy(privateKey);
    doSetPrivateKey(newKey);
    return this;
  }

  public DsaSigner setPublicKey(PublicKey publicKey) {
    assertNotInitialized();

    if (publicKey == null) {
      this.publicKey = null;
      return this;
    }
    this.publicKey = new KeyFactoryUtil(publicKey.getAlgorithm()).copy(publicKey);
    return this;
  }

  private void doSetPrivateKey(PrivateKey newKey) {
    CryptoUtils.destroy(this.privateKey);
    this.privateKey = newKey;
  }
}
