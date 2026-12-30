package app.nextword;

import android.content.*;
import java.time.*;

public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        int kind = i.getIntExtra(Alerts.KIND, Alerts.EDITION);
        if (kind == Alerts.TEST) { Alerts.show(c, 2, "Test alert", "Alerts work on this phone. Tap to open today\u2019s edition in the app."); return; }
        PendingResult r = goAsync();
        new Thread(() -> {
            try { if (kind == Alerts.BACKUP) Source.push(c); else run(c, ZonedDateTime.now(Schedule.ZONE)); }
            finally { Alerts.schedule(c); r.finish(); }
        }).start();
    }

    /** One check. Alerts at most once per day, and the next alarm is always set afterwards. */
    static void run(Context c, ZonedDateTime now) {
        LocalDate day = now.toLocalDate(), done = Alerts.doneFor(c);
        if (!Schedule.weekday(day) || (done != null && !day.isAfter(done))) return;
        Source.pull(c);
        String headline = Store.headline(c, day.toString());
        boolean last = !now.toLocalTime().isBefore(Schedule.LAST);
        if (headline != null) Alerts.show(c, 1, "Today\u2019s edition is ready", headline);
        else if (last && Source.disconnected(c)) Alerts.show(c, 1, "Connect the app to get today\u2019s edition", "The app needs a GitHub key to fetch it. Tap to add one.", "path");
        else if (last) Alerts.show(c, 1, "Today\u2019s edition is late", "It has not reached the app yet. The app looks again whenever you open it.");
        else return;
        Alerts.done(c, day);
        MainActivity.changed();
    }
}
