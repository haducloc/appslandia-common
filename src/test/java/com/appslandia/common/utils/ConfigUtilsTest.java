// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.utils;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 *
 * @author Loc Ha
 *
 */
public class ConfigUtilsTest {

  @Test
  void testToMultilineValues() {
    var input = """
        apple, banana
        // disabled value
        orange
        """;

    var actual = ConfigUtils.toMultilineValues(input, ',');
    Assertions.assertArrayEquals(new String[] { "apple", "banana", "orange" }, actual);
  }

  @Test
  void testToMultilineValuesMultipleValuesPerLine() {
    var input = """
        apple, banana
        orange, grape
        pear
        """;

    var actual = ConfigUtils.toMultilineValues(input, ',');
    Assertions.assertArrayEquals(new String[] { "apple", "banana", "orange", "grape", "pear" }, actual);
  }

  @Test
  void testToMultilineValuesComments() {
    var input = """
        apple
        // banana, grape
        orange
        """;

    var actual = ConfigUtils.toMultilineValues(input, ',');
    Assertions.assertArrayEquals(new String[] { "apple", "orange" }, actual);
  }

  @Test
  void testToMultilineValuesSingleLine() {
    var actual = ConfigUtils.toMultilineValues("apple, banana, orange", ',');
    Assertions.assertArrayEquals(new String[] { "apple", "banana", "orange" }, actual);
  }

  @Test
  void testToMultilineValuesSingleValue() {
    var actual = ConfigUtils.toMultilineValues("apple", ',');
    Assertions.assertArrayEquals(new String[] { "apple" }, actual);
  }

  @Test
  void testToMultilineValuesDifferentSeparator() {
    var input = """
        apple; banana
        orange
        """;

    var actual = ConfigUtils.toMultilineValues(input, ';');
    Assertions.assertArrayEquals(new String[] { "apple", "banana", "orange" }, actual);
  }

  @Test
  void testToMultilineValuesNull() {
    var actual = ConfigUtils.toMultilineValues(null, ',');

    Assertions.assertArrayEquals(StringUtils.EMPTY_ARRAY, actual);
  }

  @Test
  void testToConfig() {
    var input = """
        a=1
        b=2
        c=3
        """;

    var actual = ConfigUtils.toConfig(input, ',', '=');

    Assertions.assertEquals("1", actual.getString("a"));
    Assertions.assertEquals("2", actual.getString("b"));
    Assertions.assertEquals("3", actual.getString("c"));
  }

  @Test
  void testToConfigMultipleEntriesPerLine() {
    var input = """
        a=1, b=2
        c=3, d=4
        """;

    var actual = ConfigUtils.toConfig(input, ',', '=');

    Assertions.assertEquals("1", actual.getString("a"));
    Assertions.assertEquals("2", actual.getString("b"));
    Assertions.assertEquals("3", actual.getString("c"));
    Assertions.assertEquals("4", actual.getString("d"));
  }

  @Test
  void testToConfigMixedLinesAndSeparator() {
    var input = """
        a=1, b=2
        c=3
        d=4, e=5
        """;

    var actual = ConfigUtils.toConfig(input, ',', '=');

    Assertions.assertEquals("1", actual.getString("a"));
    Assertions.assertEquals("2", actual.getString("b"));
    Assertions.assertEquals("3", actual.getString("c"));
    Assertions.assertEquals("4", actual.getString("d"));
    Assertions.assertEquals("5", actual.getString("e"));
  }

  @Test
  void testToConfigComments() {
    var input = """
        a=1
        // b=2, c=3
        d=4
        """;

    var actual = ConfigUtils.toConfig(input, ',', '=');

    Assertions.assertEquals("1", actual.getString("a"));
    Assertions.assertEquals("4", actual.getString("d"));
    Assertions.assertNull(actual.getString("b"));
    Assertions.assertNull(actual.getString("c"));
  }

  @Test
  void testToConfigStripsValues() {
    var input = """
        a = 1, b = 2
        c = hello world
        """;

    var actual = ConfigUtils.toConfig(input, ',', '=');

    Assertions.assertEquals("1", actual.getString("a"));
    Assertions.assertEquals("2", actual.getString("b"));
    Assertions.assertEquals("hello world", actual.getString("c"));
  }

  @Test
  void testToConfigDuplicateKeysLastWins() {
    var input = """
        a=1
        a=2
        """;

    var actual = ConfigUtils.toConfig(input, ',', '=');

    Assertions.assertEquals("2", actual.getString("a"));
  }

  @Test
  void testToConfigInvalidEntriesIgnored() {
    var input = """
        a=1
        b=2
        """;

    var actual = ConfigUtils.toConfig(input, ',', '=');

    Assertions.assertEquals("1", actual.getString("a"));
    Assertions.assertEquals("2", actual.getString("b"));
  }

  @Test
  void testToConfigValueCanContainSeparator() {
    var input = """
        url=https://example.com?a=1
        name=test
        """;

    var actual = ConfigUtils.toConfig(input, ',', '=');

    Assertions.assertEquals("https://example.com?a=1", actual.getString("url"));
    Assertions.assertEquals("test", actual.getString("name"));
  }

  @Test
  void testToConfigNullValue() {
    var input = """
        a=
        b=2
        """;

    var actual = ConfigUtils.toConfig(input, ',', '=');

    Assertions.assertNull(actual.getString("a"));
    Assertions.assertEquals("2", actual.getString("b"));
  }

  @Test
  void testToSinglelineValues() {
    var value = """
        apple
        banana
        orange
        """;

    var result = ConfigUtils.toSinglelineValues(value, ',');

    Assertions.assertEquals("apple, banana, orange", result);
  }

  @Test
  void testToSinglelineValuesIgnoresCommentLines() {
    var value = """
        apple
        // disabled value
        banana
        orange
        """;

    var result = ConfigUtils.toSinglelineValues(value, ',');

    Assertions.assertEquals("apple, banana, orange", result);
  }

  @Test
  void testToSinglelineValuesSupportsExistingSeparators() {
    var value = """
        apple, banana
        orange
        """;

    var result = ConfigUtils.toSinglelineValues(value, ',');
    Assertions.assertEquals("apple, banana, orange", result);
  }

  @Test
  void testToSinglelineValuesSingleValue() {
    var result = ConfigUtils.toSinglelineValues("apple", ',');
    Assertions.assertEquals("apple", result);
  }

  @Test
  void testToSinglelineValuesNull() {
    var result = ConfigUtils.toSinglelineValues(null, ',');
    Assertions.assertNull(result);
  }
}
