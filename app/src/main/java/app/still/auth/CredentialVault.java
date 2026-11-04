package app.still.auth;

import android.content.*;
import android.security.keystore.*;
import android.util.Base64;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import org.json.*;

/** All OAuth tokens are encrypted with a non-exportable Android Keystore key. */
public final class CredentialVault {
    private final String alias;
    private final SharedPreferences preferences;
    public CredentialVault(Context context) { this(context,"protected_chatgpt","still_chatgpt_credentials_v1"); }
    public CredentialVault(Context context,String store,String alias) { preferences=context.getSharedPreferences(store,Context.MODE_PRIVATE); this.alias=alias; }
    private SecretKey key() throws Exception {
        KeyStore store=KeyStore.getInstance("AndroidKeyStore"); store.load(null);
        if(store.containsAlias(alias)) return (SecretKey)store.getKey(alias,null);
        KeyGenerator generator=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build()); return generator.generateKey();
    }
    public synchronized JSONObject read() {
        String text=preferences.getString("vault",""); if(text.isEmpty()) return new JSONObject();
        try { JSONObject envelope=new JSONObject(text); Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding"); cipher.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(envelope.getString("iv"),Base64.NO_WRAP))); cipher.updateAAD(alias.getBytes(java.nio.charset.StandardCharsets.UTF_8)); return new JSONObject(new String(cipher.doFinal(Base64.decode(envelope.getString("data"),Base64.NO_WRAP)),java.nio.charset.StandardCharsets.UTF_8)); }
        catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("CredentialVault","catch_1",e); throw new IllegalStateException("Protected sign-in data could not be opened. Reconnect this installation."); }
    }
    public synchronized void write(JSONObject data) {
        try {
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding"); cipher.init(Cipher.ENCRYPT_MODE,key()); cipher.updateAAD(alias.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            JSONObject envelope=new JSONObject().put("iv",Base64.encodeToString(cipher.getIV(),Base64.NO_WRAP)).put("data",Base64.encodeToString(cipher.doFinal(data.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)),Base64.NO_WRAP));
            if(!preferences.edit().putString("vault",envelope.toString()).commit()) throw new IllegalStateException("Credential storage failed");
        } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("CredentialVault","catch_2",e); throw new IllegalStateException("Could not protect the sign-in credentials."); }
    }
}
