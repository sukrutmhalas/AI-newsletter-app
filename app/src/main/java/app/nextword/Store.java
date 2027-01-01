package app.nextword;

import android.content.*;
import android.util.AtomicFile;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

/** Everything the pages show, kept on the phone. Content comes from the app and from new editions; marks only ever come from the reader. */
final class Store {
    private static final String CONTENT = "(editions|concepts|questions)/[A-Za-z0-9-]+", MARKS = "(done|progress|round|given)/[A-Za-z0-9-]+";
    private static final String[] PAGES = {"news.html", "map.html", "models.html", "market.html", "market-data.js", "path-plan.json", "shim.js", "app.js", "daily.js"};
    private static JSONObject docs;

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("store", Context.MODE_PRIVATE); }
    static byte[] asset(Context c, String name) throws IOException { try (InputStream s = c.getAssets().open(name)) { return s.readAllBytes(); } }
    private static AtomicFile file(Context c) { return new AtomicFile(new File(c.getFilesDir(), "docs.json")); }
    private static File pages(Context c) { File f = new File(c.getFilesDir(), "pages"); f.mkdirs(); return f; }

    static synchronized JSONObject docs(Context c) {
        if (docs != null) return docs;
        try {
            JSONObject d;
            boolean first = !file(c).getBaseFile().exists();
            d = first ? new JSONObject() : new JSONObject(new String(file(c).readFully(), StandardCharsets.UTF_8));
            long v = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).getLongVersionCode();
            if (first || prefs(c).getLong("bundle", 0) != v) {
                copy(new JSONObject(new String(asset(c, "content.json"), StandardCharsets.UTF_8)), d);
                for (File f : pages(c).listFiles()) f.delete();
                SharedPreferences.Editor e = prefs(c).edit();
                for (String k : prefs(c).getAll().keySet()) if (k.startsWith("sha:")) e.remove(k); // bundled content may have replaced it, so compare again
                e.commit();
                write(c, d);
                prefs(c).edit().putLong("bundle", v).commit();
            }
            return docs = d;
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    private static void copy(JSONObject from, JSONObject to) throws JSONException {
        for (Iterator<String> i = from.keys(); i.hasNext(); ) { String k = i.next(); to.put(k, from.get(k)); }
    }
    private static void write(Context c, JSONObject d) throws IOException { write(file(c), d.toString().getBytes(StandardCharsets.UTF_8)); }
    /** All or nothing: an interrupted write leaves the old file as it was. */
    private static void write(AtomicFile f, byte[] b) throws IOException {
        FileOutputStream o = f.startWrite();
        try { o.write(b); f.finishWrite(o); } catch (IOException e) { f.failWrite(o); throw e; }
    }

    static synchronized String all(Context c) { return docs(c).toString(); }

    /** The reader's own mark, from the pages. */
    static synchronized void mark(Context c, String path, String json) {
        if (!path.matches(MARKS)) return;
        try { docs(c).put(path, new JSONObject(json)); write(c, docs(c)); prefs(c).edit().putBoolean("dirty", true).putLong("marked", System.currentTimeMillis()).apply(); }
        catch (Exception e) { throw new IllegalStateException(e); }
    }

    static synchronized String headline(Context c, String day) {
        JSONObject e = docs(c).optJSONObject("editions/" + day);
        return e == null ? null : e.optString("headline");
    }

    /** Paths the repository may deliver. Marks are not among them, so a delivery can never change the reader's progress. */
    static boolean accepts(String path) { return path.matches(CONTENT + "\\.json") || path.startsWith("pages/") && Arrays.asList(PAGES).contains(path.substring(6)); }

    /** SHA-256 of what this phone has at a repository path, or "". */
    static synchronized String hash(Context c, String path) throws Exception {
        docs(c);
        return path.startsWith("pages/") ? sha(page(c, path.substring(6))) : prefs(c).getString("sha:" + path, "");
    }

    static synchronized void save(Context c, String path, byte[] b) throws Exception {
        JSONObject d = docs(c);
        if (path.startsWith("pages/")) { write(new AtomicFile(new File(pages(c), path.substring(6))), b); return; }
        d.put(path.substring(0, path.length() - 5), new JSONObject(new String(b, StandardCharsets.UTF_8)));
        write(c, d);
        prefs(c).edit().putString("sha:" + path, sha(b)).commit();
    }

    /** Takes out editions that were delivered earlier and have been withdrawn since. */
    static synchronized void prune(Context c, Collection<String> listed) throws Exception {
        List<String> delivered = new ArrayList<>();
        for (String k : prefs(c).getAll().keySet()) if (k.startsWith("sha:")) delivered.add(k.substring(4));
        List<String> gone = Schedule.withdrawn(delivered, listed);
        if (gone.isEmpty()) return;
        JSONObject d = docs(c);
        for (String p : gone) d.remove(p.substring(0, p.length() - 5));
        write(c, d);
        SharedPreferences.Editor e = prefs(c).edit();
        for (String p : gone) e.remove("sha:" + p);
        e.commit();
    }

    /** A file for the pages: the delivered version if there is one, else the one inside the app. */
    static byte[] page(Context c, String name) throws IOException {
        File f = new File(pages(c), name);
        if (Arrays.asList(PAGES).contains(name) && f.exists()) return java.nio.file.Files.readAllBytes(f.toPath());
        return asset(c, name);
    }

    /** The reader's progress, for the morning run and in case the phone is replaced. */
    static synchronized String backup(Context c) throws Exception {
        JSONObject d = docs(c), marks = new JSONObject();
        for (Iterator<String> i = d.keys(); i.hasNext(); ) { String k = i.next(); if (k.matches(MARKS)) marks.put(k, d.get(k)); }
        return new JSONObject().put("t", System.currentTimeMillis()).put("marks", marks).toString(1);
    }

    /** Takes over a saved backup, but only when it is newer than anything marked on this phone. */
    static synchronized void restore(Context c, String json) throws Exception {
        JSONObject p = new JSONObject(json), m = p.getJSONObject("marks"), d = docs(c);
        if (p.getLong("t") <= prefs(c).getLong("marked", 0)) return;
        for (Iterator<String> i = m.keys(); i.hasNext(); ) { String k = i.next(); if (k.matches(MARKS)) d.put(k, m.getJSONObject(k)); }
        write(c, d);
    }

    static String sha(byte[] b) throws Exception {
        StringBuilder h = new StringBuilder();
        for (byte x : java.security.MessageDigest.getInstance("SHA-256").digest(b)) h.append(String.format("%02x", x));
        return h.toString();
    }

    private Store() {}
}
