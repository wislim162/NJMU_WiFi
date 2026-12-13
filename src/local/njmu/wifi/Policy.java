package local.njmu.wifi;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.net.URI;
import java.util.regex.*;

final class Policy {
 static final String PROBE="http://www.msftconnecttest.com/redirect";
 static final String PORTAL="https://wlan.njmu.edu.cn/guest/wifi_login.php";
 static String refresh(String html){
  Matcher m=Pattern.compile("(?i)<meta\\b[^>]{0,2048}?\\bcontent\\s*=\\s*['\"]?\\s*[\\d.]+\\s*;\\s*(?:url\\s*=\\s*)?['\"]?([^'\"\\s>]+)").matcher(html);
  return m.find()?m.group(1).replace("&amp;","&"):"";
 }
 static String next(String base,String hint){
  try{
   if(hint==null||hint.isEmpty()||hint.contains("\\")||hint.length()>4096)return null;
   URI from=new URI(base);
   URI dest=hint.startsWith("?")?new URI(base.split("\\?",2)[0]+hint):from.resolve(hint);
   if(dest.getRawUserInfo()!=null||dest.getRawFragment()!=null||dest.getPort()!=-1)return null;
   String url=dest.toASCIIString();
   if(url.equals(base))return null;
   if(url.equals(PORTAL)||url.startsWith(PORTAL+"?"))return url;
   if(base.startsWith(PROBE)&&url.startsWith(PROBE+"?"))return url;
  }catch(Exception ignored){}
  return null;
 }
 static boolean hours(long now){
  Calendar c=Calendar.getInstance(TimeZone.getTimeZone("Asia/Shanghai"));
  c.setTimeInMillis(now);return c.get(Calendar.HOUR_OF_DAY)>=5;
 }
 static boolean match(String s){return "NJMU_WLAN".equals(s)||"\"NJMU_WLAN\"".equals(s);}
 static byte[] body(String u,String p,Provider provider)throws Exception{
  String name=provider.loginName(u);
  return ("username="+URLEncoder.encode(name,"UTF-8")+"&password="+URLEncoder.encode(p,"UTF-8")).getBytes(StandardCharsets.UTF_8);
 }
 static boolean web(int i,int status,String data){
  return i==0?status==200&&data.trim().equals("Microsoft Connect Test"):status==204&&data.isEmpty();
 }
}
