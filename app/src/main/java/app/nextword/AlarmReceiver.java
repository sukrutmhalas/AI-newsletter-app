package app.nextword;

import android.content.*;
import java.time.*;

public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        int kind = i.getIntExtra(Alerts.KIND, Alerts.EDITION);
        if (kind == Alerts.TEST) { Alerts.show(c, 2, "Test alert", "Alerts work on this phone. Tap to open today\u2019s edition in the app."); return; }
        PendingResult r = goAsync();
        new Thread(() -> {
            Alerts.schedule(c); // first, so that one failed check can never end the chain
            try { if (kind == Alerts.BACKUP) Source.push(c); else run(c, ZonedDateTime.now(Schedule.ZONE)); }
            finally { Alerts.schedule(c); r.finish(); }
        }).start();
    }

    /** One check. Alerts once when the edition is there, and once before that if it is late. */
    static void run(Context c, ZonedDateTime now) {
        LocalDate day = now.toLocalDate(), done = Alerts.doneFor(c);
        if (!Schedule.weekday(day) || (done != null && !day.isAfter(done))) return;
        Source.pull(c);
        String headline = Store.headline(c, day.toString());
        boolean late = !now.toLocalTime().isBefore(Schedule.LATE) && !Alerts.lateSaid(c, day);
        if (headline != null) { Alerts.show(c, 1, "Today\u2019s edition is ready", headline); Alerts.done(c, day); MainActivity.changed(); }
        else if (late) {
            if (Source.disconnected(c)) Alerts.show(c, 1, "Connect the app to get today\u2019s edition", "The app needs a GitHub key to fetch it. Tap to add one.", "path");
            else Alerts.show(c, 1, "Today\u2019s edition is late", "The app keeps looking until 13:00 and tells you when it is here.");
            Alerts.sayLate(c, day);
        }
    }
}
