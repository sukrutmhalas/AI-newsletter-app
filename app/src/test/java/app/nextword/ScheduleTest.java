package app.nextword;

import static org.junit.Assert.*;
import java.time.*;
import java.util.List;
import org.junit.Test;

public class ScheduleTest {
    static ZonedDateTime at(String s) { return LocalDateTime.parse(s).atZone(Schedule.ZONE); }
    static void next(String now, String done, String want) {
        assertEquals(at(want), Schedule.next(at(now), done == null ? null : LocalDate.parse(done)));
    }
    @Test public void beforeStart() { next("2026-12-30T06:00:00", null, "2026-12-30T07:35:00"); }
    @Test public void retries() { next("2026-12-30T07:35:00", null, "2026-12-30T07:45:00"); }
    @Test public void capsAtLast() { next("2026-12-30T08:55:00", null, "2026-12-30T09:00:00"); }
    @Test public void hourlyWhenLate() { next("2026-12-30T09:00:00", null, "2026-12-30T10:00:00"); next("2026-12-30T10:00:03", null, "2026-12-30T11:00:00"); next("2026-12-30T12:20:00", null, "2026-12-30T13:00:00"); }
    @Test public void givesUpAfterLunch() { next("2026-12-30T13:00:00", null, "2026-12-31T07:35:00"); next("2027-01-01T13:00:01", null, "2027-01-02T07:35:00"); }
    @Test public void noHourlyChecksOnceDone() { next("2026-12-30T10:00:00", "2026-12-30", "2026-12-31T07:35:00"); }
    @Test public void nextIsAlwaysLater() {
        ZonedDateTime t = at("2026-12-25T00:00:00");
        for (int i = 0; i < 5000; i++) { ZonedDateTime n = Schedule.next(t, null); assertTrue(t + " " + n, n.isAfter(t)); t = t.plusSeconds(137); }
    }
    @Test public void withdrawn() {
        List<String> had = List.of("editions/2026-12-30.json", "editions/2026-12-31.json", "concepts/llm.json");
        assertEquals(List.of("editions/2026-12-30.json"), Schedule.withdrawn(had, List.of("editions/2026-12-31.json", "pages/news.html")));
        assertEquals(List.of(), Schedule.withdrawn(had, List.of("pages/news.html")));
        assertEquals(List.of(), Schedule.withdrawn(had, List.of()));
    }
    @Test public void doneToday() { next("2026-12-30T07:46:00", "2026-12-30", "2026-12-31T07:35:00"); }
    @Test public void weekendsToo() { next("2027-01-01T09:00:00", "2027-01-01", "2027-01-02T07:35:00"); next("2027-01-02T09:00:00", "2027-01-02", "2027-01-03T07:35:00"); next("2027-01-03T07:35:00", null, "2027-01-03T07:45:00"); }
    @Test public void installedInEvening() { next("2026-12-29T19:00:00", null, "2026-12-30T07:35:00"); }
    @Test public void clockChange() { next("2027-03-27T12:00:00", "2027-03-27", "2027-03-28T07:35:00"); }
    @Test public void otherZone() { assertEquals(at("2026-12-30T07:35:00").toInstant(), Schedule.next(ZonedDateTime.parse("2026-12-29T22:00:00-05:00[America/New_York]"), null).toInstant()); }
    @Test public void backup() {
        assertEquals(at("2026-12-30T07:00:00"), Schedule.backup(at("2026-12-29T20:00:00")));
        assertEquals(at("2027-01-02T07:00:00"), Schedule.backup(at("2027-01-01T07:00:00")));
    }
}
