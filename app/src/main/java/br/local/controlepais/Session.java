package br.local.controlepais;

final class Session {
    enum Screen { LOADING, LOGIN, CARDS, ERROR, OFFLINE, PAUSED, EXIT }
    Screen screen = Screen.LOADING;
    boolean authenticated, expired, freshRead;
    private int forms;

    void begin() {
        forms = 0;
        screen = Screen.LOADING;
        freshRead |= authenticated;
    }
    void pause() {
        forms = 0;
        screen = Screen.PAUSED;
    }
    void error() {
        forms = 0;
        screen = Screen.ERROR;
    }
    boolean form(boolean visible, boolean complete) {
        if (!visible || !complete) {
            forms = 0;
            return false;
        }
        if (++forms < 3) return false;
        if (authenticated) expired = true;
        authenticated = freshRead = false;
        screen = Screen.LOGIN;
        return true;
    }
    void cards() {
        authenticated = true;
        expired = freshRead = false;
        forms = 0;
        screen = Screen.CARDS;
    }
    void exit() {
        authenticated = freshRead = expired = false;
        screen = Screen.EXIT;
    }
    void offline() { screen = Screen.OFFLINE; }
    boolean showSnapshot() {
        return authenticated && (screen==Screen.CARDS || screen==Screen.LOADING ||
                screen==Screen.OFFLINE || screen==Screen.ERROR);
    }
    boolean showRefresh() { return screen == Screen.ERROR; }
    boolean secure() { return screen != Screen.CARDS; }
    static boolean retryRead(boolean empty, boolean pending, boolean sent,
                             boolean oldState, int attempts) {
        if (attempts >= 2) return false;
        if (empty) return pending || attempts == 0;
        return pending && sent && oldState;
    }
    static String actionText(String kind, String state) {
        boolean enabled = "ligado".equals(state);
        if (!enabled && !"desligado".equals(state)) return "Ação indisponível";
        if ("internet".equals(kind)) return enabled ? "Liberar acesso" : "Bloquear acesso";
        if ("sites".equals(kind)) return enabled ? "Desativar filtro" : "Ativar filtro";
        return "Ação indisponível";
    }
    static String displayName(String name) {
        if (name.matches("(?s).*(?:[0-9]{1,3}\\.){3}[0-9]{1,3}.*") ||
            name.matches("(?is).*(?:[0-9a-f]{2}[:-]){5}[0-9a-f]{2}.*") ||
            name.matches("(?is).*(?:[a-f0-9]{12}|:.*:|cookie|senha|token|password|sessionid|://|=).*"))
            return "Nome oculto por privacidade";
        return name;
    }
}
