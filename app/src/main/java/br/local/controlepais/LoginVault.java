package br.local.controlepais;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.MessageDigest;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import org.json.JSONObject;

/** Explicitly saved credentials, encrypted by a device-bound Android Keystore key.
 * The Wi-Fi identity is authenticated as associated data; no plaintext credential,
 * SSID or BSSID is persisted, backed up, logged or sent to another service. */
final class LoginVault {
    private static final String KEY = "controlepais.login.v1";
    private final SharedPreferences prefs;

    LoginVault(Context context) {
        prefs = context.getSharedPreferences("router_login_v1", Context.MODE_PRIVATE);
    }
    static String networkId(String ssid, String bssid) {
        if (ssid == null || bssid == null || ssid.isEmpty() ||
                "<unknown ssid>".equalsIgnoreCase(ssid) ||
                !bssid.matches("(?i)[0-9a-f]{2}(:[0-9a-f]{2}){5}") ||
                "02:00:00:00:00:00".equals(bssid) || "00:00:00:00:00:00".equals(bssid)) return null;
        try {
            return Base64.encodeToString(MessageDigest.getInstance("SHA-256").digest(
                (ssid + "\n" + bssid.toLowerCase(java.util.Locale.ROOT)).getBytes(StandardCharsets.UTF_8)),
                Base64.NO_WRAP | Base64.URL_SAFE);
        } catch (Exception e) { return null; }
    }
    private SecretKey key(boolean create) throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(KEY)) return (SecretKey)ks.getKey(KEY,null);
        if (!create) return null;
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(KEY, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).setRandomizedEncryptionRequired(true).build());
        return generator.generateKey();
    }
    boolean save(String network, JSONObject login) {
        if (network == null || login == null) return false;
        try {
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE,key(true));
            cipher.updateAAD(network.getBytes(StandardCharsets.UTF_8));
            byte[] encrypted=cipher.doFinal(login.toString().getBytes(StandardCharsets.UTF_8));
            return prefs.edit().putString(network,Base64.encodeToString(cipher.getIV(),Base64.NO_WRAP)+"."+
                Base64.encodeToString(encrypted,Base64.NO_WRAP)).commit();
        } catch (Exception e) { return false; }
    }
    JSONObject load(String network) {
        if (network == null) return null;
        try {
            String stored=prefs.getString(network,null);
            if (stored==null) return null;
            String[] parts=stored.split("\\.",2);
            SecretKey secret=key(false);
            if (parts.length!=2 || secret==null) return null;
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE,secret,new GCMParameterSpec(128,Base64.decode(parts[0],Base64.NO_WRAP)));
            cipher.updateAAD(network.getBytes(StandardCharsets.UTF_8));
            return new JSONObject(new String(cipher.doFinal(Base64.decode(parts[1],Base64.NO_WRAP)),StandardCharsets.UTF_8));
        } catch (Exception e) { return null; }
    }
    void clear() {
        prefs.edit().clear().commit();
        try {
            KeyStore ks=KeyStore.getInstance("AndroidKeyStore");
            ks.load(null);
            ks.deleteEntry(KEY);
        } catch (Exception ignored) {}
    }
}
