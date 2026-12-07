// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import java.security.AlgorithmParameters;
import java.security.GeneralSecurityException;
import java.security.spec.AlgorithmParameterSpec;

/**
 *
 * @author Loc Ha
 *
 */
public class AlgParamSpecUtils {

  public static <T extends AlgorithmParameterSpec> T getParameterSpec(String algorithm, String provider,
      AlgorithmParameterSpec algParamSpec, Class<T> paramSpecClass) throws CryptoException {
    AlgorithmParameters impl = null;

    try {
      if (provider == null) {
        impl = AlgorithmParameters.getInstance(algorithm);
      } else {
        impl = AlgorithmParameters.getInstance(algorithm, provider);
      }

      if (algParamSpec != null) {
        impl.init(algParamSpec);
      }

      return impl.getParameterSpec(paramSpecClass);

    } catch (GeneralSecurityException ex) {
      throw new CryptoException(ex);
    }
  }
}
