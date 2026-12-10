package ci.radiobreslev.app;

import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.JavascriptInterface;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.browser.customtabs.CustomTabColorSchemeParams;
import androidx.browser.customtabs.CustomTabsIntent;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.media3.common.Player;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionToken;
import androidx.webkit.WebViewAssetLoader;

import com.google.common.util.concurrent.ListenableFuture;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Coque native : l’interface (assets/www) dans une WebView, reliée au service de lecture. */
public class MainActivity extends ComponentActivity {

    private static final String HOME = "https://appassets.androidplatform.net/assets/www/index.html";
    private static final int NIGHT = 0xFF10182D;

    private final ExecutorService net = Executors.newFixedThreadPool(3);
    private LinearLayout root;
    private View topBar;
    private View bottomBar;
    private WebView web;
    private boolean pageReady;
    private boolean pendingPlay;
    private volatile String stateJson = "{}";

    private ListenableFuture<MediaController> controllerFuture;
    private MediaController controller;
    private final Player.Listener controllerListener = new Player.Listener() {
        @Override
        public void onEvents(@NonNull Player player, @NonNull Player.Events events) {
            pushState();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 29) {
            getWindow().setStatusBarContrastEnforced(false);
            getWindow().setNavigationBarContrastEnforced(false);
        }

        int bg = ContextCompat.getColor(this, R.color.fond);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bg);
        topBar = new View(this);
        topBar.setBackgroundColor(bg);
        bottomBar = new View(this);
        bottomBar.setBackgroundColor(bg);
        web = new WebView(this);
        web.setBackgroundColor(bg);
        root.addView(topBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0));
        root.addView(web, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(bottomBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0));
        setContentView(root);

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            setHeight(topBar, bars.top);
            setHeight(bottomBar, Math.max(bars.bottom, ime.bottom));
            v.setPadding(bars.left, 0, bars.right, 0);
            return WindowInsetsCompat.CONSUMED;
        });

        setupWebView();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!pageReady || web == null) {
                    moveTaskToBack(true);
                    return;
                }
                web.evaluateJavascript("window.RB_back?RB_back():false", value -> {
                    // Rien à fermer dans l’interface : l’application passe en arrière-plan, la radio continue.
                    if (!"true".equals(value)) moveTaskToBack(true);
                });
            }
        });

        web.loadUrl(HOME);
    }

    private static void setHeight(View v, int h) {
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (lp.height != h) {
            lp.height = h;
            v.setLayoutParams(lp);
        }
    }

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    private void setupWebView() {
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setTextZoom(100);
        s.setSupportZoom(false);

        final WebViewAssetLoader assets = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return assets.shouldInterceptRequest(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri u = request.getUrl();
                if ("appassets.androidplatform.net".equals(u.getHost())) return false;
                openUrl(u.toString(), true);
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                pageReady = true;
                pushState();
            }

            @RequiresApi(26)
            @Override
            public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
                // Le moteur de la page s’est arrêté : on recrée l’écran, la radio continue dans le service.
                recreate();
                return true;
            }
        });
        web.addJavascriptInterface(new Bridge(), "Native");
    }

    @Override
    protected void onStart() {
        super.onStart();
        SessionToken token = new SessionToken(this, new ComponentName(this, PlaybackService.class));
        final ListenableFuture<MediaController> future = new MediaController.Builder(this, token).buildAsync();
        controllerFuture = future;
        future.addListener(() -> {
            if (future != controllerFuture) return;
            try {
                controller = future.get();
            } catch (Exception e) {
                controller = null;
                return;
            }
            controller.addListener(controllerListener);
            if (pendingPlay) {
                pendingPlay = false;
                controller.play();
            }
            pushState();
        }, ContextCompat.getMainExecutor(this));
    }

    @Override
    protected void onStop() {
        if (controller != null) controller.removeListener(controllerListener);
        controller = null;
        if (controllerFuture != null) MediaController.releaseFuture(controllerFuture);
        controllerFuture = null;
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        net.shutdownNow();
        if (web != null) {
            ViewGroup parent = (ViewGroup) web.getParent();
            if (parent != null) parent.removeView(web);
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }

    /** Envoie l’état du lecteur à l’interface (lecture, connexion, erreurs, minuteur). */
    private void pushState() {
        MediaController c = controller;
        PlaybackService s = PlaybackService.instance;
        try {
            JSONObject o = new JSONObject();
            o.put("ready", c != null);
            o.put("playing", c != null && c.isPlaying());
            o.put("pwr", c != null && c.getPlayWhenReady());
            o.put("state", c != null ? c.getPlaybackState() : Player.STATE_IDLE);
            o.put("error", c != null && c.getPlayerError() != null);
            o.put("retry", s != null ? s.retry : 0);
            o.put("sleepAt", s != null ? s.sleepAt : 0);
            stateJson = o.toString();
        } catch (Exception ignored) {
        }
        js("window.RB_state&&RB_state(" + stateJson + ")");
    }

    private void js(String code) {
        if (pageReady && web != null) web.evaluateJavascript(code, null);
    }

    void openUrl(String url, boolean inApp) {
        Uri u;
        try {
            u = Uri.parse(url);
        } catch (Exception e) {
            return;
        }
        String scheme = u.getScheme();
        if (!"https".equals(scheme) && !"http".equals(scheme)) return;
        if (inApp) {
            try {
                CustomTabColorSchemeParams colors = new CustomTabColorSchemeParams.Builder()
                        .setToolbarColor(NIGHT)
                        .setNavigationBarColor(NIGHT)
                        .build();
                new CustomTabsIntent.Builder()
                        .setDefaultColorSchemeParams(colors)
                        .setShowTitle(true)
                        .build()
                        .launchUrl(this, u);
                return;
            } catch (Exception ignored) {
            }
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, u));
        } catch (ActivityNotFoundException e) {
            ClipboardManager cb = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cb != null) cb.setPrimaryClip(ClipData.newPlainText("lien", url));
            Toast.makeText(this, R.string.lien_copie, Toast.LENGTH_LONG).show();
        }
    }

    private void shareText(String text) {
        Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
        try {
            startActivity(Intent.createChooser(send, getString(R.string.partage_titre)));
        } catch (Exception e) {
            Toast.makeText(this, R.string.partage_impossible, Toast.LENGTH_SHORT).show();
        }
    }

    /** Partage le fichier d’installation de l’application (pratique par WhatsApp). */
    private void shareApk() {
        try {
            File src = new File(getApplicationInfo().sourceDir);
            File dir = new File(getCacheDir(), "partage");
            if (!dir.exists() && !dir.mkdirs()) throw new IOException("dossier");
            File out = new File(dir, "Radio-Breslev-CI.apk");
            try (InputStream in = new FileInputStream(src); OutputStream os = new FileOutputStream(out)) {
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) != -1) os.write(buf, 0, n);
            }
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".partage", out);
            Intent send = new Intent(Intent.ACTION_SEND)
                    .setType("application/vnd.android.package-archive")
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .putExtra(Intent.EXTRA_TEXT, getString(R.string.partage_texte))
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            runOnUiThread(() -> {
                try {
                    startActivity(Intent.createChooser(send, getString(R.string.partage_titre)));
                } catch (Exception e) {
                    Toast.makeText(this, R.string.partage_impossible, Toast.LENGTH_SHORT).show();
                }
            });
        } catch (Exception e) {
            runOnUiThread(() -> Toast.makeText(this, R.string.partage_impossible, Toast.LENGTH_SHORT).show());
        }
    }

    private void setBars(String top, String bottom, boolean lightIcons) {
        try {
            topBar.setBackgroundColor(Color.parseColor(top));
            bottomBar.setBackgroundColor(Color.parseColor(bottom));
        } catch (IllegalArgumentException ignored) {
        }
        WindowInsetsControllerCompat c = WindowCompat.getInsetsController(getWindow(), root);
        c.setAppearanceLightStatusBars(lightIcons);
        c.setAppearanceLightNavigationBars(lightIcons);
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "";
        }
    }

    /** Fonctions appelées par l’interface (window.Native). */
    private final class Bridge {
        @JavascriptInterface
        public void play() {
            runOnUiThread(() -> {
                if (controller != null) controller.play();
                else pendingPlay = true;
            });
        }

        @JavascriptInterface
        public void pause() {
            runOnUiThread(() -> {
                pendingPlay = false;
                if (controller != null) controller.pause();
            });
        }

        @JavascriptInterface
        public String state() {
            return stateJson;
        }

        @JavascriptInterface
        public void sleep(int minutes) {
            runOnUiThread(() -> {
                PlaybackService s = PlaybackService.instance;
                if (s != null) s.setSleep(minutes);
                pushState();
            });
        }

        @JavascriptInterface
        public void eqInfo() {
            runOnUiThread(() -> {
                PlaybackService s = PlaybackService.instance;
                String json = s != null ? s.eqJson() : "{\"ok\":false,\"presets\":[],\"current\":-1}";
                js("window.RB_eq&&RB_eq(" + json + ")");
            });
        }

        @JavascriptInterface
        public void setEq(int preset) {
            runOnUiThread(() -> {
                PlaybackService s = PlaybackService.instance;
                if (s != null) s.setEq(preset);
            });
        }

        @JavascriptInterface
        public void fetch(final int id, final String url) {
            net.execute(() -> {
                boolean ok = false;
                int status = 0;
                String body = "";
                try {
                    Uri u = Uri.parse(url);
                    if (!"https".equals(u.getScheme()) || !Config.fetchAllowed(u.getHost())) {
                        throw new IOException("adresse refusée");
                    }
                    Net.Result r = Net.get(url, 4 * 1024 * 1024);
                    status = r.status;
                    body = r.body;
                    ok = status >= 200 && status < 300;
                } catch (Exception e) {
                    body = String.valueOf(e.getMessage());
                }
                final String code = "window.RB_nf&&RB_nf(" + id + "," + ok + "," + status + "," + JSONObject.quote(body) + ")";
                runOnUiThread(() -> js(code));
            });
        }

        @JavascriptInterface
        public void open(String url, boolean inApp) {
            runOnUiThread(() -> openUrl(url, inApp));
        }

        @JavascriptInterface
        public void share(String text) {
            runOnUiThread(() -> shareText(text));
        }

        @JavascriptInterface
        public void shareApp() {
            net.execute(MainActivity.this::shareApk);
        }

        @JavascriptInterface
        public void bars(String top, String bottom, boolean lightIcons) {
            runOnUiThread(() -> setBars(top, bottom, lightIcons));
        }

        @JavascriptInterface
        public String version() {
            return versionName();
        }
    }
}
