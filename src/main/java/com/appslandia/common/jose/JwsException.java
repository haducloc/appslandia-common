// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.jose;

/**
 *
 * @author Loc Ha
 *
 */
public class JwsException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  public JwsException(String message) {
    super(message);
  }

  public JwsException(Throwable cause) {
    super(cause);
  }

  public JwsException(String message, Throwable cause) {
    super(message, cause);
  }
}
