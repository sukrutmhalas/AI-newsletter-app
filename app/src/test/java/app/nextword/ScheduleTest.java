package app.nextword;

import static org.junit.Assert.*;
import java.time.*;
import org.junit.Test;

public class ScheduleTest {
    static ZonedDateTime at(String s) { return LocalDateTime.parse(s).atZone(Schedule.ZONE); }
    static void next(String now, String done, String want) {
        assertEquals(at(want), Schedule.next(at(now), done == null ? null : LocalDate.parse(done)));
    }
    @Test public void beforeStart() { next("2026-12-30T06:00:00", null, "2026-12-30T07:35:00"); }
    @Test public void retries() { next("2026-12-30T07:35:00", null, "2026-12-30T07:45:00"); }
    @Test public void capsAtLast() { next("2026-12-30T08:55:00", null, "2026-12-30T09:00:00"); }
    @Test public void doneToday() { next("2026-12-30T07:46:00", "2026-12-30", "2026-12-31T07:35:00"); }
    @Test public void fridayToMonday() { next("2027-01-01T09:00:00", "2027-01-01", "2027-01-04T07:35:00"); }
    @Test public void installedInEvening() { next("2026-12-29T19:00:00", null, "2026-12-30T07:35:00"); }
    @Test public void clockChange() { next("2027-03-27T12:00:00", null, "2027-03-29T07:35:00"); }
    @Test public void otherZone() { assertEquals(at("2026-12-30T07:35:00").toInstant(), Schedule.next(ZonedDateTime.parse("2026-12-29T22:00:00-05:00[America/New_York]"), null).toInstant()); }
    @Test public void backup() {
        assertEquals(at("2026-12-30T07:00:00"), Schedule.backup(at("2026-12-29T20:00:00")));
        assertEquals(at("2027-01-04T07:00:00"), Schedule.backup(at("2027-01-01T07:00:00")));
    }
}
