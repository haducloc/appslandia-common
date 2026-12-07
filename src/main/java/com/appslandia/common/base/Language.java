// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.base;

import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoField;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import com.appslandia.common.utils.Asserts;
import com.appslandia.common.utils.DateUtils;

/**
 *
 * @author Loc Ha
 *
 */
public class Language extends InitializingObject {

  public static final Language EN_US = new Language().setLocale(Locale.US).initialize();
  public static final Language VI_VN = new Language().setLocale(Locale.of("vi", "VN")).initialize();

  private Locale locale;
  private String id;
  private String datePattern;

  private Map<String, String> attributes = new HashMap<>();

  private DateTimeFormatter dateFormatter;
  private DateTimeFormatter yearMonthFormatter;

  private DateTimeFormatter dateTimeFormatter;
  private DateTimeFormatter offsetDateTimeFormatter;

  @Override
  protected void init() throws Exception {
    Asserts.notNull(locale, "locale is required.");

    if (id == null) {
      id = locale.getLanguage();
    }

    var dtp = datePattern;
    if (dtp == null) {
      dtp = DateUtils.parseDatePattern(locale);
      datePattern = Asserts.notNull(dtp, "Could not determine a date pattern for locale {}", locale);
    }
    dateFormatter = DateTimeFormatter.ofPattern(datePattern);

    var yearMonthPt = parseYearMonthPattern(datePattern);
    yearMonthFormatter = DateTimeFormatter.ofPattern(yearMonthPt);

    dateTimeFormatter = new DateTimeFormatterBuilder().appendPattern(datePattern + " HH:mm").optionalStart()
        .appendPattern(":ss").appendFraction(ChronoField.NANO_OF_SECOND, 0, 9, true).optionalEnd().toFormatter();

    offsetDateTimeFormatter = new DateTimeFormatterBuilder().appendPattern(datePattern + " HH:mm").optionalStart()
        .appendPattern(":ss").appendFraction(ChronoField.NANO_OF_SECOND, 0, 9, true).optionalEnd().optionalStart()
        .appendOffsetId().optionalEnd().toFormatter();

    if (attributes != null) {
      attributes = Collections.unmodifiableMap(attributes);
    }
  }

  @Override
  public Language initialize() throws InitializingException {
    super.initialize();
    return this;
  }

  public String getId() {
    initialize();
    return id;
  }

  public Language setId(String id) {
    assertNotInitialized();
    this.id = id;
    return this;
  }

  public String getDisplayName() {
    initialize();
    return locale.getDisplayLanguage(locale);
  }

  public Locale getLocale() {
    initialize();
    return locale;
  }

  public Language setLocale(Locale locale) {
    assertNotInitialized();
    this.locale = locale;
    return this;
  }

  public Language setDatePattern(String datePattern) {
    assertNotInitialized();
    this.datePattern = datePattern;
    return this;
  }

  public String getAttribute(String name) {
    initialize();
    return (attributes != null) ? attributes.get(name) : null;
  }

  public Language setAttribute(String name, String value) {
    assertNotInitialized();
    if (attributes == null) {
      attributes = new HashMap<>();
    }
    attributes.put(name, value);
    return this;
  }

  public DateTimeFormatter getDateFormatter() {
    initialize();
    return dateFormatter;
  }

  public DateTimeFormatter getYearMonthFormatter() {
    initialize();
    return yearMonthFormatter;
  }

  public DateTimeFormatter getDateTimeFormatter() {
    initialize();
    return dateTimeFormatter;
  }

  public DateTimeFormatter getOffsetDateTimeFormatter() {
    initialize();
    return offsetDateTimeFormatter;
  }

  @Override
  public int hashCode() {
    return getId().hashCode();
  }

  @Override
  public boolean equals(Object obj) {
    if (this == obj) {
      return true;
    }
    if (!(obj instanceof Language that)) {
      return false;
    }
    return getId().equals(that.getId());
  }

  private static volatile Language __default;
  private static final Object MUTEX = new Object();

  public static Language getDefault() {
    var obj = __default;
    if (obj == null) {
      synchronized (MUTEX) {
        if ((obj = __default) == null) {
          __default = obj = initDefault();
        }
      }
    }
    return obj;
  }

  public static void setDefault(Language impl) {
    Asserts.isNull(__default, "Language.__default must be null.");

    if (__default == null) {
      synchronized (MUTEX) {
        if (__default == null) {
          __default = impl;
          return;
        }
      }
    }
  }

  private static Language initDefault() {
    if (Locale.US.equals(Locale.getDefault())) {
      return EN_US;
    }
    return new Language().setLocale(Locale.getDefault()).initialize();
  }

  static String parseYearMonthPattern(String datePattern) {
    var idx = datePattern.indexOf("dd");
    if (idx == 0) {
      return datePattern.substring(3);
    }
    return datePattern.substring(0, idx - 1) + datePattern.substring(idx + 2);
  }
}
