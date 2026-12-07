// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import java.security.MessageDigest;
import java.security.spec.KeySpec;
import java.util.Locale;

import javax.crypto.SecretKey;
import javax.security.auth.DestroyFailedException;

import com.appslandia.common.utils.Arguments;

/**
 *
 * @author Loc Ha
 *
 */
public class DSecretKeySpec implements SecretKey, KeySpec {
  private static final long serialVersionUID = 1L;

  final byte[] key;
  final String format;
  final String algorithm;
  final int hashCode;

  boolean destroyed = false;

  public DSecretKeySpec(byte[] key, String algorithm) {
    this(key, "RAW", algorithm);
  }

  public DSecretKeySpec(byte[] key, String format, String algorithm) {
    Arguments.notNull(key);
    Arguments.notNull(format);
    Arguments.notNull(algorithm);

    this.key = key.clone();
    this.format = format;
    this.algorithm = algorithm;
    this.hashCode = computeHashCode(this.key, this.algorithm);
  }

  @Override
  public String getAlgorithm() {
    return algorithm;
  }

  @Override
  public String getFormat() {
    return format;
  }

  @Override
  public synchronized byte[] getEncoded() {
    if (destroyed) {
      throw new IllegalStateException("The key is destroyed.");
    }
    return key.clone();
  }

  @Override
  public synchronized boolean isDestroyed() {
    return destroyed;
  }

  @Override
  public synchronized void destroy() throws DestroyFailedException {
    if (!destroyed) {
      destroyed = true;
      CryptoUtils.clear(key);
    }
  }

  @Override
  public int hashCode() {
    return hashCode;
  }

  @Override
  public boolean equals(Object obj) {
    if (obj == this) {
      return true;
    }

    if (!(obj instanceof SecretKey that)) {
      return false;
    }

    final byte[] thisKey;

    synchronized (this) {
      if (destroyed) {
        return false;
      }
      thisKey = key.clone();
    }

    try {
      var thatAlgorithm = that.getAlgorithm();

      if (!(algorithm.equalsIgnoreCase(thatAlgorithm)
          || (algorithm.equalsIgnoreCase("TripleDES") && thatAlgorithm.equalsIgnoreCase("DESede"))
          || (algorithm.equalsIgnoreCase("DESede") && thatAlgorithm.equalsIgnoreCase("TripleDES")))) {
        return false;
      }

      final byte[] thatKey;

      try {
        thatKey = that.getEncoded();
      } catch (IllegalStateException ex) {
        return false;
      }

      if (thatKey == null) {
        return false;
      }
      return MessageDigest.isEqual(thisKey, thatKey);

    } finally {
      CryptoUtils.clear(thisKey);
    }
  }

  private static int computeHashCode(byte[] key, String algorithm) {
    var retval = 0;
    for (var i = 1; i < key.length; i++) {
      retval += key[i] * i;
    }

    if (algorithm.equalsIgnoreCase("TripleDES")) {
      return (retval ^= "desede".hashCode());
    } else {
      return (retval ^= algorithm.toLowerCase(Locale.ROOT).hashCode());
    }
  }
}
