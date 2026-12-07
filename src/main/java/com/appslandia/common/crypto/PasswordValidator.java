// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

/**
 *
 * @author Loc Ha
 *
 */
public interface PasswordValidator {

  boolean validate(String password);

  default char[] generatePassword() {
    throw new UnsupportedOperationException("PasswordValidator.generatePassword()");
  }
}
