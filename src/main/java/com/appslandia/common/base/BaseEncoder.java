// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.base;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HexFormat;

import com.appslandia.common.utils.Arguments;

/**
 *
 * @author Loc Ha
 *
 */
public enum BaseEncoder {

  HEX, BASE64, BASE64_NP, BASE64_URL, BASE64_URL_NP, BASE64_MIME, BASE64_MIME_NP;

  public String encode(byte[] message) {
    Arguments.notNull(message);

    if (this == HEX) {
      return HexFormat.of().formatHex(message);
    }

    return new String(getBase64Encoder().encode(message), StandardCharsets.US_ASCII);
  }

  public String encodeStringUtf8(String message) {
    Arguments.notNull(message);

    return encode(message.getBytes(StandardCharsets.UTF_8));
  }

  public byte[] decode(String encoded) {
    Arguments.notNull(encoded);

    if (this == HEX) {
      return HexFormat.of().parseHex(encoded);
    }

    return getBase64Decoder().decode(encoded.getBytes(StandardCharsets.US_ASCII));
  }

  public String decodeToStringUtf8(String encoded) {
    return new String(decode(encoded), StandardCharsets.UTF_8);
  }

  private Base64.Encoder getBase64Encoder() {
    return switch (this) {
    case BASE64 -> Base64.getEncoder();
    case BASE64_NP -> Base64.getEncoder().withoutPadding();

    case BASE64_URL -> Base64.getUrlEncoder();
    case BASE64_URL_NP -> Base64.getUrlEncoder().withoutPadding();

    case BASE64_MIME -> Base64.getMimeEncoder();
    case BASE64_MIME_NP -> Base64.getMimeEncoder().withoutPadding();

    default -> throw new IllegalStateException();
    };
  }

  private Base64.Decoder getBase64Decoder() {
    return switch (this) {
    case BASE64, BASE64_NP -> Base64.getDecoder();
    case BASE64_URL, BASE64_URL_NP -> Base64.getUrlDecoder();
    case BASE64_MIME, BASE64_MIME_NP -> Base64.getMimeDecoder();

    default -> throw new IllegalStateException();
    };
  }
}
