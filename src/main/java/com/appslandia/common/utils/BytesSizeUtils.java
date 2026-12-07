// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 *
 * @author Loc Ha
 *
 */
public class BytesSizeUtils {

  private static final Pattern SIZE_UNIT_PATTERN = Pattern.compile("(\\d+(?:\\.\\d+)?)([TGMK]i?B|B)\\s*",
      Pattern.CASE_INSENSITIVE);

  // @formatter:off
  private static final Map<String, Long> SIZE_UNIT_MULTIPLIERS = Map.ofEntries(
      Map.entry("TIB", 1_099_511_627_776L),
      Map.entry("GIB", 1_073_741_824L),
      Map.entry("MIB", 1_048_576L),
      Map.entry("KIB", 1_024L),

      Map.entry("TB", 1_000_000_000_000L),
      Map.entry("GB", 1_000_000_000L),
      Map.entry("MB", 1_000_000L),
      Map.entry("KB", 1_000L),

      Map.entry("B", 1L)
  );
  // @formatter:on

  public static long translateToBytes(String sizeAmt) {
    Arguments.notNull(sizeAmt, "sizeAmt is required.");

    var result = BigDecimal.ZERO;
    var matcher = SIZE_UNIT_PATTERN.matcher(sizeAmt);
    var lastEnd = 0;

    while (matcher.find()) {
      Arguments.isTrue(matcher.start() == lastEnd, "sizeAmt '{}' is invalid.", sizeAmt);

      var amount = new BigDecimal(matcher.group(1));
      var unit = matcher.group(2).toUpperCase(Locale.ROOT);

      var multiplier = SIZE_UNIT_MULTIPLIERS.get(unit);
      Asserts.notNull(multiplier);

      result = result.add(amount.multiply(BigDecimal.valueOf(multiplier)));
      lastEnd = matcher.end();
    }

    Arguments.isTrue(lastEnd > 0 && lastEnd == sizeAmt.length(), "sizeAmt '{}' is invalid.", sizeAmt);

    return result.setScale(0, RoundingMode.CEILING).longValueExact();
  }
}
