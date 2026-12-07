// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.CharUtils;
import com.appslandia.common.utils.SecureRandoms;

/**
 *
 * @author Loc Ha
 *
 */
public class OTPUtils {

  private static final char[] GROUP_DIGITS = CharUtils.toCharRanges("0-9");

  private static final char[][] ALPHANUMERIC_GROUPS = new char[][] { GROUP_DIGITS, CharUtils.toCharRanges("A-Z") };

  public static char[] generateAlphanumeric(int length) {
    Arguments.isTrue(length >= 8, "length must be >= 8");
    return CharUtils.randomChars(length, ALPHANUMERIC_GROUPS, SecureRandoms.getInstance());
  }

  private static final char[][] NUMERIC_GROUPS = new char[][] { GROUP_DIGITS };

  public static char[] generateNumeric(int length) {
    Arguments.isTrue(length >= 6, "length must be >= 6");
    return CharUtils.randomChars(length, NUMERIC_GROUPS, SecureRandoms.getInstance());
  }
}
