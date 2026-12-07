// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.converters;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;

import com.appslandia.common.base.FormatProvider;
import com.appslandia.common.base.Language;

/**
 *
 * @author Loc Ha
 *
 */
public class LocalTimeConverter extends TemporalConverter<LocalTime> {

  public static final String ERROR_MSG_KEY = LocalTimeConverter.class.getName() + ".message";

  @Override
  public String getErrorMsgKey() {
    return ERROR_MSG_KEY;
  }

  @Override
  public Class<LocalTime> getTargetType() {
    return LocalTime.class;
  }

  @Override
  protected String doFormat(LocalTime obj, Language language) {
    return obj.toString();
  }

  @Override
  protected LocalTime doParse(String str, FormatProvider formatProvider) {
    try {
      return LocalTime.parse(str);

    } catch (DateTimeParseException ex) {
      return null;
    }
  }
}
