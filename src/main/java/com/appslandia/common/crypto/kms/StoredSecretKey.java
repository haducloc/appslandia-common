// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto.kms;

import javax.crypto.SecretKey;

import com.appslandia.common.crypto.CryptoUtils;
import com.appslandia.common.utils.Arguments;

/**
 *
 * @author Loc Ha
 *
 */
public record StoredSecretKey(ManagedSecretKey metadata, SecretKey secretKey) {

  public StoredSecretKey {
    Arguments.notNull(metadata, "metadata is required.");
    Arguments.notNull(secretKey, "secretKey is required.");
  }

  public void destroy() {
    CryptoUtils.destroy(secretKey);
  }
}
