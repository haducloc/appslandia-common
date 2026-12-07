// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.converters;

import java.time.OffsetTime;
import java.time.format.DateTimeParseException;

import com.appslandia.common.base.FormatProvider;
import com.appslandia.common.base.Language;

/**
 *
 * @author Loc Ha
 *
 */
public class OffsetTimeConverter extends TemporalConverter<OffsetTime> {

  public static final String ERROR_MSG_KEY = OffsetTimeConverter.class.getName() + ".message";

  @Override
  public String getErrorMsgKey() {
    return ERROR_MSG_KEY;
  }

  @Override
  public Class<OffsetTime> getTargetType() {
    return OffsetTime.class;
  }

  @Override
  protected String doFormat(OffsetTime obj, Language language) {
    return obj.toString();
  }

  @Override
  protected OffsetTime doParse(String str, FormatProvider formatProvider) {
    try {
      return OffsetTime.parse(str);

    } catch (DateTimeParseException ex) {
      return null;
    }
  }
}
