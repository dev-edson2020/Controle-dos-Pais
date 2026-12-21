package br.local.controlepais;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.net.ssl.HttpsURLConnection;

final class UpdateNotice {
    private static final String REPO = "dev-edson2020/Controle-dos-Pais";
    private static final String API = "https://api.github.com/repos/"+REPO+"/releases?per_page=30";
    private static final String PREFIX = "https://github.com/"+REPO+"/releases/download/";
    private static final Pattern VERSION = Pattern.compile("([0-9]{1,6})\\.([0-9]{1,6})\\.([0-9]{1,6})(?:-leitura)?");
    private static final Pattern APK = Pattern.compile("Controle-dos-Pais-[A-Za-z0-9.-]+\\.apk");

    private static long number(String version) {
        if (version == null) return -1;
        Matcher m = VERSION.matcher(version);
        if (!m.matches()) return -1;
        return Long.parseLong(m.group(1))*1_000_000_000_000L
                + Long.parseLong(m.group(2))*1_000_000L + Long.parseLong(m.group(3));
    }

    static String newer(JSONArray releases, String installed) {
        long best = number(installed);
        if (best < 0) return null;
        String latest = null;
        for (int i=0;i<releases.length();i++) {
            JSONObject release = releases.optJSONObject(i);
            if (release==null || release.optBoolean("draft",true)) continue;
            String tag = release.optString("tag_name");
            if (!tag.startsWith("v")) continue;
            long candidate = number(tag.substring(1));
            if (candidate<=best) continue;
            JSONArray files = release.optJSONArray("assets");
            if (files==null) continue;
            for (int a=0;a<files.length();a++) {
                JSONObject file = files.optJSONObject(a);
                if (file==null || !"uploaded".equals(file.optString("state"))) continue;
                String name = file.optString("name");
                if (!APK.matcher(name).matches() ||
                        !(PREFIX+tag+"/"+name).equals(file.optString("browser_download_url"))) continue;
                best = candidate;
                latest = tag.substring(1);
                break;
            }
        }
        return latest;
    }

    static String check(String installed) {
        HttpsURLConnection connection = null;
        try {
            // Cliente separado: nenhuma URL, credencial ou dado da WebView é usado.
            connection = (HttpsURLConnection)new URL(API).openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(4000);
            connection.setReadTimeout(4000);
            connection.setRequestProperty("Accept","application/vnd.github+json");
            if (connection.getResponseCode()!=200) return null;
            long deadline = System.nanoTime()+8_000_000_000L;
            try (InputStream stream = connection.getInputStream();
                 ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[4096];
                int n;
                while ((n=stream.read(buffer))!=-1) {
                    if (out.size()+n>512_000 || System.nanoTime()>deadline) return null;
                    out.write(buffer,0,n);
                }
                return newer(new JSONArray(new String(out.toByteArray(),StandardCharsets.UTF_8)),installed);
            }
        } catch (Exception ignored) {
            return null;
        } finally {
            if (connection!=null) connection.disconnect();
        }
    }
}
