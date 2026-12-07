// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.converters;

import java.time.temporal.Temporal;

import com.appslandia.common.base.FormatProvider;
import com.appslandia.common.base.Language;
import com.appslandia.common.utils.StringUtils;

/**
 *
 * @author Loc Ha
 *
 */
public abstract class TemporalConverter<T extends Temporal> implements Converter<T> {

  /**
   * Return null if the given string fails to parse.
   *
   * @param str
   * @return
   */
  protected abstract T doParse(String str, FormatProvider formatProvider);

  protected abstract String doFormat(T obj, Language language);

  @Override
  public String format(T obj, FormatProvider formatProvider, boolean localize) {
    if (obj == null) {
      return null;
    }
    if (localize) {
      return doFormat(obj, formatProvider.getLanguage());
    }
    return obj.toString();
  }

  @Override
  public T parse(String str, FormatProvider formatProvider) throws ConverterException {
    str = StringUtils.trimToNull(str);
    if (str == null) {
      return null;
    }
    var t = doParse(str, formatProvider);
    if (t != null) {
      return t;
    }
    throw toParsingError(str, getTargetType().getName(), null);
  }
}
