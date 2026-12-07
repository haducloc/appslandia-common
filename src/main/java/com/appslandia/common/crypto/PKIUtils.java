// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import java.io.PrintWriter;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.cert.Certificate;
import java.security.cert.CertificateEncodingException;

import com.appslandia.common.base.BaseEncoder;
import com.appslandia.common.base.StringOutput;
import com.appslandia.common.utils.Arguments;

/**
 *
 * @author Loc Ha
 *
 */
public class PKIUtils {

  public static final String PEM_PUBLIC_KEY = "PUBLIC KEY";
  public static final String PEM_PRIVATE_KEY = "PRIVATE KEY";
  public static final String PEM_CERTIFICATE = "CERTIFICATE";

  static final String BEGIN_MARKER = "-----BEGIN ";
  static final String END_MARKER = "-----END ";
  static final String MARKER_SUFFIX = "-----";

  public static byte[] toDerEncoded(String pem) {
    return BaseEncoder.BASE64_MIME.decode(extractPemData(pem));
  }

  public static String extractPemData(String pem) {
    Arguments.notNull(pem, "pem is required.");

    var beginIdx = pem.indexOf(BEGIN_MARKER);
    Arguments.isTrue(beginIdx >= 0, "The PEM is invalid.");

    var labelStartIdx = beginIdx + BEGIN_MARKER.length();
    var labelEndIdx = pem.indexOf(MARKER_SUFFIX, labelStartIdx);
    Arguments.isTrue(labelEndIdx >= 0, "The PEM is invalid.");

    var label = pem.substring(labelStartIdx, labelEndIdx).strip();
    Arguments.isTrue(!label.isEmpty(), "The PEM is invalid.");

    var dataStartIdx = labelEndIdx + MARKER_SUFFIX.length();

    var endMarker = END_MARKER + label + MARKER_SUFFIX;
    var endIdx = pem.indexOf(endMarker, dataStartIdx);
    Arguments.isTrue(endIdx >= 0, "The PEM is invalid.");

    var pemData = pem.substring(dataStartIdx, endIdx).strip();
    Arguments.isTrue(!pemData.isEmpty(), "The PEM data is empty.");

    return pemData;
  }

  public static String extractPemData(String pem, String label) {
    Arguments.notNull(pem, "pem is required.");
    Arguments.notNull(label, "label is required.");
    Arguments.isTrue(!label.isBlank(), "label is required.");

    var beginMarker = BEGIN_MARKER + label + MARKER_SUFFIX;
    var endMarker = END_MARKER + label + MARKER_SUFFIX;

    var beginIdx = pem.indexOf(beginMarker);
    Arguments.isTrue(beginIdx >= 0, "The PEM block was not found.");

    var dataStartIdx = beginIdx + beginMarker.length();

    var endIdx = pem.indexOf(endMarker, dataStartIdx);
    Arguments.isTrue(endIdx >= 0, "The PEM is invalid.");

    var pemData = pem.substring(dataStartIdx, endIdx).strip();
    Arguments.isTrue(!pemData.isEmpty(), "The PEM data is empty.");

    return pemData;
  }

  // PEM: Privacy-Enhanced Mail
  public static String toPemEncoded(byte[] der, String label) {
    Arguments.notNull(der, "der is required.");
    Arguments.notNull(label, "label is required.");
    Arguments.isTrue(!label.isBlank(), "label is required.");

    var pem = new StringOutput(der.length * 4 / 3 + 128);
    var pw = new PrintWriter(pem);

    pw.append(BEGIN_MARKER).append(label).println(MARKER_SUFFIX);
    pw.write(BaseEncoder.BASE64_MIME.encode(der));
    pw.println();
    pw.append(END_MARKER).append(label).print(MARKER_SUFFIX);

    pw.close();
    return pem.toString();
  }

  public static String toPemEncoded(PublicKey key) {
    Arguments.notNull(key, "key is required.");

    var keyBytes = key.getEncoded();
    Arguments.notNull(keyBytes, "key encoded bytes are unavailable.");

    return toPemEncoded(keyBytes, PEM_PUBLIC_KEY);
  }

  public static String toPemEncoded(PrivateKey key) {
    Arguments.notNull(key, "key is required.");

    var keyBytes = key.getEncoded();
    Arguments.notNull(keyBytes, "key encoded bytes are unavailable.");

    try {
      return toPemEncoded(keyBytes, PEM_PRIVATE_KEY);

    } finally {
      CryptoUtils.clear(keyBytes);
    }
  }

  public static String toPemEncoded(Certificate cert) throws CertificateEncodingException {
    Arguments.notNull(cert, "cert is required.");
    return toPemEncoded(cert.getEncoded(), PEM_CERTIFICATE);
  }
}
