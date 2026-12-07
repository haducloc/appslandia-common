// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import java.nio.charset.StandardCharsets;

import com.appslandia.common.utils.Arguments;

/**
 *
 * @author Loc Ha
 *
 */
public interface MacService {

  String sign(String family, byte[] message) throws CryptoException;

  boolean verify(String family, byte[] message, String signature) throws CryptoException;

  default String signUtf8(String family, String message) throws CryptoException {
    Arguments.notNull(message);

    return sign(family, message.getBytes(StandardCharsets.UTF_8));
  }

  default boolean verifyUtf8(String family, String message, String signature) throws CryptoException {
    Arguments.notNull(message);
    Arguments.notNull(signature);

    return verify(family, message.getBytes(StandardCharsets.UTF_8), signature);
  }
}
