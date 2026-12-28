/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.time.LocalDateTime;
import java.time.ZoneId;

/** "Chơi hôm qua · tổng 3 giờ 20 phút" on a game's card: which day it was, and which hours and minutes are told. */
public class AgvnCardTextTest {
    private static final ZoneId HANOI = ZoneId.of("Asia/Ho_Chi_Minh");

    private static long at(ZoneId zone, String time) {
        return LocalDateTime.parse(time).atZone(zone).toInstant().toEpochMilli();
    }

    private static long days(String last, String now) {
        return AgvnCardText.days(at(HANOI, last), at(HANOI, now), HANOI);
    }

    @Test
    public void yesterdayIsTheDayBeforeNotADayAgo() {
        assertEquals(0, days("2026-12-29T00:01:00", "2026-12-29T23:59:00"));
        assertEquals("ten minutes ago, before midnight", 1, days("2026-12-28T23:55:00", "2026-12-29T00:05:00"));
        assertEquals("47 hours ago", 1, days("2026-12-28T00:30:00", "2026-12-29T23:30:00"));
        assertEquals(3, days("2026-12-26T20:00:00", "2026-12-29T08:00:00"));
        assertEquals("the phone's clock was wrong at the start", 0, days("2027-01-05T08:00:00", "2026-12-29T08:00:00"));
        ZoneId berlin = ZoneId.of("Europe/Berlin"); // a day of 23 hours
        assertEquals(1, AgvnCardText.days(at(berlin, "2026-03-28T23:30:00"), at(berlin, "2026-03-29T22:45:00"), berlin));
    }

    @Test
    public void theTotalIsInHoursAndMinutes() {
        assertArrayEquals("not a minute", new int[]{0, 0}, AgvnCardText.hoursAndMinutes(59_999));
        assertArrayEquals(new int[]{0, 45}, AgvnCardText.hoursAndMinutes(45 * 60_000));
        assertArrayEquals(new int[]{3, 20}, AgvnCardText.hoursAndMinutes(200 * 60_000));
        assertArrayEquals("three hours sharp", new int[]{3, 0}, AgvnCardText.hoursAndMinutes(180 * 60_000 + 59_000));
        assertArrayEquals("minutes no longer matter", new int[]{12, 0}, AgvnCardText.hoursAndMinutes(12 * 3_600_000 + 1_800_000));
        assertArrayEquals(new int[]{0, 0}, AgvnCardText.hoursAndMinutes(-1));
    }
}
