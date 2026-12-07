// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;

import com.appslandia.common.base.BaseEncoder;
import com.appslandia.common.base.InitializingObject;
import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.Asserts;

/**
 *
 * @author Loc Ha
 *
 */
public class DigesterImpl extends InitializingObject implements Digester {
  static final BaseEncoder ENCODER = BaseEncoder.BASE64_URL_NP;
  static final int MAX_LENGTH_DIGEST = 128;

  protected String algorithm, provider;

  public DigesterImpl() {
  }

  public DigesterImpl(String algorithm) {
    this.algorithm = algorithm;
  }

  public DigesterImpl(String algorithm, String provider) {
    this.algorithm = algorithm;
    this.provider = provider;
  }

  @Override
  protected void init() throws Exception {
    Asserts.notNull(algorithm, "algorithm is required.");
  }

  protected MessageDigest getImpl(String algorithm, String provider) throws GeneralSecurityException {
    if (provider == null) {
      return MessageDigest.getInstance(algorithm);
    }
    return MessageDigest.getInstance(algorithm, provider);
  }

  protected void release(MessageDigest impl) {
  }

  @Override
  public String digest(byte[] message) throws CryptoException {
    initialize();

    Arguments.notNull(message, "message is required.");

    MessageDigest impl = null;
    try {
      impl = getImpl(algorithm, provider);
      var dig = impl.digest(message);
      return ENCODER.encode(dig);

    } catch (GeneralSecurityException ex) {
      throw new CryptoException(ex.getMessage(), ex);
    } finally {
      if (impl != null) {
        release(impl);
      }
    }
  }

  @Override
  public boolean verify(byte[] message, String digest) throws CryptoException {
    initialize();

    Arguments.notNull(message, "message is required.");
    Arguments.notNull(digest, "digest is required.");

    if (digest.length() > MAX_LENGTH_DIGEST) {
      return false;
    }

    final byte[] inputDigest;
    try {
      inputDigest = ENCODER.decode(digest);
    } catch (IllegalArgumentException ex) {
      return false;
    }

    MessageDigest impl = null;
    try {
      impl = getImpl(algorithm, provider);
      var digested = impl.digest(message);

      if (inputDigest.length != digested.length) {
        return false;
      }
      return MessageDigest.isEqual(inputDigest, digested);

    } catch (GeneralSecurityException ex) {
      throw new CryptoException(ex.getMessage(), ex);
    } finally {
      if (impl != null) {
        release(impl);
      }
    }
  }

  public DigesterImpl setAlgorithm(String algorithm) {
    assertNotInitialized();
    this.algorithm = algorithm;
    return this;
  }

  public DigesterImpl setProvider(String provider) {
    assertNotInitialized();
    this.provider = provider;
    return this;
  }
}
