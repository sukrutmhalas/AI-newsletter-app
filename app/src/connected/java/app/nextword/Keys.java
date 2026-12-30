package app.nextword;

import android.content.*;
import android.security.keystore.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.Base64;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

/** The GitHub keys, encrypted with a key that never leaves this phone's Android Keystore. keys.xml is also left out of phone-to-phone transfers. */
final class Keys {
    static final String NEWS = "news", PROGRESS = "progress";
    private static final String ALIAS = "github-keys";

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("keys", Context.MODE_PRIVATE); }

    /** The key, or "" when there is none or it can't be opened on this phone. */
    static synchronized String get(Context c, String slot) {
        String s = prefs(c).getString(slot, "");
        if (s.isEmpty()) return "";
        try {
            byte[] b = Base64.getDecoder().decode(s);
            Cipher x = Cipher.getInstance("AES/GCM/NoPadding");
            x.init(Cipher.DECRYPT_MODE, secret(), new GCMParameterSpec(128, b, 0, 12));
            x.updateAAD(slot.getBytes(StandardCharsets.UTF_8));
            return new String(x.doFinal(b, 12, b.length - 12), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | java.io.IOException | RuntimeException e) { return ""; }
    }

    static synchronized void put(Context c, String slot, String key) throws GeneralSecurityException, java.io.IOException {
        Cipher x = Cipher.getInstance("AES/GCM/NoPadding");
        x.init(Cipher.ENCRYPT_MODE, secret());
        x.updateAAD(slot.getBytes(StandardCharsets.UTF_8));
        byte[] iv = x.getIV(), b = x.doFinal(key.getBytes(StandardCharsets.UTF_8)), all = new byte[12 + b.length];
        System.arraycopy(iv, 0, all, 0, 12); System.arraycopy(b, 0, all, 12, b.length);
        prefs(c).edit().putString(slot, Base64.getEncoder().encodeToString(all)).putBoolean("lost:" + slot, false).commit();
    }

    /** True once GitHub has turned the key down: it expired, was deleted or no longer reaches its repository. */
    static boolean lost(Context c, String slot) { return prefs(c).getBoolean("lost:" + slot, false); }
    static void lost(Context c, String slot, boolean is) { if (lost(c, slot) != is) prefs(c).edit().putBoolean("lost:" + slot, is).commit(); }

    private static SecretKey secret() throws GeneralSecurityException, java.io.IOException {
        KeyStore k = KeyStore.getInstance("AndroidKeyStore");
        k.load(null);
        if (k.getKey(ALIAS, null) instanceof SecretKey s) return s;
        KeyGenerator g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build());
        return g.generateKey();
    }

    private Keys() {}
}
