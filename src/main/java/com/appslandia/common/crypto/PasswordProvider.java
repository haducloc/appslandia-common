// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

/**
 *
 * @author Loc Ha
 *
 */
@FunctionalInterface
public interface PasswordProvider {

  char[] getPassword();
}
