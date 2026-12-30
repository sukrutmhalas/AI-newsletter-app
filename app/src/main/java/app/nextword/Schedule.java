package app.nextword;

import java.time.*;

/** Pure time and message rules, kept free of Android so they are easy to test. */
final class Schedule {
    static final ZoneId ZONE = ZoneId.of("Europe/Berlin");
    static final LocalTime FIRST = LocalTime.of(7, 35), BACKUP = LocalTime.of(7, 0), LAST = LocalTime.of(9, 0);
    static final Duration EVERY = Duration.ofMinutes(10);

    static boolean weekday(LocalDate d) { return d.getDayOfWeek().getValue() <= 5; }

    /** Next alarm after now. doneFor is the last date already alerted (or null). */
    static ZonedDateTime next(ZonedDateTime now, LocalDate doneFor) {
        ZonedDateTime n = now.withZoneSameInstant(ZONE);
        for (int i = 0; ; i++) {
            LocalDate d = n.toLocalDate().plusDays(i);
            if (!weekday(d) || (doneFor != null && !d.isAfter(doneFor))) continue;
            ZonedDateTime t = d.atTime(FIRST).atZone(ZONE);
            if (t.isAfter(n)) return t;
            ZonedDateTime last = d.atTime(LAST).atZone(ZONE), again = n.plus(EVERY);
            if (n.isBefore(last)) return again.isAfter(last) ? last : again;
        }
    }

    /** The progress backup leaves before the 7:30 run, so that run knows what was learned. */
    static ZonedDateTime backup(ZonedDateTime now) {
        ZonedDateTime n = now.withZoneSameInstant(ZONE);
        for (int i = 0; ; i++) {
            ZonedDateTime t = n.toLocalDate().plusDays(i).atTime(BACKUP).atZone(ZONE);
            if (weekday(t.toLocalDate()) && t.isAfter(n)) return t;
        }
    }

    private Schedule() {}
}
