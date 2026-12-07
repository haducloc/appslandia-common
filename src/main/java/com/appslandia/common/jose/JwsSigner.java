// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.jose;

import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.appslandia.common.base.BaseEncoder;
import com.appslandia.common.base.InitializingException;
import com.appslandia.common.base.InitializingObject;
import com.appslandia.common.crypto.CryptoException;
import com.appslandia.common.crypto.Signer;
import com.appslandia.common.json.JsonException;
import com.appslandia.common.json.JsonProcessor;
import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.Asserts;
import com.appslandia.common.utils.ObjectUtils;

/**
 *
 * @author Loc Ha
 *
 */
public class JwsSigner<P> extends InitializingObject {

  static final BaseEncoder ENCODER = BaseEncoder.BASE64_URL_NP;
  static final String JWT_NONE_ALG = "none";

  static final int MAX_LENGTH_JWS_HEADER = 8192;
  static final int MAX_LENGTH_JWS_SIGNATURE = 1024;

  protected JsonProcessor jsonProcessor;

  protected String type = "JWT";
  protected String alg;
  protected String kid;

  protected Signer signer;

  protected final List<JwsValidator<P>> validators = new ArrayList<>();
  protected List<JwsValidator<P>> verifyValidators;

  protected Class<P> payloadClass;

  public JwsSigner(Class<P> payloadClass) {
    this.payloadClass = payloadClass;
  }

  // signatureValidator
  protected final JwsValidator<P> signatureValidator = (token) -> {

    if (token.getSignaturePart().isEmpty()) {
      if (this.signer != null) {
        throw new JwsSignatureException("signature is required.");
      }
    } else {
      if (this.signer == null) {
        throw new JwsSignatureException("signer is required.");
      }
      var dataToSign = JoseUtils.toJwsData(token.getHeaderPart(), token.getPayloadPart());

      if (!this.signer.verify(dataToSign.getBytes(StandardCharsets.US_ASCII), token.getSignaturePart())) {
        throw new JwsSignatureException("JWT signature verification failed.");
      }
    }
  };

  @Override
  protected void init() throws Exception {
    Asserts.notNull(type, "type is required.");
    Asserts.notNull(jsonProcessor, "jsonProcessor is required.");

    if (signer != null) {
      Asserts.notNull(alg, "alg is required.");
    } else {
      alg = JWT_NONE_ALG;
    }

    // typ
    validators.add((token) -> {
      if (!Objects.equals(type, token.getHeader().getTyp())) {
        throw new JwsValidationException("typ doesn't match.");
      }
    });

    // alg
    validators.add((token) -> {
      if (!Objects.equals(alg, token.getHeader().getAlg())) {
        throw new JwsValidationException("alg doesn't match.");
      }
    });

    // kid
    validators.add((token) -> {
      if (!Objects.equals(kid, token.getHeader().getKid())) {
        throw new JwsValidationException("kid doesn't match.");
      }
    });
  }

  @Override
  public JwsSigner<P> initialize() throws InitializingException {
    super.initialize();
    return this;
  }

  public JoseHeader newHeader() {
    this.initialize();
    var header = new JoseHeader().setTyp(type).setAlg(alg);

    if (kid != null) {
      header.setKid(kid);
    }
    return header;
  }

  public String sign(JwsToken<P> token) throws CryptoException, JwsValidationException, JsonException {
    this.initialize();
    Arguments.notNull(token);
    Arguments.notNull(token.getHeader());
    Arguments.notNull(token.getPayload());

    // defaultVerifiers
    validators.forEach(validator -> validator.validate(token));

    var header = ENCODER.encode(jsonProcessor.toByteArray(token.getHeader()));
    if (header.length() > MAX_LENGTH_JWS_HEADER) {
      throw new CryptoException("Generated JWS header exceeds the maximum supported length.");
    }
    String payload = null;

    if (payloadClass == byte[].class) {
      payload = ENCODER.encode((byte[]) token.getPayload());

    } else if (payloadClass == String.class) {
      payload = ENCODER.encode(((String) token.getPayload()).getBytes(StandardCharsets.UTF_8));

    } else {
      payload = ENCODER.encode(jsonProcessor.toByteArray(token.getPayload()));
    }

    // No ALG
    if (signer == null) {
      return JoseUtils.toJwsToken(header, payload, "");
    }
    var dataToSign = JoseUtils.toJwsData(header, payload);

    var sig = signer.sign(dataToSign.getBytes(StandardCharsets.US_ASCII));
    return JoseUtils.toJwsToken(header, payload, sig);
  }

  public void verify(JwsToken<P> token) throws CryptoException, JwsValidationException {
    this.initialize();
    Arguments.notNull(token);
    Arguments.notNull(token.getHeader());
    Arguments.notNull(token.getPayload());
    Arguments.notNull(token.getHeaderPart());
    Arguments.notNull(token.getPayloadPart());
    Arguments.notNull(token.getSignaturePart());

    if (token.getHeaderPart().length() > MAX_LENGTH_JWS_HEADER) {
      throw new JwsValidationException("JWS header exceeds maximum allowed length.");
    }

    if (token.getSignaturePart().length() > MAX_LENGTH_JWS_SIGNATURE) {
      throw new JwsValidationException("JWS signature exceeds maximum allowed length.");
    }

    validators.forEach(validator -> validator.validate(token));

    signatureValidator.validate(token);

    if (verifyValidators != null) {
      verifyValidators.forEach(validator -> validator.validate(token));
    }
  }

  public JwsToken<P> parse(String token) throws JwsException, JsonException {
    this.initialize();
    Arguments.notNull(token);

    var parts = JoseUtils.parseJws(token);
    if (parts == null) {
      throw new JwsValidationException("Invalid JWS compact serialization.");
    }

    if (parts[0].length() > MAX_LENGTH_JWS_HEADER) {
      throw new JwsValidationException("JWS header exceeds maximum allowed length.");
    }

    if (parts[2].length() > MAX_LENGTH_JWS_SIGNATURE) {
      throw new JwsValidationException("JWS signature exceeds maximum allowed length.");
    }

    // Header
    String headerJson;
    try {
      headerJson = ENCODER.decodeToStringUtf8(parts[0]);
    } catch (IllegalArgumentException ex) {
      throw new JsonException("Invalid JWS header encoding.", ex);
    }
    var header = jsonProcessor.read(new StringReader(headerJson), JoseHeader.class);

    // PAYLOAD
    byte[] payloadBytes;
    try {
      payloadBytes = ENCODER.decode(parts[1]);
    } catch (IllegalArgumentException ex) {
      throw new JsonException("Invalid JWS payload encoding.", ex);
    }
    P payload = null;

    if (payloadClass == byte[].class) {
      payload = ObjectUtils.cast(payloadBytes);

    } else if (payloadClass == String.class) {
      payload = ObjectUtils.cast(new String(payloadBytes, StandardCharsets.UTF_8));

    } else {
      var payloadJson = new String(payloadBytes, StandardCharsets.UTF_8);
      payload = jsonProcessor.read(new StringReader(payloadJson), payloadClass);
    }
    return new JwsToken<>(header, payload, parts[0], parts[1], parts[2]);
  }

  public JwsSigner<P> setJsonProcessor(JsonProcessor jsonProcessor) {
    assertNotInitialized();
    this.jsonProcessor = jsonProcessor;
    return this;
  }

  public JwsSigner<P> setSigner(Signer signer) {
    assertNotInitialized();
    this.signer = signer;
    return this;
  }

  public JwsSigner<P> setAlg(String alg) {
    assertNotInitialized();
    this.alg = alg;
    return this;
  }

  public JwsSigner<P> setKid(String kid) {
    assertNotInitialized();
    this.kid = kid;
    return this;
  }

  public JwsSigner<P> addVerifyValidator(JwsValidator<P> validator) {
    assertNotInitialized();
    if (verifyValidators == null) {
      verifyValidators = new ArrayList<>();
    }
    verifyValidators.add(validator);
    return this;
  }
}
