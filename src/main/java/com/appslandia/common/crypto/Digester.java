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
public interface Digester extends InitializingSupport {

  String digest(byte[] message) throws CryptoException;

  boolean verify(byte[] message, String digest) throws CryptoException;

  default String digestUtf8(String message) throws CryptoException {
    Arguments.notNull(message);

    return digest(message.getBytes(StandardCharsets.UTF_8));
  }

  default boolean verifyUtf8(String message, String digest) throws CryptoException {
    Arguments.notNull(message);
    Arguments.notNull(digest);

    return verify(message.getBytes(StandardCharsets.UTF_8), digest);
  }
}
