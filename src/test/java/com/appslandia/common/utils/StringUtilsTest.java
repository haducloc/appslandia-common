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
public class StringUtilsTest {

  @Test
  public void test_constants() {
    Assertions.assertTrue(StringUtils.EMPTY_STRING.length() == 0);
    Assertions.assertTrue(StringUtils.EMPTY_ARRAY.length == 0);
  }

  @Test
  public void testMaskStart() {

    Assertions.assertEquals("****567890", StringUtils.maskStart("1234567890", 4));
    Assertions.assertEquals("**********", StringUtils.maskStart("1234567890", 10));
    Assertions.assertEquals("**********", StringUtils.maskStart("1234567890", 20));

    Assertions.assertEquals("1234567890", StringUtils.maskStart("1234567890", 0));
    Assertions.assertEquals("1234567890", StringUtils.maskStart("1234567890", -1));

    Assertions.assertEquals("", StringUtils.maskStart("", 4));
    Assertions.assertNull(StringUtils.maskStart(null, 4));
  }

  @Test
  public void testMaskEnd() {

    Assertions.assertEquals("123456****", StringUtils.maskEnd("1234567890", 4));
    Assertions.assertEquals("**********", StringUtils.maskEnd("1234567890", 10));
    Assertions.assertEquals("**********", StringUtils.maskEnd("1234567890", 20));

    Assertions.assertEquals("1234567890", StringUtils.maskEnd("1234567890", 0));
    Assertions.assertEquals("1234567890", StringUtils.maskEnd("1234567890", -1));

    Assertions.assertEquals("", StringUtils.maskEnd("", 4));
    Assertions.assertNull(StringUtils.maskEnd(null, 4));
  }

  @Test
  public void testMaskExceptStart() {

    Assertions.assertEquals("1234******", StringUtils.maskExceptStart("1234567890", 4));
    Assertions.assertEquals("1234567890", StringUtils.maskExceptStart("1234567890", 10));
    Assertions.assertEquals("1234567890", StringUtils.maskExceptStart("1234567890", 20));

    Assertions.assertEquals("**********", StringUtils.maskExceptStart("1234567890", 0));
    Assertions.assertEquals("**********", StringUtils.maskExceptStart("1234567890", -1));

    Assertions.assertEquals("", StringUtils.maskExceptStart("", 4));
    Assertions.assertNull(StringUtils.maskExceptStart(null, 4));
  }

  @Test
  public void testMaskExceptEnd() {

    Assertions.assertEquals("******7890", StringUtils.maskExceptEnd("1234567890", 4));
    Assertions.assertEquals("1234567890", StringUtils.maskExceptEnd("1234567890", 10));
    Assertions.assertEquals("1234567890", StringUtils.maskExceptEnd("1234567890", 20));

    Assertions.assertEquals("**********", StringUtils.maskExceptEnd("1234567890", 0));
    Assertions.assertEquals("**********", StringUtils.maskExceptEnd("1234567890", -1));

    Assertions.assertEquals("", StringUtils.maskExceptEnd("", 4));
    Assertions.assertNull(StringUtils.maskExceptEnd(null, 4));
  }
}
