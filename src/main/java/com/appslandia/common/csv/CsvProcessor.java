// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.csv;

import java.io.BufferedReader;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.OffsetTime;
import java.util.ArrayList;
import java.util.List;

import com.appslandia.common.base.BaseEncoder;
import com.appslandia.common.base.InitializingException;
import com.appslandia.common.base.InitializingObject;
import com.appslandia.common.base.Out;
import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.DecimalUtils;
import com.appslandia.common.utils.StringUtils;

/**
 *
 * @author Loc Ha
 *
 */
public class CsvProcessor extends InitializingObject {

  public static final CsvProcessor INSTANCE = new CsvProcessor().initialize();

  private boolean writeNull;
  private char separator = ',';
  private boolean escCrLf;

  @Override
  protected void init() throws Exception {
    Arguments.isTrue(separator != '"' && separator != '\r' && separator != '\n' && separator != '\0',
        "separator is invalid.");
  }

  @Override
  public CsvProcessor initialize() throws InitializingException {
    super.initialize();
    return this;
  }

  public String escape(Object value) {
    initialize();

    return switch (value) {
    case null -> writeNull ? StringUtils.NULL_STRING : StringUtils.EMPTY_STRING;

    case CharSequence cs -> doEscape(cs.toString());

    case Float f -> DecimalUtils.toPlainString(f);
    case Double d -> DecimalUtils.toPlainString(d);
    case BigDecimal bd -> bd.toPlainString();
    case Number n -> n.toString();

    case Boolean b -> b.toString();
    case Enum<?> e -> e.name();
    case byte[] bytes -> BaseEncoder.BASE64.encode(bytes);

    case LocalDate ld -> doEscape(ld.toString());
    case LocalTime lt -> doEscape(lt.toString());
    case LocalDateTime ldt -> doEscape(ldt.toString());
    case OffsetTime ot -> doEscape(ot.toString());
    case OffsetDateTime odt -> doEscape(odt.toString());

    case java.sql.Date sqlDate -> doEscape(sqlDate.toLocalDate().toString());
    case java.sql.Time sqlTime -> doEscape(sqlTime.toLocalTime().toString());
    case java.sql.Timestamp timestamp -> doEscape(timestamp.toLocalDateTime().toString());
    case java.util.Date date -> doEscape(date.toInstant().toString());

    default -> doEscape(value.toString());
    };
  }

  protected String doEscape(String value) {
    if (value.isEmpty()) {
      return StringUtils.EMPTY_STRING;
    }

    var buf = new StringBuilder((int) (value.length() * 1.25f));
    buf.append('"');

    var start = 0;
    var srcChars = value.toCharArray();
    var length = value.length();

    var useWrap = false;

    for (var i = 0; i < length; i++) {
      var c = srcChars[i];

      if (!useWrap) {
        useWrap = c == '"' || c == '\r' || c == '\n' || c == separator || (escCrLf && c == '\\');
      }
      if (c == '"') {
        // add un_escaped portion
        if (start < i) {
          buf.append(srcChars, start, i - start);
        }

        // add escaped
        buf.append("\"\"");
        start = i + 1;

      } else if (escCrLf && (c == '\r' || c == '\n' || c == '\\')) {

        // add un_escaped portion
        if (start < i) {
          buf.append(srcChars, start, i - start);
        }

        // add escaped
        buf.append('\\').append(c == '\r' ? 'r' : c == '\n' ? 'n' : '\\');
        start = i + 1;
      }
    }

    // add rest of un_escaped portion
    if (start < length) {
      buf.append(srcChars, start, length - start);
    }
    buf.append('"');
    return useWrap ? buf.toString() : value;
  }

  public List<CsvRecord> parseRecords(BufferedReader reader, boolean record0AsHeader) throws Exception {
    return parseRecords(reader, record0AsHeader, null);
  }

  public List<CsvRecord> parseRecords(BufferedReader reader, boolean record0AsHeader, Out<CsvRecord> header)
      throws Exception {
    initialize();
    List<CsvRecord> records = new ArrayList<>();

    parse(reader, (idx, csvRecord) -> {
      if (idx == 0) {
        if (record0AsHeader) {
          if (header != null) {
            header.value = csvRecord;
          }
        } else {
          records.add(csvRecord);
        }
      } else {
        records.add(csvRecord);
      }
    });
    return records;
  }

  public void parse(BufferedReader reader, CsvConsumer consumer) throws Exception {
    initialize();

    String line;
    var currentRecord = new StringBuilder();
    Integer recordLen = null;
    var recordIdx = 0;

    while ((line = reader.readLine()) != null) {

      currentRecord.append(line);
      currentRecord.append('\n');

      var numQuotes = (int) currentRecord.chars().filter(ch -> ch == '"').count();

      // Found record?
      if (numQuotes % 2 == 0) {

        // Delete the last add \n
        currentRecord.deleteCharAt(currentRecord.length() - 1);

        var values = splitRecord(currentRecord.toString(), recordLen);
        if (recordLen == null) {
          recordLen = (values.length > 0) ? values.length : 1;
        }

        consumer.apply(recordIdx++, new CsvRecord(values));
        currentRecord.setLength(0);
      }
    }

    // Unterminated quoted record
    if (!currentRecord.isEmpty()) {
      throw new IllegalStateException("Unterminated quoted CSV record: " + recordIdx);
    }
  }

  private String[] splitRecord(String record, Integer recordLen) {
    if (record.isEmpty()) {
      return new String[] { null };
    }
    var values = (recordLen == null) ? new ArrayList<>() : new ArrayList<>(recordLen);
    var currentField = new StringBuilder();
    var inQuotes = false;

    for (var i = 0; i < record.length(); i++) {
      var c = record.charAt(i);

      if (c == '"') {
        // Handle quotes within CSV values

        if (inQuotes && i < record.length() - 1 && record.charAt(i + 1) == '"') {

          // Add the first quote to the current field
          currentField.append(c);

          // Skip the second quote
          i++;

        } else {
          inQuotes = !inQuotes;
        }

      } else if (c == separator && !inQuotes) {
        // Handle commas within CSV values

        values.add(unescape(currentField));
        currentField.setLength(0);
      } else {
        currentField.append(c);
      }
    }

    values.add(unescape(currentField));
    return values.toArray(new String[values.size()]);
  }

  protected String unescape(StringBuilder value) {
    // ,,
    if (value.length() == 0) {
      return null;
    }

    // ,null,
    if (value.length() == 4 && "null".equals(value.toString())) {
      return writeNull ? null : "null";
    }

    // ,value,
    if (!escCrLf) {
      return StringUtils.trimToNull(value.toString());
    }

    // \\r \\n \\\\
    for (var i = 0; i < value.length(); i++) {
      var c = value.charAt(i);

      if (c != '\\') {
        continue;
      }

      // c = '\\'
      if (i + 1 < value.length()) {
        var nc = value.charAt(i + 1);

        if (nc == 'r' || nc == 'n' || nc == '\\') {
          value.replace(i, i + 2, nc == 'r' ? "\r" : nc == 'n' ? "\n" : "\\");
        }
      }
    }
    return StringUtils.trimToNull(value.toString());
  }

  public boolean isWriteNull() {
    initialize();
    return writeNull;
  }

  public CsvProcessor setWriteNull(boolean writeNull) {
    assertNotInitialized();
    this.writeNull = writeNull;
    return this;
  }

  public char getSeparator() {
    initialize();
    return separator;
  }

  public CsvProcessor setSeparator(char separator) {
    assertNotInitialized();
    this.separator = separator;
    return this;
  }

  public boolean isEscCrLf() {
    initialize();
    return escCrLf;
  }

  public CsvProcessor setEscCrLf(boolean escCrLf) {
    assertNotInitialized();
    this.escCrLf = escCrLf;
    return this;
  }
}
