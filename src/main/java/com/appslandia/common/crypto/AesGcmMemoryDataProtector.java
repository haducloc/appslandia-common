// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.SecureRandoms;

/**
 *
 * @author Loc Ha
 *
 */
public class AesGcmMemoryDataProtector extends MemoryDataProtector {

  private static final int NONCE_SIZE = 12;
  private static final int TAG_SIZE_BITS = 128;
  private static final String CIPHER_ALGORITHM = "AES/GCM/NoPadding";

  public AesGcmMemoryDataProtector() {
    super(newWrappingKey());
  }

  public AesGcmMemoryDataProtector(SecretKey wrappingKey) {
    super(wrappingKey);
  }

  @Override
  protected void init() throws Exception {
  }

  @Override
  public ProtectedData protect(byte[] data, byte[] aad) {
    initialize();
    Arguments.notNull(data, "data is required.");

    try {
      var nonce = SecureRandoms.nextBytes(NONCE_SIZE);

      var cipher = Cipher.getInstance(CIPHER_ALGORITHM);
      cipher.init(Cipher.ENCRYPT_MODE, wrappingKey, new GCMParameterSpec(TAG_SIZE_BITS, nonce));

      if (aad != null) {
        cipher.updateAAD(aad);
      }

      var ciphertext = cipher.doFinal(data);
      return new ProtectedData(nonce, ciphertext);

    } catch (Exception ex) {
      throw new CryptoException("Unable to protect data.", ex);
    }
  }

  @Override
  public byte[] unprotect(ProtectedData protectedData, byte[] aad) {
    initialize();
    Arguments.notNull(protectedData, "protectedData is required.");

    var nonce = protectedData.nonce();
    Arguments.isTrue(nonce.length == NONCE_SIZE, "Invalid nonce length.");
    var ciphertext = protectedData.ciphertext();

    try {
      var cipher = Cipher.getInstance(CIPHER_ALGORITHM);
      cipher.init(Cipher.DECRYPT_MODE, wrappingKey, new GCMParameterSpec(TAG_SIZE_BITS, nonce));

      if (aad != null) {
        cipher.updateAAD(aad);
      }

      return cipher.doFinal(ciphertext);

    } catch (Exception ex) {
      throw new CryptoException("Unable to unprotect data.", ex);
    }
  }

  private static SecretKey newWrappingKey() {
    return CryptoUtils.randomSecretKey(32, "AES");
  }
}
