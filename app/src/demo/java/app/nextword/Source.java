package app.nextword;

import android.content.Context;
import android.net.Uri;
import org.json.*;

/** Demo build: everything is inside the app. Nothing is fetched, nothing is sent, and there is no key to add. */
final class Source {
    /** The demo gets no new editions, so there is nothing to announce each morning. */
    static final boolean DAILY = false;

    static boolean pull(Context c) { return false; }
    static void push(Context c) {}
    static boolean disconnected(Context c) { return false; }
    static void state(Context c, JSONObject into) throws JSONException { into.put("demo", true); }
    static Uri keyPage(String slot) { return null; }
    static String connect(Context c, String slot, String key) { return "The demo needs no key."; }

    private Source() {}
}
