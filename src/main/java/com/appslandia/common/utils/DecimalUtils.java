// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 *
 * @author Loc Ha
 *
 */
public class DecimalUtils {

  public static String toPlainString(double value) {
    return toPlainString(value, 1);
  }

  public static String toPlainString(double value, int minScale) {
    Arguments.isTrue(minScale >= 0);

    if (!Double.isFinite(value)) {
      return Double.toString(value);
    }

    var bd = new BigDecimal(Double.toString(value)).stripTrailingZeros();
    var str = bd.setScale(Math.max(minScale, bd.scale())).toPlainString();
    return isNegativeZero(value) ? "-" + str : str;
  }

  public static String toPlainString(float value) {
    return toPlainString(value, 1);
  }

  public static String toPlainString(float value, int minScale) {
    Arguments.isTrue(minScale >= 0);

    if (!Float.isFinite(value)) {
      return Float.toString(value);
    }

    var bd = new BigDecimal(Float.toString(value)).stripTrailingZeros();
    var str = bd.setScale(Math.max(minScale, bd.scale())).toPlainString();
    return isNegativeZero(value) ? "-" + str : str;
  }

  public static double round(double value, int scale, RoundingMode roundingMode) {
    if (!Double.isFinite(value)) {
      return value;
    }

    var bd = new BigDecimal(Double.toString(value));
    var roundedValue = bd.setScale(scale, roundingMode).doubleValue();
    return fixSign(roundedValue, value);
  }

  public static float round(float value, int scale, RoundingMode roundingMode) {
    if (!Float.isFinite(value)) {
      return value;
    }

    var bd = new BigDecimal(Float.toString(value));
    var roundedValue = bd.setScale(scale, roundingMode).floatValue();
    return fixSign(roundedValue, value);
  }

  public static double fixSign(double roundedValue, double value) {
    return roundedValue == 0.0d ? Math.copySign(0.0d, value) : roundedValue;
  }

  public static float fixSign(float roundedValue, float value) {
    return roundedValue == 0.0f ? Math.copySign(0.0f, value) : roundedValue;
  }

  public static boolean isNegativeZero(double value) {
    return Double.compare(value, -0.0d) == 0;
  }

  public static boolean isNegativeZero(float value) {
    return Float.compare(value, -0.0f) == 0;
  }

  public static boolean equals(double d1, double d2, double delta) {
    Arguments.isTrue(Double.isFinite(delta) && delta >= 0.0d);

    return (Double.compare(d1, d2) == 0) || (Math.abs(d1 - d2) <= delta);
  }

  public static boolean equals(float f1, float f2, float delta) {
    Arguments.isTrue(Float.isFinite(delta) && delta >= 0.0f);

    return (Float.compare(f1, f2) == 0) || (Math.abs(f1 - f2) <= delta);
  }

  public static boolean isFloatRange(double value) {
    if (!Double.isFinite(value)) {
      return false;
    }

    var absValue = Math.abs(value);
    return (absValue == 0.0d) || (absValue >= Float.MIN_VALUE && absValue <= Float.MAX_VALUE);
  }
}
