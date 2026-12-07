// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import java.nio.charset.StandardCharsets;

import com.appslandia.common.base.InitializingSupport;
import com.appslandia.common.utils.Arguments;

/**
 *
 * @author Loc Ha
 *
 */
public interface Signer extends InitializingSupport {

  String sign(byte[] message) throws CryptoException;

  boolean verify(byte[] message, String signature) throws CryptoException;

  default String signUtf8(String message) throws CryptoException {
    Arguments.notNull(message);

    return sign(message.getBytes(StandardCharsets.UTF_8));
  }

  default boolean verifyUtf8(String message, String signature) throws CryptoException {
    Arguments.notNull(message);
    Arguments.notNull(signature);

    return verify(message.getBytes(StandardCharsets.UTF_8), signature);
  }
}
