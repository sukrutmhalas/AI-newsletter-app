package app.nextword;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

/** Pure time and message rules, kept free of Android so they are easy to test. */
final class Schedule {
    static final ZoneId ZONE = ZoneId.of("Europe/Berlin");
    static final LocalTime FIRST = LocalTime.of(7, 35), BACKUP = LocalTime.of(7, 0), LATE = LocalTime.of(9, 0), END = LocalTime.of(13, 0);
    static final Duration EVERY = Duration.ofMinutes(10);

    static boolean weekday(LocalDate d) { return d.getDayOfWeek().getValue() <= 5; }

    /** Every ten minutes until 9:00, then on the hour until 13:00, in case the edition is late. doneFor is the last date already alerted (or null). */
    static ZonedDateTime next(ZonedDateTime now, LocalDate doneFor) {
        ZonedDateTime n = now.withZoneSameInstant(ZONE);
        for (int i = 0; ; i++) {
            LocalDate d = n.toLocalDate().plusDays(i);
            if (!weekday(d) || (doneFor != null && !d.isAfter(doneFor))) continue;
            ZonedDateTime t = d.atTime(FIRST).atZone(ZONE);
            if (t.isAfter(n)) return t;
            ZonedDateTime late = d.atTime(LATE).atZone(ZONE), again = n.plus(EVERY);
            if (n.isBefore(late)) return again.isAfter(late) ? late : again;
            if (n.isBefore(d.atTime(END).atZone(ZONE))) return n.truncatedTo(ChronoUnit.HOURS).plusHours(1);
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

    /** Delivered editions that the repository no longer lists. A list without any editions is taken for a mistake and removes nothing. */
    static List<String> withdrawn(Collection<String> delivered, Collection<String> listed) {
        List<String> gone = new ArrayList<>();
        if (listed.stream().anyMatch(p -> p.startsWith("editions/")))
            for (String p : delivered) if (p.startsWith("editions/") && !listed.contains(p)) gone.add(p);
        return gone;
    }

    private Schedule() {}
}
