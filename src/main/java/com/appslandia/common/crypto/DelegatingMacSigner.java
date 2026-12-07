// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import com.appslandia.common.base.InitializingException;
import com.appslandia.common.base.InitializingSupport;
import com.appslandia.common.utils.Arguments;

/**
 *
 * @author Loc Ha
 *
 */
public class DelegatingMacSigner implements Signer {

  final String family;
  final MacService macService;

  public DelegatingMacSigner(String family, MacService macService) {
    this.family = Arguments.notNull(family);
    this.macService = Arguments.notNull(macService);
  }

  @Override
  public InitializingSupport initialize() throws InitializingException {
    return this;
  }

  @Override
  public String sign(byte[] message) throws CryptoException {
    return macService.sign(family, message);
  }

  @Override
  public boolean verify(byte[] message, String signature) throws CryptoException {
    return macService.verify(family, message, signature);
  }
}
