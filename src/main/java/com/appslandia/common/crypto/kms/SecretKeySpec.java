// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto.kms;

import java.security.NoSuchAlgorithmException;

import javax.crypto.KeyGenerator;

import com.appslandia.common.utils.Arguments;

/**
 * Defines the size and algorithm of secret keys in a key family.
 *
 * @param keySize   the encoded key size in bytes, such as 32 for AES-256
 * @param algorithm the JCA key algorithm, such as {@code "AES"}
 *
 * @author Loc Ha
 */
public record SecretKeySpec(int keySize, String algorithm) {

  public SecretKeySpec {
    Arguments.isTrue(keySize > 0, "keySize must be > 0.");
    Arguments.notNull(algorithm, "algorithm is required.");

    algorithm = validateSpec(keySize, algorithm);
  }

  private static String validateSpec(int keySize, String algorithm) {
    // Unsupported Algorithms
    if (isUnsupportedAlgorithm(algorithm)) {
      throw new IllegalArgumentException("DES, DESede, and TripleDES are not supported managed-key algorithms.");
    }

    // Resolve the requested JCA KeyGenerator.
    KeyGenerator generator;

    try {
      generator = KeyGenerator.getInstance(algorithm);
    } catch (NoSuchAlgorithmException ex) {
      throw new IllegalArgumentException("No JCA key generator is available for algorithm: " + algorithm, ex);
    }

    // Resolve the provider's canonical algorithm name when available.
    var service = generator.getProvider().getService("KeyGenerator", algorithm);
    var resolvedAlgorithm = (service != null) ? service.getAlgorithm() : generator.getAlgorithm();

    // Unsupported Algorithms
    if (isUnsupportedAlgorithm(resolvedAlgorithm)) {
      throw new IllegalArgumentException("DES, DESede, and TripleDES are not supported managed-key algorithms.");
    }

    // Managed family keys are generated as exactly keySize raw random bytes,
    // so provider validation uses that exact encoded key length in bits.
    final int generatorBits;

    try {
      generatorBits = Math.multiplyExact(keySize, 8);
    } catch (ArithmeticException ex) {
      throw new IllegalArgumentException("keySize is too large to express as a JCA bit count: " + keySize, ex);
    }

    // Let the actual JCA provider validate whether the requested key size
    // is supported for this algorithm.
    try {
      generator.init(generatorBits);
    } catch (IllegalArgumentException ex) {
      throw new IllegalArgumentException(
          "Invalid encoded key size for " + resolvedAlgorithm + ": " + keySize + " bytes.", ex);
    }

    return resolvedAlgorithm;
  }

  private static boolean isUnsupportedAlgorithm(String algorithm) {
    return "DES".equalsIgnoreCase(algorithm) || "DESede".equalsIgnoreCase(algorithm)
        || "TripleDES".equalsIgnoreCase(algorithm);
  }
}
