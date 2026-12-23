package com.rapid7.armor.interval;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class IntervalCharacterizationTest {
  private static final Instant TS = Instant.parse("2021-03-17T10:20:30.500Z");

  @Test
  public void hourly() {
    IntervalStrategy s = new IntervalStrategyHourly();
    assertEquals("hourly", s.getInterval());
    assertEquals("2021-03-17T10:00:00Z", s.getIntervalStart(TS));
    assertEquals("2021-03-17T12:00:00Z", s.getIntervalStart(TS, 2));
    assertTrue(s.supports("HOURLY"));
    assertFalse(s.supports("daily"));
  }

  @Test
  public void daily() {
    IntervalStrategy s = new IntervalStrategyDaily();
    assertEquals("daily", s.getInterval());
    assertEquals("2021-03-17T00:00:00Z", s.getIntervalStart(TS));
    assertEquals("2021-03-18T00:00:00Z", s.getIntervalStart(TS, 1));
    assertTrue(s.supports("Daily"));
  }

  @Test
  public void weekly() {
    IntervalStrategy s = new IntervalStrategyWeekly();
    assertEquals("weekly", s.getInterval());
    assertEquals("2021-03-15T00:00:00Z", s.getIntervalStart(TS));
    assertEquals("2021-03-22T00:00:00Z", s.getIntervalStart(TS, 1));
    assertTrue(s.supports("weekly"));
  }

  @Test
  public void monthly() {
    IntervalStrategy s = new IntervalStrategyMonthly();
    assertEquals("monthly", s.getInterval());
    assertEquals("2021-03-01T00:00:00Z", s.getIntervalStart(TS));
    assertEquals("2021-04-01T00:00:00Z", s.getIntervalStart(TS, 1));
    assertTrue(s.supports("MONTHLY"));
  }

  @Test
  public void yearly() {
    IntervalStrategy s = new IntervalStrategyYearly();
    assertEquals("yearly", s.getInterval());
    assertEquals("2021-01-01T00:00:00Z", s.getIntervalStart(TS));
    assertEquals("2022-01-01T00:00:00Z", s.getIntervalStart(TS, 1));
    assertTrue(s.supports("yearly"));
  }

  @Test
  public void single() {
    IntervalStrategy s = new IntervalStrategySingle();
    assertEquals("single", s.getInterval());
    assertEquals("1970-01-01T00:00:00Z", s.getIntervalStart(TS));
    assertEquals("1970-01-01T00:00:00Z", s.getIntervalStart(TS, 5));
    assertTrue(s.supports("SINGLE"));
    assertFalse(s.supports("x"));
  }

  @Test
  public void fixed() {
    IntervalStrategy s = new IntervalStrategyFixed(3600000L);
    assertEquals("60", s.getInterval());
    assertEquals("2021-03-17T10:00:00Z", s.getIntervalStart(TS));
    assertEquals("2021-03-17T11:00:00Z", s.getIntervalStart(TS, 1));
    assertTrue(s.supports("123"));
    assertFalse(s.supports("abc"));
  }

  @Test
  public void intervalEnum() {
    assertEquals("hourly", Interval.HOURLY.getInterval());
    assertEquals("2021-03-17T00:00:00Z", Interval.DAILY.getIntervalStart(TS));
    assertEquals("2021-03-18T00:00:00Z", Interval.DAILY.getIntervalStart(TS, 1));
    assertEquals(Interval.WEEKLY, Interval.toInterval("weekly"));
    assertEquals(Interval.MONTHLY, Interval.toInterval("MONTHLY"));
    assertEquals(Interval.SINGLE, Interval.toInterval("single"));
    assertNull(Interval.toInterval("bogus"));
  }
}
