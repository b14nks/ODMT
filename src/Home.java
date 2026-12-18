package local.odmt.trips;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.net.Uri;
import android.os.*;
import android.webkit.*;
import android.view.*;
import android.widget.FrameLayout;
import android.widget.Toast;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.*;

public class Home extends TripAccess {
    private WebView web;
    private View privacyCover;
    private boolean hidePreview;
    // Overview can show a live activity even with saved task snapshots disabled.
    private void updateCover(){
        if(privacyCover!=null)privacyCover.setVisibility(hidePreview&&(!visible||!hasWindowFocus())?View.VISIBLE:View.GONE);
    }
    @Override public void onWindowFocusChanged(boolean focused){
        super.onWindowFocusChanged(focused);
        updateCover();
    }
    private final SharedPreferences.OnSharedPreferenceChangeListener themes=(prefs,key)->{
        if(KrnlThemeReceiver.LAST.equals(key)||KrnlLandscapeReceiver.LAST.equals(key))refreshKrnl();
    };
    private void refreshKrnl(){
        if(ready&&visible&&!isDestroyed())web.evaluateJavascript("refreshKrnlTheme()",null);
    }
    private void follow(Class<? extends BroadcastReceiver> receiver,boolean enabled){
        PackageManager pm=getPackageManager();
        ComponentName component=new ComponentName(this,receiver);
        int target=enabled?PackageManager.COMPONENT_ENABLED_STATE_ENABLED:PackageManager.COMPONENT_ENABLED_STATE_DEFAULT;
        if(pm.getComponentEnabledSetting(component)!=target)
            pm.setComponentEnabledSetting(component,target,PackageManager.DONT_KILL_APP);
    }
    private int left,top,right,bottom;
    private boolean darkTop,darkBottom;

    private void sendInsets(){
        if(ready)web.evaluateJavascript("setSafeArea("+left+","+top+","+right+","+bottom+")",null);
    }
    private void systemIcons(){
        Window w=getWindow();
        if(Build.VERSION.SDK_INT>=30){
            WindowInsetsController c=w.getInsetsController();
            int status=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS;
            int nav=WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            if(c!=null)c.setSystemBarsAppearance((darkTop?status:0)|(darkBottom?nav:0),status|nav);
        }else{
            int flags=View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    |View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
            if(darkTop)flags|=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if(darkBottom)flags|=View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            w.getDecorView().setSystemUiVisibility(flags);
        }
    }
    private void edgeLayout(){
        Window w=getWindow();
        if(Build.VERSION.SDK_INT>=30)w.setDecorFitsSystemWindows(false);
        if(Build.VERSION.SDK_INT>=29){
            w.setStatusBarContrastEnforced(false);
            w.setNavigationBarContrastEnforced(false);
        }
        if(Build.VERSION.SDK_INT>=28){
            WindowManager.LayoutParams attrs=w.getAttributes();
            attrs.layoutInDisplayCutoutMode=Build.VERSION.SDK_INT>=30?
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS:
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            w.setAttributes(attrs);
        }
        w.setStatusBarColor(android.graphics.Color.TRANSPARENT);
        w.setNavigationBarColor(android.graphics.Color.TRANSPARENT);
        systemIcons();
        FrameLayout frame=new FrameLayout(this);
        frame.addView(web,new FrameLayout.LayoutParams(-1,-1));
        FrameLayout cover=new FrameLayout(this);
        cover.setBackgroundColor(0xff090c0d);
        android.widget.ImageView logo=new android.widget.ImageView(this);
        logo.setImageResource(R.drawable.odmt);
        cover.addView(logo,new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER));
        privacyCover=cover;
        frame.addView(cover,new FrameLayout.LayoutParams(-1,-1));
        updateCover();
        // Draw the background through both bars. Only the HTML controls and
        // dialogs are inset. The keyboard still resizes the actual WebView.
        frame.setOnApplyWindowInsetsListener((v,in)->{
            int keyboard=0;
            if(Build.VERSION.SDK_INT>=30){
                android.graphics.Insets safe=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                left=safe.left;top=safe.top;right=safe.right;bottom=safe.bottom;
                keyboard=Math.max(0,in.getInsets(WindowInsets.Type.ime()).bottom-bottom);
            }else{
                left=in.getSystemWindowInsetLeft(); top=in.getSystemWindowInsetTop();
                right=in.getSystemWindowInsetRight(); bottom=in.getSystemWindowInsetBottom();
                if(Build.VERSION.SDK_INT>=28&&in.getDisplayCutout()!=null){
                    DisplayCutout cut=in.getDisplayCutout();
                    left=Math.max(left,cut.getSafeInsetLeft()); top=Math.max(top,cut.getSafeInsetTop());
                    right=Math.max(right,cut.getSafeInsetRight()); bottom=Math.max(bottom,cut.getSafeInsetBottom());
                }
            }
            v.setPadding(0,0,0,keyboard);
            sendInsets();
            return Build.VERSION.SDK_INT>=30?WindowInsets.CONSUMED:in.consumeSystemWindowInsets();
        });
        setContentView(frame);
        frame.requestApplyInsets();
    }
    private SharedPreferences drive,book;
    private byte[] export;
    private ValueCallback<Uri[]> picker;
    private boolean visible,ready,reviewRequested;
    private final Handler handler=new Handler(Looper.getMainLooper());
    @Override void message(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    private final Runnable update=new Runnable(){
        public void run(){
            handler.removeCallbacks(this);
            if(!visible||!ready)return;
            Drive d=Drive.current;
            String date=drive.getString("date","");
            String state=d!=null?"active":date.isEmpty()?"idle":"review";
            String hint=d!=null?d.status():drive.getBoolean("gap",false)?"GPS incomplete • Verify the distance":"Ready to log";
            double meters=d==null?drive.getLong("meters",0):d.distance();
            String timing=d==null?"":","+d.elapsedSeconds()+","+d.fixAge()+","+d.accuracyMeters();
            web.evaluateJavascript("gpsState("+JSONObject.quote(state)+","+JSONObject.quote(date)+","+meters+","+JSONObject.quote(hint)+timing+")",null);
            if(reviewRequested){
                reviewRequested=false;
                web.evaluateJavascript("if(tracking==='review'&&!document.querySelector('dialog[open]'))review()",null);
            }
            handler.postDelayed(this,1000);
        }
    };
    private static final String PRIVATE_RECENTS="privateRecents";
    private void applyPrivacy(boolean hide){
        hidePreview=hide;
        updateCover();
        if(Build.VERSION.SDK_INT>=33)setRecentsScreenshotEnabled(!hide);
        else if(hide)getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }
    public void onCreate(Bundle saved){
        super.onCreate(saved);
        reviewRequested=saved==null&&TripWidget.REVIEW.equals(getIntent().getAction());
        drive=getSharedPreferences("odmt_drive",MODE_PRIVATE);
        book=getSharedPreferences("odmt",MODE_PRIVATE);
        applyPrivacy(book.getBoolean(PRIVATE_RECENTS,false));
        follow(KrnlLandscapeReceiver.class,book.getBoolean(KrnlLandscapeReceiver.FOLLOW,false));
        follow(KrnlThemeReceiver.class,KrnlThemeReceiver.MODE.equals(book.getString("theme","device")));
        book.registerOnSharedPreferenceChangeListener(themes);
        web=new WebView(this);
        edgeLayout();
        WebSettings w=web.getSettings();
        w.setJavaScriptEnabled(true);
        w.setAllowFileAccess(false);
        w.setAllowContentAccess(false);
        w.setBlockNetworkLoads(true);
        w.setGeolocationEnabled(false);
        w.setCacheMode(WebSettings.LOAD_NO_CACHE);
        web.setWebViewClient(new WebViewClient(){
            public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}
            public void onPageFinished(WebView v,String url){ready=true;refreshKrnl();sendInsets();update.run();}
        });
        web.setWebChromeClient(new WebChromeClient(){
            public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> c,FileChooserParams p){
                if(picker!=null)picker.onReceiveValue(null);
                picker=c;
                try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),4);}
                catch(Exception e){picker=null;c.onReceiveValue(null);message("File picker unavailable.");}
                return true;
            }
        });
        web.addJavascriptInterface(new Bridge(),"Phone");
        web.loadUrl("file:///android_asset/index.html");
    }
    @Override public void onConfigurationChanged(android.content.res.Configuration config){
        super.onConfigurationChanged(config);
        if(ready)web.evaluateJavascript("refreshDeviceTheme()",null);
    }
    protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);
        reviewRequested=TripWidget.REVIEW.equals(intent.getAction());
    }
    protected void onResume(){TripWidget.refresh(this);super.onResume();visible=true;updateCover();refreshKrnl();update.run();}
    protected void onPause(){visible=false;updateCover();handler.removeCallbacks(update);super.onPause();}
    protected void onDestroy(){book.unregisterOnSharedPreferenceChangeListener(themes);web.destroy();super.onDestroy();}
    public void onBackPressed(){
        web.evaluateJavascript("dismissMenu()",v->{if(!"true".equals(v))moveTaskToBack(true);});
    }
    public final class Bridge {
        @JavascriptInterface public void icons(boolean topDark,boolean bottomDark){
            runOnUiThread(()->{darkTop=topDark;darkBottom=bottomDark;systemIcons();});
        }
        @JavascriptInterface public String tripPreferences(){return book.getString("tripPreferences","{}");}
        @JavascriptInterface public boolean savePreferences(String json){
            return json.length()<4096&&book.edit().putString("tripPreferences",json).commit();
        }
        @JavascriptInterface public void openSystemSettings(boolean notifications){
            runOnUiThread(()->{
                Intent intent=notifications
                    ?new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName())
                    :new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName()));
                try{startActivity(intent);}catch(ActivityNotFoundException e){message("Open ODMT in Android settings.");}
            });
        }
        @JavascriptInterface public boolean privateRecents(){return book.getBoolean(PRIVATE_RECENTS,false);}
        @JavascriptInterface public boolean recentsOnly(){return Build.VERSION.SDK_INT>=33;}
        @JavascriptInterface public boolean setPrivateRecents(boolean hide){
            if(!book.edit().putBoolean(PRIVATE_RECENTS,hide).commit())return false;
            runOnUiThread(()->applyPrivacy(hide));
            return true;
        }
        @JavascriptInterface public boolean darkMode(){
            return (getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        }
        @JavascriptInterface public String theme(){return book.getString("theme","device");}
        @JavascriptInterface public String krnlLandscape(){
            return book.getBoolean(KrnlLandscapeReceiver.FOLLOW,false)?book.getString(KrnlLandscapeReceiver.LAST,"waiting"):"";
        }
        @JavascriptInterface public void followLandscape(boolean enabled){
            SharedPreferences.Editor edit=book.edit().putBoolean(KrnlLandscapeReceiver.FOLLOW,enabled);
            if(!enabled)edit.remove(KrnlLandscapeReceiver.LAST);
            edit.apply();
            follow(KrnlLandscapeReceiver.class,enabled);
        }
        @JavascriptInterface public String krnlTheme(){return book.getString(KrnlThemeReceiver.LAST,"");}
        @JavascriptInterface public void setTheme(String name){
            boolean enabled=KrnlThemeReceiver.MODE.equals(name);
            SharedPreferences.Editor edit=book.edit().putString("theme",name);
            if(!enabled)edit.remove(KrnlThemeReceiver.LAST);
            edit.apply();
            follow(KrnlThemeReceiver.class,enabled);
        }
        @JavascriptInterface public String read(){return book.getString("trips",null);}
        @JavascriptInterface public boolean write(String data){boolean ok=book.edit().putString("trips",data).commit();if(ok)handler.post(()->TripWidget.refresh(Home.this));return ok;}
        @JavascriptInterface public void begin(){runOnUiThread(()->start());}
        @JavascriptInterface public void end(){runOnUiThread(()->{if(Drive.current!=null)Drive.current.finishTrip(false);update.run();});}
        @JavascriptInterface public void clearDraft(){runOnUiThread(()->{if(Drive.current==null)drive.edit().clear().commit();TripWidget.refresh(Home.this);update.run();});}
        @JavascriptInterface public void save(String name,String data){
            runOnUiThread(()->{
                export=data.getBytes(StandardCharsets.UTF_8);
                try{startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType(name.endsWith(".csv")?"text/csv":"application/octet-stream").putExtra(Intent.EXTRA_TITLE,name),3);}
                catch(Exception e){export=null;message("File picker unavailable.");}
            });
        }
    }
    protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        Uri uri=result==RESULT_OK&&data!=null?data.getData():null;
        if(uri!=null&&!"content".equals(uri.getScheme()))uri=null;
        if(code==4&&picker!=null){picker.onReceiveValue(uri==null?null:new Uri[]{uri});picker=null;}
        if(code==3){
            if(uri!=null&&export!=null){
                try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                    out.write(export);out.flush();message("File saved");
                }catch(Exception e){message("Export failed. Try a local folder.");}
            }else if(uri!=null)message("Please export again.");
            export=null;
        }
    }
}
