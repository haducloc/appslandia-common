// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.jose;

import java.math.BigInteger;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.RSAPublicKeySpec;

import com.appslandia.common.base.BaseEncoder;
import com.appslandia.common.crypto.CryptoException;
import com.appslandia.common.crypto.CryptoUtils;
import com.appslandia.common.crypto.KeyFactoryUtil;
import com.appslandia.common.utils.Arguments;

/**
 *
 * @author Loc Ha
 *
 */
public class RSAPublicKeyJwkConverter extends JwkConverter<RSAPublicKey> {

  private String keyFactoryProvider;

  private KeyFactoryUtil keyFactoryUtil;

  public RSAPublicKeyJwkConverter() {
    super("RSA");
  }

  @Override
  protected void init() throws Exception {
    keyFactoryUtil = new KeyFactoryUtil("RSA", keyFactoryProvider);
  }

  @Override
  public JsonWebKey toJsonWebKey(RSAPublicKey key) {
    initialize();

    Arguments.notNull(key, "key is required.");
    Arguments.isTrue("RSA".equals(key.getAlgorithm()), "key algorithm must be RSA.");

    // JsonWebKey
    var jwk = new JsonWebKey();
    jwk.setKty(kty);

    var nBytes = CryptoUtils.stripLeadingZeros(key.getModulus().toByteArray());
    var eBytes = CryptoUtils.stripLeadingZeros(key.getPublicExponent().toByteArray());

    jwk.put("n", BaseEncoder.BASE64_URL_NP.encode(nBytes));
    jwk.put("e", BaseEncoder.BASE64_URL_NP.encode(eBytes));

    return jwk;
  }

  @Override
  public RSAPublicKey fromJsonWebKey(JsonWebKey jwk) throws CryptoException {
    initialize();

    Arguments.notNull(jwk, "jwk is required.");
    Arguments.isTrue(kty.equals(jwk.getKty()), "kty doesn't match.");

    var n = Arguments.notNull((String) jwk.get("n"), "n is required.");
    var e = Arguments.notNull((String) jwk.get("e"), "e is required.");

    final byte[] nBytes;
    try {
      nBytes = BaseEncoder.BASE64_URL_NP.decode(n);
    } catch (IllegalArgumentException ex) {
      throw new CryptoException("jwk.n is invalid.", ex);
    }

    final byte[] eBytes;
    try {
      eBytes = BaseEncoder.BASE64_URL_NP.decode(e);
    } catch (IllegalArgumentException ex) {
      throw new CryptoException("jwk.e is invalid.", ex);
    }

    var keySpec = new RSAPublicKeySpec(new BigInteger(1, nBytes), new BigInteger(1, eBytes));
    return (RSAPublicKey) keyFactoryUtil.toPublicKey(keySpec);
  }

  public RSAPublicKeyJwkConverter setKeyFactoryProvider(String keyFactoryProvider) {
    assertNotInitialized();
    this.keyFactoryProvider = keyFactoryProvider;
    return this;
  }
}
