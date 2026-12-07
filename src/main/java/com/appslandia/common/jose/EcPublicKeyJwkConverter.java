// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.jose;

import java.math.BigInteger;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.ECPoint;
import java.security.spec.ECPublicKeySpec;

import com.appslandia.common.base.BaseEncoder;
import com.appslandia.common.crypto.AlgParamSpecUtils;
import com.appslandia.common.crypto.CryptoException;
import com.appslandia.common.crypto.KeyFactoryUtil;
import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.STR;

/**
 *
 * @author Loc Ha
 *
 */
public class EcPublicKeyJwkConverter extends JwkConverter<ECPublicKey> {

  private String keyFactoryProvider;
  private String algParamsProvider;

  private KeyFactoryUtil keyFactoryUtil;

  private ECParameterSpec p256Spec;
  private ECParameterSpec p384Spec;
  private ECParameterSpec p521Spec;

  public EcPublicKeyJwkConverter() {
    super("EC");
  }

  @Override
  protected void init() throws Exception {
    keyFactoryUtil = new KeyFactoryUtil("EC", keyFactoryProvider);

    this.p256Spec = getEcParameterSpec("secp256r1");
    this.p384Spec = getEcParameterSpec("secp384r1");
    this.p521Spec = getEcParameterSpec("secp521r1");
  }

  @Override
  public JsonWebKey toJsonWebKey(ECPublicKey key) {
    initialize();

    Arguments.notNull(key, "key is required.");
    Arguments.isTrue("EC".equals(key.getAlgorithm()), "key algorithm must be EC.");

    var ecParamSpec = key.getParams();

    // JsonWebKey
    var jwk = new JsonWebKey();
    jwk.setKty(kty);

    // curve
    var curve = getCurveName(ecParamSpec);
    jwk.put("crv", curve);

    // ecPoint
    var ecPoint = key.getW();
    var coordinateSize = (ecParamSpec.getCurve().getField().getFieldSize() + 7) / 8;

    var xBytes = toFixedLength(ecPoint.getAffineX(), coordinateSize);
    var yBytes = toFixedLength(ecPoint.getAffineY(), coordinateSize);

    jwk.put("x", BaseEncoder.BASE64_URL_NP.encode(xBytes));
    jwk.put("y", BaseEncoder.BASE64_URL_NP.encode(yBytes));

    return jwk;
  }

  @Override
  public ECPublicKey fromJsonWebKey(JsonWebKey jwk) throws CryptoException {
    initialize();

    Arguments.notNull(jwk, "jwk is required.");
    Arguments.isTrue(kty.equals(jwk.getKty()), "kty doesn't match.");

    var curve = Arguments.notNull((String) jwk.get("crv"), "crv is required.");
    var stdName = getStdName(curve);

    var x = Arguments.notNull((String) jwk.get("x"), "x is required.");
    var y = Arguments.notNull((String) jwk.get("y"), "y is required.");

    // ECParameterSpec
    var ecParamSpec = getEcParameterSpec(stdName);
    var coordinateSize = (ecParamSpec.getCurve().getField().getFieldSize() + 7) / 8;

    // ecPoint
    final byte[] xBytes;
    try {
      xBytes = BaseEncoder.BASE64_URL_NP.decode(x);
    } catch (IllegalArgumentException ex) {
      throw new CryptoException("jwk.x is invalid.", ex);
    }

    if (xBytes.length != coordinateSize) {
      throw new CryptoException("jwk.x length is invalid.");
    }

    final byte[] yBytes;
    try {
      yBytes = BaseEncoder.BASE64_URL_NP.decode(y);
    } catch (IllegalArgumentException ex) {
      throw new CryptoException("jwk.y is invalid.", ex);
    }

    if (yBytes.length != coordinateSize) {
      throw new CryptoException("jwk.y length is invalid.");
    }

    var ecPoint = new ECPoint(new BigInteger(1, xBytes), new BigInteger(1, yBytes));
    var pubKeySpec = new ECPublicKeySpec(ecPoint, ecParamSpec);
    return (ECPublicKey) keyFactoryUtil.toPublicKey(pubKeySpec);
  }

  private static byte[] toFixedLength(BigInteger value, int length) {
    var bytes = value.toByteArray();

    // Already exactly the required coordinate size.
    if (bytes.length == length) {
      return bytes;
    }

    var result = new byte[length];

    // BigInteger may add one leading 0 byte to keep the value positive.
    if (bytes.length == length + 1 && bytes[0] == 0) {
      System.arraycopy(bytes, 1, result, 0, length);
      return result;
    }

    // Coordinate is shorter than the required size.
    // Preserve the required width by left-padding with zeros.
    if (bytes.length < length) {
      System.arraycopy(bytes, 0, result, length - bytes.length, bytes.length);
      return result;
    }

    throw new IllegalArgumentException("EC coordinate exceeds the expected length.");
  }

  protected String getCurveName(ECParameterSpec ecParamSpec) {
    Arguments.notNull(ecParamSpec, "ecParamSpec is required.");

    var fieldSize = ecParamSpec.getCurve().getField().getFieldSize();

    if (fieldSize == 256 && matches(ecParamSpec, this.p256Spec)) {
      return "P-256";
    }
    if (fieldSize == 384 && matches(ecParamSpec, this.p384Spec)) {
      return "P-384";
    }
    if (fieldSize == 521 && matches(ecParamSpec, this.p521Spec)) {
      return "P-521";
    }
    throw new IllegalArgumentException(STR.fmt("Unsupported EC parameters: {}", ecParamSpec));
  }

  private static boolean matches(ECParameterSpec left, ECParameterSpec right) {
    var leftCurve = left.getCurve();
    var rightCurve = right.getCurve();

    return leftCurve.getField().equals(rightCurve.getField()) && leftCurve.getA().equals(rightCurve.getA())
        && leftCurve.getB().equals(rightCurve.getB()) && left.getGenerator().equals(right.getGenerator())
        && left.getOrder().equals(right.getOrder()) && left.getCofactor() == right.getCofactor();
  }

  private ECParameterSpec getEcParameterSpec(String stdName) {
    return AlgParamSpecUtils.getParameterSpec("EC", algParamsProvider, new ECGenParameterSpec(stdName),
        ECParameterSpec.class);
  }

  public EcPublicKeyJwkConverter setKeyFactoryProvider(String keyFactoryProvider) {
    assertNotInitialized();

    this.keyFactoryProvider = keyFactoryProvider;
    return this;
  }

  public EcPublicKeyJwkConverter setAlgParamsProvider(String algParamsProvider) {
    assertNotInitialized();

    this.algParamsProvider = algParamsProvider;
    return this;
  }

  protected String getStdName(String curve) {
    return switch (curve) {
    case "P-256" -> "secp256r1";
    case "P-384" -> "secp384r1";
    case "P-521" -> "secp521r1";
    default -> throw new IllegalArgumentException(STR.fmt("Unsupported curve: {}", curve));
    };
  }
}
