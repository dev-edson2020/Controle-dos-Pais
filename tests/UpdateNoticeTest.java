package br.local.controlepais;
import org.json.JSONArray;
import org.json.JSONObject;

public class UpdateNoticeTest {
    static String root = "https://github.com/dev-edson2020/Controle-dos-Pais/releases/download/";
    static JSONObject release(String tag, boolean draft, String state, String host) {
        String name = "Controle-dos-Pais-"+tag+"-teste.apk";
        return new JSONObject().put("draft",draft).put("prerelease",true).put("tag_name",tag)
                .put("assets",new JSONArray().put(new JSONObject().put("state",state)
                        .put("name",name).put("browser_download_url",host+tag+"/"+name)));
    }
    static void check(boolean condition) {
        if (!condition) throw new AssertionError();
    }
    public static void main(String[] args) {
        JSONArray releases = new JSONArray().put(release("v0.4.9",false,"uploaded",root))
                .put(release("v0.4.10",false,"uploaded",root))
                .put(release("v9.0.0",true,"uploaded",root))
                .put(release("v8.0.0",false,"new",root))
                .put(release("v7.0.0",false,"uploaded","https://example.invalid/"))
                .put(new JSONObject().put("tag_name","v6.0.0").put("draft",false));
        check("0.4.10".equals(UpdateNotice.newer(releases,"0.4.8")));
        check(UpdateNotice.newer(releases,"0.4.10")==null);
        check(UpdateNotice.newer(releases,"0.5.0")==null);
        check(UpdateNotice.newer(releases,"")==null);
        check(UpdateNotice.newer(new JSONArray(),"0.4.8")==null);
        System.out.println("OK: cinco casos do aviso de versão");
    }
}
