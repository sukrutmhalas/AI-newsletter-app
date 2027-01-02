package app.nextword;

import android.app.*;
import android.content.*;
import java.time.*;

final class Alerts {
    static final String CHANNEL = "edition", KIND = "kind";
    static final int EDITION = 1, TEST = 2, BACKUP = 3;

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("alerts", Context.MODE_PRIVATE); }

    static LocalDate doneFor(Context c) {
        String s = prefs(c).getString("done", "");
        return s.isEmpty() ? null : LocalDate.parse(s);
    }

    static void done(Context c, LocalDate day) { prefs(c).edit().putString("done", day.toString()).commit(); }

    static boolean lateSaid(Context c, LocalDate day) { return day.toString().equals(prefs(c).getString("late", "")); }
    static void sayLate(Context c, LocalDate day) { prefs(c).edit().putString("late", day.toString()).commit(); }

    private static PendingIntent alarm(Context c, int kind) {
        Intent i = new Intent(c, AlarmReceiver.class).putExtra(KIND, kind);
        return PendingIntent.getBroadcast(c, kind, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static ZonedDateTime schedule(Context c) {
        ZonedDateTime t = Schedule.next(ZonedDateTime.now(), doneFor(c));
        if (!Source.DAILY) return t;
        c.getSystemService(AlarmManager.class).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.toInstant().toEpochMilli(), alarm(c, EDITION));
        c.getSystemService(AlarmManager.class).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, Schedule.backup(ZonedDateTime.now()).toInstant().toEpochMilli(), alarm(c, BACKUP));
        return t;
    }

    static void scheduleTest(Context c) {
        c.getSystemService(AlarmManager.class).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + 60_000, alarm(c, TEST));
    }

    static void channel(Context c) {
        NotificationChannel ch = new NotificationChannel(CHANNEL, "New editions", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("Tells you when the day\u2019s edition is ready");
        c.getSystemService(NotificationManager.class).createNotificationChannel(ch);
    }

    static boolean allowed(Context c) {
        NotificationManager m = c.getSystemService(NotificationManager.class);
        NotificationChannel ch = m.getNotificationChannel(CHANNEL);
        return m.areNotificationsEnabled() && (ch == null || ch.getImportance() != NotificationManager.IMPORTANCE_NONE);
    }

    static void show(Context c, int id, String title, String text) { show(c, id, title, text, "today"); }

    static void show(Context c, int id, String title, String text, String tab) {
        channel(c);
        Intent open = new Intent(c, MainActivity.class).putExtra("tab", tab).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent p = PendingIntent.getActivity(c, id, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        c.getSystemService(NotificationManager.class).notify(id, new Notification.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_mark).setColor(c.getColor(R.color.accent))
                .setContentTitle(title).setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text)).setContentIntent(p).setAutoCancel(true)
                .setCategory(Notification.CATEGORY_REMINDER).build());
    }

    private Alerts() {}
}
