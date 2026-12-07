// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.utils;

import java.math.RoundingMode;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 *
 * @author Loc Ha
 *
 */
public class DecimalUtilsTest {

  // toPlainString - double

  @Test
  public void test_toPlainString_double() {
    Assertions.assertEquals("12", DecimalUtils.toPlainString(12.0d, 0));
    Assertions.assertEquals("12.0", DecimalUtils.toPlainString(12.0d, 1));
    Assertions.assertEquals("12.000", DecimalUtils.toPlainString(12.0d, 3));

    Assertions.assertEquals("12.5", DecimalUtils.toPlainString(12.5d, 0));
    Assertions.assertEquals("12.5", DecimalUtils.toPlainString(12.5d, 1));
    Assertions.assertEquals("12.500", DecimalUtils.toPlainString(12.5d, 3));

    Assertions.assertEquals("12.34567", DecimalUtils.toPlainString(12.34567d, 3));

    Assertions.assertEquals("-12", DecimalUtils.toPlainString(-12.0d, 0));
    Assertions.assertEquals("-12.0", DecimalUtils.toPlainString(-12.0d, 1));
    Assertions.assertEquals("-12.500", DecimalUtils.toPlainString(-12.5d, 3));
  }

  @Test
  public void test_toPlainString_double_default() {
    Assertions.assertEquals("12.0", DecimalUtils.toPlainString(12.0d));
    Assertions.assertEquals("12.5", DecimalUtils.toPlainString(12.5d));
    Assertions.assertEquals("12.34567", DecimalUtils.toPlainString(12.34567d));

    Assertions.assertEquals("-12.0", DecimalUtils.toPlainString(-12.0d));
    Assertions.assertEquals("-12.5", DecimalUtils.toPlainString(-12.5d));

    Assertions.assertEquals("0.0", DecimalUtils.toPlainString(0.0d));
    Assertions.assertEquals("-0.0", DecimalUtils.toPlainString(-0.0d));

    Assertions.assertEquals("10000000.0", DecimalUtils.toPlainString(1.0E7d));
    Assertions.assertEquals("0.0000001", DecimalUtils.toPlainString(1.0E-7d));

    Assertions.assertEquals("NaN", DecimalUtils.toPlainString(Double.NaN));
    Assertions.assertEquals("Infinity", DecimalUtils.toPlainString(Double.POSITIVE_INFINITY));
    Assertions.assertEquals("-Infinity", DecimalUtils.toPlainString(Double.NEGATIVE_INFINITY));
  }

  @Test
  public void test_toPlainString_double_scientific() {
    Assertions.assertEquals("0.0000001", DecimalUtils.toPlainString(1.0E-7d, 0));
    Assertions.assertEquals("-0.0000001", DecimalUtils.toPlainString(-1.0E-7d, 1));

    Assertions.assertEquals("10000000", DecimalUtils.toPlainString(1.0E7d, 0));
    Assertions.assertEquals("10000000.0", DecimalUtils.toPlainString(1.0E7d, 1));
    Assertions.assertEquals("10000000.000", DecimalUtils.toPlainString(1.0E7d, 3));
  }

  @Test
  public void test_toPlainString_double_zero() {
    Assertions.assertEquals("0", DecimalUtils.toPlainString(0.0d, 0));
    Assertions.assertEquals("0.0", DecimalUtils.toPlainString(0.0d, 1));
    Assertions.assertEquals("0.000", DecimalUtils.toPlainString(0.0d, 3));

    Assertions.assertEquals("-0", DecimalUtils.toPlainString(-0.0d, 0));
    Assertions.assertEquals("-0.0", DecimalUtils.toPlainString(-0.0d, 1));
    Assertions.assertEquals("-0.000", DecimalUtils.toPlainString(-0.0d, 3));
  }

  @Test
  public void test_toPlainString_double_specialValues() {
    for (int minScale : new int[] { 0, 1, 3 }) {
      Assertions.assertEquals("NaN", DecimalUtils.toPlainString(Double.NaN, minScale));
      Assertions.assertEquals("Infinity", DecimalUtils.toPlainString(Double.POSITIVE_INFINITY, minScale));
      Assertions.assertEquals("-Infinity", DecimalUtils.toPlainString(Double.NEGATIVE_INFINITY, minScale));
    }
  }

  @Test
  public void test_toPlainString_double_invalid() {
    Assertions.assertThrows(IllegalArgumentException.class, () -> DecimalUtils.toPlainString(12.5d, -1));
    Assertions.assertThrows(IllegalArgumentException.class, () -> DecimalUtils.toPlainString(Double.NaN, -1));
    Assertions.assertThrows(IllegalArgumentException.class,
        () -> DecimalUtils.toPlainString(Double.POSITIVE_INFINITY, -1));
    Assertions.assertThrows(IllegalArgumentException.class,
        () -> DecimalUtils.toPlainString(Double.NEGATIVE_INFINITY, -1));
  }

  @Test
  public void test_toPlainString_double_roundTrip() {
    double[] values = { 0.0d, -0.0d, 0.1d, -0.1d, 12.345678901234567d, -0.00011133333222222234444421111111220001111d,
        Double.MIN_VALUE, -Double.MIN_VALUE, Double.MIN_NORMAL, -Double.MIN_NORMAL, Double.MAX_VALUE,
        -Double.MAX_VALUE };

    for (var value : values) {
      for (int minScale : new int[] { 0, 1, 3 }) {
        var str = DecimalUtils.toPlainString(value, minScale);
        var parsed = Double.parseDouble(str);

        Assertions.assertFalse(str.contains("E"));
        Assertions.assertFalse(str.contains("e"));

        Assertions.assertEquals(Double.doubleToRawLongBits(value), Double.doubleToRawLongBits(parsed));
      }
    }
  }

  // toPlainString - float

  @Test
  public void test_toPlainString_float() {
    Assertions.assertEquals("12", DecimalUtils.toPlainString(12.0f, 0));
    Assertions.assertEquals("12.0", DecimalUtils.toPlainString(12.0f, 1));
    Assertions.assertEquals("12.000", DecimalUtils.toPlainString(12.0f, 3));

    Assertions.assertEquals("12.5", DecimalUtils.toPlainString(12.5f, 0));
    Assertions.assertEquals("12.5", DecimalUtils.toPlainString(12.5f, 1));
    Assertions.assertEquals("12.500", DecimalUtils.toPlainString(12.5f, 3));

    Assertions.assertEquals("12.34567", DecimalUtils.toPlainString(12.34567f, 3));

    Assertions.assertEquals("-12", DecimalUtils.toPlainString(-12.0f, 0));
    Assertions.assertEquals("-12.0", DecimalUtils.toPlainString(-12.0f, 1));
    Assertions.assertEquals("-12.500", DecimalUtils.toPlainString(-12.5f, 3));

    // Ensure float is not promoted to double before conversion.
    Assertions.assertEquals("0.1", DecimalUtils.toPlainString(0.1f, 1));
  }

  @Test
  public void test_toPlainString_float_default() {
    Assertions.assertEquals("12.0", DecimalUtils.toPlainString(12.0f));
    Assertions.assertEquals("12.5", DecimalUtils.toPlainString(12.5f));
    Assertions.assertEquals("12.34567", DecimalUtils.toPlainString(12.34567f));

    Assertions.assertEquals("-12.0", DecimalUtils.toPlainString(-12.0f));
    Assertions.assertEquals("-12.5", DecimalUtils.toPlainString(-12.5f));

    Assertions.assertEquals("0.0", DecimalUtils.toPlainString(0.0f));
    Assertions.assertEquals("-0.0", DecimalUtils.toPlainString(-0.0f));

    Assertions.assertEquals("10000000.0", DecimalUtils.toPlainString(1.0E7f));
    Assertions.assertEquals("0.0000001", DecimalUtils.toPlainString(1.0E-7f));

    Assertions.assertEquals("0.1", DecimalUtils.toPlainString(0.1f));

    Assertions.assertEquals("NaN", DecimalUtils.toPlainString(Float.NaN));
    Assertions.assertEquals("Infinity", DecimalUtils.toPlainString(Float.POSITIVE_INFINITY));
    Assertions.assertEquals("-Infinity", DecimalUtils.toPlainString(Float.NEGATIVE_INFINITY));
  }

  @Test
  public void test_toPlainString_float_scientific() {
    Assertions.assertEquals("0.0000001", DecimalUtils.toPlainString(1.0E-7f, 0));
    Assertions.assertEquals("-0.0000001", DecimalUtils.toPlainString(-1.0E-7f, 1));

    Assertions.assertEquals("10000000", DecimalUtils.toPlainString(1.0E7f, 0));
    Assertions.assertEquals("10000000.0", DecimalUtils.toPlainString(1.0E7f, 1));
    Assertions.assertEquals("10000000.000", DecimalUtils.toPlainString(1.0E7f, 3));
  }

  @Test
  public void test_toPlainString_float_zero() {
    Assertions.assertEquals("0", DecimalUtils.toPlainString(0.0f, 0));
    Assertions.assertEquals("0.0", DecimalUtils.toPlainString(0.0f, 1));
    Assertions.assertEquals("0.000", DecimalUtils.toPlainString(0.0f, 3));

    Assertions.assertEquals("-0", DecimalUtils.toPlainString(-0.0f, 0));
    Assertions.assertEquals("-0.0", DecimalUtils.toPlainString(-0.0f, 1));
    Assertions.assertEquals("-0.000", DecimalUtils.toPlainString(-0.0f, 3));
  }

  @Test
  public void test_toPlainString_float_specialValues() {
    for (int minScale : new int[] { 0, 1, 3 }) {
      Assertions.assertEquals("NaN", DecimalUtils.toPlainString(Float.NaN, minScale));
      Assertions.assertEquals("Infinity", DecimalUtils.toPlainString(Float.POSITIVE_INFINITY, minScale));
      Assertions.assertEquals("-Infinity", DecimalUtils.toPlainString(Float.NEGATIVE_INFINITY, minScale));
    }
  }

  @Test
  public void test_toPlainString_float_invalid() {
    Assertions.assertThrows(IllegalArgumentException.class, () -> DecimalUtils.toPlainString(12.5f, -1));
    Assertions.assertThrows(IllegalArgumentException.class, () -> DecimalUtils.toPlainString(Float.NaN, -1));
    Assertions.assertThrows(IllegalArgumentException.class,
        () -> DecimalUtils.toPlainString(Float.POSITIVE_INFINITY, -1));
    Assertions.assertThrows(IllegalArgumentException.class,
        () -> DecimalUtils.toPlainString(Float.NEGATIVE_INFINITY, -1));
  }

  @Test
  public void test_toPlainString_float_roundTrip() {
    float[] values = { 0.0f, -0.0f, 0.1f, -0.1f, 12.345678f, -12.345678f, Float.MIN_VALUE, -Float.MIN_VALUE,
        Float.MIN_NORMAL, -Float.MIN_NORMAL, Float.MAX_VALUE, -Float.MAX_VALUE };

    for (var value : values) {
      for (int minScale : new int[] { 0, 1, 3 }) {
        var str = DecimalUtils.toPlainString(value, minScale);
        var parsed = Float.parseFloat(str);

        Assertions.assertFalse(str.contains("E"));
        Assertions.assertFalse(str.contains("e"));

        Assertions.assertEquals(Float.floatToRawIntBits(value), Float.floatToRawIntBits(parsed));
      }
    }
  }

  // round - double

  @Test
  public void test_round_double_halfEven() {
    Assertions.assertEquals(1.24d, DecimalUtils.round(1.235d, 2, RoundingMode.HALF_EVEN));
    Assertions.assertEquals(1.24d, DecimalUtils.round(1.245d, 2, RoundingMode.HALF_EVEN));

    Assertions.assertEquals(-1.24d, DecimalUtils.round(-1.235d, 2, RoundingMode.HALF_EVEN));
    Assertions.assertEquals(-1.24d, DecimalUtils.round(-1.245d, 2, RoundingMode.HALF_EVEN));

    Assertions.assertEquals(2.0d, DecimalUtils.round(2.5d, 0, RoundingMode.HALF_EVEN));
    Assertions.assertEquals(4.0d, DecimalUtils.round(3.5d, 0, RoundingMode.HALF_EVEN));
  }

  @Test
  public void test_round_double_halfUp() {
    Assertions.assertEquals(1.24d, DecimalUtils.round(1.235d, 2, RoundingMode.HALF_UP));
    Assertions.assertEquals(1.25d, DecimalUtils.round(1.245d, 2, RoundingMode.HALF_UP));
    Assertions.assertEquals(-1.25d, DecimalUtils.round(-1.245d, 2, RoundingMode.HALF_UP));
  }

  @Test
  public void test_round_double_otherModes() {
    Assertions.assertEquals(1.23d, DecimalUtils.round(1.239d, 2, RoundingMode.DOWN));
    Assertions.assertEquals(-1.23d, DecimalUtils.round(-1.239d, 2, RoundingMode.DOWN));

    Assertions.assertEquals(1.24d, DecimalUtils.round(1.231d, 2, RoundingMode.UP));
    Assertions.assertEquals(-1.24d, DecimalUtils.round(-1.231d, 2, RoundingMode.UP));

    Assertions.assertEquals(-1.23d, DecimalUtils.round(-1.234d, 2, RoundingMode.CEILING));
    Assertions.assertEquals(-1.24d, DecimalUtils.round(-1.234d, 2, RoundingMode.FLOOR));

    Assertions.assertEquals(1.23d, DecimalUtils.round(1.235d, 2, RoundingMode.HALF_DOWN));
    Assertions.assertEquals(-1.23d, DecimalUtils.round(-1.235d, 2, RoundingMode.HALF_DOWN));
  }

  @Test
  public void test_round_double_negativeScale() {
    Assertions.assertEquals(120.0d, DecimalUtils.round(123.45d, -1, RoundingMode.HALF_EVEN));
    Assertions.assertEquals(100.0d, DecimalUtils.round(123.45d, -2, RoundingMode.HALF_EVEN));
    Assertions.assertEquals(200.0d, DecimalUtils.round(150.0d, -2, RoundingMode.HALF_EVEN));
  }

  @Test
  public void test_round_double_zero() {
    var positive = DecimalUtils.round(0.0001d, 3, RoundingMode.HALF_EVEN);
    var negative = DecimalUtils.round(-0.0001d, 3, RoundingMode.HALF_EVEN);

    Assertions.assertEquals(0.0d, positive);
    Assertions.assertEquals(-0.0d, negative);

    Assertions.assertFalse(DecimalUtils.isNegativeZero(positive));
    Assertions.assertTrue(DecimalUtils.isNegativeZero(negative));

    Assertions.assertTrue(DecimalUtils.isNegativeZero(DecimalUtils.round(-0.0d, 3, RoundingMode.HALF_EVEN)));
  }

  @Test
  public void test_round_double_specialValues() {
    Assertions.assertTrue(Double.isNaN(DecimalUtils.round(Double.NaN, 2, RoundingMode.HALF_EVEN)));

    Assertions.assertEquals(Double.POSITIVE_INFINITY,
        DecimalUtils.round(Double.POSITIVE_INFINITY, 2, RoundingMode.HALF_EVEN));

    Assertions.assertEquals(Double.NEGATIVE_INFINITY,
        DecimalUtils.round(Double.NEGATIVE_INFINITY, 2, RoundingMode.HALF_EVEN));
  }

  @Test
  public void test_round_double_unnecessary() {
    Assertions.assertEquals(1.25d, DecimalUtils.round(1.25d, 2, RoundingMode.UNNECESSARY));

    Assertions.assertThrows(ArithmeticException.class, () -> DecimalUtils.round(1.234d, 2, RoundingMode.UNNECESSARY));
  }

  // round - float

  @Test
  public void test_round_float_halfEven() {
    Assertions.assertEquals(1.24f, DecimalUtils.round(1.235f, 2, RoundingMode.HALF_EVEN));
    Assertions.assertEquals(1.24f, DecimalUtils.round(1.245f, 2, RoundingMode.HALF_EVEN));

    Assertions.assertEquals(-1.24f, DecimalUtils.round(-1.235f, 2, RoundingMode.HALF_EVEN));
    Assertions.assertEquals(-1.24f, DecimalUtils.round(-1.245f, 2, RoundingMode.HALF_EVEN));

    Assertions.assertEquals(2.0f, DecimalUtils.round(2.5f, 0, RoundingMode.HALF_EVEN));
    Assertions.assertEquals(4.0f, DecimalUtils.round(3.5f, 0, RoundingMode.HALF_EVEN));
  }

  @Test
  public void test_round_float_halfUp() {
    Assertions.assertEquals(1.24f, DecimalUtils.round(1.235f, 2, RoundingMode.HALF_UP));
    Assertions.assertEquals(1.25f, DecimalUtils.round(1.245f, 2, RoundingMode.HALF_UP));
    Assertions.assertEquals(-1.25f, DecimalUtils.round(-1.245f, 2, RoundingMode.HALF_UP));
  }

  @Test
  public void test_round_float_otherModes() {
    Assertions.assertEquals(1.23f, DecimalUtils.round(1.239f, 2, RoundingMode.DOWN));
    Assertions.assertEquals(-1.23f, DecimalUtils.round(-1.239f, 2, RoundingMode.DOWN));

    Assertions.assertEquals(1.24f, DecimalUtils.round(1.231f, 2, RoundingMode.UP));
    Assertions.assertEquals(-1.24f, DecimalUtils.round(-1.231f, 2, RoundingMode.UP));

    Assertions.assertEquals(-1.23f, DecimalUtils.round(-1.234f, 2, RoundingMode.CEILING));
    Assertions.assertEquals(-1.24f, DecimalUtils.round(-1.234f, 2, RoundingMode.FLOOR));

    Assertions.assertEquals(1.23f, DecimalUtils.round(1.235f, 2, RoundingMode.HALF_DOWN));
    Assertions.assertEquals(-1.23f, DecimalUtils.round(-1.235f, 2, RoundingMode.HALF_DOWN));
  }

  @Test
  public void test_round_float_negativeScale() {
    Assertions.assertEquals(120.0f, DecimalUtils.round(123.45f, -1, RoundingMode.HALF_EVEN));
    Assertions.assertEquals(100.0f, DecimalUtils.round(123.45f, -2, RoundingMode.HALF_EVEN));
    Assertions.assertEquals(200.0f, DecimalUtils.round(150.0f, -2, RoundingMode.HALF_EVEN));
  }

  @Test
  public void test_round_float_zero() {
    var positive = DecimalUtils.round(0.0001f, 3, RoundingMode.HALF_EVEN);
    var negative = DecimalUtils.round(-0.0001f, 3, RoundingMode.HALF_EVEN);

    Assertions.assertEquals(0.0f, positive);
    Assertions.assertEquals(-0.0f, negative);

    Assertions.assertFalse(DecimalUtils.isNegativeZero(positive));
    Assertions.assertTrue(DecimalUtils.isNegativeZero(negative));

    Assertions.assertTrue(DecimalUtils.isNegativeZero(DecimalUtils.round(-0.0f, 3, RoundingMode.HALF_EVEN)));
  }

  @Test
  public void test_round_float_specialValues() {
    Assertions.assertTrue(Float.isNaN(DecimalUtils.round(Float.NaN, 2, RoundingMode.HALF_EVEN)));

    Assertions.assertEquals(Float.POSITIVE_INFINITY,
        DecimalUtils.round(Float.POSITIVE_INFINITY, 2, RoundingMode.HALF_EVEN));

    Assertions.assertEquals(Float.NEGATIVE_INFINITY,
        DecimalUtils.round(Float.NEGATIVE_INFINITY, 2, RoundingMode.HALF_EVEN));
  }

  @Test
  public void test_round_float_unnecessary() {
    Assertions.assertEquals(1.25f, DecimalUtils.round(1.25f, 2, RoundingMode.UNNECESSARY));

    Assertions.assertThrows(ArithmeticException.class, () -> DecimalUtils.round(1.234f, 2, RoundingMode.UNNECESSARY));
  }

  // fixSign

  @Test
  public void test_fixSign_double() {
    Assertions.assertEquals(-0.0d, DecimalUtils.fixSign(0.0d, -1.0d));
    Assertions.assertEquals(0.0d, DecimalUtils.fixSign(0.0d, 1.0d));

    Assertions.assertEquals(-0.0d, DecimalUtils.fixSign(0.0d, -0.0d));
    Assertions.assertEquals(0.0d, DecimalUtils.fixSign(-0.0d, 0.0d));

    Assertions.assertEquals(12.5d, DecimalUtils.fixSign(12.5d, -1.0d));
    Assertions.assertEquals(-12.5d, DecimalUtils.fixSign(-12.5d, 1.0d));

    Assertions.assertEquals(-0.0d, DecimalUtils.fixSign(0.0d, Double.NEGATIVE_INFINITY));
    Assertions.assertEquals(0.0d, DecimalUtils.fixSign(0.0d, Double.POSITIVE_INFINITY));
  }

  @Test
  public void test_fixSign_float() {
    Assertions.assertEquals(-0.0f, DecimalUtils.fixSign(0.0f, -1.0f));
    Assertions.assertEquals(0.0f, DecimalUtils.fixSign(0.0f, 1.0f));

    Assertions.assertEquals(-0.0f, DecimalUtils.fixSign(0.0f, -0.0f));
    Assertions.assertEquals(0.0f, DecimalUtils.fixSign(-0.0f, 0.0f));

    Assertions.assertEquals(12.5f, DecimalUtils.fixSign(12.5f, -1.0f));
    Assertions.assertEquals(-12.5f, DecimalUtils.fixSign(-12.5f, 1.0f));

    Assertions.assertEquals(-0.0f, DecimalUtils.fixSign(0.0f, Float.NEGATIVE_INFINITY));
    Assertions.assertEquals(0.0f, DecimalUtils.fixSign(0.0f, Float.POSITIVE_INFINITY));
  }

  // isNegativeZero

  @Test
  public void test_isNegativeZero_double() {
    Assertions.assertTrue(DecimalUtils.isNegativeZero(-0.0d));

    Assertions.assertFalse(DecimalUtils.isNegativeZero(0.0d));
    Assertions.assertFalse(DecimalUtils.isNegativeZero(1.0d));
    Assertions.assertFalse(DecimalUtils.isNegativeZero(-1.0d));

    Assertions.assertFalse(DecimalUtils.isNegativeZero(Double.MIN_VALUE));
    Assertions.assertFalse(DecimalUtils.isNegativeZero(-Double.MIN_VALUE));

    Assertions.assertFalse(DecimalUtils.isNegativeZero(Double.NaN));
    Assertions.assertFalse(DecimalUtils.isNegativeZero(Double.POSITIVE_INFINITY));
    Assertions.assertFalse(DecimalUtils.isNegativeZero(Double.NEGATIVE_INFINITY));
  }

  @Test
  public void test_isNegativeZero_float() {
    Assertions.assertTrue(DecimalUtils.isNegativeZero(-0.0f));

    Assertions.assertFalse(DecimalUtils.isNegativeZero(0.0f));
    Assertions.assertFalse(DecimalUtils.isNegativeZero(1.0f));
    Assertions.assertFalse(DecimalUtils.isNegativeZero(-1.0f));

    Assertions.assertFalse(DecimalUtils.isNegativeZero(Float.MIN_VALUE));
    Assertions.assertFalse(DecimalUtils.isNegativeZero(-Float.MIN_VALUE));

    Assertions.assertFalse(DecimalUtils.isNegativeZero(Float.NaN));
    Assertions.assertFalse(DecimalUtils.isNegativeZero(Float.POSITIVE_INFINITY));
    Assertions.assertFalse(DecimalUtils.isNegativeZero(Float.NEGATIVE_INFINITY));
  }

  // equals - double

  @Test
  public void test_equals_double() {
    Assertions.assertTrue(DecimalUtils.equals(1.0d, 1.0d, 0.0d));
    Assertions.assertFalse(DecimalUtils.equals(1.0d, 2.0d, 0.0d));

    Assertions.assertTrue(DecimalUtils.equals(1.0d, 1.125d, 0.125d));
    Assertions.assertFalse(DecimalUtils.equals(1.0d, 1.125d, 0.0625d));

    Assertions.assertTrue(DecimalUtils.equals(0.1d + 0.2d, 0.3d, 0.000001d));
    Assertions.assertTrue(DecimalUtils.equals(-0.0d, 0.0d, 0.0d));

    Assertions.assertTrue(DecimalUtils.equals(-1.0d, -1.125d, 0.125d));
    Assertions.assertTrue(DecimalUtils.equals(1.125d, 1.0d, 0.125d));
  }

  @Test
  public void test_equals_double_specialValues() {
    Assertions.assertTrue(DecimalUtils.equals(Double.NaN, Double.NaN, 0.0d));
    Assertions.assertFalse(DecimalUtils.equals(Double.NaN, 1.0d, 0.0d));

    Assertions.assertTrue(DecimalUtils.equals(Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, 0.0d));

    Assertions.assertTrue(DecimalUtils.equals(Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, 0.0d));

    Assertions.assertFalse(DecimalUtils.equals(Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 0.0d));

    Assertions.assertFalse(DecimalUtils.equals(Double.POSITIVE_INFINITY, 1.0d, 0.0d));

    Assertions.assertFalse(DecimalUtils.equals(Double.MAX_VALUE, -Double.MAX_VALUE, Double.MAX_VALUE));
  }

  @Test
  public void test_equals_double_invalidDelta() {
    Assertions.assertThrows(IllegalArgumentException.class, () -> DecimalUtils.equals(1.0d, 1.0d, -1.0d));

    Assertions.assertThrows(IllegalArgumentException.class, () -> DecimalUtils.equals(1.0d, 1.0d, Double.NaN));

    Assertions.assertThrows(IllegalArgumentException.class,
        () -> DecimalUtils.equals(1.0d, 1.0d, Double.POSITIVE_INFINITY));

    Assertions.assertThrows(IllegalArgumentException.class,
        () -> DecimalUtils.equals(1.0d, 1.0d, Double.NEGATIVE_INFINITY));
  }

  // equals - float

  @Test
  public void test_equals_float() {
    Assertions.assertTrue(DecimalUtils.equals(1.0f, 1.0f, 0.0f));
    Assertions.assertFalse(DecimalUtils.equals(1.0f, 2.0f, 0.0f));

    Assertions.assertTrue(DecimalUtils.equals(1.0f, 1.125f, 0.125f));
    Assertions.assertFalse(DecimalUtils.equals(1.0f, 1.125f, 0.0625f));

    Assertions.assertTrue(DecimalUtils.equals(0.1f + 0.2f, 0.3f, 0.000001f));
    Assertions.assertTrue(DecimalUtils.equals(-0.0f, 0.0f, 0.0f));

    Assertions.assertTrue(DecimalUtils.equals(-1.0f, -1.125f, 0.125f));
    Assertions.assertTrue(DecimalUtils.equals(1.125f, 1.0f, 0.125f));
  }

  @Test
  public void test_equals_float_specialValues() {
    Assertions.assertTrue(DecimalUtils.equals(Float.NaN, Float.NaN, 0.0f));
    Assertions.assertFalse(DecimalUtils.equals(Float.NaN, 1.0f, 0.0f));

    Assertions.assertTrue(DecimalUtils.equals(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY, 0.0f));

    Assertions.assertTrue(DecimalUtils.equals(Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY, 0.0f));

    Assertions.assertFalse(DecimalUtils.equals(Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, 0.0f));

    Assertions.assertFalse(DecimalUtils.equals(Float.POSITIVE_INFINITY, 1.0f, 0.0f));

    Assertions.assertFalse(DecimalUtils.equals(Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE));
  }

  @Test
  public void test_equals_float_invalidDelta() {
    Assertions.assertThrows(IllegalArgumentException.class, () -> DecimalUtils.equals(1.0f, 1.0f, -1.0f));

    Assertions.assertThrows(IllegalArgumentException.class, () -> DecimalUtils.equals(1.0f, 1.0f, Float.NaN));

    Assertions.assertThrows(IllegalArgumentException.class,
        () -> DecimalUtils.equals(1.0f, 1.0f, Float.POSITIVE_INFINITY));

    Assertions.assertThrows(IllegalArgumentException.class,
        () -> DecimalUtils.equals(1.0f, 1.0f, Float.NEGATIVE_INFINITY));
  }

  // isFloatRange

  @Test
  public void test_isFloatRange() {
    Assertions.assertTrue(DecimalUtils.isFloatRange(0.0d));
    Assertions.assertTrue(DecimalUtils.isFloatRange(-0.0d));

    Assertions.assertTrue(DecimalUtils.isFloatRange(1.0d));
    Assertions.assertTrue(DecimalUtils.isFloatRange(-1.0d));

    Assertions.assertTrue(DecimalUtils.isFloatRange(0.1d));
    Assertions.assertTrue(DecimalUtils.isFloatRange(-0.1d));
  }

  @Test
  public void test_isFloatRange_boundaries() {
    Assertions.assertTrue(DecimalUtils.isFloatRange(Float.MIN_VALUE));
    Assertions.assertTrue(DecimalUtils.isFloatRange(-Float.MIN_VALUE));

    Assertions.assertTrue(DecimalUtils.isFloatRange(Float.MIN_NORMAL));
    Assertions.assertTrue(DecimalUtils.isFloatRange(-Float.MIN_NORMAL));

    Assertions.assertTrue(DecimalUtils.isFloatRange(Float.MAX_VALUE));
    Assertions.assertTrue(DecimalUtils.isFloatRange(-Float.MAX_VALUE));

    Assertions.assertFalse(DecimalUtils.isFloatRange(Math.nextDown((double) Float.MIN_VALUE)));
    Assertions.assertFalse(DecimalUtils.isFloatRange(-Math.nextDown((double) Float.MIN_VALUE)));

    Assertions.assertFalse(DecimalUtils.isFloatRange(Math.nextUp((double) Float.MAX_VALUE)));
    Assertions.assertFalse(DecimalUtils.isFloatRange(-Math.nextUp((double) Float.MAX_VALUE)));

    Assertions.assertFalse(DecimalUtils.isFloatRange(Double.MIN_VALUE));
    Assertions.assertFalse(DecimalUtils.isFloatRange(-Double.MIN_VALUE));

    Assertions.assertFalse(DecimalUtils.isFloatRange(Double.MAX_VALUE));
    Assertions.assertFalse(DecimalUtils.isFloatRange(-Double.MAX_VALUE));
  }

  @Test
  public void test_isFloatRange_specialValues() {
    Assertions.assertFalse(DecimalUtils.isFloatRange(Double.NaN));
    Assertions.assertFalse(DecimalUtils.isFloatRange(Double.POSITIVE_INFINITY));
    Assertions.assertFalse(DecimalUtils.isFloatRange(Double.NEGATIVE_INFINITY));
  }
}
