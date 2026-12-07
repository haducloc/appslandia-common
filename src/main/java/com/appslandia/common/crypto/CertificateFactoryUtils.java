// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.security.GeneralSecurityException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;

/**
 *
 * @author Loc Ha
 *
 */
public class CertificateFactoryUtils {

  public static X509Certificate toX509Certificate(InputStream certInDer) throws CryptoException {
    return toX509Certificate(certInDer, null);
  }

  public static X509Certificate toX509Certificate(InputStream certInDer, String provider) throws CryptoException {
    try {
      var factory = provider == null ? CertificateFactory.getInstance("X.509")
          : CertificateFactory.getInstance("X.509", provider);

      return (X509Certificate) factory.generateCertificate(certInDer);

    } catch (GeneralSecurityException ex) {
      throw new CryptoException(ex);
    }
  }

  public static X509Certificate toX509Certificate(String certInPem) throws CryptoException {
    return toX509Certificate(certInPem, null);
  }

  public static X509Certificate toX509Certificate(String certInPem, String provider) throws CryptoException {
    var der = PKIUtils.toDerEncoded(certInPem);
    return toX509Certificate(new ByteArrayInputStream(der), provider);
  }
}
