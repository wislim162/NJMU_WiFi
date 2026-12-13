package local.njmu.wifi;
import java.time.Instant;
import java.nio.charset.StandardCharsets;

public final class PolicyTest {
 static int count;
 static void test(boolean ok){count++;if(!ok)throw new AssertionError("Test "+count);}
 static boolean hour(String s){return Policy.hours(Instant.parse("2026-12-13T"+s+"Z").toEpochMilli());}
 static String body(String a,String b)throws Exception{return new String(Policy.body(a,b,Provider.MOBILE),StandardCharsets.UTF_8);}
 public static void main(String[] args)throws Exception{
  test(!hour("16:00:00"));test(!hour("20:59:59"));test(hour("21:00:00"));test(hour("15:59:59"));
  test(Policy.match("NJMU_WLAN"));test(Policy.match("\"NJMU_WLAN\""));
  test(!Policy.match("NJMU_WLAN_2"));test(!Policy.match("<unknown ssid>"));test(!Policy.match(null));
  test(body(" 123 ","a&b=c+ %").equals("username=123%40cmcc&password=a%26b%3Dc%2B+%25"));
  test(body("123@cmcc","x").equals("username=123%40cmcc&password=x"));
  test(Policy.web(0,200,"Microsoft Connect Test\n"));test(!Policy.web(0,200,"login"));
  test(!Policy.web(0,302,"Microsoft Connect Test"));test(Policy.web(1,204,""));test(!Policy.web(1,200,""));
  String base=Policy.PROBE;
  String changed=Policy.refresh("<meta http-equiv='refresh' content='0; URL="+base+"?v=1&amp;x=2'>");
  test(changed.equals(base+"?v=1&x=2"));
  test(Policy.next(base,changed).equals(changed));
  String login=Policy.PORTAL+"?cmd=login&url=http%3A%2F%2Fwww.msftconnecttest.com";
  test(login.equals(Policy.next(changed,login)));
  test(Policy.next(login,"?_browser=1").equals(Policy.PORTAL+"?_browser=1"));
  test(Policy.next(login,base+"?x=1")==null);
  test(Policy.next(login,"https://wlan.njmu.edu.cn.example.com/guest/wifi_login.php")==null);
  test(Policy.next(base,"http://wlan.njmu.edu.cn/guest/wifi_login.php")==null);
  test(Policy.next(login,"https://user@wlan.njmu.edu.cn/guest/wifi_login.php")==null);
  test(Policy.next(login,login)==null);
  test(Policy.next(base,"https://wlan.njmu.edu.cn:1234/guest/wifi_login.php")==null);
  test(Policy.next(base,"javascript:alert(1)")==null);
  String[] suffixes={"cmcc","cucc","ctcc","internet"};
  for(Provider p:Provider.values()){
   String suffix=suffixes[p.ordinal()];
   test(Provider.saved("@"+suffix)==p);
   test(p.account(" demo@"+suffix.toUpperCase(java.util.Locale.ROOT)+" ").equals("demo"));
   test(p.loginName("demo@cmcc").equals("demo@"+suffix));
   test(p.loginName("demo").equals("demo@"+suffix));
   String form=new String(Policy.body("demo","a+b&c",p),StandardCharsets.UTF_8);
   test(form.equals("username=demo%40"+suffix+"&password=a%2Bb%26c"));
   for(String invalid:new String[]{"", " @"+suffix,"abc@bad","a b","demo@@"+suffix,p==Provider.MOBILE?"demo@ctcc":"demo@cmcc"}){
    try{p.account(invalid);test(false);}catch(IllegalArgumentException expected){test(true);}
   }
  }
  test(Provider.saved("")==Provider.MOBILE);
  System.out.println(count+" policy checks passed");
 }
}
