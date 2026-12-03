package il.menubudget.app;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Thin WebView shell around the menu web app.
 * The page is loaded from a downloaded copy (after "check for updates") or from the APK assets.
 */
public class MainActivity extends Activity {

    /** Fixed origin so localStorage survives between launches and fetch() gets CORS from GitHub. */
    private static final String BASE = "https://menubudget.app/";
    private static final String PREFS = "menu";

    private WebView web;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#FFF1E8"));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setTextZoom(100);
        web.addJavascriptInterface(new Bridge(), "Android");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (uri.toString().startsWith(BASE)) return false;
                openExternal(uri);
                return true;
            }
        });
        setContentView(web);
        dropStaleDownload();
        loadApp();
    }

    private File savedPage() {
        return new File(new File(getFilesDir(), "web"), "index.html");
    }

    /** A page downloaded for an older APK is discarded once a newer APK is installed. */
    private void dropStaleDownload() {
        SharedPreferences p = getSharedPreferences(PREFS, MODE_PRIVATE);
        if (p.getInt("savedForCode", -1) != BuildConfig.VERSION_CODE) {
            File f = savedPage();
            if (f.exists()) f.delete();
            p.edit().remove("webVersion").putInt("savedForCode", BuildConfig.VERSION_CODE).apply();
        }
    }

    private void loadApp() {
        String html;
        try {
            File f = savedPage();
            InputStream in = f.exists() ? new FileInputStream(f) : getAssets().open("index.html");
            html = readAll(in);
        } catch (IOException e) {
            html = "<h2 style='font-family:sans-serif'>Не удалось открыть приложение</h2>";
        }
        web.loadDataWithBaseURL(BASE, html, "text/html", "UTF-8", null);
    }

    private static String readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        in.close();
        return out.toString("UTF-8");
    }

    private void openExternal(Uri uri) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException ignored) {
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        web.evaluateJavascript("(window.appBack&&window.appBack())?'1':'0'", value -> {
            if (value == null || !value.contains("1")) MainActivity.super.onBackPressed();
        });
    }

    /** Methods the page can call as window.Android.* */
    private class Bridge {
        @JavascriptInterface
        public int appCode() {
            return BuildConfig.VERSION_CODE;
        }

        @JavascriptInterface
        public String appVersion() {
            return BuildConfig.VERSION_NAME;
        }

        @JavascriptInterface
        public int webVersion() {
            return getSharedPreferences(PREFS, MODE_PRIVATE).getInt("webVersion", 0);
        }

        /** Stores a newer page and reloads it. */
        @JavascriptInterface
        public boolean saveWeb(String html, int version) {
            try {
                File f = savedPage();
                File dir = f.getParentFile();
                if (dir != null && !dir.exists()) dir.mkdirs();
                FileOutputStream out = new FileOutputStream(f);
                out.write(html.getBytes(StandardCharsets.UTF_8));
                out.close();
                getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                        .putInt("webVersion", version)
                        .putInt("savedForCode", BuildConfig.VERSION_CODE)
                        .apply();
                runOnUiThread(MainActivity.this::loadApp);
                return true;
            } catch (IOException e) {
                return false;
            }
        }

        @JavascriptInterface
        public void openUrl(String url) {
            runOnUiThread(() -> openExternal(Uri.parse(url)));
        }

        @JavascriptInterface
        public void copy(String text) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("list", text));
        }
    }
}
