// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.utils;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.OffsetTime;
import java.time.YearMonth;
import java.time.ZonedDateTime;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.appslandia.common.base.Params;

/**
 *
 * @author Loc Ha
 *
 */
public class URLUtilsTest {

  @Test
  public void test_isRelativeUri() {
    for (var uri : new String[] { "/", "/app", "/app/index.html", "/app/index.html?p1=val1", "/app/index.html#section",
        "/app/index.html?p1=val1#section", "/a%20b", "/a/b/", "/../app", "/./app" }) {
      Assertions.assertTrue(URLUtils.isRelativeUri(uri), uri);
    }
  }

  @Test
  public void test_isRelativeUri_false() {
    for (var uri : new String[] { "", " ", "app/index.html", "./app", "../app", "?p1=val1", "#section", "//server",
        "//server/app", "///server/app", "http://server/app", "https://server/app", "file:/tmp/test.txt",
        "mailto:user@example.com", "javascript:alert(1)", "/a b", "/a\\b", "/a\nb", "/a\rb", "/a\tb", "/a%", "/a%2",
        "/a%GG" }) {
      Assertions.assertFalse(URLUtils.isRelativeUri(uri), uri);
    }
  }

  @Test
  public void test_isRelativeUri_null() {
    Assertions.assertThrows(RuntimeException.class, () -> URLUtils.isRelativeUri(null));
  }

  @Test
  public void test_toQueryParams() {
    Map<String, Object> params = new Params().set("p1", "val1").set("p2", "val 2").set("p3", null);

    var queryString = URLUtils.toQueryParams(params);
    Assertions.assertEquals("p1=val1&p2=val+2", queryString);
  }

  @Test
  public void test_toQueryParams_array() {
    Map<String, Object> params = new Params().set("p1", new String[] { "val1", null }).set("p2", "val2");

    var queryString = URLUtils.toQueryParams(params);
    Assertions.assertEquals("p1=val1&p1=&p2=val2", queryString);
  }

  @Test
  public void test_toQueryParams_null() {
    Assertions.assertNull(URLUtils.toQueryParams(null));
  }

  @Test
  public void test_toQueryParams_empty() {
    Assertions.assertNull(URLUtils.toQueryParams(new LinkedHashMap<>()));

    var params = new LinkedHashMap<String, Object>();
    params.put("p1", null);
    params.put("p2", null);

    Assertions.assertNull(URLUtils.toQueryParams(params));
  }

  @Test
  public void test_toQueryParams_emptyArrays() {
    var params = new LinkedHashMap<String, Object>();
    params.put("p1", new String[0]);
    params.put("p2", new int[0]);
    params.put("p3", new Object[0]);

    Assertions.assertNull(URLUtils.toQueryParams(params));

    params.put("p4", "val4");
    Assertions.assertEquals("p4=val4", URLUtils.toQueryParams(params));
  }

  @Test
  public void test_toQueryParams_skippedValues() {
    var params = new LinkedHashMap<String, Object>();
    params.put("p1", null);
    params.put("p2", "val2");
    params.put("p3", new String[0]);
    params.put("p4", null);
    params.put("p5", "val5");
    params.put("p6", new int[0]);

    Assertions.assertEquals("p2=val2&p5=val5", URLUtils.toQueryParams(params));
  }

  @Test
  public void test_toQueryParams_emptyStrings() {
    var params = new LinkedHashMap<String, Object>();
    params.put("p1", "");
    params.put("p2", " ");
    params.put("p3", "  ");
    params.put("p4", null);

    Assertions.assertEquals("p1=&p2=+&p3=++", URLUtils.toQueryParams(params));
  }

  @Test
  public void test_toQueryParams_nullArrayElements() {
    var params = new LinkedHashMap<String, Object>();
    params.put("p1", new String[] { null, null, null });
    params.put("p2", new String[] { "", null, "value" });

    Assertions.assertEquals("p1=&p1=&p1=&p2=&p2=&p2=value", URLUtils.toQueryParams(params));
  }

  @Test
  public void test_toQueryParams_primitiveArrays() {
    var params = new LinkedHashMap<String, Object>();
    params.put("int", new int[] { 1, 2, -3 });
    params.put("bool", new boolean[] { true, false });
    params.put("long", new long[] { Long.MIN_VALUE, Long.MAX_VALUE });

    Assertions.assertEquals(
        "int=1&int=2&int=-3&bool=true&bool=false" + "&long=-9223372036854775808&long=9223372036854775807",
        URLUtils.toQueryParams(params));
  }

  @Test
  public void test_toQueryParams_objectArrays() {
    var params = new LinkedHashMap<String, Object>();
    params.put("p1", new Integer[] { 1, null, 3 });
    params.put("p2", new Object[] { "abc", 123, true, null });

    Assertions.assertEquals("p1=1&p1=&p1=3&p2=abc&p2=123&p2=true&p2=", URLUtils.toQueryParams(params));
  }

  @Test
  public void test_toQueryParams_specialChars() {
    var params = new LinkedHashMap<String, Object>();
    params.put("a b", "x+y");
    params.put("a&b", "x=y");
    params.put("a=b", "x&y");
    params.put("a+b", "%/#?");
    params.put("~", "~");

    Assertions.assertEquals("a+b=x%2By&a%26b=x%3Dy&a%3Db=x%26y" + "&a%2Bb=%25%2F%23%3F&~=~",
        URLUtils.toQueryParams(params));
  }

  @Test
  public void test_toQueryParams_unicode() {
    var params = new LinkedHashMap<String, Object>();
    params.put("é", "é");
    params.put("emoji", "😀");

    Assertions.assertEquals("%C3%A9=%C3%A9&emoji=%F0%9F%98%80", URLUtils.toQueryParams(params));
  }

  @Test
  public void test_toQueryParams_order() {
    var params = new LinkedHashMap<String, Object>();
    params.put("z", 1);
    params.put("a", 2);
    params.put("b", new int[] { 3, 4 });

    Assertions.assertEquals("z=1&a=2&b=3&b=4", URLUtils.toQueryParams(params));
  }

  @Test
  public void test_toQueryParams_unsupportedValue() {
    var params = new LinkedHashMap<String, Object>();
    params.put("p1", "val1");
    params.put("p2", List.of("a", "b"));

    Assertions.assertThrows(IllegalArgumentException.class, () -> URLUtils.toQueryParams(params));
  }

  @Test
  public void test_addQueryParam() {
    var sb = new StringBuilder();

    URLUtils.addQueryParam(sb, "p1", "val1");
    Assertions.assertEquals("p1=val1", sb.toString());
  }

  @Test
  public void test_addQueryParam_existingBuffer() {
    var sb = new StringBuilder("p0=val0&");

    URLUtils.addQueryParam(sb, "p1", "val1");
    Assertions.assertEquals("p0=val0&p1=val1", sb.toString());
  }

  @Test
  public void test_addQueryParam_array() {
    var sb = new StringBuilder();

    URLUtils.addQueryParam(sb, "p1", new String[] { "val1", null, "val 3" });
    Assertions.assertEquals("p1=val1&p1=&p1=val+3", sb.toString());
  }

  @Test
  public void test_addQueryParam_emptyArray() {
    var sb = new StringBuilder("existing");

    URLUtils.addQueryParam(sb, "p1", new String[0]);
    Assertions.assertEquals("existing", sb.toString());
  }

  @Test
  public void test_addQueryParam_singleElementArray() {
    var sb = new StringBuilder();

    URLUtils.addQueryParam(sb, "p1", new String[] { "val1" });
    Assertions.assertEquals("p1=val1", sb.toString());
  }

  @Test
  public void test_addQueryParam_emptyString() {
    var sb = new StringBuilder();

    URLUtils.addQueryParam(sb, "p1", "");
    Assertions.assertEquals("p1=", sb.toString());
  }

  @Test
  public void test_addQueryParam_numbers() {
    assertQueryParam((byte) -128, "p=-128");
    assertQueryParam((short) 32767, "p=32767");
    assertQueryParam(Integer.MIN_VALUE, "p=-2147483648");
    assertQueryParam(Integer.MAX_VALUE, "p=2147483647");

    assertQueryParam(Long.MIN_VALUE, "p=-9223372036854775808");
    assertQueryParam(Long.MAX_VALUE, "p=9223372036854775807");

    assertQueryParam(12.5f, "p=12.5");
    assertQueryParam(12.5d, "p=12.5");

    assertQueryParam(-0.0f, "p=-0.0");
    assertQueryParam(-0.0d, "p=-0.0");

    assertQueryParam(new BigDecimal("12.00"), "p=12.00");
    assertQueryParam(new BigDecimal("1E+3"), "p=1E%2B3");

    assertQueryParam(new BigInteger("12345678901234567890"), "p=12345678901234567890");
  }

  @Test
  public void test_addQueryParam_specialNumbers() {
    assertQueryParam(Float.NaN, "p=NaN");
    assertQueryParam(Float.POSITIVE_INFINITY, "p=Infinity");
    assertQueryParam(Float.NEGATIVE_INFINITY, "p=-Infinity");

    assertQueryParam(Double.NaN, "p=NaN");
    assertQueryParam(Double.POSITIVE_INFINITY, "p=Infinity");
    assertQueryParam(Double.NEGATIVE_INFINITY, "p=-Infinity");
  }

  @Test
  public void test_addQueryParam_boolean() {
    assertQueryParam(true, "p=true");
    assertQueryParam(false, "p=false");
  }

  @Test
  public void test_addQueryParam_temporal() {
    assertQueryParam(LocalDate.of(2026, 12, 2), "p=2026-12-02");
    assertQueryParam(LocalTime.of(8, 30), "p=08%3A30");
    assertQueryParam(LocalDateTime.of(2026, 12, 2, 8, 30), "p=2026-12-02T08%3A30");

    assertQueryParam(OffsetTime.parse("08:30:00+07:00"), "p=08%3A30%2B07%3A00");
    assertQueryParam(OffsetDateTime.parse("2026-12-02T08:30:00+07:00"), "p=2026-12-02T08%3A30%2B07%3A00");

    assertQueryParam(Instant.EPOCH, "p=1970-01-01T00%3A00%3A00Z");
    assertQueryParam(YearMonth.of(2026, 12), "p=2026-12");

    assertQueryParam(ZonedDateTime.parse("2026-12-02T08:30:00+07:00[Asia/Ho_Chi_Minh]"),
        "p=2026-12-02T08%3A30%2B07%3A00%5BAsia%2FHo_Chi_Minh%5D");
  }

  @Test
  public void test_addQueryParam_duration() {
    assertQueryParam(Duration.ZERO, "p=PT0S");
    assertQueryParam(Duration.ofMinutes(5), "p=PT5M");
    assertQueryParam(Duration.ofSeconds(1, 500000000), "p=PT1.5S");
    assertQueryParam(Duration.ofSeconds(-1), "p=PT-1S");
  }

  @Test
  public void test_addQueryParam_enum() {
    assertQueryParam(Sample.VALUE, "p=VALUE");

    // Current implementation uses toString(), not name().
    assertQueryParam(Sample.CUSTOM, "p=custom+value");
  }

  @Test
  public void test_addQueryParam_uuid() {
    var uuid = UUID.fromString("12345678-1234-1234-1234-123456789abc");

    assertQueryParam(uuid, "p=12345678-1234-1234-1234-123456789abc");
  }

  @Test
  public void test_addQueryParam_basicArrays() {
    assertQueryParam(new byte[] { 1, -2 }, "p=1&p=-2");
    assertQueryParam(new short[] { 1, 2 }, "p=1&p=2");
    assertQueryParam(new int[] { 1, 2 }, "p=1&p=2");
    assertQueryParam(new long[] { 1L, 2L }, "p=1&p=2");

    assertQueryParam(new float[] { 1.5f, 2.5f }, "p=1.5&p=2.5");
    assertQueryParam(new double[] { 1.5d, 2.5d }, "p=1.5&p=2.5");
    assertQueryParam(new boolean[] { true, false }, "p=true&p=false");

    assertQueryParam(new BigDecimal[] { new BigDecimal("1.00"), new BigDecimal("2.50") }, "p=1.00&p=2.50");

    assertQueryParam(new LocalDate[] { LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31) },
        "p=2026-01-01&p=2026-12-31");

    assertQueryParam(new Sample[] { Sample.VALUE, Sample.CUSTOM }, "p=VALUE&p=custom+value");

    assertQueryParam(new Object[] { "abc", 123, true, null }, "p=abc&p=123&p=true&p=");
  }

  @Test
  public void test_addQueryParam_invalidName() {
    var sb = new StringBuilder();

    Assertions.assertThrows(RuntimeException.class, () -> URLUtils.addQueryParam(sb, null, "value"));
    Assertions.assertThrows(RuntimeException.class, () -> URLUtils.addQueryParam(sb, "", "value"));
    Assertions.assertEquals("", sb.toString());
  }

  @Test
  public void test_addQueryParam_nullValue() {
    var sb = new StringBuilder();

    Assertions.assertThrows(RuntimeException.class, () -> URLUtils.addQueryParam(sb, "p", null));

    Assertions.assertEquals("", sb.toString());
  }

  @Test
  public void test_addQueryParam_unsupportedTypes() {
    for (var value : new Object[] { new Object(), new StringBuilder("abc"), Character.valueOf('a'), new Date(0),
        List.of("a", "b"), Set.of("a", "b"), Map.of("a", "b"), List.of("a", "b").iterator(),
        (Iterable<String>) () -> List.of("a", "b").iterator(), List.of("a", "b").stream(), new char[] { 'a', 'b' },
        new Character[] { 'a', 'b' }, new Object[] { "valid", new Object() }, new Object[] { List.of("a") },
        new Object[] { Map.of("a", "b") }, new Object[] { new String[] { "a" } }, new int[][] { { 1, 2 }, { 3, 4 } },
        new String[][] { { "a", "b" } } }) {
      var sb = new StringBuilder();

      Assertions.assertThrows(IllegalArgumentException.class, () -> URLUtils.addQueryParam(sb, "p", value),
          value.getClass().getName());

      Assertions.assertEquals("", sb.toString());
    }
  }

  @Test
  public void test_addQueryParam_validationBeforeAppend() {
    var sb = new StringBuilder("existing=value");

    var value = new Object[] { "valid", 123, true, List.of("invalid") };

    Assertions.assertThrows(IllegalArgumentException.class, () -> URLUtils.addQueryParam(sb, "p", value));

    Assertions.assertEquals("existing=value", sb.toString());
  }

  @Test
  public void test_parseParams() {
    Map<String, Object> params = new Params().set("p1", "val1").set("p2", "val 2").set("p3", null);

    var queryString = URLUtils.toQueryParams(params);

    var decodedMap = URLUtils.parseParams(queryString, new HashMap<>());

    Assertions.assertEquals(2, decodedMap.size());

    Assertions.assertEquals("val1", decodedMap.get("p1"));
    Assertions.assertEquals("val 2", decodedMap.get("p2"));

    Assertions.assertFalse(decodedMap.containsKey("p3"));
  }

  @Test
  public void test_parseParams_array() {
    Map<String, Object> params = new Params().set("p1", new String[] { "val11", "val 12", null }).set("p2",
        new String[] { "val21", null, "val 22" });

    var queryString = URLUtils.toQueryParams(params);

    var decodedMap = URLUtils.parseParams(queryString, new HashMap<>());

    Assertions.assertTrue(decodedMap.containsKey("p1"));
    Assertions.assertInstanceOf(String[].class, decodedMap.get("p1"));

    Assertions.assertArrayEquals(new String[] { "val11", "val 12", null }, (String[]) decodedMap.get("p1"));

    Assertions.assertTrue(decodedMap.containsKey("p2"));
    Assertions.assertInstanceOf(String[].class, decodedMap.get("p2"));

    Assertions.assertArrayEquals(new String[] { "val21", null, "val 22" }, (String[]) decodedMap.get("p2"));
  }

  @Test
  public void test_parseParams_null() {
    var params = new LinkedHashMap<String, Object>();

    Assertions.assertSame(params, URLUtils.parseParams(null, params));
    Assertions.assertTrue(params.isEmpty());
  }

  @Test
  public void test_parseParams_empty() {
    var params = new LinkedHashMap<String, Object>();

    Assertions.assertSame(params, URLUtils.parseParams("", params));
    Assertions.assertTrue(params.isEmpty());
  }

  @Test
  public void test_parseParams_emptyValue() {
    var params = parse("p1=&p2=value");

    Assertions.assertEquals(2, params.size());

    Assertions.assertTrue(params.containsKey("p1"));
    Assertions.assertNull(params.get("p1"));

    Assertions.assertEquals("value", params.get("p2"));
  }

  @Test
  public void test_parseParams_emptyRepeatedValues() {
    var params = parse("p1=&p1=&p1=");

    Assertions.assertArrayEquals(new String[] { null, null, null }, (String[]) params.get("p1"));
  }

  @Test
  public void test_parseParams_firstValueNull() {
    var params = parse("p1=&p1=val1&p1=val2");

    Assertions.assertArrayEquals(new String[] { null, "val1", "val2" }, (String[]) params.get("p1"));
  }

  @Test
  public void test_parseParams_lastValueNull() {
    var params = parse("p1=val1&p1=val2&p1=");

    Assertions.assertArrayEquals(new String[] { "val1", "val2", null }, (String[]) params.get("p1"));
  }

  @Test
  public void test_parseParams_repeatedValues() {
    var params = parse("p1=a&p2=b&p1=c&p3=d&p1=e");

    Assertions.assertEquals(3, params.size());

    Assertions.assertArrayEquals(new String[] { "a", "c", "e" }, (String[]) params.get("p1"));

    Assertions.assertEquals("b", params.get("p2"));
    Assertions.assertEquals("d", params.get("p3"));

    Assertions.assertEquals(List.of("p1", "p2", "p3"), List.copyOf(params.keySet()));
  }

  @Test
  public void test_parseParams_encodedNames() {
    var params = parse("p1=a&%70%31=b&p%31=c");

    Assertions.assertEquals(1, params.size());

    Assertions.assertArrayEquals(new String[] { "a", "b", "c" }, (String[]) params.get("p1"));
  }

  @Test
  public void test_parseParams_caseSensitive() {
    var params = parse("p1=a&P1=b");

    Assertions.assertEquals(2, params.size());
    Assertions.assertEquals("a", params.get("p1"));
    Assertions.assertEquals("b", params.get("P1"));
  }

  @Test
  public void test_parseParams_specialChars() {
    var params = parse("a+b=x%2By&a%26b=x%3Dy&a%3Db=x%26y" + "&a%2Bb=%25%2F%23%3F");

    Assertions.assertEquals("x+y", params.get("a b"));
    Assertions.assertEquals("x=y", params.get("a&b"));
    Assertions.assertEquals("x&y", params.get("a=b"));
    Assertions.assertEquals("%/#?", params.get("a+b"));
  }

  @Test
  public void test_parseParams_spaces() {
    var params = parse("a=+&b=%20&c=++&d=+value+&e=%2B");

    Assertions.assertEquals(" ", params.get("a"));
    Assertions.assertEquals(" ", params.get("b"));
    Assertions.assertEquals("  ", params.get("c"));
    Assertions.assertEquals(" value ", params.get("d"));
    Assertions.assertEquals("+", params.get("e"));
  }

  @Test
  public void test_parseParams_unicode() {
    var params = parse("%C3%A9=%C3%A9&emoji=%F0%9F%98%80");

    Assertions.assertEquals("é", params.get("é"));
    Assertions.assertEquals("😀", params.get("emoji"));
  }

  @Test
  public void test_parseParams_controlChars() {
    var params = parse("p=%00%09%0A%0D");

    Assertions.assertEquals("\0\t\n\r", params.get("p"));
  }

  @Test
  public void test_parseParams_multipleEquals() {
    var params = parse("p1=a=b=c&p2==");

    Assertions.assertEquals("a=b=c", params.get("p1"));
    Assertions.assertEquals("=", params.get("p2"));
  }

  @Test
  public void test_parseParams_noDoubleDecoding() {
    var params = parse("a=%2520&b=%2526&c=%252B");

    Assertions.assertEquals("%20", params.get("a"));
    Assertions.assertEquals("%26", params.get("b"));
    Assertions.assertEquals("%2B", params.get("c"));
  }

  @Test
  public void test_parseParams_existingMap() {
    var params = new LinkedHashMap<String, Object>();
    params.put("p0", "val0");
    params.put("p1", "val1");

    var result = URLUtils.parseParams("p1=val2&p2=val3", params);

    Assertions.assertSame(params, result);
    Assertions.assertEquals("val0", params.get("p0"));

    Assertions.assertArrayEquals(new String[] { "val1", "val2" }, (String[]) params.get("p1"));
    Assertions.assertEquals("val3", params.get("p2"));
  }

  @Test
  public void test_parseParams_existingArray() {
    var params = new LinkedHashMap<String, Object>();
    params.put("p", new String[] { "a", null });

    URLUtils.parseParams("p=b&p=c", params);

    Assertions.assertArrayEquals(new String[] { "a", null, "b", "c" }, (String[]) params.get("p"));
  }

  @Test
  public void test_parseParams_existingNull() {
    var params = new LinkedHashMap<String, Object>();
    params.put("p", null);

    URLUtils.parseParams("p=value", params);

    Assertions.assertArrayEquals(new String[] { null, "value" }, (String[]) params.get("p"));
  }

  @Test
  public void test_parseParams_trailingSeparator() {
    // Current implementation permits one trailing separator.
    var params = parse("p1=val1&p2=val2&");

    Assertions.assertEquals(2, params.size());
    Assertions.assertEquals("val1", params.get("p1"));
    Assertions.assertEquals("val2", params.get("p2"));
  }

  @Test
  public void test_parseParams_invalidPairs() {
    for (var query : new String[] { " ", "p1", "=value", "=", "&", "&&", "&p1=val1", "p1=val1&&p2=val2", "p1=val1&&",
        "p1=val1&p2", "p1=val1&=val2" }) {
      Assertions.assertThrows(IllegalArgumentException.class, () -> parse(query), query);
    }
  }

  @Test
  public void test_parseParams_invalidEncoding() {
    for (var query : new String[] { "p=%", "p=%2", "p=%GG", "p=%+1", "p=%-0", "p=%-1", "p=%２１", "p=%20%", "p=%20%2",
        "%=value", "%2=value", "%GG=value", "%+1=value", "a=1&b=%GG" }) {
      Assertions.assertThrows(IllegalArgumentException.class, () -> parse(query), query);
    }
  }

  @Test
  public void test_parseParams_roundTrip() {
    var params = new LinkedHashMap<String, Object>();
    params.put("a b", "x+y&z");
    params.put("unicode", "Tiếng Việt 😀");
    params.put("array", new String[] { "a", null, "b c" });
    params.put("spaces", "  value  ");
    params.put("percent", "%20");

    var queryString = URLUtils.toQueryParams(params);
    var decoded = parse(queryString);

    Assertions.assertEquals(params.size(), decoded.size());

    Assertions.assertEquals(params.get("a b"), decoded.get("a b"));
    Assertions.assertEquals(params.get("unicode"), decoded.get("unicode"));
    Assertions.assertEquals(params.get("spaces"), decoded.get("spaces"));
    Assertions.assertEquals(params.get("percent"), decoded.get("percent"));

    Assertions.assertArrayEquals((String[]) params.get("array"), (String[]) decoded.get("array"));

    Assertions.assertEquals(queryString, URLUtils.toQueryParams(decoded));
  }

  @Test
  public void test_validQueryOrNull() {
    Assertions.assertEquals("p1=val1&p2=val2", URLUtils.validQueryOrNull("p1=val1&p2=val2"));

    Assertions.assertEquals("p1=val+1", URLUtils.validQueryOrNull("p1=val%201"));

    Assertions.assertEquals("p=%2F", URLUtils.validQueryOrNull("p=%2f"));

    Assertions.assertEquals("p=abc", URLUtils.validQueryOrNull("p=%61%62%63"));
  }

  @Test
  public void test_validQueryOrNull_nullOrEmpty() {
    Assertions.assertNull(URLUtils.validQueryOrNull(null));
    Assertions.assertNull(URLUtils.validQueryOrNull(""));
    Assertions.assertNull(URLUtils.validQueryOrNull(" "));
  }

  @Test
  public void test_validQueryOrNull_emptyValues() {
    // Empty scalar values are intentionally omitted.
    Assertions.assertNull(URLUtils.validQueryOrNull("a="));
    Assertions.assertNull(URLUtils.validQueryOrNull("a=&b="));

    Assertions.assertEquals("b=123", URLUtils.validQueryOrNull("a=&b=123"));

    Assertions.assertEquals("a=123", URLUtils.validQueryOrNull("a=123&b="));

    // Empty array elements are preserved.
    Assertions.assertEquals("a=&a=123", URLUtils.validQueryOrNull("a=&a=123"));

    Assertions.assertEquals("a=&a=", URLUtils.validQueryOrNull("a=&a="));

    // Whitespace is not an empty value.
    Assertions.assertEquals("a=+", URLUtils.validQueryOrNull("a=%20"));
  }

  @Test
  public void test_validQueryOrNull_repeatedValues() {
    Assertions.assertEquals("a=1&a=3&b=2", URLUtils.validQueryOrNull("a=1&b=2&a=3"));

    Assertions.assertEquals("a=1&a=2", URLUtils.validQueryOrNull("a=1&%61=2"));
  }

  @Test
  public void test_validQueryOrNull_failed() {
    for (var query : new String[] { "a", "=value", "&a=1", "a=1&&b=2", "a=%", "a=%2", "a=%GG", "a=%+1", "a=%-0",
        "a=%２１", "a=1&b" }) {
      Assertions.assertNull(URLUtils.validQueryOrNull(query), query);
    }
  }

  @Test
  public void test_validQueryOrNull_trailingSeparator() {
    Assertions.assertEquals("a=1&b=2", URLUtils.validQueryOrNull("a=1&b=2&"));
  }

  @Test
  public void test_toURL() {
    var url = URLUtils.toUrl("/app/index.html", new Params().set("p1", "val1"));

    Assertions.assertEquals("/app/index.html?p1=val1", url);

    url = URLUtils.toUrl("http://server/app/index.html", new Params().set("p1", "val1"));

    Assertions.assertEquals("http://server/app/index.html?p1=val1", url);

    url = URLUtils.toUrl("/app/index.html?p0=val0", new Params().set("p1", "val1"));

    Assertions.assertEquals("/app/index.html?p0=val0&p1=val1", url);

    url = URLUtils.toUrl("http://server/app/index.html?p0=val0", new Params().set("p1", "val1"));

    Assertions.assertEquals("http://server/app/index.html?p0=val0&p1=val1", url);
  }

  @Test
  public void test_toUrl_nullParameters() {
    var url = "/app/index.html?p0=val0#section";

    Assertions.assertSame(url, URLUtils.toUrl(url, null));
    Assertions.assertSame(url, URLUtils.toUrl(url, Map.of()));
  }

  @Test
  public void test_toUrl_skippedParameters() {
    var url = "/app/index.html?p0=val0#section";

    var params = new LinkedHashMap<String, Object>();
    params.put("p1", null);
    params.put("p2", new String[0]);

    Assertions.assertSame(url, URLUtils.toUrl(url, params));
  }

  @Test
  public void test_toUrl_relativePaths() {
    var params = new Params().set("p", "value");

    Assertions.assertEquals("/?p=value", URLUtils.toUrl("/", params));
    Assertions.assertEquals("/app?p=value", URLUtils.toUrl("/app", params));
    Assertions.assertEquals("app?p=value", URLUtils.toUrl("app", params));

    Assertions.assertEquals("./app?p=value", URLUtils.toUrl("./app", params));
    Assertions.assertEquals("../app?p=value", URLUtils.toUrl("../app", params));
    Assertions.assertEquals("?p=value", URLUtils.toUrl("", params));
  }

  @Test
  public void test_toUrl_absolutePaths() {
    var params = new Params().set("p", "value");

    Assertions.assertEquals("https://server?p=value", URLUtils.toUrl("https://server", params));
    Assertions.assertEquals("https://server/?p=value", URLUtils.toUrl("https://server/", params));

    Assertions.assertEquals("https://server:8443/app?p=value", URLUtils.toUrl("https://server:8443/app", params));
    Assertions.assertEquals("http://[::1]:8080/app?p=value", URLUtils.toUrl("http://[::1]:8080/app", params));
    Assertions.assertEquals("https://user@server/app?p=value", URLUtils.toUrl("https://user@server/app", params));
  }

  @Test
  public void test_toUrl_networkPath() {
    var params = new Params().set("p", "value");

    Assertions.assertEquals("//server/app?p=value", URLUtils.toUrl("//server/app", params));

    Assertions.assertEquals("//server:8080/app?a=1&p=value#section",
        URLUtils.toUrl("//server:8080/app?a=1#section", params));
  }

  @Test
  public void test_toUrl_fileUri() {
    var params = new Params().set("p", "value");

    Assertions.assertEquals("file:/tmp/test.txt?p=value", URLUtils.toUrl("file:/tmp/test.txt", params));
    Assertions.assertEquals("file:///tmp/test.txt?p=value", URLUtils.toUrl("file:///tmp/test.txt", params));
  }

  @Test
  public void test_toUrl_emptyQuery() {
    var params = new Params().set("p", "value");

    Assertions.assertEquals("/app?p=value", URLUtils.toUrl("/app?", params));
    Assertions.assertEquals("/app?p=value#section", URLUtils.toUrl("/app?#section", params));
    Assertions.assertEquals("?p=value", URLUtils.toUrl("?", params));
  }

  @Test
  public void test_toUrl_fragment() {
    var params = new Params().set("p", "value");

    Assertions.assertEquals("/app?p=value#section", URLUtils.toUrl("/app#section", params));
    Assertions.assertEquals("/app?a=1&p=value#section", URLUtils.toUrl("/app?a=1#section", params));
    Assertions.assertEquals("/app?p=value#", URLUtils.toUrl("/app#", params));

    Assertions.assertEquals("/app?p=value#section?x=1&y=2", URLUtils.toUrl("/app#section?x=1&y=2", params));
    Assertions.assertEquals("?p=value#section", URLUtils.toUrl("#section", params));
  }

  @Test
  public void test_toUrl_preserveEncoding() {
    var params = new Params().set("p", "a b");

    Assertions.assertEquals("/a%20b/%2F?a=%2f&b=%20&p=a+b#x%20y",
        URLUtils.toUrl("/a%20b/%2F?a=%2f&b=%20#x%20y", params));

    Assertions.assertEquals("/app%23name?p=a+b#section", URLUtils.toUrl("/app%23name#section", params));

    Assertions.assertEquals("/app%3Fname?p=a+b", URLUtils.toUrl("/app%3Fname", params));
  }

  @Test
  public void test_toUrl_existingQuery() {
    var params = new Params().set("p", "new");

    Assertions.assertEquals("/app?p=old&p=new", URLUtils.toUrl("/app?p=old", params));
    Assertions.assertEquals("/app?p=old&p=&p=new", URLUtils.toUrl("/app?p=old&p=", params));

    // Existing raw query strings are preserved.
    Assertions.assertEquals("/app?flag&p=new", URLUtils.toUrl("/app?flag", params));
  }

  @Test
  public void test_toUrl_arrays() {
    var params = new LinkedHashMap<String, Object>();
    params.put("p1", new String[] { "a", null, "b" });
    params.put("p2", new int[] { 1, 2 });

    Assertions.assertEquals("/app?p0=0&p1=a&p1=&p1=b&p2=1&p2=2#section", URLUtils.toUrl("/app?p0=0#section", params));
  }

  @Test
  public void test_toUrl_emptyValues() {
    var params = new LinkedHashMap<String, Object>();
    params.put("p1", null);
    params.put("p2", "");
    params.put("p3", new String[0]);
    params.put("p4", new String[] { null, "value" });

    Assertions.assertEquals("/app?p2=&p4=&p4=value", URLUtils.toUrl("/app", params));
  }

  @Test
  public void test_toUrl_encodedParameters() {
    var params = new Params().set("a b", "x+y&z");

    Assertions.assertEquals("/app?a+b=x%2By%26z", URLUtils.toUrl("/app", params));
  }

  @Test
  public void test_toUrl_opaqueUri() {
    var params = new Params().set("p", "value");

    for (var uri : new String[] { "mailto:user@example.com", "urn:isbn:1234567890", "tel:+1234567890" }) {
      Assertions.assertThrows(IllegalArgumentException.class, () -> URLUtils.toUrl(uri, params), uri);
    }
  }

  @Test
  public void test_toUrl_invalidUri() {
    var params = new Params().set("p", "value");

    for (var uri : new String[] { "/a b", "/a\\b", "/a%", "/a%2", "/a%GG", "http://[invalid", "/app#first#second" }) {
      Assertions.assertThrows(IllegalArgumentException.class, () -> URLUtils.toUrl(uri, params), uri);
    }
  }

  @Test
  public void test_toUrl_unsupportedValues() {
    var params = new LinkedHashMap<String, Object>();
    params.put("p", List.of("a", "b"));

    Assertions.assertThrows(IllegalArgumentException.class, () -> URLUtils.toUrl("/app", params));
  }

  private static void assertQueryParam(Object value, String expected) {
    var sb = new StringBuilder();

    URLUtils.addQueryParam(sb, "p", value);
    Assertions.assertEquals(expected, sb.toString());
  }

  private static Map<String, Object> parse(String queryString) {
    return URLUtils.parseParams(queryString, new LinkedHashMap<>());
  }

  private enum Sample {
    VALUE, CUSTOM {
      @Override
      public String toString() {
        return "custom value";
      }
    }
  }
}
