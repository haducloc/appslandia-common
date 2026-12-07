// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.jose;

/**
 *
 * @author Loc Ha
 *
 */
public class JwsValidationException extends JwsException {
  private static final long serialVersionUID = 1L;

  public JwsValidationException(String message) {
    super(message);
  }

  public JwsValidationException(Throwable cause) {
    super(cause);
  }

  public JwsValidationException(String message, Throwable cause) {
    super(message, cause);
  }
}
