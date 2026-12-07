// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.jose;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Security;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.util.concurrent.TimeUnit;

import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.appslandia.common.crypto.DsaSigner;
import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;

import io.fusionauth.jwt.rsa.RSAPSSSigner;
import io.fusionauth.jwt.rsa.RSAPSSVerifier;

/**
 *
 * @author Loc Ha
 *
 */
public class DsaJwtSignerTest {

  static {
    Security.addProvider(new BouncyCastleProvider());
  }

  private static KeyPair generateECKeyPair() throws Exception {
    var keyPairGenerator = KeyPairGenerator.getInstance("EC");
    var ecGenParameterSpec = new ECGenParameterSpec("secp256r1");
    keyPairGenerator.initialize(ecGenParameterSpec);
    return keyPairGenerator.generateKeyPair();
  }

  @Test
  public void test_EC() {
    try {
      var keyPair = generateECKeyPair();

      // signer
      var signer = new JwtSigner().setJsonProcessor(JoseGson.newJsonProcessor()).setAlg("ES256").setIss("Issuer1")
          .setSigner(new DsaSigner().setAlgorithm("SHA256WithECDSAInP1363Format").setPrivateKey(keyPair.getPrivate())
              .setPublicKey(keyPair.getPublic()));

      var header = signer.newHeader();
      var payload = signer.newPayload().setExp(1, TimeUnit.DAYS).setIatNow();

      var token = signer.sign(new JwtToken(header, payload));
      Assertions.assertNotNull(token);

      // AUTH0
      var algorithm = Algorithm.ECDSA256((ECPublicKey) keyPair.getPublic(), (ECPrivateKey) keyPair.getPrivate());
      var verifier = JWT.require(algorithm).withIssuer("Issuer1").build();

      var decodedJWT = verifier.verify(token);

      Assertions.assertEquals("JWT", decodedJWT.getType());
      Assertions.assertEquals("ES256", decodedJWT.getAlgorithm());
      Assertions.assertEquals("Issuer1", decodedJWT.getIssuer());

    } catch (Exception ex) {
      Assertions.fail(ex.getMessage());
    }
  }

  @Test
  public void test_EC_verify() {
    try {
      var keyPair = generateECKeyPair();

      // AUTH0
      var algorithm = Algorithm.ECDSA256((ECPublicKey) keyPair.getPublic(), (ECPrivateKey) keyPair.getPrivate());
      var auth0Jwt = JWT.create().withIssuer("Issuer1").sign(algorithm);

      // signer
      var signer = new JwtSigner().setJsonProcessor(JoseGson.newJsonProcessor()).setAlg("ES256").setIss("Issuer1")
          .setSigner(new DsaSigner().setAlgorithm("SHA256WithECDSAInP1363Format").setPrivateKey(keyPair.getPrivate())
              .setPublicKey(keyPair.getPublic()));

      var token = signer.parse(auth0Jwt);
      signer.verify(token);

      Assertions.assertNotNull(token);
      Assertions.assertNotNull(token.getHeader());
      Assertions.assertNotNull(token.getPayload());

      Assertions.assertEquals("JWT", token.getHeader().getTyp());
      Assertions.assertEquals("ES256", token.getHeader().getAlg());
      Assertions.assertEquals("Issuer1", token.getPayload().get("iss"));

    } catch (Exception ex) {
      Assertions.fail(ex.getMessage());
    }
  }

  private static KeyPair generateRSKeyPair() throws Exception {
    var keyPairGenerator = KeyPairGenerator.getInstance("RSA");
    keyPairGenerator.initialize(2048);
    return keyPairGenerator.generateKeyPair();
  }

  @Test
  public void test_RS() {
    try {
      var keyPair = generateRSKeyPair();

      // signer
      var signer = new JwtSigner().setJsonProcessor(JoseGson.newJsonProcessor()).setAlg("RS256").setIss("Issuer1")
          .setSigner(new DsaSigner().setAlgorithm("SHA256withRSA").setPrivateKey(keyPair.getPrivate())
              .setPublicKey(keyPair.getPublic()));

      var header = signer.newHeader();
      var payload = signer.newPayload().setExp(1, TimeUnit.DAYS).setIatNow();

      var token = signer.sign(new JwtToken(header, payload));
      Assertions.assertNotNull(token);

      // AUTH0
      var algorithm = Algorithm.RSA256((RSAPublicKey) keyPair.getPublic(), (RSAPrivateKey) keyPair.getPrivate());
      var verifier = JWT.require(algorithm).withIssuer("Issuer1").build();

      var decodedJWT = verifier.verify(token);

      Assertions.assertEquals("JWT", decodedJWT.getType());
      Assertions.assertEquals("RS256", decodedJWT.getAlgorithm());
      Assertions.assertEquals("Issuer1", decodedJWT.getIssuer());

    } catch (Exception ex) {
      Assertions.fail(ex.getMessage());
    }
  }

  @Test
  public void test_RS_verify() {
    try {
      var keyPair = generateRSKeyPair();

      // AUTH0
      var algorithm = Algorithm.RSA256((RSAPublicKey) keyPair.getPublic(), (RSAPrivateKey) keyPair.getPrivate());
      var auth0Jwt = JWT.create().withIssuer("Issuer1").sign(algorithm);

      // signer
      var signer = new JwtSigner().setJsonProcessor(JoseGson.newJsonProcessor()).setAlg("RS256").setIss("Issuer1")
          .setSigner(new DsaSigner().setAlgorithm("SHA256withRSA").setPrivateKey(keyPair.getPrivate())
              .setPublicKey(keyPair.getPublic()));

      var token = signer.parse(auth0Jwt);
      signer.verify(token);

      Assertions.assertNotNull(token);
      Assertions.assertNotNull(token.getHeader());
      Assertions.assertNotNull(token.getPayload());

      Assertions.assertEquals("JWT", token.getHeader().getTyp());
      Assertions.assertEquals("RS256", token.getHeader().getAlg());
      Assertions.assertEquals("Issuer1", token.getPayload().get("iss"));

    } catch (Exception ex) {
      Assertions.fail(ex.getMessage());
    }
  }

  @Test
  public void test_PS() {
    try {
      var keyPair = generateRSKeyPair();

      // signer
      var signer = new JwtSigner().setJsonProcessor(JoseGson.newJsonProcessor()).setAlg("PS256").setIss("Issuer1")
          .setSigner(new DsaSigner().setAlgorithm("SHA256withRSA/PSS").setPrivateKey(keyPair.getPrivate())
              .setPublicKey(keyPair.getPublic()));

      var header = signer.newHeader();
      var payload = signer.newPayload().setExp(1, TimeUnit.DAYS).setIatNow();

      var token = signer.sign(new JwtToken(header, payload));
      Assertions.assertNotNull(token);

      // FusionAuth
      var verifier = RSAPSSVerifier.newVerifier(keyPair.getPublic());
      var jwt = io.fusionauth.jwt.domain.JWT.getDecoder().decode(token, verifier);

      Assertions.assertNotNull(jwt);
      Assertions.assertNotNull(jwt.header);
      Assertions.assertNotNull(jwt.header.algorithm);

      Assertions.assertEquals("Issuer1", jwt.getString("iss"));
      Assertions.assertEquals("JWT", jwt.header.type);
      // Assertions.assertEquals("PS256", jwt.header.algorithm.getName());

    } catch (Exception ex) {
      Assertions.fail(ex.getMessage());
    }
  }

  @Test
  public void test_PS_verify() {
    try {
      var keyPair = generateRSKeyPair();

      // FusionAuth
      var rsapssSigner = RSAPSSSigner.newSHA256Signer(keyPair.getPrivate());
      var jwt = new io.fusionauth.jwt.domain.JWT().setIssuer("Issuer1");
      var fusionauthJwt = io.fusionauth.jwt.domain.JWT.getEncoder().encode(jwt, rsapssSigner);

      // signer
      var signer = new JwtSigner().setJsonProcessor(JoseGson.newJsonProcessor()).setAlg("PS256").setIss("Issuer1")
          .setSigner(new DsaSigner().setAlgorithm("SHA256withRSA/PSS").setPrivateKey(keyPair.getPrivate())
              .setPublicKey(keyPair.getPublic()));

      var token = signer.parse(fusionauthJwt);
      signer.verify(token);

      Assertions.assertNotNull(token);
      Assertions.assertNotNull(token.getHeader());
      Assertions.assertNotNull(token.getPayload());

      Assertions.assertEquals("JWT", token.getHeader().getTyp());
      Assertions.assertEquals("PS256", token.getHeader().getAlg());
      Assertions.assertEquals("Issuer1", token.getPayload().get("iss"));

    } catch (Exception ex) {
      Assertions.fail(ex.getMessage());
    }
  }
}
