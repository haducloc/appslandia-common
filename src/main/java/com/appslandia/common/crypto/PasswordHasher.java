// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import com.appslandia.common.base.InitializingSupport;

/**
 *
 * @author Loc Ha
 *
 */
public interface PasswordHasher extends InitializingSupport {

  String hash(char[] password) throws CryptoException;

  boolean verify(char[] password, String hash) throws CryptoException;
}
