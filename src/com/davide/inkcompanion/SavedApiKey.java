package com.davide.inkcompanion;
import android.content.Context;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
public final class SavedApiKey {
 private SavedApiKey(){}
 public static String read(Context context)throws Exception{
  String saved=context.getSharedPreferences("settings",Context.MODE_PRIVATE).getString("secret","");
  if(saved.isEmpty())return "";
  String[] parts=saved.split(":");if(parts.length!=2)throw new IllegalStateException("Invalid saved key");
  KeyStore store=KeyStore.getInstance("AndroidKeyStore");store.load(null);
  SecretKey key=(SecretKey)store.getKey("ink-api",null);if(key==null)return "";
  Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
  cipher.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,Base64.decode(parts[0],Base64.NO_WRAP)));
  return new String(cipher.doFinal(Base64.decode(parts[1],Base64.NO_WRAP)),StandardCharsets.UTF_8);
 }
}
