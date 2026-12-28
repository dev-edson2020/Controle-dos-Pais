package br.local.controlepais;

public class SessionTest {
    static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
        System.out.println("OK " + label);
    }
    public static void main(String[] args) {
        Session s = new Session();
        check(Session.retryRead(true,false,false,false,0) &&
              !Session.retryRead(true,false,false,false,1), "lista vazia exige segunda consulta");
        check(Session.retryRead(false,true,true,true,0) &&
              Session.retryRead(false,true,true,true,1) &&
              Session.retryRead(false,true,true,true,2) &&
              Session.retryRead(false,true,true,true,4) &&
              !Session.retryRead(false,true,true,true,5), "releitura limitada se o painel ainda mostra o estado anterior");
        check(!Session.retryRead(false,true,false,true,0) &&
              !Session.retryRead(false,true,true,false,0), "sem repetição antes do envio ou após confirmação");
        check("Liberar acesso".equals(Session.actionText("internet","ligado")) &&
              "Bloquear acesso".equals(Session.actionText("internet","desligado")), "acoes de internet");
        check("Desativar filtro".equals(Session.actionText("sites","ligado")) &&
              "Ativar filtro".equals(Session.actionText("sites","desligado")), "acoes de filtro");
        check("Ação indisponível".equals(Session.actionText("desconhecido","ligado")) &&
              "Ação indisponível".equals(Session.actionText("internet","incerto")), "acao ambigua");
        s.begin();
        check(s.secure() && !s.freshRead, "primeira carga protegida");
        s.form(true,true);
        s.form(true,true);
        check(s.form(true,true) && !s.expired && s.secure(), "login inicial protegido");
        s.pause();
        check(s.secure() && s.resumeForm() && s.screen==Session.Screen.LOGIN,
              "retorno preserva formulário sem reiniciar autenticação");
        check(!s.resumeForm(),"retomar formulário consome a transição");
        s.cards();
        check(s.authenticated && !s.secure(), "cards liberados");
        s.begin();
        check(s.freshRead && s.authenticated && s.secure(), "atualizar preserva sessao");
        s.form(true,false);
        s.form(true,true);
        s.form(false,true);
        check(s.authenticated && !s.expired, "formulario transitorio nao expira");
        s.cards();
        s.pause();
        check(s.secure() && s.authenticated && !s.resumeForm(),"segundo plano não inventa login");
        s.begin();
        check(s.freshRead && s.authenticated,"retorno exige releitura");
        check(s.showSnapshot() && !s.showRefresh(), "reconsulta mostra lista sem botão manual");
        s.offline();
        check(s.secure() && s.showSnapshot() && !s.showRefresh(), "offline conserva lista em modo protegido");
        s.begin();
        check(s.showSnapshot() && !s.showRefresh(), "reconectou e consulta automaticamente");
        s.error();
        check(s.showSnapshot() && s.showRefresh(), "falha real mostra alternativa Atualizar");
        check(s.authenticated && !s.expired && s.secure(),"erro de rede sem logout");
        s.begin();
        s.form(true,true);
        s.form(true,true);
        check(s.form(true,true) && s.expired && s.secure() && !s.authenticated,"expiracao confirmada");
        check(s.form(true,true) && s.expired && !s.freshRead,"login continua sem recarga");
        check(!s.showSnapshot() && !s.showRefresh(),"login não revela a lista anterior");
        s.cards();
        check(!s.expired && !s.secure(),"nova autenticacao");
        s.exit();
        check(s.secure() && !s.authenticated,"sair protegido");
        check(Session.displayName("192.0.2.1").startsWith("Nome oculto") &&
              Session.displayName("02:00:00:00:00:01").startsWith("Nome oculto") &&
              Session.displayName("Aurora").equals("Aurora"),"privacidade dos nomes");
    }
}
