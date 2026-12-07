// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto.kms;

import com.appslandia.common.crypto.CryptoException;

/**
 *
 * @author Loc Ha
 *
 */
public class SecretKeyManagementException extends CryptoException {
  private static final long serialVersionUID = 1L;

  public SecretKeyManagementException(String message) {
    super(message);
  }

  public SecretKeyManagementException(String message, Throwable cause) {
    super(message, cause);
  }

  public SecretKeyManagementException(Throwable cause) {
    super(cause);
  }
}
