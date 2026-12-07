// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import javax.crypto.SecretKey;

import com.appslandia.common.base.DestroyingException;
import com.appslandia.common.base.DestroyingSupport;
import com.appslandia.common.base.InitializingObject;
import com.appslandia.common.utils.Arguments;

/**
 *
 * @author Loc Ha
 *
 */
public abstract class MemoryDataProtector extends InitializingObject implements DestroyingSupport {

  protected final SecretKey wrappingKey;

  protected MemoryDataProtector(SecretKey wrappingKey) {
    Arguments.notNull(wrappingKey, "wrappingKey is required.");

    this.wrappingKey = wrappingKey;
  }

  public abstract ProtectedData protect(byte[] data, byte[] aad);

  public abstract byte[] unprotect(ProtectedData protectedData, byte[] aad);

  @Override
  public void destroy() throws DestroyingException {
    CryptoUtils.destroy(wrappingKey);
  }
}
