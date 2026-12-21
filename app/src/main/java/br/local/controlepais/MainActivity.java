package br.local.controlepais;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.*;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

public final class MainActivity extends Activity {
    private static final String HOME = "http://192.168.1.1/";
    private static final int INK = 0xff123849, TEAL = 0xff11685e;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView status;
    private LinearLayout cards;
    private ScrollView scroll;
    private FrameLayout stage;
    private WebView web;
    private String reader, previous;
    private int step, epoch, samples;
    private long deadline;
    private boolean login, ready, active, expired, hadSession;
    private ConnectivityManager network;
    private final ConnectivityManager.NetworkCallback watch = new ConnectivityManager.NetworkCallback() {
        @Override public void onLost(Network n) {
            runOnUiThread(() -> {
                if (active) fail("Conexão interrompida. Confira o Wi-Fi e toque em Atualizar.");
            });
        }
    };

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private TextView label(String value, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }
    private GradientDrawable rounded(int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(16));
        return shape;
    }
    @Override public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xffeff5f4);
        root.setOnApplyWindowInsetsListener((v,i) -> {
            v.setPadding(dp(18), dp(20)+i.getSystemWindowInsetTop(), dp(18), i.getSystemWindowInsetBottom());
            return i;
        });
        root.addView(label("ZTE F670L   /   SOMENTE LEITURA",12,TEAL,true));
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(label("Controle dos Pais",23,INK,true),new LinearLayout.LayoutParams(0,-2,1));
        Button refresh = new Button(this);
        refresh.setText("Atualizar");
        refresh.setAllCaps(false);
        refresh.setBackground(rounded(INK));
        refresh.setTextColor(0xffffffff);
        refresh.setOnClickListener(v -> refresh());
        header.addView(refresh);
        root.addView(header);
        status = label("Preparando o painel…",15,INK,false);
        status.setPadding(0,dp(12),0,dp(16));
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        root.addView(status);
        stage = new FrameLayout(this);
        root.addView(stage,new LinearLayout.LayoutParams(-1,0,1));
        cards = new LinearLayout(this);
        cards.setOrientation(LinearLayout.VERTICAL);
        scroll = new ScrollView(this);
        scroll.addView(cards);
        stage.addView(scroll);
        setContentView(root);
        try (InputStream in = getAssets().open("painel.js");
             BufferedReader input = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            reader = input.lines().collect(java.util.stream.Collectors.joining("\n"));
        } catch (IOException ex) {
            status.setText("Leitor indisponível.");
            return;
        }
        network = getSystemService(ConnectivityManager.class);
        network.registerDefaultNetworkCallback(watch);
        WebView.setWebContentsDebuggingEnabled(false);
        CookieManager.getInstance().removeAllCookies(done -> {
            ready = true;
            if (active) refresh();
        });
    }

    @Override protected void onResume() {
        super.onResume();
        active = true;
        if (ready) refresh();
    }
    @Override protected void onPause() {
        active = false;
        clear();
        super.onPause();
    }
    @Override protected void onDestroy() {
        if (network != null) network.unregisterNetworkCallback(watch);
        if (isFinishing()) CookieManager.getInstance().removeAllCookies(null);
        super.onDestroy();
    }
    private void clear() {
        epoch++;
        handler.removeCallbacksAndMessages(null);
        previous = null;
        samples = step = 0;
        login = false;
        cards.removeAllViews();
        if (web != null) {
            WebView old = web;
            web = null;
            stage.removeView(old);
            old.stopLoading();
            old.clearHistory();
            old.destroy();
        }
    }
    private void fail(String message) {
        clear();
        status.setText(message);
    }
    private static boolean allowed(Uri url) {
        return url != null && "http".equals(url.getScheme())
            && "192.168.1.1".equals(url.getEncodedAuthority()) && url.toString().startsWith(HOME);
    }

    private void refresh() {
        if (!ready || !active) return;
        clear();
        NetworkCapabilities cap = network.getNetworkCapabilities(network.getActiveNetwork());
        if (cap == null || !cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            fail("Conecte-se ao Wi-Fi de casa e toque em Atualizar.");
            return;
        }
        status.setText("Consultando 192.168.1.1…");
        WebView view = new WebView(this);
        web = view;
        stage.addView(view);
        view.setVisibility(View.INVISIBLE);
        view.setSaveEnabled(false);
        view.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        view.setOnLongClickListener(v -> true);
        WebSettings settings = view.getSettings();
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setDomStorageEnabled(false);
        settings.setSaveFormData(false);
        settings.setSavePassword(false);
        settings.setCacheMode(WebSettings.LOAD_NO_CACHE);
        settings.setSupportMultipleWindows(true);
        settings.setJavaScriptEnabled(true);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(view,false);
        view.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onConsoleMessage(ConsoleMessage message) { return true; }
        });
        view.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                return !allowed(req.getUrl());
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest req) {
                if (allowed(req.getUrl())) return null;
                return new WebResourceResponse("text/plain","UTF-8",403,"Blocked",
                    java.util.Collections.emptyMap(), new ByteArrayInputStream(new byte[0]));
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError err) {
                if (v == web && r.isForMainFrame()) v.post(() -> {
                    if (v == web) fail("Painel indisponível. Confira o Wi-Fi e atualize.");
                });
            }
            @Override public void onReceivedHttpError(WebView v, WebResourceRequest req, WebResourceResponse res) {
                if (v != web || !req.isForMainFrame()) return;
                v.post(() -> {
                    if (v != web) return;
                    if (res.getStatusCode()==401 || res.getStatusCode()==403) {
                        expired = true;
                        hadSession = false;
                        fail("Acesso recusado. Toque em Atualizar para entrar.");
                        CookieManager.getInstance().removeAllCookies(null);
                    } else fail("O painel não respondeu corretamente. Atualize.");
                });
            }
            @Override public void onPageStarted(WebView v, String url, android.graphics.Bitmap icon) {
                if (v != web) return;
                v.setVisibility(View.INVISIBLE);
                login = false;
                previous = null;
                step = samples = 0;
                deadline = SystemClock.elapsedRealtime()+30000;
                if (!allowed(Uri.parse(url))) v.post(() -> {
                    if (v==web) fail("Endereço fora do painel. Navegação bloqueada.");
                });
            }
        });
        deadline = SystemClock.elapsedRealtime()+30000;
        view.loadUrl(HOME);
        poll(epoch);
    }

    private void poll(int token) {
        if (token != epoch || !active || web == null) return;
        if (!login && SystemClock.elapsedRealtime()>deadline) {
            fail("Leitura incompleta. Verifique a rede, a sessão e a versão do painel.");
            return;
        }
        web.evaluateJavascript(reader+"("+step+")", raw -> {
            if (token != epoch || !active || web == null) return;
            try {
                JSONObject result = new JSONObject(raw);
                String type = result.getString("tipo");
                if ("login".equals(type)) {
                    if (hadSession) {
                        hadSession = false;
                        expired = true;
                        clear();
                        ready = false;
                        CookieManager.getInstance().removeAllCookies(ok -> {
                            ready = true;
                            if (active) refresh();
                        });
                        return;
                    }
                    login = true;
                    status.setText((expired ? "Sessão expirada. " : "")+
                        "Entre no painel original em 192.168.1.1. HTTP sem criptografia. Use apenas o Wi-Fi de casa.");
                    web.setVisibility(View.VISIBLE);
                } else {
                    if (login) {
                        login = false;
                        deadline = SystemClock.elapsedRealtime()+30000;
                        status.setText("Consultando regras…");
                    }
                    web.setVisibility(View.INVISIBLE);
                    if ("bloqueado".equals(type) && web.getUrl()!=null && !allowed(Uri.parse(web.getUrl()))) {
                        fail("Navegação bloqueada.");
                        return;
                    }
                    if ("passo".equals(type)) step = result.getInt("numero");
                    if ("lista".equals(type) || "ambiguo".equals(type)) {
                        samples = raw.equals(previous) ? samples+1 : 1;
                        previous = raw;
                        if (samples >= 5) {
                            if ("ambiguo".equals(type)) fail("Identificação ambígua. Atualize para tentar novamente.");
                            else show(result.getJSONArray("regras"));
                            return;
                        }
                    } else { samples=0; previous=null; }
                }
            } catch (JSONException | NullPointerException ignored) {
                samples=0;
                previous=null;
            }
            handler.postDelayed(() -> poll(token),350);
        });
    }

    private void show(JSONArray rows) throws JSONException {
        clear();
        expired = false;
        hadSession = true;
        status.setText(rows.length()==0 ? "Nenhuma regra cadastrada" :
            "Estado das regras no painel. Os horários e a ação determinam o efeito no acesso.");
        scroll.scrollTo(0,0);
        for (int i=0;i<rows.length();i++) {
            JSONObject row = rows.getJSONObject(i);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(20),dp(16),dp(20),dp(16));
            card.setBackground(rounded(0xffffffff));
            card.addView(label(row.getString("nome"),19,INK,true));
            String state = row.getString("estado");
            boolean on = "ligado".equals(state), off = "desligado".equals(state);
            TextView value = label(on ? "●  Ligado" : off ? "●  Desligado" : "Estado indeterminado",
                16,on ? 0xffb12537 : off ? 0xff137048 : 0xff715209,true);
            value.setPadding(0,dp(8),0,0);
            card.addView(value);
            if (row.getBoolean("duplicada")) card.addView(label("Nome repetido · identificação ambígua",14,INK,false));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1,-2);
            params.bottomMargin = dp(12);
            cards.addView(card,params);
        }
    }
}
