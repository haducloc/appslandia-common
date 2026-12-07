// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import java.util.Arrays;

import javax.crypto.SecretKey;
import javax.security.auth.DestroyFailedException;

import com.appslandia.common.base.DestroyingException;
import com.appslandia.common.base.DestroyingSupport;
import com.appslandia.common.utils.SecureRandoms;

/**
 *
 * @author Loc Ha
 *
 */
public class CryptoUtils {

  public static void clear(char[] chars) {
    if (chars != null) {
      Arrays.fill(chars, (char) 0);
    }
  }

  public static void clear(byte[] bytes) {
    if (bytes != null) {
      Arrays.fill(bytes, (byte) 0);
    }
  }

  public static byte[] stripLeadingZeros(byte[] bytes) {
    for (var i = 0; i < bytes.length; i++) {
      if (bytes[i] != 0) {
        var stripped = new byte[bytes.length - i];
        System.arraycopy(bytes, i, stripped, 0, stripped.length);
        return stripped;
      }
    }
    return bytes;
  }

  public static void destroy(Object obj) {
    if (obj == null) {
      return;
    }
    if (obj instanceof javax.security.auth.Destroyable d && !d.isDestroyed()) {
      try {
        d.destroy();
      } catch (DestroyFailedException ignored) {
      }
      return;
    }

    if (obj instanceof DestroyingSupport d) {
      try {
        d.destroy();
      } catch (DestroyingException ignored) {
      }
    }
  }

  public static SecretKey copy(SecretKey key) {
    var kByte = key.getEncoded();
    try {
      return new DSecretKeySpec(kByte, key.getAlgorithm());
    } finally {
      clear(kByte);
    }
  }

  public static SecretKey randomSecretKey(int keySize, String algorithm) {
    var key = SecureRandoms.nextBytes(keySize);
    try {
      return new DSecretKeySpec(key, algorithm);
    } finally {
      CryptoUtils.clear(key);
    }
  }

  private static final String ENC_BEGIN = "ENC(";
  private static final String ENC_END = ")";

  public static String markEncValue(String value) {
    return ENC_BEGIN + value + ENC_END;
  }

  public static boolean isEncValue(String value) {
    return value.startsWith(ENC_BEGIN) && value.endsWith(ENC_END);
  }

  public static String parseEncValue(String value) {
    return value.substring(ENC_BEGIN.length(), value.length() - ENC_END.length());
  }
}
