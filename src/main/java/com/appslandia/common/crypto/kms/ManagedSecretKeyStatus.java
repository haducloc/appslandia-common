// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto.kms;

import com.appslandia.common.utils.Arguments;

/**
 *
 * @author Loc Ha
 *
 */
public record ManagedSecretKeyStatus(ManagedSecretKey key, KeyStatus status) {

  public ManagedSecretKeyStatus {
    Arguments.notNull(key, "key is required.");
    Arguments.notNull(status, "status is required.");
  }
}
