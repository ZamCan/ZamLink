package org.zamcan.zamlink;

import android.Manifest;
import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.hardware.*;
import android.media.projection.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.security.keystore.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.webkit.*;
import java.io.*;
import java.security.*;
import java.util.*;
import javax.net.ssl.SSLContext;
import javax.security.auth.x500.X500Principal;

public final class Home extends Activity implements Platform,SensorEventListener {
    static volatile Link current;
    static final String BASE="https://zamlink.invalid/";
    private Link link;
    private WebView web;
    private Hid hid;
    private SensorManager sensors;
    private Sensor sensor;
    private boolean listening,foreground;
    private volatile boolean wantMotion;
    private long last,projectionSession,projectionEpoch;
    private ValueCallback<Uri[]> upload;
    private byte[] download;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final BroadcastReceiver lock=new BroadcastReceiver(){
        public void onReceive(Context c,Intent i){if(Intent.ACTION_SCREEN_OFF.equals(i.getAction()))link.stop("Screen locked.");}
    };
    public String name(){return Lan.label(Build.MODEL);}
    public String kind(){return "android";}
    public String inputMode(){return "keyboard";}
    public String info(){return sensor==null?"Motion unavailable. Touch controls still work.":"";}
    public SSLContext serverContext()throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        String alias="ZamLinkTLS";
        if(!ks.containsAlias(alias)){
            KeyPairGenerator g=KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC,"AndroidKeyStore");
            g.initialize(new KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_SIGN|KeyProperties.PURPOSE_VERIFY)
                .setCertificateSubject(new X500Principal("CN=ZamLink"))
                // Conscrypt may pass an already digested TLS transcript to Android Keystore.
                .setDigests(KeyProperties.DIGEST_NONE,KeyProperties.DIGEST_SHA256,KeyProperties.DIGEST_SHA384,KeyProperties.DIGEST_SHA512)
                .setAlgorithmParameterSpec(new java.security.spec.ECGenParameterSpec("secp256r1")).build());
            g.generateKeyPair();
        }
        return Secure.server(ks,null);
    }
    protected void onCreate(Bundle saved){
        super.onCreate(saved);
        getWindow().setStatusBarColor(Color.rgb(16,23,34));getWindow().setNavigationBarColor(Color.rgb(16,23,34));
        sensors=getSystemService(SensorManager.class);
        for(int t:new int[]{Sensor.TYPE_GAME_ROTATION_VECTOR,Sensor.TYPE_GRAVITY,Sensor.TYPE_ACCELEROMETER}){
            sensor=sensors.getDefaultSensor(t);if(sensor!=null)break;
        }
        if(current!=null)current.shutdown();
        link=new Link(this);current=link;hid=new Hid(this,link);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(lock,new IntentFilter(Intent.ACTION_SCREEN_OFF),RECEIVER_NOT_EXPORTED);
        else registerReceiver(lock,new IntentFilter(Intent.ACTION_SCREEN_OFF));
        web=new WebView(this);web.setBackgroundColor(Color.rgb(16,23,34));
        WebSettings cfg=web.getSettings();cfg.setJavaScriptEnabled(true);cfg.setDomStorageEnabled(true);
        cfg.setAllowFileAccess(false);cfg.setAllowContentAccess(false);cfg.setBlockNetworkLoads(true);
        cfg.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        web.setWebViewClient(new WebViewClient(){
            public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request){return true;}
            public WebResourceResponse shouldInterceptRequest(WebView view,WebResourceRequest req){
                String url=req.getUrl().toString();
                if(url.startsWith(BASE)){
                    String asset=url.substring(BASE.length());
                    if(asset.matches("index\\.html|ui\\.js|skin\\.css|mark\\.svg"))try{
                        String mime=asset.endsWith(".html")?"text/html":asset.endsWith(".js")?"text/javascript":asset.endsWith(".svg")?"image/svg+xml":"text/css";
                        return new WebResourceResponse(mime,"UTF-8",getAssets().open(asset));
                    }catch(IOException ignored){}
                }
                return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0]));
            }
            public boolean onRenderProcessGone(WebView v,RenderProcessGoneDetail d){
                // Revoke input immediately. The failed renderer must never inherit a session on retry.
                link.shutdown();
                wantMotion=false;updateMotion();
                if(v.getParent() instanceof ViewGroup)((ViewGroup)v.getParent()).removeView(v);
                v.destroy();web=null;
                if(!isFinishing())new AlertDialog.Builder(Home.this)
                    .setTitle("ZamLink stopped the session")
                    .setMessage("Android WebView closed. Try opening ZamLink again. If this repeats, update Android System WebView and restart the phone.")
                    .setCancelable(false)
                    .setPositiveButton("Reopen",(dialog,which)->recreate())
                    .setNegativeButton("Close",(dialog,which)->finish()).show();
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient(){
            public boolean onShowFileChooser(WebView view,ValueCallback<Uri[]> cb,FileChooserParams params){
                if(upload!=null)upload.onReceiveValue(null);upload=cb;
                startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),10);return true;
            }
        });
        web.addJavascriptInterface(new Bridge(),"ZamNative");
        web.setOnApplyWindowInsetsListener((v,in)->{
            v.setPadding(in.getSystemWindowInsetLeft(),in.getSystemWindowInsetTop(),in.getSystemWindowInsetRight(),in.getSystemWindowInsetBottom());
            return in.consumeSystemWindowInsets();
        });
        setContentView(web);web.loadUrl(BASE+"index.html");
    }
    public final class Bridge {
        @JavascriptInterface public String call(String op,String value){
            if(op==null||value==null||value.length()>11500000||current!=link)return "";
            if(op.equals("keyboardSettings")){handler.post(()->startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));return "";}
            if(op.equals("keyboardPick")){handler.post(()->getSystemService(InputMethodManager.class).showInputMethodPicker());return "";}
            if(op.equals("haptic")){handler.post(()->{if(web!=null)web.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);});return "";}
            if(op.equals("quit")){handler.post(()->finish());return "";}
            return link.command(op,value);
        }
    }
    public String extra(String op,String arg){
        switch(op){
            case "btList":return hid.devices();
            case "btPair":handler.post(()->hid.pair());break;
            case "bt":handler.post(()->hid.start(arg));break;
            case "btStop":handler.post(()->hid.close());break;
            case "motion":wantMotion=arg.equals("1");handler.post(this::updateMotion);return sensor==null?"no":"ok";
            case "save":
                download=link.inbound();
                handler.post(()->startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("application/octet-stream").putExtra(Intent.EXTRA_TITLE,arg),11));break;
            case "copy":getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("ZamLink",arg));return "ok";
        }
        return "";
    }
    public void changed(){
        handler.post(()->{
            if(current!=link)return;
            if(link.live()){
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                if(!link.bluetooth()){
                    try{startForegroundService(new Intent(this,SessionService.class));}
                    catch(RuntimeException e){link.stop("Reopen ZamLink to start the session.");}
                    if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED &&
                        !getPreferences(0).getBoolean("asked",false)){
                        getPreferences(0).edit().putBoolean("asked",true).apply();
                        requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},44);
                    }
                }
            }else{
                download=null;
                getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                stopService(new Intent(this,SessionService.class));
            }
        });
    }
    public void input(String value){
        if(link.bluetooth()){hid.input(value);return;}
        long version=link.generation(),epoch=link.epoch();
        handler.post(()->{
            if(current!=link||!link.receiving()||version!=link.generation()||epoch!=link.epoch())return;
            if(LinkedKeyboard.active!=null)LinkedKeyboard.active.deliver(value);
        });
    }
    public void release(){if(hid!=null)hid.release();}
    public void capture(boolean enabled){
        handler.post(()->{
            if(!enabled){SessionService.endProjection();return;}
            if(!link.sharing())return;
            if(!foreground){link.stopSharing();return;}
            projectionSession=link.generation();projectionEpoch=link.epoch();
            startActivityForResult(getSystemService(MediaProjectionManager.class).createScreenCaptureIntent(),12);
        });
    }
    protected void onActivityResult(int id,int result,Intent data){
        super.onActivityResult(id,result,data);
        if(id==10&&upload!=null){
            Uri u=result==RESULT_OK&&data!=null?data.getData():null;
            upload.onReceiveValue(u!=null&&"content".equals(u.getScheme())?new Uri[]{u}:null);upload=null;
        }
        if(id==11){
            byte[] buf=download;download=null;
            if(buf!=null&&result==RESULT_OK&&data!=null&&data.getData()!=null){
                Link.work(()->{
                    try(OutputStream stream=getContentResolver().openOutputStream(data.getData())){
                        stream.write(buf);link.notice("File saved.");
                    }catch(Exception e){link.notice("Could not save file.");}
                });
            }
        }
        if(id==12&&link.sharing()&&link.generation()==projectionSession&&link.epoch()==projectionEpoch){
            if(result!=RESULT_OK||data==null){link.stopSharing();return;}
            try{startForegroundService(new Intent(this,SessionService.class).putExtra("consent",data)
                .putExtra("session",projectionSession).putExtra("epoch",projectionEpoch));}
            catch(RuntimeException e){link.stopSharing();}
        }
    }
    private void updateMotion(){
        boolean run=foreground && wantMotion && sensor!=null;
        if(listening==run)return;
        if(run)listening=sensors.registerListener(this,sensor,SensorManager.SENSOR_DELAY_GAME);
        else{sensors.unregisterListener(this);listening=false;}
    }
    public void onAccuracyChanged(Sensor s,int accuracy){}
    public void onSensorChanged(SensorEvent e){
        if(web==null || e.timestamp-last<16000000 || !listening)return;last=e.timestamp;
        float x=e.values[0],y=e.values[1],z=e.values[2];
        if(e.sensor.getType()==Sensor.TYPE_GAME_ROTATION_VECTOR){
            float[] m=new float[9];SensorManager.getRotationMatrixFromVector(m,e.values);x=m[6];y=m[7];z=m[8];
        }
        float a=x,b=y;
        switch(getWindowManager().getDefaultDisplay().getRotation()){
            case Surface.ROTATION_90:a=-y;b=x;break;
            case Surface.ROTATION_180:a=-x;b=-y;break;
            case Surface.ROTATION_270:a=y;b=-x;break;
        }
        double roll=Math.toDegrees(Math.atan2(a,Math.max(.01,Math.hypot(b,z))));
        double pitch=Math.toDegrees(Math.atan2(z,Math.max(.01,Math.hypot(a,b))));
        web.evaluateJavascript("window.tilt&&window.tilt("+roll+","+pitch+")",null);
    }
    protected void onResume(){super.onResume();foreground=true;updateMotion();}
    protected void onPause(){foreground=false;updateMotion();link.pauseInput();super.onPause();}
    protected void onStop(){super.onStop();if(link.bluetooth())link.stop("Keep Bluetooth controls in the foreground.");}
    public void onBackPressed(){if(web==null){finish();return;}web.evaluateJavascript("window.backHome&&window.backHome()",null);}
    protected void onDestroy(){
        unregisterReceiver(lock);sensors.unregisterListener(this);link.shutdown();hid.close();
        if(current==link){current=null;stopService(new Intent(this,SessionService.class));}
        if(web!=null){web.removeJavascriptInterface("ZamNative");web.destroy();}super.onDestroy();
    }
}
