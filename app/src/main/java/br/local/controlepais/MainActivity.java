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
    private static final int INK = 0xfffafbff, TEAL = 0xff86e5ed, MUTED = 0xffbac2cc;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView status;
    private LinearLayout cards;
    private ScrollView scroll;
    private FrameLayout stage;
    private WebView web;
    private String reader, previous;
    private int step, epoch, samples;
    private long deadline;
    private boolean ready, active, retryDocument, exiting;
    private final Session session = new Session();
    private LinearLayout loginOptions;
    private CheckBox remember;
    private Button refreshButton, logout;
    private android.view.autofill.AutofillManager autofill;
    private ConnectivityManager network;
    private final ConnectivityManager.NetworkCallback watch = new ConnectivityManager.NetworkCallback() {
        @Override public void onLost(Network n) {
            runOnUiThread(() -> {
                if (active && !exiting && !wifi()) fail("Conexão interrompida. Confira o Wi-Fi e toque em Atualizar.");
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
        root.setBackgroundColor(0xff080f19);
        root.setOnApplyWindowInsetsListener((v,i) -> {
            v.setPadding(dp(14), dp(12)+i.getSystemWindowInsetTop(), dp(14), i.getSystemWindowInsetBottom());
            return i;
        });
        LinearLayout header = row();
        ImageView icon = new ImageView(this);
        icon.setImageResource(getResources().getIdentifier("wifi_guard","drawable",getPackageName()));
        header.addView(icon,dp(35),dp(35));
        TextView title = label("Controle dos Pais",22,INK,true);
        title.setPadding(dp(8),0,0,0);
        header.addView(title,weight());
        logout = action("Sair",false);
        logout.setOnClickListener(v -> signOut());
        header.addView(logout);
        root.addView(header);
        LinearLayout tools = row();
        status = label("Preparando…",16,MUTED,false);
        status.setPadding(0,dp(8),dp(6),dp(8));
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        tools.addView(status,weight());
        refreshButton = action("Atualizar",true);
        refreshButton.setCompoundDrawablesWithIntrinsicBounds(drawable("reload_circle"),0,0,0);
        refreshButton.setCompoundDrawablePadding(dp(7));
        refreshButton.setOnClickListener(v -> refresh());
        tools.addView(refreshButton);
        tools.setPadding(0,dp(6),0,dp(14));
        root.addView(tools);
        TextView version = label("0.4.2  ·  Ações desabilitadas nesta versão",12,MUTED,false);
        version.setGravity(Gravity.CENTER);
        version.setPadding(0,dp(6),0,dp(8));
        autofill = getSystemService(android.view.autofill.AutofillManager.class);
        loginOptions = new LinearLayout(this);
        loginOptions.setOrientation(LinearLayout.VERTICAL);
        remember = new CheckBox(this);
        remember.setText("Lembrar login neste aparelho");
        remember.setChecked(getPreferences(0).getBoolean("autofill",false));
        remember.setOnCheckedChangeListener((button, enabled) -> {
            getPreferences(0).edit().putBoolean("autofill",enabled).apply();
            configureAutofill();
            if (!enabled && autofill != null) autofill.cancel();
            if (enabled && (autofill == null || !autofill.isEnabled()))
                Toast.makeText(this,"Ative o preenchimento automático nas configurações do Android.",Toast.LENGTH_LONG).show();
        });
        loginOptions.addView(remember);
        loginOptions.addView(label("Opcional pelo gerenciador do Android. Use um provedor local. Você confirma o envio por HTTP no Wi-Fi de casa.",13,INK,false));
        Button forget = action("Esquecer login",false);
        forget.setOnClickListener(v -> {
            remember.setChecked(false);
            if (autofill != null) autofill.cancel();
            Toast.makeText(this,"Preenchimento desativado. Exclua também a entrada no seu gerenciador de senhas.",Toast.LENGTH_LONG).show();
            signOut();
        });
        loginOptions.addView(forget);
        loginOptions.setVisibility(View.GONE);
        root.addView(loginOptions);
        stage = new FrameLayout(this);
        root.addView(stage,new LinearLayout.LayoutParams(-1,0,1));
        cards = new LinearLayout(this);
        cards.setOrientation(LinearLayout.VERTICAL);
        scroll = new ScrollView(this);
        scroll.addView(cards);
        stage.addView(scroll);
        root.addView(version);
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
        // A recriação da Activity não deve invalidar a sessão do painel.
        ready = true;
    }


    private LinearLayout row() {
        LinearLayout line = new LinearLayout(this);
        line.setGravity(Gravity.CENTER_VERTICAL);
        return line;
    }
    private LinearLayout.LayoutParams weight() { return new LinearLayout.LayoutParams(0,-2,1); }
    private Button action(String text, boolean primary) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(primary ? TEAL : MUTED);
        b.setTextSize(15);
        b.setAllCaps(false);
        b.setMinWidth(dp(48));
        b.setMinimumWidth(dp(48));
        b.setMinimumHeight(dp(48));
        b.setPadding(dp(12),0,dp(12),0);
        b.setBackground(rounded(0x00000000));
        return b;
    }
    private void configureAutofill() {
        if (web == null) return;
        web.setImportantForAutofill(remember.isChecked() && session.screen == Session.Screen.LOGIN
            ? View.IMPORTANT_FOR_AUTOFILL_YES : View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
    }
    private void renderScreen() {
        boolean form = session.screen == Session.Screen.LOGIN;
        if (session.secure()) getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        if (web != null) {
            web.setVisibility(form ? View.VISIBLE : View.INVISIBLE);
            configureAutofill();
        }
        loginOptions.setVisibility(form ? View.VISIBLE : View.GONE);
        refreshButton.setVisibility(form ? View.GONE : View.VISIBLE);
        refreshButton.setEnabled(session.screen == Session.Screen.CARDS || session.screen == Session.Screen.ERROR);
        logout.setEnabled(!exiting);
        scroll.setVisibility(session.secure() ? View.GONE : View.VISIBLE);
        if (!session.secure()) getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }
    private boolean wifi() {
        NetworkCapabilities cap = network.getNetworkCapabilities(network.getActiveNetwork());
        return cap != null && cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
    }
    @Override protected void onResume() {
        super.onResume();
        active = true;
        if (web != null) web.onResume();
        if (ready && !exiting) {
            if (retryDocument) fail("Falha ao carregar o painel. Toque em Atualizar.");
            else refresh();
        }
    }
    @Override protected void onPause() {
        active = false;
        cancelRead();
        session.pause();
        renderScreen();
        if (web != null) web.onPause();
        super.onPause();
    }
    @Override protected void onDestroy() {
        if (network != null) network.unregisterNetworkCallback(watch);
        destroyPanel();

        super.onDestroy();
    }
    private void cancelRead() {
        epoch++;
        handler.removeCallbacksAndMessages(null);
        previous = null;
        samples = step = 0;
        cards.removeAllViews();
    }
    private void destroyPanel() {
        cancelRead();
        if (web == null) return;
        WebView old = web;
        web = null;
        stage.removeView(old);
        old.stopLoading();
        old.clearHistory();
        old.destroy();
    }
    private void signOut() {
        if (exiting) return;
        exiting = true;
        session.exit();
        renderScreen();
        status.setText("Encerrando sessão…");
        if (autofill != null) autofill.cancel();
        destroyPanel();
        CookieManager.getInstance().removeAllCookies(done -> {
            if (isDestroyed() || isFinishing()) return;
            exiting = false;
            retryDocument = false;
            if (active) refresh();
        });
    }
    private void fail(String message) {
        cancelRead();
        session.error();
        renderScreen();
        status.setText(message);
    }
    private static boolean allowed(Uri url) {
        return url != null && "http".equals(url.getScheme())
            && "192.168.1.1".equals(url.getEncodedAuthority()) && url.toString().startsWith(HOME);
    }

    private void refresh() {
        if (!ready || !active || exiting) return;
        cancelRead();
        session.begin();
        renderScreen();
        if (!wifi()) {
            fail("Conecte-se ao Wi-Fi de casa e toque em Atualizar.");
            return;
        }
        status.setText("Consultando regras…");
        deadline = SystemClock.elapsedRealtime()+30000;
        if (web == null) {
            createPanel();
            web.loadUrl(HOME);
        } else if (retryDocument) {
            retryDocument = false;
            web.loadUrl(HOME);
        } else if (session.freshRead) step = -3;
        poll(epoch);
    }
    private void createPanel() {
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
                if (v == web && r.isForMainFrame()) {
                    retryDocument = true;
                    fail("Painel indisponível. Confira o Wi-Fi e atualize.");
                }
            }
            @Override public void onReceivedHttpError(WebView v, WebResourceRequest r, WebResourceResponse res) {
                if (v != web || !r.isForMainFrame()) return;
                retryDocument = true;
                int code = res.getStatusCode();
                fail(code==401 || code==403 ? "Acesso recusado. Atualize para consultar o painel." :
                    "O painel não respondeu corretamente. Atualize.");
            }
            @Override public void onPageFinished(WebView v, String url) {
                if (v == web && allowed(Uri.parse(url)) && session.screen != Session.Screen.ERROR)
                    retryDocument = false;
            }
            @Override public void onPageStarted(WebView v, String url, android.graphics.Bitmap icon) {
                if (v != web || !active) return;
                retryDocument = false;
                if (!allowed(Uri.parse(url))) {
                    v.stopLoading();
                    fail("Navegação bloqueada.");
                    return;
                }
                cancelRead();
                session.begin();
                renderScreen();
                deadline = SystemClock.elapsedRealtime()+30000;
                status.setText("Carregando painel…");
                poll(epoch);
            }
        });
    }

    private void poll(int token) {
        if (token != epoch || !active || web == null) return;
        if (session.screen != Session.Screen.LOGIN && SystemClock.elapsedRealtime()>deadline) {
            fail("Leitura incompleta. Confira a conexão e tente novamente.");
            return;
        }
        if (web.getProgress() < 100 && session.screen != Session.Screen.LOGIN) {
            handler.postDelayed(() -> poll(token),350);
            return;
        }
        web.evaluateJavascript(reader+"("+step+")", raw -> {
            if (token != epoch || !active || web == null) return;
            try {
                JSONObject result = new JSONObject(raw);
                String type = result.getString("tipo");
                if (session.form("login".equals(type),web.getProgress()==100)) {
                    retryDocument = false;
                    step = 0;
                    status.setText(session.expired ? "O painel solicitou novo login." : "Entrar no painel do roteador");
                    renderScreen();
                } else if (!"login".equals(type) && session.screen == Session.Screen.LOGIN) {
                    session.begin();
                    renderScreen();
                    deadline = SystemClock.elapsedRealtime()+30000;
                    status.setText("Consultando regras…");
                }
                if ("passo".equals(type)) step = result.getInt("numero");
                if ("lista".equals(type) || "ambiguo".equals(type)) {
                    samples = raw.equals(previous) ? samples+1 : 1;
                    previous = raw;
                    if (samples >= 5) {
                        if ("ambiguo".equals(type)) fail("Identificação ambígua. Tente atualizar.");
                        else show(result.getJSONArray("regras"));
                        return;
                    }
                } else { samples=0; previous=null; }
            } catch (JSONException | NullPointerException ignored) {
                session.form(false,false);
                samples=0;
                previous=null;
            }
            handler.postDelayed(() -> poll(token),350);
        });
    }

    private int drawable(String key) {
        return getResources().getIdentifier(key,"drawable",getPackageName());
    }

    private ImageView deviceIcon(String name) {
        String text = name.toLowerCase(java.util.Locale.ROOT);
        String key = text.contains("tablet") || text.contains("ipad") ? "tablet" :
            text.contains("notebook") || text.contains("laptop") ? "laptop" :
            text.contains("celular") || text.contains("phone") ? "mobile" : "device";
        ImageView image = new ImageView(this);
        image.setImageResource(drawable(key));
        GradientDrawable circle = rounded(0xff2a3039);
        circle.setShape(GradientDrawable.OVAL);
        image.setBackground(circle);
        image.setPadding(dp(11),dp(11),dp(11),dp(11));
        return image;
    }

    private void show(JSONArray rows) throws JSONException {
        cancelRead();
        retryDocument = false;
        int count = rows.length();
        boolean allBlocks = true;
        scroll.scrollTo(0,0);
        for (int i=0;i<count;i++) {
            JSONObject rule = rows.getJSONObject(i);
            String name = Session.displayName(rule.getString("nome"));
            String kind = rule.getString("tipo");
            boolean block = "internet".equals(kind), sites = "sites".equals(kind);
            allBlocks &= block;
            String state = rule.getString("estado");
            boolean on = "ligado".equals(state), off = "desligado".equals(state);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(17),dp(17),dp(17),dp(15));
            card.setBackground(rounded(0xff161e29));
            LinearLayout line = row();
            line.addView(deviceIcon(name),dp(54),dp(54));
            LinearLayout text = new LinearLayout(this);
            text.setOrientation(LinearLayout.VERTICAL);
            text.setPadding(dp(13),0,0,0);
            text.addView(label(name,19,INK,true));
            String badgeText = block ? "Bloqueio" : sites ? "Filtro de sites" : "Regra";
            if (!on && !off) badgeText = "Estado indeterminado";
            else if (!sites && !block) badgeText += on ? " ligada" : " desligada";
            else badgeText += on ? " ativo" : " desativado";
            TextView badge = label("●  "+badgeText,13,on ? 0xffff9096 : off ? 0xff97e9aa : MUTED,false);
            badge.setBackground(rounded(on ? 0xff40242c : off ? 0xff16362b : 0xff29303a));
            badge.setPadding(dp(8),dp(3),dp(8),dp(3));
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-2,-2);
            size.topMargin = dp(6);
            text.addView(badge,size);
            if (rule.getBoolean("duplicada")) text.addView(label("Nome repetido",13,MUTED,false));
            line.addView(text,weight());
            card.addView(line);
            String actionText = Session.actionText(kind,state);
            Button control = action(actionText,false);
            control.setEnabled(false);
            control.setStateListAnimator(null);
            control.setTextColor(0xffc5cbd2);
            control.setBackground(rounded(0xff282f39));
            control.setContentDescription(actionText + ", desabilitado nesta versão");
            LinearLayout.LayoutParams buttonSize = new LinearLayout.LayoutParams(-1,-2);
            buttonSize.topMargin = dp(14);
            card.addView(control,buttonSize);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1,-2);
            params.bottomMargin = dp(14);
            cards.addView(card,params);
        }
        status.setText(count==0 ? "Nenhuma regra cadastrada" :
            count + (count==1 ? " regra" : " regras") + (allBlocks ? " de bloqueio" : ""));
        if (count>0) {
            TextView note = label("O bloqueio segue os horários do roteador.",14,MUTED,false);
            note.setCompoundDrawablesWithIntrinsicBounds(drawable("clock_outline"),0,0,0);
            note.setCompoundDrawablePadding(dp(9));
            note.setPadding(dp(8),dp(4),0,dp(10));
            cards.addView(note);
        }
        session.cards();
        renderScreen();
    }
}
