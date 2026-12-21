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
    private static final int INK = 0xfff4f8fb, TEAL = 0xff6de9eb, MUTED = 0xffaebed1;
    private static final int BG=0xff050d11, PANEL=0xff0d191e, LINE=0xff21414a;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView status;
    private LinearLayout cards;
    private ScrollView scroll;
    private FrameLayout stage;
    private WebView web;
    private String reader, previous;
    private int step, epoch, samples;
    private long deadline;
    private boolean ready, active, retryDocument, exiting, officialEditor;
    private JSONObject reviewRule;
    private boolean reviewDesired;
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
        root.setBackgroundColor(BG);
        root.setOnApplyWindowInsetsListener((v,i) -> {
            v.setPadding(dp(14), dp(12)+i.getSystemWindowInsetTop(), dp(14), i.getSystemWindowInsetBottom());
            return i;
        });
        LinearLayout header = row();
        ImageView icon = new ImageView(this);
        icon.setImageResource(getResources().getIdentifier("wifi_guard","drawable",getPackageName()));
        header.addView(icon,dp(35),dp(35));
        TextView title = label("Controle dos Pais",19,INK,true);
        title.setPadding(dp(8),0,0,0);
        header.addView(title,weight());
        logout = action("Sair",false);
        logout.setOnClickListener(v -> signOut());
        header.addView(logout);
        root.addView(header);
        LinearLayout tools = row();
        status = label("Preparando…",13,MUTED,false);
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
        TextView version = label("0.4.3  ·  Teste",12,MUTED,false);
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
            web.setVisibility(form || officialEditor ? View.VISIBLE : View.INVISIBLE);
            configureAutofill();
        }
        loginOptions.setVisibility(form ? View.VISIBLE : View.GONE);
        refreshButton.setVisibility(form ? View.GONE : View.VISIBLE);
        refreshButton.setText(officialEditor ? "Conferir" : "Atualizar");
        refreshButton.setEnabled(officialEditor || session.screen == Session.Screen.CARDS || session.screen == Session.Screen.ERROR);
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
        officialEditor = false;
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
        officialEditor = false;
        reviewRule = null;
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
        officialEditor = false;
        reviewRule = null;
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
        officialEditor = false;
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
                if (officialEditor) return;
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
                    reviewRule = null;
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
                        else {
                            JSONArray rows = result.getJSONArray("regras");
                            show(rows);
                            reportReview(rows);
                        }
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

    @Override public void onBackPressed() {
        if (officialEditor) refresh();
        else super.onBackPressed();
    }

    private void onRuleToggle(JSONObject rule, boolean desired) {
        if (!active || exiting || officialEditor || web == null || !wifi()
                || session.screen != Session.Screen.CARDS || rule.optBoolean("duplicada")) return;
        String name = rule.optString("nome");
        String kind = rule.optString("tipo");
        String state = rule.optString("estado");
        if (!name.equals(Session.displayName(name)) || name.isEmpty() ||
                (!"internet".equals(kind) && !"sites".equals(kind)) ||
                !(desired ? "desligado" : "ligado").equals(state)) return;
        JSONObject request = new JSONObject();
        try {
            request.put("nome",name);
            request.put("tipo",kind);
            request.put("esperado",state);
        } catch (JSONException ignored) { return; }

        cancelRead();
        session.begin();
        renderScreen();
        status.setText("Abrindo a regra no painel…");
        int token = epoch;
        handler.postDelayed(() -> {
            if (epoch == token && !officialEditor)
                fail("Não consegui abrir a regra. Atualize antes de tentar de novo.");
        },5000);
        web.evaluateJavascript(reader+"(0,"+request.toString()+")", raw -> {
            if (token != epoch || !active || web == null) return;
            try {
                if (!"editar".equals(new JSONObject(raw).optString("tipo"))) {
                    refresh();
                    Toast.makeText(this,"A regra não pôde ser confirmada. Atualizando a lista.",Toast.LENGTH_LONG).show();
                    return;
                }
                reviewRule = request;
                reviewDesired = desired;
                officialEditor = true;
                renderScreen();
                status.setText("Confira a regra. Selecione " + (desired ? "Ligado" : "Desligado")
                        + ", toque em Aplicar e depois em Conferir.");
            } catch (JSONException | NullPointerException ignored) {
                fail("Não consegui identificar a regra. Atualize a lista.");
            }
        });
    }

    private void reportReview(JSONArray rows) {
        JSONObject pending = reviewRule;
        reviewRule = null;
        if (pending == null) return;
        int matching = 0;
        boolean desired = false;
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.optJSONObject(i);
            if (row != null && !row.optBoolean("duplicada")
                    && pending.optString("nome").equals(row.optString("nome"))
                    && pending.optString("tipo").equals(row.optString("tipo"))) {
                matching++;
                desired = (reviewDesired ? "ligado" : "desligado").equals(row.optString("estado"));
            }
        }
        String text = matching == 1 && desired
                ? "O painel mostra a regra " + (reviewDesired ? "ativa." : "inativa.")
                : "O painel não confirmou o estado esperado.";
        Toast.makeText(this,text,Toast.LENGTH_LONG).show();
    }

    private int drawable(String key) {
        return getResources().getIdentifier(key,"drawable",getPackageName());
    }

    private GradientDrawable neonShape(int fill, int stroke, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(radius));
        if (stroke != 0) shape.setStroke(dp(1),stroke);
        return shape;
    }

    private ImageView deviceIcon(String name) {
        String n = name.toLowerCase(java.util.Locale.ROOT);
        String key = n.contains("tablet") || n.contains("ipad") ? "tablet" :
            n.contains("notebook") || n.contains("laptop") ? "laptop" :
            n.contains("celular") || n.contains("phone") ? "mobile" : "device";
        ImageView icon = new ImageView(this);
        icon.setImageResource(drawable(key));
        icon.setColorFilter(TEAL);
        icon.setBackground(neonShape(BG,0,8));
        icon.setPadding(dp(6),dp(6),dp(6),dp(6));
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return icon;
    }

    private Switch neonSwitch(boolean on, boolean enabled, String description) {
        int color = enabled ? (on ? 0xffff647d : 0xff36efb6) : 0xff7c8d97;
        int fill = !enabled ? 0xff19252b : on ? 0xff3a1527 : 0xff10332c;
        GradientDrawable track = neonShape(fill,color,13);
        track.setSize(dp(52),dp(26));
        GradientDrawable knob = neonShape(color,0,9);
        knob.setSize(dp(18),dp(18));
        GradientDrawable padding = neonShape(0,0,0);
        padding.setSize(dp(26),dp(26));
        android.graphics.drawable.LayerDrawable thumb = new android.graphics.drawable.LayerDrawable(
                new android.graphics.drawable.Drawable[]{padding,knob});
        thumb.setLayerInset(1,dp(4),dp(4),dp(4),dp(4));
        Switch control = new Switch(this);
        control.setShowText(false);
        control.setSplitTrack(false);
        control.setSwitchMinWidth(dp(52));
        control.setThumbDrawable(thumb);
        control.setTrackDrawable(track);
        control.setThumbTintList(null);
        control.setTrackTintList(null);
        control.setPadding(0,0,0,0);
        control.setChecked(on);
        control.setEnabled(enabled);
        control.setContentDescription(description);
        return control;
    }

    private void show(JSONArray rows) throws JSONException {
        cancelRead();
        retryDocument = false;
        int count = rows.length();
        boolean allBlocks = true;
        scroll.scrollTo(0,0);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(10),0,dp(10),0);
        panel.setBackground(neonShape(PANEL,LINE,14));
        if (count > 0) cards.addView(panel,new LinearLayout.LayoutParams(-1,-2));
        for (int i=0;i<count;i++) {
            JSONObject rule = rows.getJSONObject(i);
            String rawName = rule.getString("nome"), name = Session.displayName(rawName);
            String kind = rule.getString("tipo"), state = rule.getString("estado");
            boolean block = "internet".equals(kind), sites = "sites".equals(kind);
            boolean on = "ligado".equals(state), off = "desligado".equals(state);
            boolean duplicate = rule.getBoolean("duplicada");
            boolean enabled = (block || sites) && !duplicate && (on || off) && name.equals(rawName);
            allBlocks &= block;
            if (i > 0) {
                View divider = new View(this);
                divider.setBackgroundColor(LINE);
                panel.addView(divider,new LinearLayout.LayoutParams(-1,dp(1)));
            }
            LinearLayout line = row();
            line.setMinimumHeight(dp(58));
            line.addView(deviceIcon(name),dp(30),dp(30));
            TextView title = label(name,14,INK,true);
            title.setSingleLine(true);
            title.setEllipsize(android.text.TextUtils.TruncateAt.END);
            title.setPadding(dp(8),0,dp(4),0);
            line.addView(title,weight());
            String badgeText = on || off ? (sites ? (on ? "Filtro ativo" : "Filtro inativo") :
                    on ? "Ativa" : "Inativa") : "Incerta";
            TextView badge = label("●  "+badgeText,11,on ? 0xffffafba : off ? 0xffa4eac7 : MUTED,true);
            badge.setSingleLine(true);
            badge.setPadding(0,0,dp(7),0);
            line.addView(badge);
            String hint = (block ? "Regra de bloqueio" : sites ? "Filtro de sites" : "Regra")
                    + " de " + name + ": " + badgeText;
            if (duplicate) hint += ", nome repetido";
            if (!enabled) hint += ", somente leitura";
            else hint += on ? ", abrir painel para desativar" : ", abrir painel para ativar";
            Switch control = neonSwitch(on,enabled,hint);
            if (enabled) {
                control.setOnCheckedChangeListener((button,desired) -> {
                    if (desired == on) return;
                    button.setChecked(on);
                    onRuleToggle(rule,desired);
                });
            }
            line.addView(control,new LinearLayout.LayoutParams(-2,dp(48)));
            panel.addView(line,new LinearLayout.LayoutParams(-1,-2));
        }
        status.setText(count == 0 ? "Nenhuma regra cadastrada" :
                count + (count == 1 ? " regra" : " regras") + (allBlocks ? " de bloqueio" : ""));
        if (count > 0) {
            TextView note = label("O interruptor abre a regra no painel.\nO bloqueio segue os horários do roteador.",12,MUTED,false);
            note.setPadding(dp(12),dp(10),dp(12),dp(10));
            note.setBackground(neonShape(PANEL,LINE,10));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1,-2);
            params.topMargin=dp(12);
            cards.addView(note,params);
        }
        session.cards();
        renderScreen();
    }
}
