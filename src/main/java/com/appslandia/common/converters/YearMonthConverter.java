// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.converters;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;

import com.appslandia.common.base.FormatProvider;
import com.appslandia.common.base.Language;

/**
 *
 * @author Loc Ha
 *
 */
public class YearMonthConverter extends TemporalConverter<YearMonth> {

  public static final String ERROR_MSG_KEY = YearMonthConverter.class.getName() + ".message";

  @Override
  public String getErrorMsgKey() {
    return ERROR_MSG_KEY;
  }

  @Override
  public Class<YearMonth> getTargetType() {
    return YearMonth.class;
  }

  @Override
  protected String doFormat(YearMonth obj, Language language) {
    return language.getYearMonthFormatter().format(obj);
  }

  @Override
  protected YearMonth doParse(String str, FormatProvider formatProvider) {
    try {
      return YearMonth.parse(str);

    } catch (DateTimeParseException ex) {
      return null;
    }
  }
}
