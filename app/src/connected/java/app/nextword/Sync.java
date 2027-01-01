package app.nextword;

import android.content.Context;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

/** Reads new editions from the newsletter repository and saves progress in the reader's own, each with its own key. Never call on the main thread. */
final class Sync {
    /** An HTTP answer other than success. */
    static final class Refused extends IOException { final int code; Refused(int code) { super("HTTP " + code); this.code = code; } }

    /** For the pages: "none", "lost" (GitHub turned it down) or "ok". */
    static String state(Context c, String slot) {
        return Keys.get(c, slot).isEmpty() ? "none" : Keys.lost(c, slot) ? "lost" : "ok";
    }

    /** Tries a pasted key before keeping it. Returns what went wrong, or "" when it works. */
    static synchronized String connect(Context c, String slot, String key) {
        key = key.trim();
        if (key.startsWith("ghp_")) return "This is a classic key, which can reach all your repositories. Use \u201cMake a key on GitHub\u201d above instead.";
        if (!key.matches("github_pat_[A-Za-z0-9_]{20,255}")) return "That does not look like a GitHub key. It starts with github_pat_.";
        boolean news = slot.equals(Keys.NEWS);
        String repo = Config.name(news ? Config.NEWS : Config.PROGRESS);
        try {
            if (news) {
                http(key, Config.NEWS, "GET", "/contents/manifest.json?ref=main", null, true);
                if (writes(key)) return "This key can also change the newsletter. Make one with Contents: Read-only.";
            } else {
                if (!new JSONObject(text(http(key, Config.PROGRESS, "GET", "", null, false))).optBoolean("private")) return "The " + repo + " repository is public. Make it private on GitHub first.";
                JSONObject saved = backup(key);
                if (saved != null) Store.restore(c, new String(Base64.getMimeDecoder().decode(saved.getString("content")), StandardCharsets.UTF_8));
                send(c, key);
            }
            Keys.put(c, slot, key);
            if (news) pull(c);
            return "";
        } catch (Refused e) {
            return e.code == 401 ? "GitHub does not accept this key. Copy it again, or make a new one."
                : e.code == 404 ? "This key cannot see the " + repo + " repository. Choose that repository when you make the key."
                : e.code == 403 ? news ? "This key cannot read the newsletter. Give it Contents: Read-only." : "This key can read but not save. Give it Contents: Read and write."
                : "GitHub answered with an error (" + e.code + "). Try again in a few minutes.";
        } catch (java.security.GeneralSecurityException e) { return "This phone could not store the key safely. Restart it and try again."; }
        catch (Exception e) { return "GitHub could not be reached. Check your connection and try again."; }
    }

    /** Asks for a branch at a commit that does not exist. GitHub never makes it, but only a key that may write gets as far as "no such commit" (422). */
    private static boolean writes(String key) throws IOException {
        try { http(key, Config.NEWS, "POST", "/git/refs", "{\"ref\":\"refs/heads/app-check\",\"sha\":\"" + "0".repeat(39) + "1\"}", false); return true; }
        catch (Refused e) { return e.code == 422; }
    }

    /** Fetches whatever the repository has and the phone lacks, newest editions first. */
    static synchronized boolean pull(Context c) {
        String key = Keys.get(c, Keys.NEWS);
        if (key.isEmpty()) return false;
        try {
            JSONObject m = new JSONObject(new String(http(key, Config.NEWS, "GET", "/contents/manifest.json?ref=main", null, true), StandardCharsets.UTF_8));
            JSONObject files = m.getJSONObject("files");
            List<String> want = new ArrayList<>();
            for (Iterator<String> i = files.keys(); i.hasNext(); ) { String p = i.next(); if (Store.accepts(p) && !files.getString(p).equals(Store.hash(c, p))) want.add(p); }
            want.sort((a, b) -> { boolean x = a.startsWith("editions/"), y = b.startsWith("editions/"); return x != y ? (x ? -1 : 1) : b.compareTo(a); });
            for (String p : want) {
                byte[] b;
                try { b = http(key, Config.NEWS, "GET", "/contents/" + p + "?ref=main", null, true); } catch (Refused e) { if (e.code != 404) throw e; continue; }
                if (Store.sha(b).equals(files.getString(p))) Store.save(c, p, b);
            }
            Set<String> listed = new HashSet<>();
            for (Iterator<String> i = files.keys(); i.hasNext(); ) listed.add(i.next());
            Store.prune(c, listed);
            Store.prefs(c).edit().putLong("checked", System.currentTimeMillis()).apply();
            Keys.lost(c, Keys.NEWS, false);
            return true;
        } catch (Refused e) { if (e.code == 401 || e.code == 404) Keys.lost(c, Keys.NEWS, true); return false; }
        catch (Exception e) { return false; }
    }

    /** Saves progress if it changed since the last time. */
    static synchronized void push(Context c) {
        if (!Store.prefs(c).getBoolean("dirty", false)) return;
        String key = Keys.get(c, Keys.PROGRESS);
        if (key.isEmpty()) return;
        try { send(c, key); Keys.lost(c, Keys.PROGRESS, false); }
        catch (Refused e) { if (e.code == 401 || e.code == 404) Keys.lost(c, Keys.PROGRESS, true); }
        catch (Exception e) { /* still marked as changed, so the next try sends it */ }
    }

    /** What is saved now, or null when nothing is. */
    private static JSONObject backup(String key) throws Exception {
        try { return new JSONObject(text(http(key, Config.PROGRESS, "GET", "/contents/phone-progress.json", null, false))); }
        catch (Refused e) { if (e.code != 404) throw e; http(key, Config.PROGRESS, "GET", "", null, false); return null; }
    }

    private static void send(Context c, String key) throws Exception {
        Store.prefs(c).edit().putBoolean("dirty", false).commit();
        try {
            JSONObject old = backup(key), body = new JSONObject().put("message", "Progress from the app")
                .put("content", Base64.getEncoder().encodeToString(Store.backup(c).getBytes(StandardCharsets.UTF_8)));
            if (old != null) body.put("sha", old.getString("sha"));
            http(key, Config.PROGRESS, "PUT", "/contents/phone-progress.json", body.toString(), false);
        } catch (Exception e) { Store.prefs(c).edit().putBoolean("dirty", true).commit(); throw e; }
    }

    private static String text(byte[] b) { return new String(b, StandardCharsets.UTF_8); }

    private static byte[] http(String key, String repo, String method, String path, String body, boolean raw) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(repo + path).openConnection();
        try {
            h.setRequestMethod(method); h.setConnectTimeout(5000); h.setReadTimeout(5000); h.setUseCaches(false); h.setInstanceFollowRedirects(false);
            h.setRequestProperty("Authorization", "Bearer " + key); h.setRequestProperty("User-Agent", "next-word-app");
            h.setRequestProperty("Accept", raw ? "application/vnd.github.raw+json" : "application/vnd.github+json"); h.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
            if (body != null) { h.setDoOutput(true); h.setRequestProperty("Content-Type", "application/json"); try (OutputStream o = h.getOutputStream()) { o.write(body.getBytes(StandardCharsets.UTF_8)); } }
            int code = h.getResponseCode();
            if (code / 100 != 2) throw new Refused(code);
            ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[8192];
            try (InputStream s = h.getInputStream()) { for (int n; (n = s.read(b)) > 0; ) { if (o.size() > 4_000_000) throw new IOException("too much"); o.write(b, 0, n); } }
            return o.toByteArray();
        } finally { h.disconnect(); }
    }

    private Sync() {}
}
