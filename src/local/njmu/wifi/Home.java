package local.njmu.wifi;
import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.text.*;
import android.view.*;
import android.widget.*;
import android.provider.Settings;
import android.location.LocationManager;
import android.Manifest;
import android.net.*;
import android.net.wifi.*;
import java.net.*;
import javax.net.ssl.HttpsURLConnection;
import java.util.concurrent.*;
import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

public final class Home extends Activity {
 static final int INK=0xff153638, DIM=0xff48676a, GREEN=0xff006962, WHITE=0xffffffff, LIGHT=0xffe1f4ed;
 LinearLayout root;
 EditText user,pass;
 TextView headline,last;
 Button connect,settings,save,clear,wlan,providerButton;
 Provider provider;
 LinearLayout form;
 volatile boolean closed;
 Thread job;

 int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(int col,int rad){GradientDrawable d=new GradientDrawable();d.setColor(col);d.setCornerRadius(dp(rad));return d;}
 <T extends View>T put(LinearLayout p,T v,int margin){
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(margin);p.addView(v,lp);return v;
 }
 LinearLayout card(int col){
  LinearLayout p=put(root,new LinearLayout(this),16);p.setOrientation(LinearLayout.VERTICAL);p.setPadding(dp(19),dp(18),dp(19),dp(18));p.setBackground(bg(col,22));return p;
 }
 TextView text(LinearLayout p,String s,int size,int color,boolean bold,int margin){
  TextView v=put(p,new TextView(this),margin);v.setText(s);v.setTextColor(color);v.setTextSize(size);
  v.setLineSpacing(dp(2),1);if(bold)v.setTypeface(Typeface.DEFAULT_BOLD);return v;
 }
 Button button(LinearLayout p,String s,int col,int fg,View.OnClickListener action){
  Button b=put(p,new Button(this),10);b.setText(s);b.setTextSize(16);b.setTextColor(fg);
  b.setBackground(bg(col,15));b.setMinHeight(dp(51));b.setStateListAnimator(null);b.setOnClickListener(action);return b;
 }
 EditText input(LinearLayout p,String hint,boolean secret){
  EditText v=put(p,new EditText(this),10);v.setSingleLine(true);v.setHint(hint);v.setTextSize(16);
  v.setInputType(InputType.TYPE_CLASS_TEXT|(secret?InputType.TYPE_TEXT_VARIATION_PASSWORD:InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS));
  v.setTextColor(INK);v.setHintTextColor(0xff627c7f);v.setBackground(bg(0xfff2f6f6,12));
  v.setPadding(dp(13),dp(13),dp(13),dp(13));v.setSaveEnabled(false);v.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);return v;
 }
 static final String AUTH="https://captiveportal-login.njmu.edu.cn/auth/index.html/u";
 static final String[] CHECK={"https://www.msftconnecttest.com/connecttest.txt","https://cp.cloudflare.com/generate_204"};

 ConnectivityManager cm;WifiManager wifi;
 final ExecutorService probes=Executors.newFixedThreadPool(2);
 protected void onCreate(Bundle b){
  super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  cm=getSystemService(ConnectivityManager.class);
  wifi=(WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE);
  ScrollView scroll=new ScrollView(this);root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
  root.setPadding(dp(20),dp(26),dp(20),dp(28));scroll.addView(root);setContentView(scroll);
  text(root,"南医随连",28,INK,true,0);
  text(root,"南京医科大学校园网  ·  非官方工具",14,DIM,false,4);
  provider=Provider.saved(Vault.prefs(this).getString("provider",""));
  LinearLayout top=card(GREEN);
  ImageView icon=put(top,new ImageView(this),9);icon.setImageResource(R.drawable.signal);
  icon.getLayoutParams().height=dp(46);icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
  text(top,"NJMU_WLAN",25,WHITE,true,9).setGravity(Gravity.CENTER);
  headline=text(top,"",15,0xffd5f6ea,false,6);headline.setGravity(Gravity.CENTER);headline.setMinHeight(dp(42));
  connect=button(top,"一键连接",WHITE,GREEN,v->connectNow());
  connect.setTextSize(20);connect.setMinHeight(dp(60));
  last=text(root,"",13,DIM,false,14);last.setGravity(Gravity.CENTER);
  providerButton=button(root,"",WHITE,INK,v->chooseProvider());
  settings=button(root,"管理账号",LIGHT,GREEN,v->{
   if(form.getVisibility()==View.VISIBLE){user.setText("");pass.setText("");form.setVisibility(View.GONE);}
   else form.setVisibility(View.VISIBLE);
   refresh();
  });
  form=card(WHITE);
  text(form,"校园网账号",18,INK,true,0);
  text(form,"只需填写学号，自动添加所选后缀。账号和密码加密保存在本机。",14,DIM,false,5);
  user=input(form,"学号或校园网账号",false);pass=input(form,"校园网密码",true);
  save=button(form,"保存账号",GREEN,WHITE,v->{
   String u=user.getText().toString().trim(),p=pass.getText().toString();
   try{u=provider.account(u);}catch(IllegalArgumentException e){toast(e.getMessage());return;}
   if(p.isEmpty()){toast("请输入校园网密码");return;}
   try{Vault.save(this,u,p);Vault.prefs(this).edit().remove("paused").remove("last").apply();
    user.setText("");pass.setText("");form.setVisibility(View.GONE);toast("已保存");refresh();}
   catch(Exception e){toast("保存失败，请检查系统密钥库");}
  });
  clear=button(form,"清除账号",0xfff7f3f2,0xff923c34,v->new AlertDialog.Builder(this)
   .setTitle("清除本机账号？").setMessage("将删除本机保存的账号、密码和检测记录。")
   .setNegativeButton("取消",null).setPositiveButton("清除",(dialog,i)->{
    try{Vault.clear(this);provider=Provider.MOBILE;user.setText("");pass.setText("");refresh();}
    catch(Exception e){toast("清除未完成，请在系统中清除应用数据");}
   }).show());
  wlan=button(root,"打开系统 WLAN 设置",WHITE,GREEN,v->startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS)));
  text(root,"先让手机连上 NJMU_WLAN，再点一键连接。仅在点击后检测和认证，不在后台监听。",14,DIM,false,16);
  text(root,"每天 00:00–05:00 暂停认证   ·   v1.2",12,DIM,false,8);
  if(Vault.saved(this))form.setVisibility(View.GONE);
  refresh();
 }
 void chooseProvider(){
  Provider[] all=Provider.values();
  String[] labels=new String[all.length];
  for(int i=0;i<all.length;i++)labels[i]=all[i].label+"   "+all[i].suffix;
  new AlertDialog.Builder(this).setTitle("选择运营商或校园网")
   .setSingleChoiceItems(labels,provider.ordinal(),(dialog,index)->{
    dialog.dismiss();
    if(job!=null||provider==all[index])return;
    provider=all[index];
    Vault.prefs(this).edit().putString("provider",provider.suffix).remove("last").apply();
    refresh();
    if(Vault.saved(this))headline.setText("下次认证将使用"+provider.label);
   }).setNegativeButton("取消",null).show();
 }
 void refresh(){
  providerButton.setText("运营商    "+provider.label+"   "+provider.suffix+"   ▾");
  providerButton.setContentDescription("当前运营商："+provider.label+"，点击切换");
  boolean has=Vault.saved(this);
  headline.setText(has?"账号已保存，点下方按钮认证":"请先保存校园网账号");
  connect.setEnabled(has);connect.setAlpha(has?1f:0.6f);
  settings.setVisibility(has?View.VISIBLE:View.GONE);
  settings.setText(form.getVisibility()==View.VISIBLE?"收起账号设置":"管理账号");
  save.setText(has?"更新账号":"保存账号");
  clear.setVisibility(has?View.VISIBLE:View.GONE);
  String s=Vault.prefs(this).getString("last","");
  last.setText("上次检测  "+s);last.setVisibility(s.isEmpty()?View.GONE:View.VISIBLE);
 }
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 void busy(boolean b){
  for(View v:new View[]{connect,settings,wlan,save,clear,providerButton})v.setEnabled(!b);
  connect.setText(b?"连接中…":"一键连接");
 }
 void connectNow(){
  if(job!=null||!Vault.saved(this))return;
  if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
   requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION},10);return;
  }
  if(Build.VERSION.SDK_INT>=28&&!getSystemService(LocationManager.class).isLocationEnabled()){
   new AlertDialog.Builder(this).setMessage("识别校园网名称需要开启系统定位。开启后请再次点击连接。")
    .setNegativeButton("取消",null).setPositiveButton("打开定位设置",(d,i)->startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))).show();return;
  }
  busy(true);headline.setText("正在检查校园 Wi-Fi…");
  job=new Thread(()->{
   String result;
   try{result=check(find());}
   catch(SecurityException e){result="请允许精确位置并打开定位";}
   catch(Exception e){result="网络暂不可用，请稍后再试";}
   final String msg=result;
   runOnUiThread(()->{
    if(closed)return;
    job=null;busy(false);headline.setText(msg);
    String time=new java.text.SimpleDateFormat("MM-dd HH:mm:ss",Locale.CHINA).format(new Date());
    Vault.prefs(this).edit().putString("last",time+"  "+msg).apply();
    last.setText("本次检测  "+time);last.setVisibility(View.VISIBLE);
   });
  });job.start();
 }
 public void onRequestPermissionsResult(int r,String[] names,int[] grants){
  super.onRequestPermissionsResult(r,names,grants);
  if(r==10&&checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==0)connectNow();
  else toast("需要精确位置权限来识别校园网名称");
 }
 protected void onStop(){super.onStop();if(job!=null)job.interrupt();}
 protected void onDestroy(){closed=true;if(job!=null)job.interrupt();probes.shutdownNow();super.onDestroy();}
 boolean transport(NetworkCapabilities c){
  return c!=null&&c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)&&!c.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
    &&c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
 }
 Network find(){
  Network found=null;
  for(Network n:cm.getAllNetworks())if(transport(cm.getNetworkCapabilities(n))){
   if(found!=null)return null;
   found=n;
  }
  return found;
 }
 String ssid(){WifiInfo info=wifi.getConnectionInfo();return info==null?null:info.getSSID();}
 boolean current(Network n){return !closed&&!Thread.currentThread().isInterrupted()&&n.equals(find())&&Policy.match(ssid());}
 static class Reply {int code;String data,location;}
 Reply request(Network n,String url,byte[] data)throws Exception{
  HttpURLConnection h=(HttpURLConnection)n.openConnection(new URL(url),java.net.Proxy.NO_PROXY);
  try{
   h.setConnectTimeout(data==null?3000:6500);h.setReadTimeout(data==null?3000:6500);
   h.setInstanceFollowRedirects(false);h.setUseCaches(false);
   if(data!=null){
    if(!AUTH.equals(url)||!(h instanceof HttpsURLConnection))throw new IOException();
    h.setRequestMethod("POST");h.setDoOutput(true);h.setFixedLengthStreamingMode(data.length);
    h.setRequestProperty("Content-Type","application/x-www-form-urlencoded");
    h.setRequestProperty("Origin","https://wlan.njmu.edu.cn");
    h.setRequestProperty("Referer","https://wlan.njmu.edu.cn/");
    if(!current(n)||!Policy.hours(System.currentTimeMillis()))throw new IOException();
    try(OutputStream out=h.getOutputStream()){out.write(data);}
   }
   Reply r=new Reply();r.code=h.getResponseCode();r.data="";r.location=h.getHeaderField("Location");
   if(r.code==200){
    try(InputStream in=h.getInputStream();ByteArrayOutputStream buf=new ByteArrayOutputStream()){
     byte[] b=new byte[2048];int cnt;
     while(buf.size()<65536&&(cnt=in.read(b))!=-1)buf.write(b,0,cnt);
     r.data=new String(buf.toByteArray(),StandardCharsets.UTF_8);
    }
   }
   return r;
  }finally{h.disconnect();}
 }
 boolean portalPage(Network n){
  try{
   String url=Policy.PROBE;
   for(int step=0;step<5&&url!=null&&current(n);step++){
    Reply r=request(n,url,null);
    if(r.code==200&&url.startsWith(Policy.PORTAL)&&r.data.contains("password"))return true;
    url=Policy.next(url,r.code==200?Policy.refresh(r.data):r.code>=300&&r.code<400?r.location:null);
   }
  }catch(Exception ignored){}
  return false;
 }
 boolean online(Network n)throws Exception{
  ExecutorCompletionService<Boolean> cs=new ExecutorCompletionService<>(probes);
  List<Future<Boolean>> jobs=new ArrayList<>();
  for(int j=0;j<2;j++){final int i=j;
   jobs.add(cs.submit(()->{try{Reply r=request(n,CHECK[i],null);return Policy.web(i,r.code,r.data);}catch(Exception e){return false;}}));
  }
  long end=SystemClock.elapsedRealtime()+3500;
  try{for(int j=0;j<2;j++){
   Future<Boolean> f=cs.poll(Math.max(0,end-SystemClock.elapsedRealtime()),TimeUnit.MILLISECONDS);
   if(f==null)break;if(f.get())return true;
  }}finally{for(Future<Boolean> f:jobs)f.cancel(true);}
  return false;
 }
 String check(Network n)throws Exception{
  if(n==null)return "请先在 WLAN 设置连接 NJMU_WLAN";
  String s=ssid();
  if(s==null||s.contains("unknown ssid"))return "无法读取 Wi-Fi 名称，请打开定位";
  if(!Policy.match(s))return "请先切换到 NJMU_WLAN";
  if(!Policy.hours(System.currentTimeMillis()))return "00:00 至 05:00 暂停认证";
  if(online(n))return "校园 Wi-Fi 已联网";
  if(!current(n))return "网络变化，已取消";
  NetworkCapabilities c=cm.getNetworkCapabilities(n);
  if(c==null||c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))return "系统显示已联网，探测未通过";
  boolean portal=c.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL);
  if(!portal)portal=portalPage(n);
  if(!portal)return "未确认认证页，本次未提交";
  if(!Vault.saved(this))return "请先保存账号";
  SharedPreferences prefs=Vault.prefs(this);
  long now=System.currentTimeMillis(),elapsed=now-prefs.getLong("attempt",0);
  if(elapsed>=0&&elapsed<90000)return "刚提交过，请等 "+((90999-elapsed)/1000)+" 秒再试";

  String[] pair;
  try{pair=Vault.read(this);}catch(Exception e){return "无法解密，请清除并重新保存账号";}
  if(!current(n)||!Policy.hours(now)||!Vault.saved(this))return "状态变化，已取消";
  if(!prefs.edit().putLong("attempt",now).commit())return "无法保存状态，已取消";
  runOnUiThread(()->{if(!closed)headline.setText("正在认证…");});
  boolean welcome=false;
  try{Reply r=request(n,AUTH,Policy.body(pair[0],pair[1],provider));welcome=r.code==200&&r.data.contains("logout_new.php");}
  catch(IOException ignored){}
  for(int delay:new int[]{500,1200,2500}){
   Thread.sleep(delay); if(!current(n))return "Wi-Fi 已变化，请手动检查";
   if(online(n)){return "认证成功，校园 Wi-Fi 可上网";}
  }
  return welcome?"认证页已响应，外网尚未确认":"认证未确认，请检查账号、运营商和网络";
 }
}
