// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.converters;

import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;

import com.appslandia.common.base.FormatProvider;
import com.appslandia.common.base.Language;

/**
 *
 * @author Loc Ha
 *
 */
public class OffsetDateTimeConverter extends TemporalConverter<OffsetDateTime> {

  public static final String ERROR_MSG_KEY = OffsetDateTimeConverter.class.getName() + ".message";

  @Override
  public String getErrorMsgKey() {
    return ERROR_MSG_KEY;
  }

  @Override
  public Class<OffsetDateTime> getTargetType() {
    return OffsetDateTime.class;
  }

  @Override
  protected String doFormat(OffsetDateTime obj, Language language) {
    var dateLocalized = language.getDateFormatter().format(obj.toLocalDate());
    var timezIso = obj.toOffsetTime().toString();
    return dateLocalized + " " + timezIso;
  }

  @Override
  protected OffsetDateTime doParse(String str, FormatProvider formatProvider) {
    try {
      return OffsetDateTime.parse(str);

    } catch (DateTimeParseException ex) {
      return null;
    }
  }
}
