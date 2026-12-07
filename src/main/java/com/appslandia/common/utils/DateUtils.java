// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.chrono.IsoChronology;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.FormatStyle;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.time.temporal.WeekFields;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 *
 * @author Loc Ha
 *
 */
public class DateUtils {

  public static long clearMs(long timeInMs) {
    return Math.multiplyExact(Math.floorDiv(timeInMs, 1000), 1000);
  }

  public static Duration between(Instant instant1, Instant instant2) {
    return Duration.between(instant1, instant2);
  }

  public static boolean isFutureTime(long timeInMs, long leewayMs) {
    return System.currentTimeMillis() - leewayMs < timeInMs;
  }

  public static boolean isPastTime(long timeInMs, long leewayMs) {
    return System.currentTimeMillis() + leewayMs >= timeInMs;
  }

  // Java8 Date/Time

  public static ZoneOffset toCurrentOffset(ZoneId zoneId) {
    return (zoneId != null) ? zoneId.getRules().getOffset(Instant.now()) : null;
  }

  // uuuuMMdd
  public static Integer toDateID(LocalDate ld) {
    if (ld == null) {
      return null;
    }
    Arguments.isTrue(ld.getYear() >= 0 && ld.getYear() <= 9999);
    return ld.getYear() * 1_00_00 + ld.getMonthValue() * 1_00 + ld.getDayOfMonth();
  }

  public static LocalDate fromDateID(Integer dateID) throws DateTimeException {
    if (dateID == null) {
      return null;
    }

    if (dateID < 0 || dateID > 9999_12_31) {
      throw new DateTimeException("Invalid dateID: " + dateID);
    }

    var day = dateID % 100;
    dateID /= 100;

    var month = dateID % 100;
    var year = dateID / 100;

    return LocalDate.of(year, month, day);
  }

  // uuuuMMdd
  public static Integer toWeekID(LocalDate ld, Locale locale) {
    Arguments.notNull(locale);
    if (ld == null) {
      return null;
    }
    return toDateID(firstDayOfWeek(ld, locale));
  }

  // uuuuMM
  public static Integer toMonthID(LocalDate ld) {
    if (ld == null) {
      return null;
    }
    Arguments.isTrue(ld.getYear() >= 0 && ld.getYear() <= 9999);
    return ld.getYear() * 100 + ld.getMonthValue();
  }

  public static Integer toMonthID(YearMonth ym) {
    if (ym == null) {
      return null;
    }
    Arguments.isTrue(ym.getYear() >= 0 && ym.getYear() <= 9999);
    return ym.getYear() * 100 + ym.getMonthValue();
  }

  public static YearMonth fromMonthID(Integer monthID) throws DateTimeException {
    if (monthID == null) {
      return null;
    }

    if (monthID < 0 || monthID > 9999_12) {
      throw new DateTimeException("Invalid monthID: " + monthID);
    }

    var month = monthID % 100;
    var year = monthID / 100;

    return YearMonth.of(year, month);
  }

  // uuuuMMddHHmm
  public static Long toDateTimeID(LocalDateTime dateTime) {
    if (dateTime == null) {
      return null;
    }
    Arguments.isTrue(dateTime.getYear() >= 0 && dateTime.getYear() <= 9999);
    return dateTime.getYear() * 1_00_00_00_00L + dateTime.getMonthValue() * 1_00_00_00L
        + dateTime.getDayOfMonth() * 1_00_00L + dateTime.getHour() * 1_00L + dateTime.getMinute();
  }

  public static LocalDateTime fromDateTimeID(Long dateTimeID) throws DateTimeException {
    if (dateTimeID == null) {
      return null;
    }

    if (dateTimeID < 0 || dateTimeID > 9999_12_31_23_59L) {
      throw new DateTimeException("Invalid dateTimeID: " + dateTimeID);
    }

    var minute = (int) (dateTimeID % 100);
    dateTimeID /= 100;

    var hour = (int) (dateTimeID % 100);
    dateTimeID /= 100;

    var day = (int) (dateTimeID % 100);
    dateTimeID /= 100;

    var month = (int) (dateTimeID % 100);
    var year = (int) (dateTimeID / 100);

    return LocalDateTime.of(year, month, day, hour, minute);
  }

  public static LocalDateTime toTimeAtUtc(Long timeMillis) {
    return toTimeAt(timeMillis, ZoneOffset.UTC);
  }

  public static LocalDateTime toTimeAt(Long timeMillis, ZoneOffset offset) {
    return (timeMillis != null) ? Instant.ofEpochMilli(timeMillis).atOffset(offset).toLocalDateTime() : null;
  }

  public static LocalDateTime atStartOfDay(LocalDate ld) {
    if (ld == null) {
      return null;
    }
    return LocalDateTime.of(ld, LocalTime.MIN);
  }

  public static LocalDateTime atEndOfDay(LocalDate ld) {
    if (ld == null) {
      return null;
    }
    return LocalDateTime.of(ld, LocalTime.MAX);
  }

  public static LocalDateTime atStartOfDay(LocalDateTime ldt) {
    if (ldt == null) {
      return null;
    }
    return LocalDateTime.of(ldt.toLocalDate(), LocalTime.MIN);
  }

  public static LocalDateTime atEndOfDay(LocalDateTime ldt) {
    if (ldt == null) {
      return null;
    }
    return LocalDateTime.of(ldt.toLocalDate(), LocalTime.MAX);
  }

  public static OffsetDateTime atStartOfDay(OffsetDateTime odt) {
    if (odt == null) {
      return null;
    }
    return OffsetDateTime.of(odt.toLocalDate(), LocalTime.MIN, odt.getOffset());
  }

  public static OffsetDateTime atEndOfDay(OffsetDateTime odt) {
    if (odt == null) {
      return null;
    }
    return OffsetDateTime.of(odt.toLocalDate(), LocalTime.MAX, odt.getOffset());
  }

  public static LocalDateTime timeAtUtcF3() {
    return timeAtUtc().truncatedTo(ChronoUnit.MILLIS);
  }

  public static OffsetDateTime nowAtUtcF3() {
    return nowAtUtc().truncatedTo(ChronoUnit.MILLIS);
  }

  public static LocalDateTime timeAtUtc() {
    return timeAt(ZoneOffset.UTC);
  }

  public static OffsetDateTime nowAtUtc() {
    return nowAt(ZoneOffset.UTC);
  }

  public static LocalDateTime timeAt(String zoneId) {
    return (zoneId != null) ? timeAt(ZoneId.of(zoneId)) : timeAt((ZoneId) null);
  }

  public static LocalDateTime timeAt(ZoneId zoneId) {
    return (zoneId != null) ? LocalDateTime.now(zoneId) : LocalDateTime.now();
  }

  public static OffsetDateTime nowAt(String zoneId) {
    return (zoneId != null) ? nowAt(ZoneId.of(zoneId)) : nowAt((ZoneId) null);
  }

  public static OffsetDateTime nowAt(ZoneId zoneId) {
    return (zoneId != null) ? OffsetDateTime.now(zoneId) : OffsetDateTime.now();
  }

  public static LocalDate todayAt(String zoneId) {
    return (zoneId != null) ? todayAt(ZoneId.of(zoneId)) : todayAt((ZoneId) null);
  }

  public static LocalDate todayAt(ZoneId zoneId) {
    return (zoneId != null) ? LocalDate.now(zoneId) : LocalDate.now();
  }

  public static OffsetDateTime toSameInstantUtc(OffsetDateTime odt) {
    return toSameInstant(odt, ZoneOffset.UTC);
  }

  public static OffsetDateTime toSameInstant(OffsetDateTime odt, String offsetId) {
    return toSameInstant(odt, ZoneOffset.of(offsetId));
  }

  public static OffsetDateTime toSameInstant(OffsetDateTime odt, ZoneOffset offset) {
    if (odt == null) {
      return null;
    }
    return odt.withOffsetSameInstant(offset);
  }

  public static LocalDate firstDayOfMonth(LocalDate ld) {
    if (ld == null) {
      return null;
    }
    return ld.with(TemporalAdjusters.firstDayOfMonth());
  }

  public static LocalDate lastDayOfMonth(LocalDate ld) {
    if (ld == null) {
      return null;
    }
    return ld.with(TemporalAdjusters.lastDayOfMonth());
  }

  public static LocalDate firstDayOfWeek(LocalDate ld, Locale locale) {
    Arguments.notNull(locale);
    if (ld == null) {
      return null;
    }

    var weekFields = WeekFields.of(locale);
    return ld.with(TemporalAdjusters.previousOrSame(weekFields.getFirstDayOfWeek()));
  }

  public static LocalDate lastDayOfWeek(LocalDate ld, Locale locale) {
    Arguments.notNull(locale);
    if (ld == null) {
      return null;
    }
    return firstDayOfWeek(ld, locale).plusDays(6);
  }

  // 1w 2d 3h 4m 50s 500ms
  private static final Pattern TEMPORAL_UNIT_PATTERN = Pattern.compile("(\\d+(?:\\.\\d+)?)(ms|w|d|h|m|s)\\s*",
      Pattern.CASE_INSENSITIVE);

  public static long translateToMs(String temporalAmt) {
    Arguments.notNull(temporalAmt, "temporalAmt is required.");

    var result = BigDecimal.ZERO;
    var matcher = TEMPORAL_UNIT_PATTERN.matcher(temporalAmt);
    var lastEnd = 0;

    while (matcher.find()) {
      Arguments.isTrue(matcher.start() == lastEnd, "temporalAmt '{}' is invalid.", temporalAmt);

      var amt = new BigDecimal(matcher.group(1));
      var unit = matcher.group(2).toLowerCase(Locale.ROOT);

      var multiplier = switch (unit) {
      case "w" -> TimeUnit.DAYS.toMillis(7);
      case "d" -> TimeUnit.DAYS.toMillis(1);
      case "h" -> TimeUnit.HOURS.toMillis(1);
      case "m" -> TimeUnit.MINUTES.toMillis(1);
      case "s" -> TimeUnit.SECONDS.toMillis(1);
      default -> 1L;
      };

      result = result.add(amt.multiply(BigDecimal.valueOf(multiplier)));
      lastEnd = matcher.end();
    }

    Arguments.isTrue(lastEnd > 0 && lastEnd == temporalAmt.length(), "temporalAmt '{}' is invalid.", temporalAmt);

    return result.setScale(0, RoundingMode.CEILING).longValueExact();
  }

  public static Map<TimeUnit, Long> parseUnits(long duration, TimeUnit unit) {
    return parseUnits(duration, unit, TimeUnit.DAYS, TimeUnit.NANOSECONDS);
  }

  public static Map<TimeUnit, Long> parseUnits(long duration, TimeUnit unit, TimeUnit highUnit, TimeUnit lowUnit) {
    Arguments.isTrue(highUnit.compareTo(lowUnit) >= 0);
    Map<TimeUnit, Long> res = new EnumMap<>(TimeUnit.class);

    duration = lowUnit.convert(duration, unit);
    var u = highUnit;

    while (true) {
      var v = u.convert(duration, lowUnit);
      res.put(u, v);

      if (u == lowUnit) {
        break;
      }
      duration -= lowUnit.convert(v, u);
      u = nextLowerUnit(u);
    }
    return res;
  }

  private static TimeUnit nextLowerUnit(TimeUnit unit) {
    return switch (unit) {
    case DAYS -> TimeUnit.HOURS;
    case HOURS -> TimeUnit.MINUTES;
    case MINUTES -> TimeUnit.SECONDS;
    case SECONDS -> TimeUnit.MILLISECONDS;
    case MILLISECONDS -> TimeUnit.MICROSECONDS;
    case MICROSECONDS -> TimeUnit.NANOSECONDS;
    default -> throw new Error();
    };
  }

  private static final Pattern DATE_PATTERN = Pattern.compile("([dMLyu]+)([/.-])([dMLyu]+)\\2([dMLyu]+)");

  public static String parseDatePattern(Locale locale) {
    if (locale == null) {
      return null;
    }

    var source = DateTimeFormatterBuilder.getLocalizedDateTimePattern(FormatStyle.SHORT, null, IsoChronology.INSTANCE,
        locale);

    var matcher = DATE_PATTERN.matcher(source);
    if (!matcher.matches()) {
      return null;
    }

    var result = new StringBuilder(10);
    var seen = new boolean[3];

    for (int group : new int[] { 1, 3, 4 }) {
      var token = matcher.group(group);
      var c = token.charAt(0);

      for (var i = 1; i < token.length(); i++) {
        if (token.charAt(i) != c) {
          return null;
        }
      }

      int index;
      String normalized;

      switch (c) {
      case 'd' -> {
        index = 0;
        normalized = "dd";
      }
      case 'M', 'L' -> {
        index = 1;
        normalized = "MM";
      }
      case 'y', 'u' -> {
        index = 2;
        normalized = "uuuu";
      }
      default -> {
        return null;
      }
      }

      if (seen[index]) {
        return null;
      }
      seen[index] = true;

      if (result.length() > 0) {
        result.append(matcher.group(2));
      }

      result.append(normalized);
    }
    return seen[0] && seen[1] && seen[2] && result.length() == 10 ? result.toString() : null;
  }
}
