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
    private static final int BG=0xff080f19, PANEL=0xff151f2c;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView status;
    private LinearLayout cards;
    private ScrollView scroll;
    private FrameLayout stage;
    private WebView web;
    private String reader, previous;
    private int step, epoch, samples;
    private long deadline, progressAt;
    private int readRetries;
    private boolean documentRetried, verifyAfterNavigation;
    private boolean returningWithSession;
    private static final long RETURN_TIMEOUT = 12_000L;
    private static final long ROUTE_TIMEOUT = 1200L;
    private boolean waitingForWifi;
    private boolean ready, active, retryDocument, exiting;
    private JSONObject reviewRule;
    private boolean sent;
    private final Session session = new Session();
    private LinearLayout loginOptions;
    private boolean rememberLogin, originalLogin;
    private LoginVault vault;
    private Button rememberAction;
    private JSONObject pendingLogin;
    private String pendingNetwork;
    private long pendingLoginAt;
    private boolean autoTried;
    private static final int WIFI_ID_PERMISSION = 41;
    private JSONArray lastConfirmedRows;
    private boolean pendingVisual;
    private Button loginAppearance;
    private LinearLayout tools;
    private TextView routerSubtitle, versionLabel, loginCredit;
    private String versionName;
    private Button refreshButton, logout;
    private android.view.autofill.AutofillManager autofill;
    private ConnectivityManager network;
    private Button updateNotice;
    private String newVersion;
    private long lastVersionCheck = -1;
    private final ConnectivityManager.NetworkCallback watch = new ConnectivityManager.NetworkCallback() {
        @Override public void onAvailable(Network n) { runOnUiThread(() -> networkChanged()); }
        @Override public void onCapabilitiesChanged(Network n, NetworkCapabilities caps) {
            runOnUiThread(() -> networkChanged());
        }
        @Override public void onLost(Network n) { runOnUiThread(() -> networkChanged()); }
    };

    private void networkChanged() {
        if (!ready || !active || exiting) return;
        if (wifi()) {
            if (waitingForWifi) refresh();
        } else if (!waitingForWifi) {
            waitForWifi();
        }
    }

    private void waitForWifi() {
        waitingForWifi = true;
        restorePendingVisual();
        clearPendingLogin();
        reviewRule = null;
        cancelRead();
        session.begin();
        status.setText(session.authenticated ? "Conferindo conexão…" : "Conectando…");
        renderScreen();
        // Ao desbloquear a tela o Android pode demorar para informar a rede padrão.
        int token = epoch;
        handler.postDelayed(() -> {
            if (epoch != token || !active || !waitingForWifi) return;
            if (wifi()) refresh();
            else {
                session.offline();
                status.setText(session.authenticated
                        ? "Sem Wi-Fi • mostrando o último estado" : "Conecte-se ao Wi-Fi de casa");
                renderScreen();
            }
        },1500);
    }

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
        TextView title = label("Controle dos Pais",21,INK,true);
        title.setPadding(dp(8),0,0,0);
        header.addView(title,weight());
        logout = action("Sair",false);
        logout.setOnClickListener(v -> signOut());
        header.addView(logout);
        root.addView(header);
        routerSubtitle = label("ZTE F670L  •  Wi-Fi de casa",13,TEAL,false);
        routerSubtitle.setPadding(dp(43),dp(2),0,dp(5));
        routerSubtitle.setVisibility(View.GONE);
        root.addView(routerSubtitle);
        tools = row();
        status = label("Preparando…",15,MUTED,false);
        status.setPadding(0,dp(8),dp(6),dp(8));
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        tools.addView(status,weight());
        refreshButton = action("Atualizar",true);
        refreshButton.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x336de9eb),
                neonShape(0xff102b37,0,16),null));
        refreshButton.setCompoundDrawablesWithIntrinsicBounds(drawable("reload_circle"),0,0,0);
        refreshButton.setCompoundDrawablePadding(dp(7));
        refreshButton.setOnClickListener(v -> refresh());
        tools.addView(refreshButton);
        tools.setPadding(0,dp(4),0,dp(12));
        root.addView(tools);
        updateNotice = action("Nova versão disponível",true);
        updateNotice.setVisibility(View.GONE);
        updateNotice.setOnClickListener(v -> {
            try {
                startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,
                        Uri.parse("https://controle-dos-pais.vercel.app/")));
            } catch (android.content.ActivityNotFoundException e) {
                Toast.makeText(this,"Abra controle-dos-pais.vercel.app no navegador.",Toast.LENGTH_LONG).show();
            }
        });
        root.addView(updateNotice);
        versionName = installedVersion();
        versionLabel = label("v"+versionName,12,MUTED,false);
        versionLabel.setGravity(Gravity.CENTER);
        versionLabel.setPadding(0,dp(6),0,dp(8));
        autofill = getSystemService(android.view.autofill.AutofillManager.class);
        rememberLogin = getPreferences(0).getBoolean("autofill",false);
        vault = new LoginVault(this);
        stage = new FrameLayout(this);
        root.addView(stage,new LinearLayout.LayoutParams(-1,0,1));
        loginOptions = row();
        loginOptions.setGravity(Gravity.CENTER);
        Button options = action("Opções de login",false);
        options.setOnClickListener(v -> showLoginOptions());
        loginOptions.addView(options);
        loginAppearance = action("Formulário original",false);
        loginAppearance.setOnClickListener(v -> {
            originalLogin = !originalLogin;
            paintLogin();
        });
        loginOptions.addView(loginAppearance);
        loginOptions.setVisibility(View.GONE);
        root.addView(loginOptions);
        rememberAction = action("Entrar e salvar login",true);
        rememberAction.setVisibility(View.GONE);
        rememberAction.setOnClickListener(v -> saveEnteredLogin());
        root.addView(rememberAction);
        cards = new LinearLayout(this);
        cards.setOrientation(LinearLayout.VERTICAL);
        scroll = new ScrollView(this);
        scroll.addView(cards);
        stage.addView(scroll);
        loginCredit = label("© Desenvolvido por Edson Meira",12,MUTED,false);
        loginCredit.setGravity(Gravity.CENTER);
        loginCredit.setPadding(0,dp(4),0,0);
        loginCredit.setVisibility(View.GONE);
        root.addView(loginCredit);
        root.addView(versionLabel);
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
    private void showLoginOptions() {
        if (session.screen != Session.Screen.LOGIN) return;
        new android.app.AlertDialog.Builder(this)
            .setTitle("Opções de login")
            .setMultiChoiceItems(new String[]{"Usar preenchimento do Android"},
                    new boolean[]{rememberLogin},(dialog,which,enabled)-> {
                        rememberLogin=enabled;
                        getPreferences(0).edit().putBoolean("autofill",enabled).apply();
                        configureAutofill();
                        if (!enabled && autofill!=null) autofill.cancel();
                        if (enabled && (autofill==null || !autofill.isEnabled()))
                            Toast.makeText(this,"Ative um gerenciador local no preenchimento do Android.",Toast.LENGTH_LONG).show();
                    })
            .setPositiveButton("Fechar",null)
            .setNeutralButton("Esquecer login",(dialog,which)->{
                rememberLogin=false;
                getPreferences(0).edit().putBoolean("autofill",false).apply();
                if (autofill!=null) autofill.cancel();
                vault.clear();
                clearPendingLogin();
                Toast.makeText(this,"Remova também a entrada no seu gerenciador de senhas.",Toast.LENGTH_LONG).show();
                signOut();
            }).show();
    }

    private String currentWifiId() {
        if (!wifi() || checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) return null;
        try {
            android.net.wifi.WifiManager manager = (android.net.wifi.WifiManager)
                getApplicationContext().getSystemService(WIFI_SERVICE);
            android.net.wifi.WifiInfo info = manager == null ? null : manager.getConnectionInfo();
            return info == null ? null : LoginVault.networkId(info.getSSID(),info.getBSSID());
        } catch (RuntimeException e) { return null; }
    }

    private void saveEnteredLogin() {
        if (!active || web==null || session.screen!=Session.Screen.LOGIN || !wifi()) return;
        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            new android.app.AlertDialog.Builder(this).setTitle("Lembrar login neste Wi-Fi")
                .setMessage("A senha fica criptografada neste celular. O Android exige permissão de localização precisa para reconhecer a rede Wi-Fi autorizada e evitar preencher a senha em outra rede. Nenhuma localização é enviada.")
                .setPositiveButton("Continuar",(d,w)->requestPermissions(new String[]{
                    android.Manifest.permission.ACCESS_COARSE_LOCATION,
                    android.Manifest.permission.ACCESS_FINE_LOCATION},WIFI_ID_PERMISSION))
                .setNegativeButton("Cancelar",null).show();
            return;
        }
        String networkId = currentWifiId();
        if (networkId==null) {
            Toast.makeText(this,"Não foi possível identificar este Wi-Fi. Confira a localização e a rede de casa.",Toast.LENGTH_LONG).show();
            return;
        }
        final int token=epoch;
        web.evaluateJavascript(reader+"(0,null,null,0,{mode:'capture'})",raw->{
            if (epoch!=token || !active || web==null || session.screen!=Session.Screen.LOGIN
                    || !networkId.equals(currentWifiId())) return;
            try {
                JSONObject captured=new JSONObject(raw);
                if (!"login_capturado".equals(captured.optString("tipo"))) {
                    Toast.makeText(this,"Preencha o usuário e a senha no formulário original.",Toast.LENGTH_LONG).show();
                    return;
                }
                pendingLogin=new JSONObject().put("usuario",captured.getString("usuario")).put("senha",captured.getString("senha"));
                pendingNetwork=networkId;
                pendingLoginAt=SystemClock.elapsedRealtime();
                autoTried=true;
                submitLogin(pendingLogin, networkId, false);
            } catch (JSONException | NullPointerException ignored) {
                clearPendingLogin();
            }
        });
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] result) {
        super.onRequestPermissionsResult(code,permissions,result);
        if (code==WIFI_ID_PERMISSION && currentWifiId()!=null)
            Toast.makeText(this,"Toque novamente em Entrar e salvar login.",Toast.LENGTH_LONG).show();
    }
    private void submitLogin(JSONObject credentials,String networkId,boolean auto) {
        if (web==null || !active || !networkId.equals(currentWifiId())
                || session.screen!=Session.Screen.LOGIN) return;
        int token=epoch;
        try {
            JSONObject request=new JSONObject().put("mode","submit").put("auto",auto)
                .put("usuario",credentials.getString("usuario")).put("senha",credentials.getString("senha"));
            web.evaluateJavascript(reader+"(0,null,null,0,"+request+")",raw->{
                if (epoch!=token || !active || web==null) return;
                try {
                    String type=new JSONObject(raw).optString("tipo");
                    if (!"login_enviado".equals(type) && !auto) {
                        clearPendingLogin();
                        Toast.makeText(this,"Não foi possível usar o formulário. Confira os dados.",Toast.LENGTH_LONG).show();
                    }
                } catch (JSONException | NullPointerException ignored) {}
            });
        } catch (JSONException ignored) { clearPendingLogin(); }
    }
    private void trySavedLogin() {
        if (autoTried || pendingLogin!=null || !active || web==null || session.screen!=Session.Screen.LOGIN) return;
        String networkId=currentWifiId();
        if (networkId==null) return;
        JSONObject login=vault.load(networkId);
        if (login==null) return;
        autoTried=true; // one attempt per login challenge; failed credentials never loop
        status.setText("Entrando com o login salvo…");
        submitLogin(login,networkId,true);
    }
    private void clearPendingLogin() {
        pendingLogin=null;
        pendingNetwork=null;
        pendingLoginAt=0;
    }
    private void confirmSavedLogin() {
        if (pendingLogin!=null && pendingNetwork!=null &&
                pendingNetwork.equals(currentWifiId()) && SystemClock.elapsedRealtime()-pendingLoginAt<30_000L) {
            boolean saved=vault.save(pendingNetwork,pendingLogin);
            Toast.makeText(this,saved?"Login salvo neste Wi-Fi":"Não foi possível salvar o login.",Toast.LENGTH_LONG).show();
        }
        clearPendingLogin();
        autoTried=false;
    }

    private void paintLogin() {
        if (web==null || session.screen != Session.Screen.LOGIN) return;
        web.getSettings().setUseWideViewPort(originalLogin);
        web.getSettings().setLoadWithOverviewMode(originalLogin);
        loginAppearance.setText(originalLogin ? "Visual do app" : "Formulário original");
        final int token=epoch;
        web.evaluateJavascript(reader+"(0,null,null,"+(originalLogin?-1:1)+")",raw->{
            if (epoch!=token || web==null || session.screen!=Session.Screen.LOGIN) return;
            try {
                if (!originalLogin && !new JSONObject(raw).optBoolean("tema")) {
                    web.getSettings().setUseWideViewPort(true);
                    web.getSettings().setLoadWithOverviewMode(true);
                    loginAppearance.setVisibility(View.GONE);
                } else loginAppearance.setVisibility(View.VISIBLE);
            } catch (JSONException | NullPointerException ignored) {
                web.getSettings().setUseWideViewPort(true);
                web.getSettings().setLoadWithOverviewMode(true);
            }
        });
    }

    private void configureAutofill() {
        if (web == null) return;
        web.setImportantForAutofill(rememberLogin && session.screen == Session.Screen.LOGIN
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
        rememberAction.setVisibility(form ? View.VISIBLE : View.GONE);
        routerSubtitle.setText(session.expired ? "Sessão encerrada pelo roteador • entre novamente" : "ZTE F670L  •  Wi-Fi de casa");
        routerSubtitle.setVisibility(form ? View.VISIBLE : View.GONE);
        loginCredit.setVisibility(form ? View.VISIBLE : View.GONE);
        versionLabel.setVisibility(versionName.isEmpty() ? View.GONE : View.VISIBLE);
        tools.setVisibility(form ? View.GONE : View.VISIBLE);
        logout.setVisibility(form ? View.GONE : View.VISIBLE);
        refreshButton.setVisibility(session.showRefresh() ? View.VISIBLE : View.GONE);
        logout.setEnabled(!exiting);
        scroll.setVisibility(session.showSnapshot() ? View.VISIBLE : View.GONE);
        boolean current = active && session.screen == Session.Screen.CARDS && wifi();
        scroll.setAlpha(current ? 1f : 0.65f);
        updateSwitches(cards,current);
        renderUpdate();
        if (!session.secure()) getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }
    private void updateSwitches(View view, boolean current) {
        if (view instanceof Switch) view.setEnabled(current && Boolean.TRUE.equals(view.getTag()));
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup)view;
            for (int i=0;i<group.getChildCount();i++) updateSwitches(group.getChildAt(i),current);
        }
    }

    private String installedVersion() {
        try { return getPackageManager().getPackageInfo(getPackageName(),0).versionName; }
        catch (android.content.pm.PackageManager.NameNotFoundException e) { return ""; }
    }

    private void renderUpdate() {
        boolean visible = active && newVersion != null && session.screen != Session.Screen.LOGIN;
        if (visible) updateNotice.setText("Atualização "+newVersion+" disponível");
        updateNotice.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private void checkForUpdate() {
        long now = SystemClock.elapsedRealtime();
        if (lastVersionCheck>=0 && now-lastVersionCheck<15*60_000L) return;
        lastVersionCheck = now;
        String installed = installedVersion();
        new Thread(() -> {
            String version = UpdateNotice.check(installed);
            runOnUiThread(() -> {
                if (isDestroyed() || isFinishing()) return;
                newVersion = version;
                renderUpdate();
            });
        },"checagem-versao").start();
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
            if (web != null && wifi() && session.resumeForm()) {
                // Mantém a própria tela do ZTE enquanto o usuário consulta o gerenciador.
                retryDocument = false;
                renderScreen();
                poll(epoch);
            } else {
                refresh();
                returningWithSession = session.authenticated;
            }
            checkForUpdate();
        }
    }
    @Override protected void onPause() {
        active = false;
        restorePendingVisual();
        clearPendingLogin();
        reviewRule = null;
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
        restorePendingVisual();
        clearPendingLogin();
        autoTried=true;
        lastConfirmedRows=null;
        reviewRule = null;
        session.exit();
        cards.removeAllViews();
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
        restorePendingVisual();
        clearPendingLogin();
        reviewRule = null;
        cancelRead();
        session.error();
        renderScreen();
        status.setText(session.authenticated ? message+" Último estado exibido." : message);
    }
    private static boolean allowed(Uri url) {
        return url != null && "http".equals(url.getScheme())
            && "192.168.1.1".equals(url.getEncodedAuthority()) && url.toString().startsWith(HOME);
    }

    private void refresh() {
        if (!ready || !active || exiting) return;
        returningWithSession = false;
        documentRetried = false;
        verifyAfterNavigation = false;
        startRead();
    }

    private void startRead() {
        cancelRead();
        readRetries = 0;
        progressAt = SystemClock.elapsedRealtime();
        session.begin();
        renderScreen();
        if (!wifi()) {
            waitForWifi();
            return;
        }
        waitingForWifi = false;
        status.setText(reviewRule == null ? (session.authenticated ? "Atualizando regras…" : "Carregando regras…") :
                sent ? "Confirmando alteração…" : "Conferindo regra…");
        deadline = SystemClock.elapsedRealtime()+30000;
        if (web == null || retryDocument) {
            if (web == null) createPanel();
            retryDocument = false;
            int token = epoch;
            web.loadUrl(HOME);
            // Aguarda o callback da navegação antes de consultar o DOM antigo.
            handler.postDelayed(() -> poll(token),450);
            return;
        }
        if (session.freshRead) step = -3;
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
                if (v == web && r.isForMainFrame() && active && !exiting) {
                    if (!wifi()) {
                        retryDocument = true;
                        if (!waitingForWifi) waitForWifi();
                        return;
                    }
                    if (!retryReadDocument()) {
                        retryDocument = true;
                        fail("Painel indisponível. Confira o Wi-Fi e atualize.");
                    }
                }
            }
            @Override public void onReceivedHttpError(WebView v, WebResourceRequest r, WebResourceResponse res) {
                if (v != web || !r.isForMainFrame() || !active || exiting || waitingForWifi) return;
                retryDocument = true;
                int code = res.getStatusCode();
                fail(code==401 || code==403 ? "Acesso recusado. Atualize para consultar o painel." :
                    "O painel não respondeu corretamente. Atualize.");
            }
            @Override public void onPageStarted(WebView v, String url, android.graphics.Bitmap icon) {
                if (v != web || !active || exiting || waitingForWifi) return;
                retryDocument = false;
                if (!allowed(Uri.parse(url))) {
                    v.stopLoading();
                    fail("Navegação bloqueada.");
                    return;
                }
                if (reviewRule != null && sent) verifyAfterNavigation = true;
                reviewRule = null; // Referências não atravessam documentos.
                cancelRead();
                session.begin();
                renderScreen();
                progressAt = SystemClock.elapsedRealtime();
                deadline = SystemClock.elapsedRealtime()+30000;
                status.setText(verifyAfterNavigation ? "Consultando o novo estado…" : "Carregando painel…");
                poll(epoch);
            }
        });
    }

    private boolean retryReadDocument() {
        if (documentRetried || reviewRule != null || !active || exiting || !wifi()
                || session.screen == Session.Screen.LOGIN) return false;
        documentRetried = true;
        retryDocument = true;
        int token = ++epoch;
        handler.removeCallbacksAndMessages(null);
        handler.postDelayed(() -> {
            if (epoch==token && active && !exiting && retryDocument) startRead();
        },300);
        return true;
    }

    // Reabrir a lista é sempre leitura. Nunca voltar à etapa de envio.
    private boolean readAgain(int token) {
        if (token!=epoch || readRetries >= (reviewRule!=null && sent ? 5 : 2) || !wifi() || !active) return false;
        readRetries++;
        step = -3;
        samples = 0;
        previous = null;
        progressAt = SystemClock.elapsedRealtime();
        handler.postDelayed(() -> poll(token),(reviewRule!=null && sent ? 650L : 120L)*readRetries);
        return true;
    }

    private void poll(int token) {
        if (token != epoch || !active || web == null) return;
        if (!wifi()) { waitForWifi(); return; }
        if (session.screen != Session.Screen.LOGIN && SystemClock.elapsedRealtime()>deadline) {
            if (reviewRule != null) recoverToggle();
            else if (!retryReadDocument()) fail("Leitura incompleta. Confira a conexão e tente novamente.");
            return;
        }
        if (web.getProgress() < 100 && session.screen != Session.Screen.LOGIN) {
            handler.postDelayed(() -> poll(token),100);
            return;
        }
        String ref = reviewRule==null ? "null" : JSONObject.quote(reviewRule.optString("ref"));
        web.evaluateJavascript(reader+"("+step+",null,"+ref+")", raw -> {
            if (token != epoch || !active || web == null) return;
            if (!wifi()) { waitForWifi(); return; }
            try {
                JSONObject result = new JSONObject(raw);
                String type = result.getString("tipo");
                boolean login = "login".equals(type);
                if (pendingLogin!=null) {
                    long waited=SystemClock.elapsedRealtime()-pendingLoginAt;
                    // A remaining login form means the attempted authentication has not
                    // succeeded. Drop the candidate rather than saving a rejected password.
                    if (waited>=30_000L || (login && waited>=8_000L)) clearPendingLogin();
                }
                if (session.screen != Session.Screen.LOGIN && session.form(login,web.getProgress()==100)) {
                    cards.removeAllViews();
                    lastConfirmedRows=null;
                    pendingVisual=false;
                    returningWithSession = false;
                    if (reviewRule != null && sent) verifyAfterNavigation = true;
                    reviewRule = null;
                    retryDocument = false;
                    step = 0;
                    status.setText(session.expired ? "O roteador solicitou novo login." : "Entrar no painel do roteador");
                    renderScreen();
                    paintLogin();
                    trySavedLogin();
                } else if (!login && session.screen == Session.Screen.LOGIN) {
                    web.getSettings().setUseWideViewPort(true);
                    web.getSettings().setLoadWithOverviewMode(true);
                    session.begin();
                    renderScreen();
                    progressAt = SystemClock.elapsedRealtime();
                    deadline = SystemClock.elapsedRealtime()+30000;
                    status.setText("Consultando regras…");
                }
                if ("passo".equals(type)) {
                    step = result.getInt("numero");
                    progressAt = SystemClock.elapsedRealtime();
                }
                if ("aguarde".equals(type) && session.screen != Session.Screen.LOGIN) {
                    long stalled = SystemClock.elapsedRealtime()-progressAt;
                    if (stalled > (step<0 ? ROUTE_TIMEOUT : 3500L) && readAgain(token)) return;
                    if (stalled > (returningWithSession ? RETURN_TIMEOUT : 3500L) &&
                            retryReadDocument()) return;
                }
                if ("lista".equals(type) || "ambiguo".equals(type)) {
                    samples = raw.equals(previous) ? samples+1 : 1;
                    previous = raw;
                    boolean empty = "lista".equals(type) && result.getJSONArray("regras").length()==0;
                    if (samples >= (empty ? 12 : 3)) {
                        if (Session.retryRead(empty,reviewRule!=null,sent,false,readRetries)
                                && readAgain(token)) return;
                        if ("ambiguo".equals(type)) fail("Identificação ambígua. Tente atualizar.");
                        else {
                            JSONArray rows = result.getJSONArray("regras");
                            if (reviewRule == null) {
                                show(rows);
                                if (verifyAfterNavigation) {
                                    verifyAfterNavigation = false;
                                    Toast.makeText(this,"Lista atualizada. Confira o estado da regra.",Toast.LENGTH_LONG).show();
                                }
                            } else checkOperation(rows,token);
                        }
                        return;
                    }
                } else { samples=0; previous=null; }
            } catch (JSONException | NullPointerException ignored) {
                session.form(false,false);
                samples=0;
                previous=null;
            }
            handler.postDelayed(() -> poll(token),session.screen==Session.Screen.LOGIN ? 300 : 120);
        });
    }

    private boolean onRuleToggle(JSONObject rule, boolean desired, Switch control) {
        if (!active || exiting || reviewRule != null || web == null || !wifi()
                || session.screen != Session.Screen.CARDS || rule.optBoolean("duplicada")
                || rule.optString("ref").isEmpty() || !"internet".equals(rule.optString("tipo"))
                || !(desired ? "desligado" : "ligado").equals(rule.optString("estado"))) return false;
        reviewRule = rule;
        sent = false;
        pendingVisual=true;
        styleSwitch(control,desired,false);
        control.setContentDescription("Alteração pendente de confirmação pelo roteador");
        refresh();
        return true;
    }

    private void checkOperation(JSONArray rows, int token) throws JSONException {
        JSONObject target = null;
        for (int i=0;i<rows.length();i++) {
            JSONObject candidate = rows.getJSONObject(i);
            if (reviewRule.getString("ref").equals(candidate.optString("ref"))) {
                if (target != null) { fail("Regra ambígua. Atualize."); return; }
                target = candidate;
            }
        }
        String before = reviewRule.getString("estado");
        String after = "ligado".equals(before) ? "desligado" : "ligado";
        if (step==3 && Session.retryRead(false,true,sent,
                target==null || before.equals(target.optString("estado")),readRetries)
                && readAgain(token)) return;
        if (!wifi()) {
            waitForWifi();
            return;
        }
        if (step!=3 || target==null ||
                !(sent ? after : before).equals(target.optString("estado"))) {
            reviewRule = null;
            show(rows);
            Toast.makeText(this,"Alteração não confirmada. Lista atualizada.",Toast.LENGTH_LONG).show();
            return;
        }
        if (sent) {
            reviewRule = null;
            show(rows);
            Toast.makeText(this,"Gravado",Toast.LENGTH_SHORT).show();
            return;
        }
        status.setText("Conferindo a regra…");
        handler.postDelayed(() -> {
            if (epoch==token) recoverToggle();
        },12000);
        runOnce(token,"abrir");
    }

    // A escrita não faz parte do ciclo de consulta. Cada callback pertence a
    // uma operação, cancelada ao pausar, navegar, sair ou perder a rede.
    private void runOnce(int token, String phase) {
        boolean apply = phase.equals("aplicar");
        if (epoch!=token || reviewRule==null || !active || exiting || web==null || sent) return;
        if (!wifi() || web.getProgress()!=100) {
            recoverToggle();
            return;
        }
        JSONObject request = new JSONObject();
        try {
            request.put("ref",reviewRule.getString("ref"));
            request.put("esperado",reviewRule.getString("estado"));
            request.put("fase",phase);
        } catch (JSONException e) { fail("Regra indisponível."); return; }
        if (apply) {
            sent = true;
            status.setText("Aguardando confirmação…");
        }
        web.evaluateJavascript(reader+"(0,"+request+")", raw -> {
            if (epoch!=token || !active || web==null || reviewRule==null) return;
            String result;
            try { result = new JSONObject(raw).optString("tipo"); }
            catch (JSONException | NullPointerException e) { result = ""; }
            if ("pronto".equals(phase)) {
                if ("aguarde".equals(result)) {
                    handler.postDelayed(() -> runOnce(token,"pronto"),80);
                    return;
                }
                if ("pronto".equals(result)) {
                    runOnce(token,"aplicar");
                    return;
                }
            }
            if (!(apply ? "enviado" : "aberto").equals(result)) {
                recoverToggle();
                return;
            }
            if (!apply) handler.postDelayed(() -> runOnce(token,"pronto"),80);
            else handler.postDelayed(() -> {
                if (epoch==token && active && reviewRule!=null && sent) refresh();
            },350);
        });
    }

    private void recoverToggle() {
        reviewRule = null;
        refresh(); // Só consulta: a operação anterior nunca é reenviada.
        verifyAfterNavigation = true;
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
        icon.setColorFilter(0xffb8d9e8);
        icon.setBackground(neonShape(0xff223143,0,14));
        icon.setPadding(dp(9),dp(9),dp(9),dp(9));
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return icon;
    }

    private void styleSwitch(Switch control, boolean on, boolean enabled) {
        int color = enabled ? (on ? 0xffff647d : 0xff36efb6) : 0xff7c8d97;
        int fill = !enabled ? 0xff19252b : on ? 0xff3a1527 : 0xff10332c;
        GradientDrawable track = neonShape(fill,color,18);
        track.setSize(dp(72),dp(36));
        GradientDrawable knob = neonShape(color,0,14);
        knob.setSize(dp(28),dp(28));
        GradientDrawable padding = neonShape(0,0,0);
        padding.setSize(dp(36),dp(36));
        android.graphics.drawable.LayerDrawable thumb = new android.graphics.drawable.LayerDrawable(
                new android.graphics.drawable.Drawable[]{padding,knob,
                    getDrawable(drawable(on ? "lock_closed" : "lock_open"))});
        thumb.setLayerInset(1,dp(4),dp(4),dp(4),dp(4));
        thumb.setLayerInset(2,dp(9),dp(9),dp(9),dp(9));
        control.setShowText(false);
        control.setSplitTrack(false);
        control.setSwitchMinWidth(dp(72));
        control.setThumbDrawable(thumb);
        control.setTrackDrawable(track);
        control.setThumbTintList(null);
        control.setTrackTintList(null);
        control.setPadding(0,0,0,0);
        control.setEnabled(enabled);
    }
    private Switch neonSwitch(boolean on, boolean enabled, String description) {
        Switch control=new Switch(this);
        styleSwitch(control,on,enabled);
        control.setChecked(on);
        control.setContentDescription(description);
        return control;
    }
    private void restorePendingVisual() {
        if (!pendingVisual) return;
        pendingVisual=false;
        if (lastConfirmedRows!=null) {
            try { renderRows(lastConfirmedRows); }
            catch (JSONException ignored) { cards.removeAllViews(); }
        }
    }

    private void show(JSONArray rows) throws JSONException {
        cancelRead();
        retryDocument = false;
        returningWithSession = false;
        pendingVisual=false;
        lastConfirmedRows=rows;
        renderRows(rows);
        session.cards();
        confirmSavedLogin();
        renderScreen();
    }

    private void renderRows(JSONArray rows) throws JSONException {
        cards.removeAllViews();
        int count = rows.length();
        boolean allBlocks = true;
        scroll.scrollTo(0,0);
        int cardHeight = count <= 5 ? 84 : 74;
        boolean hasReadOnly = false;
        for (int i=0;i<count;i++) {
            JSONObject rule = rows.getJSONObject(i);
            String rawName = rule.getString("nome"), name = Session.displayName(rawName);
            String kind = rule.getString("tipo"), state = rule.getString("estado");
            boolean block = "internet".equals(kind), sites = "sites".equals(kind);
            boolean on = "ligado".equals(state), off = "desligado".equals(state);
            boolean duplicate = rule.getBoolean("duplicada");
            boolean enabled = block && !rule.optString("ref").isEmpty() && !duplicate && (on || off) && name.equals(rawName);
            allBlocks &= block;
            hasReadOnly |= !enabled;
            LinearLayout line = row();
            line.setMinimumHeight(dp(cardHeight));
            line.setBackground(neonShape(PANEL,0,20));
            line.setPadding(dp(14),dp(6),dp(14),dp(6));
            line.addView(deviceIcon(name),dp(42),dp(42));
            TextView title = label(name,17,INK,true);
            title.setMaxLines(2);
            title.setEllipsize(android.text.TextUtils.TruncateAt.END);
            title.setPadding(dp(12),0,dp(10),0);
            line.addView(title,weight());
            String hint = (block ? "Regra de bloqueio" : sites ? "Filtro de sites" : "Regra")
                    + " de " + name + ": " + (on ? "ligado" : off ? "desligado" : "estado incerto");
            if (duplicate) hint += ", nome repetido";
            if (!enabled) hint += ", somente leitura";
            else hint += on ? ", desativar" : ", ativar";
            Switch control = neonSwitch(on,enabled,hint);
            control.setTag(enabled);
            if (enabled) {
                control.setOnCheckedChangeListener((button,desired) -> {
                    if (desired == on) return;
                    // Keep the requested position while disabled and awaiting
                    // an authoritative reread; revert only on rejected/failed action.
                    if (!onRuleToggle(rule,desired,control)) button.setChecked(on);
                });
            }
            if (on || off) line.addView(control,new LinearLayout.LayoutParams(-2,dp(56)));
            else {
                TextView unknown = label("?",22,MUTED,true);
                unknown.setGravity(Gravity.CENTER);
                unknown.setContentDescription(hint);
                line.addView(unknown,dp(72),dp(56));
            }
            LinearLayout.LayoutParams spacing = new LinearLayout.LayoutParams(-1,-2);
            spacing.bottomMargin = dp(10);
            cards.addView(line,spacing);
        }
        status.setText(count == 0 ? "Nenhuma regra cadastrada" :
                count + (count == 1 ? " regra" : " regras") + (allBlocks ? " de bloqueio" : ""));
        if (count > 0) {
            TextView note = label("O bloqueio segue os horários do roteador." +
                    (hasReadOnly ? "\nControles cinza são apenas para leitura." : ""),13,MUTED,false);
            note.setCompoundDrawablesWithIntrinsicBounds(drawable("clock_outline"),0,0,0);
            note.setCompoundDrawablePadding(dp(9));
            note.setPadding(dp(6),dp(4),dp(4),dp(6));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1,-2);
            cards.addView(note,params);
        }
    }
}
