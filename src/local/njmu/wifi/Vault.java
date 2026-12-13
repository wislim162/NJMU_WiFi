package local.njmu.wifi;
import android.content.*;
import android.security.keystore.*;
import android.util.Base64;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.io.*;

final class Vault {
 static final String KEY="campus-v1";
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("wifi",0);}
 static boolean saved(Context c){return prefs(c).contains("data");}
 static KeyStore store() throws Exception {
  KeyStore k=KeyStore.getInstance("AndroidKeyStore"); k.load(null);return k;
 }
 static synchronized void save(Context c,String user,String pwd)throws Exception{
  KeyStore k=store();
  if(!k.containsAlias(KEY)){
   KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
   g.init(new KeyGenParameterSpec.Builder(KEY,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
    .setBlockModes("GCM").setEncryptionPaddings("NoPadding").setKeySize(256).build());
   g.generateKey();
  }
  ByteArrayOutputStream buf=new ByteArrayOutputStream();
  DataOutputStream d=new DataOutputStream(buf);d.writeUTF(user);d.writeUTF(pwd);d.close();
  Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
  cipher.init(Cipher.ENCRYPT_MODE,k.getKey(KEY,null));
  if(!prefs(c).edit().putString("iv",Base64.encodeToString(cipher.getIV(),2))
    .putString("data",Base64.encodeToString(cipher.doFinal(buf.toByteArray()),2)).commit())throw new IOException();
 }
 static synchronized String[] read(Context c)throws Exception{
  SharedPreferences p=prefs(c);
  Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
  cipher.init(Cipher.DECRYPT_MODE,store().getKey(KEY,null),new GCMParameterSpec(128,Base64.decode(p.getString("iv",""),2)));
  DataInputStream d=new DataInputStream(new ByteArrayInputStream(cipher.doFinal(Base64.decode(p.getString("data",""),2))));
  return new String[]{d.readUTF(),d.readUTF()};
 }
 static synchronized void clear(Context c)throws Exception{
  if(!prefs(c).edit().clear().commit())throw new IOException();
  store().deleteEntry(KEY);
 }
}
