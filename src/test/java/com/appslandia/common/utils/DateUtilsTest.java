// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.utils;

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
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 *
 * @author Loc Ha
 *
 */
public class DateUtilsTest {

  @Test
  public void test_clearMs() {
    Assertions.assertEquals(0L, DateUtils.clearMs(0));
    Assertions.assertEquals(0L, DateUtils.clearMs(1));
    Assertions.assertEquals(0L, DateUtils.clearMs(999));
    Assertions.assertEquals(1000L, DateUtils.clearMs(1000));
    Assertions.assertEquals(1000L, DateUtils.clearMs(1001));
    Assertions.assertEquals(1000L, DateUtils.clearMs(1999));
    Assertions.assertEquals(2000L, DateUtils.clearMs(2000));
  }

  @Test
  public void test_clearMs_negative() {
    Assertions.assertEquals(-1000L, DateUtils.clearMs(-1));
    Assertions.assertEquals(-1000L, DateUtils.clearMs(-999));
    Assertions.assertEquals(-1000L, DateUtils.clearMs(-1000));
    Assertions.assertEquals(-2000L, DateUtils.clearMs(-1001));
    Assertions.assertEquals(-2000L, DateUtils.clearMs(-1999));
    Assertions.assertEquals(-2000L, DateUtils.clearMs(-2000));
  }

  @Test
  public void test_clearMs_boundary() {
    Assertions.assertEquals(9223372036854775000L, DateUtils.clearMs(Long.MAX_VALUE));

    Assertions.assertEquals(-9223372036854775000L, DateUtils.clearMs(-9223372036854775000L));

    Assertions.assertThrows(ArithmeticException.class, () -> DateUtils.clearMs(Long.MIN_VALUE));
  }

  @Test
  public void test_between() {
    var instant1 = Instant.parse("2026-01-01T00:00:00Z");
    var instant2 = instant1.plusSeconds(60).plusNanos(500);

    Assertions.assertEquals(Duration.ofSeconds(60, 500), DateUtils.between(instant1, instant2));

    Assertions.assertEquals(Duration.ofSeconds(60, 500).negated(), DateUtils.between(instant2, instant1));

    Assertions.assertEquals(Duration.ZERO, DateUtils.between(instant1, instant1));
  }

  @Test
  public void test_isFutureTime() {
    var now = System.currentTimeMillis();

    Assertions.assertTrue(DateUtils.isFutureTime(now + 60_000, 0));
    Assertions.assertFalse(DateUtils.isFutureTime(now - 60_000, 0));

    Assertions.assertTrue(DateUtils.isFutureTime(now - 1000, 60_000));
    Assertions.assertFalse(DateUtils.isFutureTime(now - 120_000, 60_000));
  }

  @Test
  public void test_isPastTime() {
    var now = System.currentTimeMillis();

    Assertions.assertTrue(DateUtils.isPastTime(now - 60_000, 0));
    Assertions.assertFalse(DateUtils.isPastTime(now + 60_000, 0));

    Assertions.assertTrue(DateUtils.isPastTime(now + 1000, 60_000));
    Assertions.assertFalse(DateUtils.isPastTime(now + 120_000, 60_000));
  }

  @Test
  public void test_time_leeway() {
    var now = System.currentTimeMillis();

    Assertions.assertTrue(DateUtils.isFutureTime(now, 60_000));
    Assertions.assertTrue(DateUtils.isPastTime(now, 60_000));
  }

  @Test
  public void test_toCurrentOffset() {
    Assertions.assertNull(DateUtils.toCurrentOffset(null));

    Assertions.assertEquals(ZoneOffset.UTC, DateUtils.toCurrentOffset(ZoneOffset.UTC));

    Assertions.assertEquals(ZoneOffset.ofHours(7), DateUtils.toCurrentOffset(ZoneOffset.ofHours(7)));

    var zoneId = ZoneId.of("Asia/Ho_Chi_Minh");

    Assertions.assertEquals(zoneId.getRules().getOffset(Instant.now()), DateUtils.toCurrentOffset(zoneId));
  }

  @Test
  public void test_toDateID() {
    Assertions.assertNull(DateUtils.toDateID(null));

    Assertions.assertEquals(Integer.valueOf(20261202), DateUtils.toDateID(LocalDate.of(2026, 12, 2)));

    Assertions.assertEquals(Integer.valueOf(20240101), DateUtils.toDateID(LocalDate.of(2024, 1, 1)));

    Assertions.assertEquals(Integer.valueOf(20240229), DateUtils.toDateID(LocalDate.of(2024, 2, 29)));
  }

  @Test
  public void test_toDateID_boundary() {
    Assertions.assertEquals(Integer.valueOf(101), DateUtils.toDateID(LocalDate.of(0, 1, 1)));

    Assertions.assertEquals(Integer.valueOf(10101), DateUtils.toDateID(LocalDate.of(1, 1, 1)));

    Assertions.assertEquals(Integer.valueOf(99991231), DateUtils.toDateID(LocalDate.of(9999, 12, 31)));
  }

  @Test
  public void test_toDateID_failed() {
    Assertions.assertThrows(RuntimeException.class, () -> DateUtils.toDateID(LocalDate.of(-1, 1, 1)));

    Assertions.assertThrows(RuntimeException.class, () -> DateUtils.toDateID(LocalDate.of(10000, 1, 1)));

    Assertions.assertThrows(RuntimeException.class, () -> DateUtils.toDateID(LocalDate.MIN));

    Assertions.assertThrows(RuntimeException.class, () -> DateUtils.toDateID(LocalDate.MAX));
  }

  @Test
  public void test_fromDateID() {
    Assertions.assertNull(DateUtils.fromDateID(null));

    Assertions.assertEquals(LocalDate.of(2026, 12, 2), DateUtils.fromDateID(20261202));

    Assertions.assertEquals(LocalDate.of(2024, 2, 29), DateUtils.fromDateID(20240229));

    Assertions.assertEquals(LocalDate.of(0, 1, 1), DateUtils.fromDateID(101));

    Assertions.assertEquals(LocalDate.of(9999, 12, 31), DateUtils.fromDateID(99991231));
  }

  @Test
  public void test_fromDateID_failed() {
    for (var id : new int[] { -1, 0, 20240001, 20241301, 20240100, 20240132, 20230229, 20240431, 100000101,
        Integer.MIN_VALUE, Integer.MAX_VALUE }) {
      Assertions.assertThrows(DateTimeException.class, () -> DateUtils.fromDateID(id));
    }
  }

  @Test
  public void test_dateID_roundTrip() {
    for (var date : new LocalDate[] { LocalDate.of(0, 1, 1), LocalDate.of(1, 12, 31), LocalDate.of(1900, 2, 28),
        LocalDate.of(2000, 2, 29), LocalDate.of(2024, 2, 29), LocalDate.of(2026, 12, 2), LocalDate.of(9999, 12, 31) }) {
      Assertions.assertEquals(date, DateUtils.fromDateID(DateUtils.toDateID(date)));
    }
  }

  @Test
  public void test_toWeekID() {
    var date = LocalDate.of(2026, 12, 2);

    Assertions.assertNull(DateUtils.toWeekID(null, Locale.US));

    Assertions.assertEquals(Integer.valueOf(20261129), DateUtils.toWeekID(date, Locale.US));

    Assertions.assertEquals(Integer.valueOf(20261130), DateUtils.toWeekID(date, Locale.UK));
  }

  @Test
  public void test_toWeekID_yearBoundary() {
    var date = LocalDate.of(2026, 1, 1);

    Assertions.assertEquals(Integer.valueOf(20251228), DateUtils.toWeekID(date, Locale.US));

    Assertions.assertEquals(Integer.valueOf(20251229), DateUtils.toWeekID(date, Locale.UK));
  }

  @Test
  public void test_toWeekID_failed() {
    Assertions.assertThrows(RuntimeException.class, () -> DateUtils.toWeekID(LocalDate.of(2026, 12, 2), null));
  }

  @Test
  public void test_toMonthID_localDate() {
    Assertions.assertNull(DateUtils.toMonthID((LocalDate) null));

    Assertions.assertEquals(Integer.valueOf(202612), DateUtils.toMonthID(LocalDate.of(2026, 12, 2)));

    Assertions.assertEquals(Integer.valueOf(202401), DateUtils.toMonthID(LocalDate.of(2024, 1, 31)));

    Assertions.assertEquals(Integer.valueOf(1), DateUtils.toMonthID(LocalDate.of(0, 1, 1)));

    Assertions.assertEquals(Integer.valueOf(999912), DateUtils.toMonthID(LocalDate.of(9999, 12, 31)));
  }

  @Test
  public void test_toMonthID_yearMonth() {
    Assertions.assertNull(DateUtils.toMonthID((YearMonth) null));

    Assertions.assertEquals(Integer.valueOf(202612), DateUtils.toMonthID(YearMonth.of(2026, 12)));

    Assertions.assertEquals(Integer.valueOf(1), DateUtils.toMonthID(YearMonth.of(0, 1)));

    Assertions.assertEquals(Integer.valueOf(999912), DateUtils.toMonthID(YearMonth.of(9999, 12)));
  }

  @Test
  public void test_toMonthID_failed() {
    Assertions.assertThrows(RuntimeException.class, () -> DateUtils.toMonthID(LocalDate.of(-1, 1, 1)));

    Assertions.assertThrows(RuntimeException.class, () -> DateUtils.toMonthID(LocalDate.of(10000, 1, 1)));

    Assertions.assertThrows(RuntimeException.class, () -> DateUtils.toMonthID(YearMonth.of(-1, 1)));

    Assertions.assertThrows(RuntimeException.class, () -> DateUtils.toMonthID(YearMonth.of(10000, 1)));
  }

  @Test
  public void test_fromMonthID() {
    Assertions.assertNull(DateUtils.fromMonthID(null));

    Assertions.assertEquals(YearMonth.of(2026, 12), DateUtils.fromMonthID(202612));

    Assertions.assertEquals(YearMonth.of(0, 1), DateUtils.fromMonthID(1));

    Assertions.assertEquals(YearMonth.of(9999, 12), DateUtils.fromMonthID(999912));
  }

  @Test
  public void test_fromMonthID_failed() {
    for (var id : new int[] { -1, 0, 202600, 202613, 1000001, Integer.MIN_VALUE, Integer.MAX_VALUE }) {
      Assertions.assertThrows(DateTimeException.class, () -> DateUtils.fromMonthID(id));
    }
  }

  @Test
  public void test_monthID_roundTrip() {
    for (var year : new int[] { 0, 1, 1900, 2000, 2026, 9999 }) {
      for (var month = 1; month <= 12; month++) {
        var ym = YearMonth.of(year, month);

        Assertions.assertEquals(ym, DateUtils.fromMonthID(DateUtils.toMonthID(ym)));

        Assertions.assertEquals(DateUtils.toMonthID(ym), DateUtils.toMonthID(ym.atDay(1)));
      }
    }
  }

  @Test
  public void test_toDateTimeID() {
    Assertions.assertNull(DateUtils.toDateTimeID(null));

    Assertions.assertEquals(Long.valueOf(202612020830L), DateUtils.toDateTimeID(LocalDateTime.of(2026, 12, 2, 8, 30)));

    Assertions.assertEquals(Long.valueOf(202612020830L),
        DateUtils.toDateTimeID(LocalDateTime.of(2026, 12, 2, 8, 30, 59, 999999999)));

    Assertions.assertEquals(Long.valueOf(1010000L), DateUtils.toDateTimeID(LocalDateTime.of(0, 1, 1, 0, 0)));

    Assertions.assertEquals(Long.valueOf(999912312359L),
        DateUtils.toDateTimeID(LocalDateTime.of(9999, 12, 31, 23, 59)));
  }

  @Test
  public void test_toDateTimeID_failed() {
    Assertions.assertThrows(RuntimeException.class, () -> DateUtils.toDateTimeID(LocalDateTime.of(-1, 1, 1, 0, 0)));

    Assertions.assertThrows(RuntimeException.class, () -> DateUtils.toDateTimeID(LocalDateTime.of(10000, 1, 1, 0, 0)));

    Assertions.assertThrows(RuntimeException.class, () -> DateUtils.toDateTimeID(LocalDateTime.MIN));

    Assertions.assertThrows(RuntimeException.class, () -> DateUtils.toDateTimeID(LocalDateTime.MAX));
  }

  @Test
  public void test_fromDateTimeID() {
    Assertions.assertNull(DateUtils.fromDateTimeID(null));

    Assertions.assertEquals(LocalDateTime.of(2026, 12, 2, 8, 30), DateUtils.fromDateTimeID(202612020830L));

    Assertions.assertEquals(LocalDateTime.of(2024, 2, 29, 23, 59), DateUtils.fromDateTimeID(202402292359L));

    Assertions.assertEquals(LocalDateTime.of(0, 1, 1, 0, 0), DateUtils.fromDateTimeID(1010000L));

    Assertions.assertEquals(LocalDateTime.of(9999, 12, 31, 23, 59), DateUtils.fromDateTimeID(999912312359L));
  }

  @Test
  public void test_fromDateTimeID_failed() {
    for (var id : new long[] { -1L, 0L, 202600010000L, 202613010000L, 202601000000L, 202601320000L, 202302290000L,
        202601012400L, 202601010060L, 1000001010000L, Long.MIN_VALUE, Long.MAX_VALUE }) {
      Assertions.assertThrows(DateTimeException.class, () -> DateUtils.fromDateTimeID(id));
    }
  }

  @Test
  public void test_dateTimeID_roundTrip() {
    for (var dateTime : new LocalDateTime[] { LocalDateTime.of(0, 1, 1, 0, 0), LocalDateTime.of(2024, 2, 29, 12, 30),
        LocalDateTime.of(2026, 12, 2, 23, 59), LocalDateTime.of(9999, 12, 31, 23, 59) }) {
      Assertions.assertEquals(dateTime, DateUtils.fromDateTimeID(DateUtils.toDateTimeID(dateTime)));
    }

    var dateTime = LocalDateTime.of(2026, 12, 2, 8, 30, 59, 123456789);

    Assertions.assertEquals(LocalDateTime.of(2026, 12, 2, 8, 30),
        DateUtils.fromDateTimeID(DateUtils.toDateTimeID(dateTime)));
  }

  @Test
  public void test_toTimeAtUtc() {
    Assertions.assertNull(DateUtils.toTimeAtUtc(null));

    Assertions.assertEquals(LocalDateTime.of(1970, 1, 1, 0, 0), DateUtils.toTimeAtUtc(0L));

    Assertions.assertEquals(LocalDateTime.of(1969, 12, 31, 23, 59, 59, 999000000), DateUtils.toTimeAtUtc(-1L));

    Assertions.assertEquals(LocalDateTime.of(1970, 1, 1, 0, 0, 1, 123000000), DateUtils.toTimeAtUtc(1123L));
  }

  @Test
  public void test_toTimeAt() {
    Assertions.assertNull(DateUtils.toTimeAt(null, ZoneOffset.UTC));

    Assertions.assertEquals(LocalDateTime.of(1970, 1, 1, 7, 0), DateUtils.toTimeAt(0L, ZoneOffset.ofHours(7)));

    Assertions.assertEquals(LocalDateTime.of(1969, 12, 31, 18, 0), DateUtils.toTimeAt(0L, ZoneOffset.ofHours(-6)));

    Assertions.assertEquals(LocalDateTime.of(1970, 1, 1, 5, 30),
        DateUtils.toTimeAt(0L, ZoneOffset.ofHoursMinutes(5, 30)));
  }

  @Test
  public void test_atStartOfDay_localDate() {
    Assertions.assertNull(DateUtils.atStartOfDay((LocalDate) null));

    Assertions.assertEquals(LocalDateTime.of(2026, 12, 2, 0, 0), DateUtils.atStartOfDay(LocalDate.of(2026, 12, 2)));
  }

  @Test
  public void test_atEndOfDay_localDate() {
    Assertions.assertNull(DateUtils.atEndOfDay((LocalDate) null));

    Assertions.assertEquals(LocalDateTime.of(2026, 12, 2, 23, 59, 59, 999999999),
        DateUtils.atEndOfDay(LocalDate.of(2026, 12, 2)));
  }

  @Test
  public void test_atStartOfDay_localDateTime() {
    Assertions.assertNull(DateUtils.atStartOfDay((LocalDateTime) null));

    var dateTime = LocalDateTime.of(2026, 12, 2, 8, 30, 45, 123456789);

    Assertions.assertEquals(LocalDateTime.of(2026, 12, 2, 0, 0), DateUtils.atStartOfDay(dateTime));
  }

  @Test
  public void test_atEndOfDay_localDateTime() {
    Assertions.assertNull(DateUtils.atEndOfDay((LocalDateTime) null));

    var dateTime = LocalDateTime.of(2026, 12, 2, 8, 30, 45, 123456789);

    Assertions.assertEquals(LocalDateTime.of(2026, 12, 2, 23, 59, 59, 999999999), DateUtils.atEndOfDay(dateTime));
  }

  @Test
  public void test_atStartOfDay_offsetDateTime() {
    Assertions.assertNull(DateUtils.atStartOfDay((OffsetDateTime) null));

    var offset = ZoneOffset.ofHours(7);
    var dateTime = OffsetDateTime.of(2026, 12, 2, 8, 30, 0, 0, offset);

    Assertions.assertEquals(OffsetDateTime.of(2026, 12, 2, 0, 0, 0, 0, offset), DateUtils.atStartOfDay(dateTime));
  }

  @Test
  public void test_atEndOfDay_offsetDateTime() {
    Assertions.assertNull(DateUtils.atEndOfDay((OffsetDateTime) null));

    var offset = ZoneOffset.ofHours(-6);
    var dateTime = OffsetDateTime.of(2026, 12, 2, 8, 30, 0, 0, offset);

    Assertions.assertEquals(OffsetDateTime.of(2026, 12, 2, 23, 59, 59, 999999999, offset),
        DateUtils.atEndOfDay(dateTime));
  }

  @Test
  public void test_atStartEndOfDay_boundary() {
    Assertions.assertEquals(LocalDateTime.MIN, DateUtils.atStartOfDay(LocalDate.MIN));

    Assertions.assertEquals(LocalDateTime.MAX, DateUtils.atEndOfDay(LocalDate.MAX));

    var date = LocalDate.of(2024, 2, 29);

    Assertions.assertEquals(LocalTime.MIN, DateUtils.atStartOfDay(date).toLocalTime());

    Assertions.assertEquals(LocalTime.MAX, DateUtils.atEndOfDay(date).toLocalTime());

    Assertions.assertEquals(Duration.ofDays(1).minusNanos(1),
        Duration.between(DateUtils.atStartOfDay(date), DateUtils.atEndOfDay(date)));
  }

  @Test
  public void test_timeAtUtc() {
    var before = LocalDateTime.now(ZoneOffset.UTC);
    var actual = DateUtils.timeAtUtc();
    var after = LocalDateTime.now(ZoneOffset.UTC);

    Assertions.assertFalse(actual.isBefore(before));
    Assertions.assertFalse(actual.isAfter(after));
  }

  @Test
  public void test_nowAtUtc() {
    var before = Instant.now();
    var actual = DateUtils.nowAtUtc();
    var after = Instant.now();

    Assertions.assertEquals(ZoneOffset.UTC, actual.getOffset());
    Assertions.assertFalse(actual.toInstant().isBefore(before));
    Assertions.assertFalse(actual.toInstant().isAfter(after));
  }

  @Test
  public void test_timeAtUtcF3() {
    var before = LocalDateTime.now(ZoneOffset.UTC).minusNanos(999999);
    var actual = DateUtils.timeAtUtcF3();
    var after = LocalDateTime.now(ZoneOffset.UTC);

    Assertions.assertEquals(0, actual.getNano() % 1_000_000);
    Assertions.assertFalse(actual.isBefore(before));
    Assertions.assertFalse(actual.isAfter(after));
  }

  @Test
  public void test_nowAtUtcF3() {
    var before = Instant.now().minusNanos(999999);
    var actual = DateUtils.nowAtUtcF3();
    var after = Instant.now();

    Assertions.assertEquals(ZoneOffset.UTC, actual.getOffset());
    Assertions.assertEquals(0, actual.getNano() % 1_000_000);
    Assertions.assertFalse(actual.toInstant().isBefore(before));
    Assertions.assertFalse(actual.toInstant().isAfter(after));
  }

  @Test
  public void test_timeAt_zoneId() {
    var zoneId = ZoneId.of("Asia/Ho_Chi_Minh");

    var before = LocalDateTime.now(zoneId);
    var actual = DateUtils.timeAt(zoneId);
    var after = LocalDateTime.now(zoneId);

    Assertions.assertFalse(actual.isBefore(before));
    Assertions.assertFalse(actual.isAfter(after));
  }

  @Test
  public void test_timeAt_string() {
    var zoneId = ZoneId.of("Asia/Ho_Chi_Minh");

    var before = LocalDateTime.now(zoneId);
    var actual = DateUtils.timeAt(zoneId.getId());
    var after = LocalDateTime.now(zoneId);

    Assertions.assertFalse(actual.isBefore(before));
    Assertions.assertFalse(actual.isAfter(after));
  }

  @Test
  public void test_timeAt_default() {
    var before = LocalDateTime.now();

    var actual1 = DateUtils.timeAt((ZoneId) null);
    var actual2 = DateUtils.timeAt((String) null);

    var after = LocalDateTime.now();

    Assertions.assertFalse(actual1.isBefore(before));
    Assertions.assertFalse(actual1.isAfter(after));

    Assertions.assertFalse(actual2.isBefore(before));
    Assertions.assertFalse(actual2.isAfter(after));
  }

  @Test
  public void test_nowAt_zoneId() {
    var zoneId = ZoneId.of("Asia/Ho_Chi_Minh");

    var before = Instant.now();
    var actual = DateUtils.nowAt(zoneId);
    var after = Instant.now();

    Assertions.assertEquals(zoneId.getRules().getOffset(actual.toInstant()), actual.getOffset());

    Assertions.assertFalse(actual.toInstant().isBefore(before));
    Assertions.assertFalse(actual.toInstant().isAfter(after));
  }

  @Test
  public void test_nowAt_string() {
    var zoneId = ZoneId.of("Asia/Ho_Chi_Minh");

    var before = Instant.now();
    var actual = DateUtils.nowAt(zoneId.getId());
    var after = Instant.now();

    Assertions.assertEquals(zoneId.getRules().getOffset(actual.toInstant()), actual.getOffset());

    Assertions.assertFalse(actual.toInstant().isBefore(before));
    Assertions.assertFalse(actual.toInstant().isAfter(after));
  }

  @Test
  public void test_nowAt_default() {
    var zoneId = ZoneId.systemDefault();
    var before = Instant.now();

    var actual1 = DateUtils.nowAt((ZoneId) null);
    var actual2 = DateUtils.nowAt((String) null);

    var after = Instant.now();

    for (var actual : new OffsetDateTime[] { actual1, actual2 }) {
      Assertions.assertEquals(zoneId.getRules().getOffset(actual.toInstant()), actual.getOffset());

      Assertions.assertFalse(actual.toInstant().isBefore(before));
      Assertions.assertFalse(actual.toInstant().isAfter(after));
    }
  }

  @Test
  public void test_todayAt_zoneId() {
    var zoneId = ZoneId.of("Asia/Ho_Chi_Minh");

    var before = LocalDate.now(zoneId);
    var actual = DateUtils.todayAt(zoneId);
    var after = LocalDate.now(zoneId);

    Assertions.assertFalse(actual.isBefore(before));
    Assertions.assertFalse(actual.isAfter(after));
  }

  @Test
  public void test_todayAt_string() {
    var zoneId = ZoneId.of("Asia/Ho_Chi_Minh");

    var before = LocalDate.now(zoneId);
    var actual = DateUtils.todayAt(zoneId.getId());
    var after = LocalDate.now(zoneId);

    Assertions.assertFalse(actual.isBefore(before));
    Assertions.assertFalse(actual.isAfter(after));
  }

  @Test
  public void test_todayAt_default() {
    var before = LocalDate.now();

    var actual1 = DateUtils.todayAt((ZoneId) null);
    var actual2 = DateUtils.todayAt((String) null);

    var after = LocalDate.now();

    Assertions.assertFalse(actual1.isBefore(before));
    Assertions.assertFalse(actual1.isAfter(after));

    Assertions.assertFalse(actual2.isBefore(before));
    Assertions.assertFalse(actual2.isAfter(after));
  }

  @Test
  public void test_invalidZoneId() {
    Assertions.assertThrows(DateTimeException.class, () -> DateUtils.timeAt("Invalid/Zone"));

    Assertions.assertThrows(DateTimeException.class, () -> DateUtils.nowAt("Invalid/Zone"));

    Assertions.assertThrows(DateTimeException.class, () -> DateUtils.todayAt("Invalid/Zone"));
  }

  @Test
  public void test_toSameInstantUtc() {
    Assertions.assertNull(DateUtils.toSameInstantUtc(null));

    var dateTime = OffsetDateTime.parse("2026-12-02T08:30:00+07:00");
    var actual = DateUtils.toSameInstantUtc(dateTime);

    Assertions.assertEquals(OffsetDateTime.parse("2026-12-02T01:30:00Z"), actual);

    Assertions.assertEquals(dateTime.toInstant(), actual.toInstant());
  }

  @Test
  public void test_toSameInstant_offset() {
    Assertions.assertNull(DateUtils.toSameInstant(null, ZoneOffset.UTC));

    var dateTime = OffsetDateTime.parse("2026-12-02T08:30:00+07:00");
    var actual = DateUtils.toSameInstant(dateTime, ZoneOffset.ofHours(-6));

    Assertions.assertEquals(OffsetDateTime.parse("2026-12-01T19:30:00-06:00"), actual);

    Assertions.assertEquals(dateTime.toInstant(), actual.toInstant());
  }

  @Test
  public void test_toSameInstant_string() {
    Assertions.assertNull(DateUtils.toSameInstant(null, "+07:00"));

    var dateTime = OffsetDateTime.parse("2026-12-02T08:30:00Z");
    var actual = DateUtils.toSameInstant(dateTime, "+07:00");

    Assertions.assertEquals(OffsetDateTime.parse("2026-12-02T15:30:00+07:00"), actual);

    Assertions.assertEquals(dateTime.toInstant(), actual.toInstant());
  }

  @Test
  public void test_toSameInstant_failed() {
    var dateTime = OffsetDateTime.parse("2026-12-02T08:30:00Z");

    Assertions.assertThrows(DateTimeException.class, () -> DateUtils.toSameInstant(dateTime, "+25:00"));

    Assertions.assertThrows(DateTimeException.class, () -> DateUtils.toSameInstant(dateTime, "Invalid"));
  }

  @Test
  public void test_firstDayOfMonth() {
    Assertions.assertNull(DateUtils.firstDayOfMonth(null));

    Assertions.assertEquals(LocalDate.of(2026, 12, 1), DateUtils.firstDayOfMonth(LocalDate.of(2026, 12, 2)));

    Assertions.assertEquals(LocalDate.of(2024, 2, 1), DateUtils.firstDayOfMonth(LocalDate.of(2024, 2, 29)));

    Assertions.assertEquals(LocalDate.of(2026, 1, 1), DateUtils.firstDayOfMonth(LocalDate.of(2026, 1, 1)));
  }

  @Test
  public void test_lastDayOfMonth() {
    Assertions.assertNull(DateUtils.lastDayOfMonth(null));

    Assertions.assertEquals(LocalDate.of(2026, 12, 31), DateUtils.lastDayOfMonth(LocalDate.of(2026, 12, 2)));

    Assertions.assertEquals(LocalDate.of(2026, 4, 30), DateUtils.lastDayOfMonth(LocalDate.of(2026, 4, 1)));

    Assertions.assertEquals(LocalDate.of(2024, 2, 29), DateUtils.lastDayOfMonth(LocalDate.of(2024, 2, 1)));

    Assertions.assertEquals(LocalDate.of(2023, 2, 28), DateUtils.lastDayOfMonth(LocalDate.of(2023, 2, 1)));

    Assertions.assertEquals(LocalDate.of(1900, 2, 28), DateUtils.lastDayOfMonth(LocalDate.of(1900, 2, 1)));

    Assertions.assertEquals(LocalDate.of(2000, 2, 29), DateUtils.lastDayOfMonth(LocalDate.of(2000, 2, 1)));
  }

  @Test
  public void test_firstDayOfWeek() {
    Assertions.assertNull(DateUtils.firstDayOfWeek(null, Locale.US));

    var date = LocalDate.of(2026, 12, 2);

    Assertions.assertEquals(LocalDate.of(2026, 11, 29), DateUtils.firstDayOfWeek(date, Locale.US));

    Assertions.assertEquals(LocalDate.of(2026, 11, 30), DateUtils.firstDayOfWeek(date, Locale.UK));

    Assertions.assertEquals(LocalDate.of(2026, 11, 29),
        DateUtils.firstDayOfWeek(LocalDate.of(2026, 11, 29), Locale.US));

    Assertions.assertEquals(LocalDate.of(2026, 11, 30),
        DateUtils.firstDayOfWeek(LocalDate.of(2026, 11, 30), Locale.UK));
  }

  @Test
  public void test_lastDayOfWeek() {
    Assertions.assertNull(DateUtils.lastDayOfWeek(null, Locale.US));

    var date = LocalDate.of(2026, 12, 2);

    Assertions.assertEquals(LocalDate.of(2026, 12, 5), DateUtils.lastDayOfWeek(date, Locale.US));

    Assertions.assertEquals(LocalDate.of(2026, 12, 6), DateUtils.lastDayOfWeek(date, Locale.UK));

    Assertions.assertEquals(LocalDate.of(2026, 12, 5), DateUtils.lastDayOfWeek(LocalDate.of(2026, 12, 5), Locale.US));

    Assertions.assertEquals(LocalDate.of(2026, 12, 6), DateUtils.lastDayOfWeek(LocalDate.of(2026, 12, 6), Locale.UK));
  }

  @Test
  public void test_week_yearBoundary() {
    var date = LocalDate.of(2026, 1, 1);

    Assertions.assertEquals(LocalDate.of(2025, 12, 28), DateUtils.firstDayOfWeek(date, Locale.US));

    Assertions.assertEquals(LocalDate.of(2026, 1, 3), DateUtils.lastDayOfWeek(date, Locale.US));

    Assertions.assertEquals(LocalDate.of(2025, 12, 29), DateUtils.firstDayOfWeek(date, Locale.UK));

    Assertions.assertEquals(LocalDate.of(2026, 1, 4), DateUtils.lastDayOfWeek(date, Locale.UK));
  }

  @Test
  public void test_week_failed() {
    var date = LocalDate.of(2026, 12, 2);

    Assertions.assertThrows(RuntimeException.class, () -> DateUtils.firstDayOfWeek(date, null));

    Assertions.assertThrows(RuntimeException.class, () -> DateUtils.lastDayOfWeek(date, null));
  }

  @Test
  public void test_translateToMs() {
    var ms = DateUtils.translateToMs("1d 4h 8m");
    Assertions.assertEquals(TimeUnit.MILLISECONDS.convert(1, TimeUnit.DAYS)
        + TimeUnit.MILLISECONDS.convert(4, TimeUnit.HOURS) + TimeUnit.MILLISECONDS.convert(8, TimeUnit.MINUTES), ms);

    ms = DateUtils.translateToMs("1D 4H 8M");
    Assertions.assertEquals(TimeUnit.MILLISECONDS.convert(1, TimeUnit.DAYS)
        + TimeUnit.MILLISECONDS.convert(4, TimeUnit.HOURS) + TimeUnit.MILLISECONDS.convert(8, TimeUnit.MINUTES), ms);
  }

  @Test
  public void test_translateToMs_units() {
    Assertions.assertEquals(604800000L, DateUtils.translateToMs("1w"));
    Assertions.assertEquals(86400000L, DateUtils.translateToMs("1d"));
    Assertions.assertEquals(3600000L, DateUtils.translateToMs("1h"));
    Assertions.assertEquals(60000L, DateUtils.translateToMs("1m"));
    Assertions.assertEquals(1000L, DateUtils.translateToMs("1s"));
    Assertions.assertEquals(1L, DateUtils.translateToMs("1ms"));
  }

  @Test
  public void test_translateToMs_allUnits() {
    var expected = TimeUnit.DAYS.toMillis(7) + TimeUnit.DAYS.toMillis(2) + TimeUnit.HOURS.toMillis(3)
        + TimeUnit.MINUTES.toMillis(4) + TimeUnit.SECONDS.toMillis(50) + 500;

    Assertions.assertEquals(expected, DateUtils.translateToMs("1w 2d 3h 4m 50s 500ms"));

    Assertions.assertEquals(expected, DateUtils.translateToMs("1W2D3H4M50S500MS"));
  }

  @Test
  public void test_translateToMs_zero() {
    for (var value : new String[] { "0w", "0d", "0h", "0m", "0s", "0ms", "0.0ms", "0w 0d 0h 0m 0s 0ms" }) {
      Assertions.assertEquals(0L, DateUtils.translateToMs(value), value);
    }
  }

  @Test
  public void test_translateToMs_decimal() {
    Assertions.assertEquals(907200000L, DateUtils.translateToMs("1.5w"));
    Assertions.assertEquals(129600000L, DateUtils.translateToMs("1.5d"));
    Assertions.assertEquals(5400000L, DateUtils.translateToMs("1.5h"));
    Assertions.assertEquals(90000L, DateUtils.translateToMs("1.5m"));
    Assertions.assertEquals(1500L, DateUtils.translateToMs("1.5s"));
    Assertions.assertEquals(2L, DateUtils.translateToMs("1.5ms"));
  }

  @Test
  public void test_translateToMs_rounding() {
    Assertions.assertEquals(1L, DateUtils.translateToMs("0.1ms"));
    Assertions.assertEquals(1L, DateUtils.translateToMs("0.9ms"));
    Assertions.assertEquals(1L, DateUtils.translateToMs("1.0ms"));
    Assertions.assertEquals(2L, DateUtils.translateToMs("1.1ms"));

    Assertions.assertEquals(1L, DateUtils.translateToMs("0.1ms 0.9ms"));

    Assertions.assertEquals(2L, DateUtils.translateToMs("0.6ms 0.6ms"));

    Assertions.assertEquals(1L, DateUtils.translateToMs("0.0000000000000000000001ms"));

    Assertions.assertEquals(1L, DateUtils.translateToMs("0.001s"));
    Assertions.assertEquals(2L, DateUtils.translateToMs("0.0011s"));
  }

  @Test
  public void test_translateToMs_whitespace() {
    var expected = 5400000L;

    Assertions.assertEquals(expected, DateUtils.translateToMs("1h30m"));
    Assertions.assertEquals(expected, DateUtils.translateToMs("1h 30m"));
    Assertions.assertEquals(expected, DateUtils.translateToMs("1h   30m"));
    Assertions.assertEquals(expected, DateUtils.translateToMs("1h\t30m"));
    Assertions.assertEquals(expected, DateUtils.translateToMs("1h\n30m"));
    Assertions.assertEquals(expected, DateUtils.translateToMs("1h\r\n30m"));
    Assertions.assertEquals(expected, DateUtils.translateToMs("1h 30m \t\r\n"));
  }

  @Test
  public void test_translateToMs_caseInsensitive() {
    Assertions.assertEquals(1000L, DateUtils.translateToMs("1000ms"));
    Assertions.assertEquals(1000L, DateUtils.translateToMs("1000MS"));
    Assertions.assertEquals(1000L, DateUtils.translateToMs("1000Ms"));
    Assertions.assertEquals(1000L, DateUtils.translateToMs("1000mS"));
  }

  @Test
  public void test_translateToMs_repeatedUnits() {
    Assertions.assertEquals(7200000L, DateUtils.translateToMs("1h 1h"));

    Assertions.assertEquals(3000L, DateUtils.translateToMs("1s 2s"));

    Assertions.assertEquals(3601000L, DateUtils.translateToMs("1s 1h"));

    Assertions.assertEquals(3L, DateUtils.translateToMs("1ms2ms"));
  }

  @Test
  public void test_translateToMs_leadingZeros() {
    Assertions.assertEquals(1000L, DateUtils.translateToMs("001s"));
    Assertions.assertEquals(1500L, DateUtils.translateToMs("001.500s"));
    Assertions.assertEquals(0L, DateUtils.translateToMs("000ms"));
  }

  @Test
  public void test_translateToMs_failed() {
    Assertions.assertThrows(RuntimeException.class, () -> DateUtils.translateToMs(null));

    for (var value : new String[] { "", " ", "\t", "1", "h", "1d 4hr 8min", "1x5h", "1.2.3h", ".5h", "1.h", "-1h",
        "+1h", "1e3ms", "NaNms", "Infinityms", "1y", "1mo", "1ns", "1us", "1h invalid 30m", "invalid 1h", "1h invalid",
        "1 h", " 1h", "1h,30m", "1h;30m", "1h-30m", "1h30", "1msx", "1,5h" }) {
      Assertions.assertThrows(RuntimeException.class, () -> DateUtils.translateToMs(value), value);
    }
  }

  @Test
  public void test_translateToMs_boundary() {
    Assertions.assertEquals(Long.MAX_VALUE, DateUtils.translateToMs("9223372036854775807ms"));

    Assertions.assertEquals(Long.MAX_VALUE, DateUtils.translateToMs("9223372036854775806.1ms"));

    Assertions.assertEquals(Long.MAX_VALUE, DateUtils.translateToMs("9223372036854775806ms 1ms"));

    Assertions.assertEquals(Long.MAX_VALUE - 1, DateUtils.translateToMs("9223372036854775806ms"));
  }

  @Test
  public void test_translateToMs_overflow() {
    for (var value : new String[] { "9223372036854775808ms", "9223372036854775807.1ms", "9223372036854775807ms 1ms",
        "9223372036854775807d", "9999999999999999999999999999999999999999999999w" }) {
      Assertions.assertThrows(ArithmeticException.class, () -> DateUtils.translateToMs(value), value);
    }
  }

  @Test
  public void test_parseUnits() {
    var duration = TimeUnit.DAYS.toNanos(1) + TimeUnit.HOURS.toNanos(2) + TimeUnit.MINUTES.toNanos(3)
        + TimeUnit.SECONDS.toNanos(4) + TimeUnit.MILLISECONDS.toNanos(5) + TimeUnit.MICROSECONDS.toNanos(6) + 7;

    var units = DateUtils.parseUnits(duration, TimeUnit.NANOSECONDS);

    Assertions.assertEquals(7, units.size());

    Assertions.assertEquals(Long.valueOf(1), units.get(TimeUnit.DAYS));
    Assertions.assertEquals(Long.valueOf(2), units.get(TimeUnit.HOURS));
    Assertions.assertEquals(Long.valueOf(3), units.get(TimeUnit.MINUTES));
    Assertions.assertEquals(Long.valueOf(4), units.get(TimeUnit.SECONDS));
    Assertions.assertEquals(Long.valueOf(5), units.get(TimeUnit.MILLISECONDS));
    Assertions.assertEquals(Long.valueOf(6), units.get(TimeUnit.MICROSECONDS));
    Assertions.assertEquals(Long.valueOf(7), units.get(TimeUnit.NANOSECONDS));
  }

  @Test
  public void test_parseUnits_zero() {
    var units = DateUtils.parseUnits(0, TimeUnit.SECONDS);

    Assertions.assertEquals(7, units.size());

    for (var unit : TimeUnit.values()) {
      Assertions.assertEquals(Long.valueOf(0), units.get(unit));
    }
  }

  @Test
  public void test_parseUnits_negative() {
    var units = DateUtils.parseUnits(-3661, TimeUnit.SECONDS, TimeUnit.HOURS, TimeUnit.SECONDS);

    Assertions.assertEquals(3, units.size());

    Assertions.assertEquals(Long.valueOf(-1), units.get(TimeUnit.HOURS));
    Assertions.assertEquals(Long.valueOf(-1), units.get(TimeUnit.MINUTES));
    Assertions.assertEquals(Long.valueOf(-1), units.get(TimeUnit.SECONDS));
  }

  @Test
  public void test_parseUnits_customRange() {
    var units = DateUtils.parseUnits(90061, TimeUnit.SECONDS, TimeUnit.HOURS, TimeUnit.MINUTES);

    Assertions.assertEquals(2, units.size());

    Assertions.assertEquals(Long.valueOf(25), units.get(TimeUnit.HOURS));
    Assertions.assertEquals(Long.valueOf(1), units.get(TimeUnit.MINUTES));

    Assertions.assertFalse(units.containsKey(TimeUnit.DAYS));
    Assertions.assertFalse(units.containsKey(TimeUnit.SECONDS));
  }

  @Test
  public void test_parseUnits_sameUnit() {
    var units = DateUtils.parseUnits(90, TimeUnit.MINUTES, TimeUnit.MINUTES, TimeUnit.MINUTES);

    Assertions.assertEquals(1, units.size());
    Assertions.assertEquals(Long.valueOf(90), units.get(TimeUnit.MINUTES));
  }

  @Test
  public void test_parseUnits_truncation() {
    var units = DateUtils.parseUnits(1999, TimeUnit.MILLISECONDS, TimeUnit.SECONDS, TimeUnit.SECONDS);

    Assertions.assertEquals(1, units.size());
    Assertions.assertEquals(Long.valueOf(1), units.get(TimeUnit.SECONDS));

    units = DateUtils.parseUnits(-1999, TimeUnit.MILLISECONDS, TimeUnit.SECONDS, TimeUnit.SECONDS);

    Assertions.assertEquals(Long.valueOf(-1), units.get(TimeUnit.SECONDS));
  }

  @Test
  public void test_parseUnits_boundary() {
    for (var duration : new long[] { Long.MIN_VALUE, Long.MAX_VALUE }) {
      var units = DateUtils.parseUnits(duration, TimeUnit.NANOSECONDS, TimeUnit.NANOSECONDS, TimeUnit.NANOSECONDS);

      Assertions.assertEquals(1, units.size());

      Assertions.assertEquals(Long.valueOf(duration), units.get(TimeUnit.NANOSECONDS));
    }
  }

  @Test
  public void test_parseUnits_roundTrip() {
    for (var duration : new long[] { Long.MIN_VALUE, -123456789012345L, -1L, 0L, 1L, 123456789012345L,
        Long.MAX_VALUE }) {
      var units = DateUtils.parseUnits(duration, TimeUnit.NANOSECONDS);
      var result = 0L;

      for (var unit : TimeUnit.values()) {
        result += unit.toNanos(units.get(unit));
      }

      Assertions.assertEquals(duration, result);
    }
  }

  @Test
  public void test_parseUnits_failed() {
    Assertions.assertThrows(RuntimeException.class,
        () -> DateUtils.parseUnits(100, TimeUnit.SECONDS, TimeUnit.SECONDS, TimeUnit.HOURS));

    Assertions.assertThrows(RuntimeException.class, () -> DateUtils.parseUnits(100, null));

    Assertions.assertThrows(RuntimeException.class,
        () -> DateUtils.parseUnits(100, TimeUnit.SECONDS, null, TimeUnit.SECONDS));

    Assertions.assertThrows(RuntimeException.class,
        () -> DateUtils.parseUnits(100, TimeUnit.SECONDS, TimeUnit.HOURS, null));
  }

  @Test
  public void test_parseDatePattern_null() {
    Assertions.assertNull(DateUtils.parseDatePattern(null));
  }

  @Test
  public void test_parseDatePattern() {
    Assertions.assertEquals("MM/dd/uuuu", DateUtils.parseDatePattern(Locale.US));

    Assertions.assertEquals("dd/MM/uuuu", DateUtils.parseDatePattern(Locale.UK));

    Assertions.assertEquals("dd/MM/uuuu", DateUtils.parseDatePattern(Locale.FRANCE));

    Assertions.assertEquals("dd.MM.uuuu", DateUtils.parseDatePattern(Locale.GERMANY));

    Assertions.assertEquals("uuuu/MM/dd", DateUtils.parseDatePattern(Locale.JAPAN));
  }

  @Test
  public void test_parseDatePattern_format() {
    for (var locale : Locale.getAvailableLocales()) {
      var pattern = DateUtils.parseDatePattern(locale);

      if (pattern == null) {
        continue;
      }

      Assertions.assertEquals(10, pattern.length(), locale.toString());

      Assertions.assertTrue(pattern.contains("dd"), locale.toString());
      Assertions.assertTrue(pattern.contains("MM"), locale.toString());
      Assertions.assertTrue(pattern.contains("uuuu"), locale.toString());

      Assertions.assertTrue(pattern.matches("(dd|MM|uuuu)([/.-])(dd|MM|uuuu)\\2(dd|MM|uuuu)"), locale.toString());
    }
  }
}
