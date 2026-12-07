// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.csv;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.appslandia.common.base.Out;

/**
 *
 * @author Loc Ha
 *
 */
public class CsvProcessorTest {

  @Test
  public void test_null() {
    var csv = new CsvProcessor();

    String csvContent = null;
    var escaped = csv.escape(csvContent);
    Assertions.assertEquals("", escaped);
  }

  @Test
  public void test_writeNull() {
    var csv = new CsvProcessor().setWriteNull(true);

    String csvContent = null;
    var escaped = csv.escape(csvContent);
    Assertions.assertEquals("null", escaped);
  }

  @Test
  public void test_empty() {
    var csv = new CsvProcessor();

    var csvContent = "";
    var escaped = csv.escape(csvContent);
    Assertions.assertEquals("", escaped);
  }

  @Test
  public void test_blank() {
    var csv = new CsvProcessor();

    var csvContent = " ";
    var escaped = csv.escape(csvContent);
    Assertions.assertEquals(" ", escaped);
  }

  @Test
  public void test_wrapped() {
    var csv = new CsvProcessor();

    var csvContent = "abc";
    var escaped = csv.escape(csvContent);

    Assertions.assertEquals("abc", escaped);
  }

  @Test
  public void test_comma() {
    var csv = new CsvProcessor();

    var csvContent = "abc,def";
    var escaped = csv.escape(csvContent);

    Assertions.assertEquals("\"abc,def\"", escaped);
  }

  @Test
  public void test_quotes() {
    var csv = new CsvProcessor();

    var csvContent = "abc\"def";
    var escaped = csv.escape(csvContent);

    Assertions.assertEquals("\"abc\"\"def\"", escaped);
  }

  @Test
  public void test_crLf() {
    var csv = new CsvProcessor();

    var csvContent = "abc\r\ndef";
    var escaped = csv.escape(csvContent);

    Assertions.assertEquals("\"abc\r\ndef\"", escaped);
  }

  @Test
  public void test_escCrLf() {
    var csv = new CsvProcessor().setEscCrLf(true);

    var csvContent = "abc\r\ndef";
    var escaped = csv.escape(csvContent);

    Assertions.assertEquals("\"abc\\r\\ndef\"", escaped);
  }

  @Test
  public void test_separator() {
    var csv = new CsvProcessor().setSeparator(';');

    var csvContent = "abc;def";
    var escaped = csv.escape(csvContent);

    Assertions.assertEquals("\"abc;def\"", escaped);
  }

  @Test
  public void test_parse() {
    var csv = new CsvProcessor();
    var csvContent = "abc\r\n";

    try {
      var records = csv.parseRecords(new BufferedReader(new StringReader(csvContent)), false, null);
      Assertions.assertTrue(records.size() == 1);

      var rec = records.get(0);
      Assertions.assertTrue(rec.length() == 1);
      Assertions.assertEquals("abc", rec.getString(0));

    } catch (Exception ex) {
      Assertions.fail(ex);
    }
  }

  @Test
  public void test_parse_empty() {
    var csv = new CsvProcessor();
    var csvContent = "\r\n";

    try {
      var records = csv.parseRecords(new BufferedReader(new StringReader(csvContent)), false, null);
      Assertions.assertTrue(records.size() == 1);

      var rec = records.get(0);
      Assertions.assertTrue(rec.length() == 1);
      Assertions.assertNull(rec.getString(0));

    } catch (Exception ex) {
      Assertions.fail(ex);
    }
  }

  @Test
  public void test_parse_blank() {
    var csv = new CsvProcessor();
    var csvContent = " \r\n";

    try {
      var records = csv.parseRecords(new BufferedReader(new StringReader(csvContent)), false, null);
      Assertions.assertTrue(records.size() == 1);

      var rec = records.get(0);
      Assertions.assertTrue(rec.length() == 1);
      Assertions.assertNull(rec.getString(0));

    } catch (Exception ex) {
      Assertions.fail(ex);
    }
  }

  @Test
  public void test_parse_null() {
    var csv = new CsvProcessor();
    var csvContent = "null\r\n";

    try {
      var records = csv.parseRecords(new BufferedReader(new StringReader(csvContent)), false, null);
      Assertions.assertTrue(records.size() == 1);

      var rec = records.get(0);
      Assertions.assertTrue(rec.length() == 1);
      Assertions.assertEquals("null", rec.getString(0));

    } catch (Exception ex) {
      Assertions.fail(ex);
    }
  }

  @Test
  public void test_parse_writeNull() {
    var csv = new CsvProcessor().setWriteNull(true);
    var csvContent = "null\r\n";

    try {
      var records = csv.parseRecords(new BufferedReader(new StringReader(csvContent)), false, null);
      Assertions.assertTrue(records.size() == 1);

      var rec = records.get(0);
      Assertions.assertTrue(rec.length() == 1);
      Assertions.assertNull(rec.getString(0));

    } catch (Exception ex) {
      Assertions.fail(ex);
    }
  }

  @Test
  public void test_parse_crLf() {
    var csv = new CsvProcessor().setEscCrLf(true);

    var csvContent = "abc\\r\\ndef\r\n";

    try {
      var records = csv.parseRecords(new BufferedReader(new StringReader(csvContent)), false, null);
      Assertions.assertTrue(records.size() == 1);

      var rec = records.get(0);
      Assertions.assertTrue(rec.length() == 1);
      Assertions.assertEquals("abc\r\ndef", rec.getString(0));

    } catch (Exception ex) {
      Assertions.fail(ex);
    }
  }

  @Test
  public void test_escape_numbers() {
    var csv = new CsvProcessor();

    Assertions.assertEquals("-128", csv.escape(Byte.MIN_VALUE));
    Assertions.assertEquals("32767", csv.escape(Short.MAX_VALUE));
    Assertions.assertEquals("-2147483648", csv.escape(Integer.MIN_VALUE));
    Assertions.assertEquals("9223372036854775807", csv.escape(Long.MAX_VALUE));

    Assertions.assertEquals("123456789012345678901234567890",
        csv.escape(new BigInteger("123456789012345678901234567890")));

    Assertions.assertEquals("12.00", csv.escape(new BigDecimal("12.00")));
    Assertions.assertEquals("1000", csv.escape(new BigDecimal("1E+3")));
    Assertions.assertEquals("0.0000001", csv.escape(new BigDecimal("1E-7")));
    Assertions.assertEquals("0.00", csv.escape(new BigDecimal("0.00")));
  }

  @Test
  public void test_escape_double() {
    var csv = new CsvProcessor();

    Assertions.assertEquals("12.0", csv.escape(12.0d));
    Assertions.assertEquals("12.5", csv.escape(12.5d));
    Assertions.assertEquals("0.0000001", csv.escape(1E-7d));
    Assertions.assertEquals("10000000.0", csv.escape(1E7d));

    Assertions.assertEquals("0.0", csv.escape(0.0d));
    Assertions.assertEquals("-0.0", csv.escape(-0.0d));

    Assertions.assertEquals("NaN", csv.escape(Double.NaN));
    Assertions.assertEquals("Infinity", csv.escape(Double.POSITIVE_INFINITY));
    Assertions.assertEquals("-Infinity", csv.escape(Double.NEGATIVE_INFINITY));

    for (var value : new double[] { Double.MIN_VALUE, Double.MIN_NORMAL, Double.MAX_VALUE, -Double.MAX_VALUE }) {

      var str = csv.escape(value);

      Assertions.assertFalse(str.contains("E"));
      Assertions.assertEquals(Double.doubleToRawLongBits(value), Double.doubleToRawLongBits(Double.parseDouble(str)));
    }
  }

  @Test
  public void test_escape_float() {
    var csv = new CsvProcessor();

    Assertions.assertEquals("12.0", csv.escape(12.0f));
    Assertions.assertEquals("0.1", csv.escape(0.1f));
    Assertions.assertEquals("0.0000001", csv.escape(1E-7f));
    Assertions.assertEquals("10000000.0", csv.escape(1E7f));

    Assertions.assertEquals("0.0", csv.escape(0.0f));
    Assertions.assertEquals("-0.0", csv.escape(-0.0f));

    Assertions.assertEquals("NaN", csv.escape(Float.NaN));
    Assertions.assertEquals("Infinity", csv.escape(Float.POSITIVE_INFINITY));
    Assertions.assertEquals("-Infinity", csv.escape(Float.NEGATIVE_INFINITY));

    for (var value : new float[] { Float.MIN_VALUE, Float.MIN_NORMAL, Float.MAX_VALUE, -Float.MAX_VALUE }) {

      var str = csv.escape(value);

      Assertions.assertFalse(str.contains("E"));
      Assertions.assertEquals(Float.floatToRawIntBits(value), Float.floatToRawIntBits(Float.parseFloat(str)));
    }
  }

  @Test
  public void test_escape_other_types() {
    var csv = new CsvProcessor();

    Assertions.assertEquals("true", csv.escape(true));
    Assertions.assertEquals("false", csv.escape(false));

    Assertions.assertEquals("\",\"", csv.escape(','));
    Assertions.assertEquals("\"a,b\"", csv.escape(new StringBuilder("a,b")));

    Assertions.assertEquals("VALUE", csv.escape(Sample.VALUE));

    Assertions.assertEquals("+/8=", csv.escape(new byte[] { (byte) 251, (byte) 255 }));
    Assertions.assertEquals("", csv.escape(new byte[0]));

    Assertions.assertEquals("PT1M", csv.escape(Duration.ofMinutes(1)));
    Assertions.assertEquals("2026-12", csv.escape(YearMonth.of(2026, 12)));

    Assertions.assertEquals("00000000-0000-0000-0000-000000000001", csv.escape(new UUID(0, 1)));

    Assertions.assertEquals("\"a,b\"", csv.escape(new Object() {

      @Override
      public String toString() {
        return "a,b";
      }
    }));
  }

  @Test
  public void test_escape_temporal() {
    var csv = new CsvProcessor();

    Assertions.assertEquals("2026-12-02", csv.escape(LocalDate.of(2026, 12, 2)));
    Assertions.assertEquals("10:15:30", csv.escape(LocalTime.of(10, 15, 30)));
    Assertions.assertEquals("2026-12-02T10:15:30", csv.escape(LocalDateTime.parse("2026-12-02T10:15:30")));
    Assertions.assertEquals("10:15:30-06:00", csv.escape(OffsetTime.parse("10:15:30-06:00")));
    Assertions.assertEquals("2026-12-02T10:15:30-06:00", csv.escape(OffsetDateTime.parse("2026-12-02T10:15:30-06:00")));

    Assertions.assertEquals("1970-01-01T00:00:00Z", csv.escape(Instant.EPOCH));
    Assertions.assertEquals("1970-01-01T00:00:00Z", csv.escape(new java.util.Date(0)));
    Assertions.assertEquals("2026-12-02", csv.escape(java.sql.Date.valueOf("2026-12-02")));
    Assertions.assertEquals("10:15:30", csv.escape(java.sql.Time.valueOf("10:15:30")));
    Assertions.assertEquals("2026-12-02T10:15:30.123456789",
        csv.escape(java.sql.Timestamp.valueOf("2026-12-02 10:15:30.123456789")));
  }

  @Test
  public void test_escape_quote_boundaries() {
    var csv = new CsvProcessor();

    Assertions.assertEquals("\"\"\"\"", csv.escape("\""));
    Assertions.assertEquals("\"\"\"\"\"\"", csv.escape("\"\""));

    Assertions.assertEquals("\"\"\"abc\"", csv.escape("\"abc"));
    Assertions.assertEquals("\"abc\"\"\"", csv.escape("abc\""));

    Assertions.assertEquals("\"a,\"\"b\"\"\r\nc\"", csv.escape("a,\"b\"\r\nc"));

    Assertions.assertEquals("\"a\rb\"", csv.escape("a\rb"));
    Assertions.assertEquals("\"a\nb\"", csv.escape("a\nb"));
  }

  @Test
  public void test_parse_field_boundaries() throws Exception {
    var csv = new CsvProcessor();

    assertRecord(parse(csv, ",a,,b,\n").get(0), null, "a", null, "b", null);
    assertRecord(parse(csv, ",,\n").get(0), null, null, null);
    assertRecord(parse(csv, "\"a,b\",\"c\"\"d\",e\n").get(0), "a,b", "c\"d", "e");
    assertRecord(parse(csv, "\"\"\"\",\"\"\"\"\"\"\n").get(0), "\"", "\"\"");
  }

  @Test
  public void test_parse_whitespace_policy() throws Exception {
    var csv = new CsvProcessor();

    assertRecord(parse(csv, "  a  ,\" b \",   ,\"  \"\n").get(0), "a", "b", null, null);
    assertRecord(parse(csv, "null,NULL, null ,Null\n").get(0), "null", "NULL", "null", "Null");

    var nullCsv = new CsvProcessor().setWriteNull(true);
    assertRecord(parse(nullCsv, "null,NULL, null ,Null,\"null\"\n").get(0), null, "NULL", "null", "Null", null);
  }

  @Test
  public void test_parse_line_endings() throws Exception {
    var csv = new CsvProcessor();

    Assertions.assertTrue(parse(csv, "").isEmpty());

    var records = parse(csv, "a\r\nb\nc\rd");

    Assertions.assertEquals(4, records.size());

    assertRecord(records.get(0), "a");
    assertRecord(records.get(1), "b");
    assertRecord(records.get(2), "c");
    assertRecord(records.get(3), "d");

    Assertions.assertEquals(1, parse(csv, "a\n").size());
    Assertions.assertEquals(2, parse(csv, "a\n\n").size());

    assertRecord(parse(csv, "a,").get(0), "a", null);
  }

  @Test
  public void test_parse_multiline() throws Exception {
    var csv = new CsvProcessor();

    var records = parse(csv, "1,\"a\r\nb\rc\nd\",2\r\n3,\"x\n\ny\",4");

    Assertions.assertEquals(2, records.size());

    assertRecord(records.get(0), "1", "a\nb\nc\nd", "2");
    assertRecord(records.get(1), "3", "x\n\ny", "4");
  }

  @Test
  public void test_parse_variable_length() throws Exception {
    var records = parse(new CsvProcessor(), "a,b\nc\nd,e,f");

    Assertions.assertEquals(3, records.size());

    assertRecord(records.get(0), "a", "b");
    assertRecord(records.get(1), "c");
    assertRecord(records.get(2), "d", "e", "f");
  }

  @Test
  public void test_parse_headers() throws Exception {
    var csv = new CsvProcessor();
    var header = new Out<CsvRecord>();

    var records = csv.parseRecords(reader("id,name\n1,A\n2,B"), true, header);
    assertRecord(header.value, "id", "name");

    Assertions.assertEquals(2, records.size());

    assertRecord(records.get(0), "1", "A");
    assertRecord(records.get(1), "2", "B");

    Assertions.assertTrue(csv.parseRecords(reader("id,name"), true).isEmpty());
    Assertions.assertEquals(2, csv.parseRecords(reader("id,name\n1,A"), false).size());
    Assertions.assertTrue(csv.parseRecords(reader(""), true).isEmpty());
  }

  @Test
  public void test_parse_consumer() throws Exception {
    var csv = new CsvProcessor();

    var indexes = new ArrayList<Integer>();
    var records = new ArrayList<CsvRecord>();

    csv.parse(reader("a\n\"b\nc\"\nd"), (idx, rec) -> {
      indexes.add(idx);
      records.add(rec);
    });

    Assertions.assertEquals(List.of(0, 1, 2), indexes);
    assertRecord(records.get(1), "b\nc");

    var error = new IOException("consumer failure");

    Assertions.assertSame(error,
        Assertions.assertThrows(IOException.class, () -> csv.parse(reader("a\nb"), (idx, rec) -> {
          throw error;
        })));
  }

  @Test
  public void test_custom_separators() throws Exception {
    for (char separator : new char[] { ',', ';', '\t', '|' }) {
      var csv = new CsvProcessor().setSeparator(separator);

      var value = "a" + separator + "b";

      Assertions.assertEquals("\"" + value + "\"", csv.escape(value));

      var content = csv.escape(value) + separator + csv.escape(12.0d) + separator + csv.escape(new byte[] { 1 });

      assertRecord(parse(csv, content).get(0), value, "12.0", "AQ==");
    }
  }

  @Test
  public void test_escCrLf_roundTrip() throws Exception {
    var csv = new CsvProcessor().setEscCrLf(true);

    for (var value : new String[] { "a\rb", "a\nb", "a\r\nb", "a\"\r\n,b", "a\n\nb" }) {

      var escaped = csv.escape(value);

      Assertions.assertFalse(escaped.contains("\r"));
      Assertions.assertFalse(escaped.contains("\n"));

      assertRecord(parse(csv, escaped).get(0), value);
    }

    assertRecord(parse(csv, "a\\tb,c\\").get(0), "a\\tb", "c\\");

    assertRecord(parse(new CsvProcessor(), "a\\nb").get(0), "a\\nb");
  }

  @Test
  public void test_configuration() {
    var csv = new CsvProcessor().setSeparator(';').setWriteNull(true).setEscCrLf(true);

    Assertions.assertSame(csv, csv.initialize());

    Assertions.assertEquals(';', csv.getSeparator());
    Assertions.assertTrue(csv.isWriteNull());
    Assertions.assertTrue(csv.isEscCrLf());

    Assertions.assertEquals(',', CsvProcessor.INSTANCE.getSeparator());
    Assertions.assertFalse(CsvProcessor.INSTANCE.isWriteNull());
    Assertions.assertFalse(CsvProcessor.INSTANCE.isEscCrLf());
  }

  @Test
  public void test_parse_quoted_empty() throws Exception {
    assertRecord(parse(new CsvProcessor(), "\"\",x,\"\"").get(0), null, "x", null);
  }

  @Test
  public void test_parse_unterminated_quote() {
    Assertions.assertThrows(IllegalStateException.class, () -> parse(new CsvProcessor(), "a\n\"unfinished"));
  }

  @Test
  public void test_escCrLf_literal_backslash() throws Exception {
    var csv = new CsvProcessor().setEscCrLf(true);

    for (var value : new String[] { "C:\\new\\reports", "a\\nb", "a\\rb", "a\\\\b", "a\\\nb" }) {
      assertRecord(parse(csv, csv.escape(value)).get(0), value);
    }
  }

  // Helpers

  private static BufferedReader reader(String content) {
    return new BufferedReader(new StringReader(content));
  }

  private static List<CsvRecord> parse(CsvProcessor csv, String content) throws Exception {
    try (var reader = reader(content)) {
      return csv.parseRecords(reader, false);
    }
  }

  private static void assertRecord(CsvRecord record, String... expected) {
    Assertions.assertEquals(expected.length, record.length());

    for (int i = 0; i < expected.length; i++) {
      Assertions.assertEquals(expected[i], record.getString(i), "Field " + i);
    }
  }

  private enum Sample {
    VALUE;

    @Override
    public String toString() {
      return "display value";
    }
  }
}
