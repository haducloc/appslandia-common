// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto.kms;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;

import javax.crypto.Mac;

import com.appslandia.common.base.BaseEncoder;
import com.appslandia.common.base.ValueMap;
import com.appslandia.common.crypto.CryptoException;
import com.appslandia.common.crypto.MacService;
import com.appslandia.common.json.JsonException;
import com.appslandia.common.json.JsonProcessor;
import com.appslandia.common.utils.Arguments;

/**
 *
 * @author Loc Ha
 *
 */
public abstract class KmsMacService implements MacService {
  private static final BaseEncoder ENCODER = BaseEncoder.BASE64_URL_NP;

  // Maximum encoded signature length.
  private static final int MAX_LENGTH_SIGNATURE = 4096;

  public static final String PARAM_FAMILY = "family";
  public static final String PARAM_KEY_ID = "kid";
  public static final String PARAM_ALGORITHM = "alg";
  public static final String PARAM_PROVIDER = "prov";
  public static final String PARAM_KEY_SIZE = "ks";

  protected abstract JsonProcessor getJsonProcessor();

  protected abstract SecretKeyManager getSecretKeyManager();

  protected String getProvider(String algorithm) {
    return null;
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
  public String sign(String family, byte[] message) throws CryptoException {
    Arguments.notNull(family, "family is required.");
    Arguments.notNull(message, "message is required.");

    return getSecretKeyManager().withKey(family, (mtdt, key) -> {
      if (mtdt.purpose() != KeyPurpose.MAC) {
        throw new CryptoException("Key family is not configured for MAC operations: " + family);
      }

      Mac impl = null;

      try {
        var header = new ValueMap();
        var provider = getProvider(mtdt.algorithm());

        header.set(PARAM_FAMILY, mtdt.family());
        header.set(PARAM_KEY_ID, mtdt.keyId());
        header.set(PARAM_PROVIDER, provider);
        header.set(PARAM_ALGORITHM, mtdt.algorithm());
        header.set(PARAM_KEY_SIZE, mtdt.keySize());

        var base64Header = ENCODER.encode(getJsonProcessor().toByteArray(header));
        var signingInput = createSigningInput(base64Header, message);

        impl = getImpl(mtdt.algorithm(), provider);
        impl.init(key);

        var mac = impl.doFinal(signingInput);
        var base64Mac = ENCODER.encode(mac);

        var signature = base64Header + "." + base64Mac;
        if (signature.length() > MAX_LENGTH_SIGNATURE) {
          throw new CryptoException("Generated MAC signature exceeds the maximum supported length.");
        }
        return signature;

      } catch (GeneralSecurityException ex) {
        throw new CryptoException("Failed to compute MAC.", ex);

      } catch (JsonException ex) {
        throw new CryptoException("Failed to encode MAC.", ex);

      } finally {
        if (impl != null) {
          release(impl);
        }
      }
    });
  }

  @Override
  public boolean verify(String family, byte[] message, String signature) throws CryptoException {
    Arguments.notNull(family, "family is required.");
    Arguments.notNull(message, "message is required.");
    Arguments.notNull(signature, "signature is required.");

    if (signature.length() > MAX_LENGTH_SIGNATURE) {
      return false;
    }

    final String base64Header;
    final String hFamily;
    final String hKeyId;
    final String hAlg;
    final byte[] inputMac;

    try {
      var parts = signature.split("\\.", -1);

      if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
        return false;
      }

      base64Header = parts[0];

      var headerJson = ENCODER.decodeToStringUtf8(base64Header);
      var header = getJsonProcessor().read(headerJson, ValueMap.class);

      hFamily = header.getStringReq(PARAM_FAMILY);
      hKeyId = header.getStringReq(PARAM_KEY_ID);
      hAlg = header.getStringReq(PARAM_ALGORITHM);

      inputMac = ENCODER.decode(parts[1]);

    } catch (JsonException | IllegalArgumentException | IllegalStateException ex) {
      return false;
    }

    if (!family.equals(hFamily)) {
      return false;
    }

    try {
      return getSecretKeyManager().withKey(family, hKeyId, (mtdt, key) -> {
        if ((mtdt.purpose() != KeyPurpose.MAC) || !mtdt.algorithm().equals(hAlg)) {
          return false;
        }

        Mac impl = null;

        try {
          var provider = getProvider(mtdt.algorithm());
          impl = getImpl(mtdt.algorithm(), provider);
          impl.init(key);

          var signingInput = createSigningInput(base64Header, message);
          var computedMac = impl.doFinal(signingInput);

          return MessageDigest.isEqual(inputMac, computedMac);

        } catch (GeneralSecurityException ex) {
          throw new CryptoException("Failed to verify MAC.", ex);

        } finally {
          if (impl != null) {
            release(impl);
          }
        }
      });

    } catch (UnknownSecretKeyException ex) {
      // An unknown or expired key ID represents an unverifiable signature,
      // not an operational KMS failure.
      return false;
    }
  }

  private static byte[] createSigningInput(String base64Header, byte[] message) {
    var base64Message = ENCODER.encode(message);
    var signData = base64Header + "." + base64Message;

    return signData.getBytes(StandardCharsets.US_ASCII);
  }
}
