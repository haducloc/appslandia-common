// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto.kms;

/**
 *
 * @author Loc Ha
 *
 */
public class UnknownSecretKeyException extends SecretKeyManagementException {
  private static final long serialVersionUID = 1L;

  public UnknownSecretKeyException(String family, String keyId) {
    super("Secret key was not found: family=" + family + ", keyId=" + keyId);
  }

  public UnknownSecretKeyException(String family, long sequence) {
    super("Secret key was not found: family=" + family + ", sequence=" + sequence);
  }
}
