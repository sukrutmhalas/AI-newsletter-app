package app.nextword;

import android.content.Context;
import android.net.Uri;
import org.json.*;

/** Connected build: editions come from one GitHub repository, progress goes to another. */
final class Source {
    static final boolean DAILY = true;

    static boolean pull(Context c) { return Sync.pull(c); }
    static void push(Context c) { Sync.push(c); }
    /** No newsletter key, or GitHub no longer accepts it. */
    static boolean disconnected(Context c) { return Keys.get(c, Keys.NEWS).isEmpty() || Keys.lost(c, Keys.NEWS); }
    static void state(Context c, JSONObject into) throws JSONException {
        into.put("news", Sync.state(c, Keys.NEWS)).put("progress", Sync.state(c, Keys.PROGRESS))
            .put("newsRepo", Config.name(Config.NEWS)).put("progressRepo", Config.name(Config.PROGRESS));
    }
    static Uri keyPage(String slot) { return Uri.parse(slot.equals(Keys.PROGRESS) ? Config.NEW_PROGRESS_KEY : Config.NEW_NEWS_KEY); }
    static String connect(Context c, String slot, String key) { return Sync.connect(c, slot.equals(Keys.PROGRESS) ? slot : Keys.NEWS, key); }

    private Source() {}
}
