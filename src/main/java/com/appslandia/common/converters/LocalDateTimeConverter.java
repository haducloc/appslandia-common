// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.converters;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

import com.appslandia.common.base.FormatProvider;
import com.appslandia.common.base.Language;

/**
 *
 * @author Loc Ha
 *
 */
public class LocalDateTimeConverter extends TemporalConverter<LocalDateTime> {

  public static final String ERROR_MSG_KEY = LocalDateTimeConverter.class.getName() + ".message";

  @Override
  public String getErrorMsgKey() {
    return ERROR_MSG_KEY;
  }

  @Override
  public Class<LocalDateTime> getTargetType() {
    return LocalDateTime.class;
  }

  @Override
  protected String doFormat(LocalDateTime obj, Language language) {
    var dateLocalized = language.getDateFormatter().format(obj.toLocalDate());
    var timeIso = obj.toLocalTime().toString();
    return dateLocalized + " " + timeIso;
  }

  @Override
  protected LocalDateTime doParse(String str, FormatProvider formatProvider) {
    try {
      return LocalDateTime.parse(str);

    } catch (DateTimeParseException ex) {
      return null;
    }
  }
}
