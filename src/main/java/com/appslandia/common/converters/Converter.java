// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.converters;

import com.appslandia.common.base.FormatProvider;
import com.appslandia.common.utils.STR;
import com.appslandia.common.utils.TypeUtils;

/**
 *
 * @author Loc Ha
 *
 */
public interface Converter<T> {
  public static final String BYTE = "Byte";
  public static final String SHORT = "Short";
  public static final String INTEGER = "Integer";
  public static final String LONG = "Long";

  public static final String FLOAT = "Float";
  public static final String FLOAT1 = "Float1";
  public static final String FLOAT2 = "Float2";
  public static final String FLOAT3 = "Float3";
  public static final String FLOAT4 = "Float4";
  public static final String FLOAT5 = "Float5";
  public static final String FLOAT6 = "Float6";
  public static final String FLOAT7 = "Float7";
  public static final String FLOAT8 = "Float8";

  public static final String DOUBLE = "Double";
  public static final String DOUBLE1 = "Double1";
  public static final String DOUBLE2 = "Double2";
  public static final String DOUBLE3 = "Double3";
  public static final String DOUBLE4 = "Double4";
  public static final String DOUBLE5 = "Double5";
  public static final String DOUBLE6 = "Double6";
  public static final String DOUBLE7 = "Double7";
  public static final String DOUBLE8 = "Double8";

  public static final String BIGDECIMAL = "BigDecimal";
  public static final String BIGDECIMAL1 = "BigDecimal1";
  public static final String BIGDECIMAL2 = "BigDecimal2";
  public static final String BIGDECIMAL3 = "BigDecimal3";
  public static final String BIGDECIMAL4 = "BigDecimal4";
  public static final String BIGDECIMAL5 = "BigDecimal5";
  public static final String BIGDECIMAL6 = "BigDecimal6";
  public static final String BIGDECIMAL7 = "BigDecimal7";
  public static final String BIGDECIMAL8 = "BigDecimal8";

  public static final String LOCAL_DATE = "LocalDate";
  public static final String YEAR_MONTH = "YearMonth";
  public static final String INSTANT = "Instant";
  public static final String DURATION = "Duration";

  public static final String LOCAL_TIME = "LocalTime";
  public static final String LOCAL_TIME_M = "LocalTimeM";
  public static final String LOCAL_TIME_S = "LocalTimeS";
  public static final String LOCAL_TIME_1 = "LocalTime1";
  public static final String LOCAL_TIME_2 = "LocalTime2";
  public static final String LOCAL_TIME_3 = "LocalTime3";
  public static final String LOCAL_TIME_4 = "LocalTime4";
  public static final String LOCAL_TIME_5 = "LocalTime5";
  public static final String LOCAL_TIME_6 = "LocalTime6";
  public static final String LOCAL_TIME_7 = "LocalTime7";

  public static final String LOCAL_DATETIME = "LocalDateTime";
  public static final String LOCAL_DATETIME_M = "LocalDateTimeM";
  public static final String LOCAL_DATETIME_S = "LocalDateTimeS";
  public static final String LOCAL_DATETIME_1 = "LocalDateTime1";
  public static final String LOCAL_DATETIME_2 = "LocalDateTime2";
  public static final String LOCAL_DATETIME_3 = "LocalDateTime3";
  public static final String LOCAL_DATETIME_4 = "LocalDateTime4";
  public static final String LOCAL_DATETIME_5 = "LocalDateTime5";
  public static final String LOCAL_DATETIME_6 = "LocalDateTime6";
  public static final String LOCAL_DATETIME_7 = "LocalDateTime7";

  public static final String OFFSET_TIME = "OffsetTime";
  public static final String OFFSET_TIME_M = "OffsetTimeM";
  public static final String OFFSET_TIME_S = "OffsetTimeS";
  public static final String OFFSET_TIME_1 = "OffsetTime1";
  public static final String OFFSET_TIME_2 = "OffsetTime2";
  public static final String OFFSET_TIME_3 = "OffsetTime3";
  public static final String OFFSET_TIME_4 = "OffsetTime4";
  public static final String OFFSET_TIME_5 = "OffsetTime5";
  public static final String OFFSET_TIME_6 = "OffsetTime6";
  public static final String OFFSET_TIME_7 = "OffsetTime7";

  public static final String OFFSET_DATETIME = "OffsetDateTime";
  public static final String OFFSET_DATETIME_M = "OffsetDateTimeM";
  public static final String OFFSET_DATETIME_S = "OffsetDateTimeS";
  public static final String OFFSET_DATETIME_1 = "OffsetDateTime1";
  public static final String OFFSET_DATETIME_2 = "OffsetDateTime2";
  public static final String OFFSET_DATETIME_3 = "OffsetDateTime3";
  public static final String OFFSET_DATETIME_4 = "OffsetDateTime4";
  public static final String OFFSET_DATETIME_5 = "OffsetDateTime5";
  public static final String OFFSET_DATETIME_6 = "OffsetDateTime6";
  public static final String OFFSET_DATETIME_7 = "OffsetDateTime7";

  public static final String BOOLEAN = "Boolean";
  public static final String UUID = "UUID";

  public static final String STRING = "String";
  public static final String STRING_UPPER = "StringUpper";
  public static final String STRING_LOWER = "StringLower";

  public static final String TAG = "Tag";
  public static final String TAGS = "Tags";
  public static final String DB_TAGS = "DbTags";

  public static final String KEYWORDS = "Keywords";
  public static final String TEXT = "Text";

  public static final String USER_ROLES = "UserRoles";
  public static final String PHONE_NUMBER = "PhoneNumber";

  default String getErrorMsgKey() {
    return getClass().getName() + ".message";
  }

  Class<T> getTargetType();

  String format(T obj, FormatProvider formatProvider, boolean localize);

  T parse(String str, FormatProvider formatProvider) throws ConverterException;

  default ConverterException toParsingError(String str, String targetName, Throwable cause) {
    var message = STR.fmt("An error occurred while parsing '{}' to {}.", str, targetName);
    return new ConverterException(message, getErrorMsgKey(), cause);
  }

  public static String toConverterId(Class<?> targetType) {
    return TypeUtils.wrap(targetType).getSimpleName();
  }
}
