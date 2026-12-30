package app.nextword;

import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.graphics.Color;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.lang.ref.WeakReference;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.json.*;

/** Shows the bundled pages. Nothing from the web is ever loaded in here; links to sources open in the browser. */
public class MainActivity extends Activity {
    private static final String HOST = "appassets.androidplatform.net", HOME = "https://" + HOST + "/news.html";
    private static final Map<String, String> TYPES = Map.of("html", "text/html", "js", "text/javascript", "json", "application/json", "woff2", "font/woff2");
    private static WeakReference<MainActivity> shown = new WeakReference<>(null);
    private static long restarted = -60_001;
    private WebView web;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Alerts.channel(this);
        web = new WebView(this);
        web.setBackgroundColor(getColor(R.color.page));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true); s.setAllowFileAccess(false); s.setAllowContentAccess(false);
        web.addJavascriptInterface(new Data(), "Native");
        web.addJavascriptInterface(new Bell(), "Alerts");
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) { return serve(r.getUrl()); }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                if (HOST.equals(r.getUrl().getHost())) return false;
                if (r.hasGesture() && "https".equals(r.getUrl().getScheme())) outside(r.getUrl());
                return true;
            }
            // Android may stop the page's process in the background to free memory: start the screen again instead of closing the app
            @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) {
                long now = SystemClock.elapsedRealtime();
                if (now - restarted > 60_000) { restarted = now; recreate(); } else finish();
                return true;
            }
        });
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(getColor(R.color.page));
        root.addView(web);
        root.setOnApplyWindowInsetsListener((v, in) -> {
            android.graphics.Insets q = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
            v.setPadding(q.left, q.top, q.right, q.bottom);
            return WindowInsets.CONSUMED;
        });
        setContentView(root);
        boolean dark = (getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        int bars = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
        getWindow().getInsetsController().setSystemBarsAppearance(dark ? 0 : bars, bars);
        getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, () -> { if (web.canGoBack()) web.goBack(); else moveTaskToBack(true); });
        String tab = tab(getIntent());
        web.loadUrl(HOME + "#" + (tab != null ? tab : b != null ? b.getString("tab", "path") : "path"));
    }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); String t = tab(i); if (t != null) js("__go(" + JSONObject.quote(t) + ")"); }
    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); String f = web.getUrl() == null ? null : Uri.parse(web.getUrl()).getFragment(); if (f != null) b.putString("tab", f); }
    @Override protected void onResume() { super.onResume(); shown = new WeakReference<>(this); Alerts.schedule(this); js("window.__alerts&&__alerts()"); check(); }
    @Override protected void onStop() { super.onStop(); Context c = getApplicationContext(); new Thread(() -> Source.push(c)).start(); }
    @Override protected void onDestroy() { web.destroy(); super.onDestroy(); }
    @Override public void onRequestPermissionsResult(int q, String[] p, int[] r) {
        js("__alerts()");
        if (!Alerts.allowed(this) && !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))
            startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
    }

    private static String tab(Intent i) { String t = i.getStringExtra("tab"); i.removeExtra("tab"); return t; }
    private void js(String code) { web.evaluateJavascript(code, null); }

    /** New content arrived while the app is open. */
    static void changed() { MainActivity a = shown.get(); if (a != null && !a.isDestroyed()) a.runOnUiThread(() -> a.js("window.__synced&&__synced()")); }

    private void check() {
        Context c = getApplicationContext();
        new Thread(() -> {
            boolean ok = Source.pull(c);
            LocalDate day = LocalDate.now(Schedule.ZONE);
            // Already on screen, so no alert is needed for it any more
            if (ok && hasWindowFocus() && Schedule.weekday(day) && Store.headline(c, day.toString()) != null) { Alerts.done(c, day); Alerts.schedule(c); }
            changed();
        }).start();
    }

    private WebResourceResponse serve(Uri u) {
        String name = u.getPath() == null ? "" : u.getPath().substring(1);
        if (HOST.equals(u.getHost()) && name.matches("[a-z0-9-]+\\.(html|js|json|woff2)")) try {
            return new WebResourceResponse(TYPES.get(name.substring(name.lastIndexOf('.') + 1)), "utf-8", 200, "OK", Map.of("Cache-Control", "no-store"), new ByteArrayInputStream(Store.page(this, name)));
        } catch (IOException e) { /* not found */ }
        return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found", Map.of(), new ByteArrayInputStream(new byte[0]));
    }

    private void outside(Uri u) {
        Bundle x = new Bundle(); x.putBinder("android.support.customtabs.extra.SESSION", null);
        try { startActivity(new Intent(Intent.ACTION_VIEW, u).putExtras(x)); }
        catch (ActivityNotFoundException e) { Toast.makeText(this, "No browser found on this phone", Toast.LENGTH_LONG).show(); }
    }

    public final class Data {
        @JavascriptInterface public String all() { return Store.all(getApplicationContext()); }
        @JavascriptInterface public void put(String path, String json) { Store.mark(getApplicationContext(), path, json); }
    }

    public final class Bell {
        @JavascriptInterface public String state() throws JSONException {
            Context c = getApplicationContext();
            long at = Store.prefs(c).getLong("checked", 0);
            ZonedDateTime n = Schedule.next(ZonedDateTime.now(), Alerts.doneFor(c));
            JSONObject s = new JSONObject();
            Source.state(c, s);
            return s.put("allowed", Alerts.allowed(c)).put("next", n.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.UK)))
                    .put("checked", at == 0 ? "not yet" : Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("EEEE d MMMM, HH:mm", Locale.UK))).toString();
        }
        @JavascriptInterface public void allow() { runOnUiThread(() -> requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1)); }
        @JavascriptInterface public void make(String slot) { runOnUiThread(() -> { Uri u = Source.keyPage(slot); if (u != null) outside(u); }); }
        @JavascriptInterface public void link(String slot, String key) {
            Context c = getApplicationContext();
            new Thread(() -> { String wrong = Source.connect(c, slot, key); runOnUiThread(() -> { if (!isDestroyed()) { if (wrong.isEmpty()) js("__synced()"); js("__connected(" + JSONObject.quote(wrong) + ")"); } }); }).start();
        }
        @JavascriptInterface public void test() { Alerts.scheduleTest(getApplicationContext()); }
        @JavascriptInterface public void check() { MainActivity.this.check(); }
    }
}
