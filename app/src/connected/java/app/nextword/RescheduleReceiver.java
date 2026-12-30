package app.nextword;

import android.content.*;

/** Alarms are lost on restart, so they are set again then, and after an update or a clock change. */
public class RescheduleReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) { Alerts.schedule(c); }
}
