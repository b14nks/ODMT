package local.odmt.trips;

import android.Manifest;
import android.app.*;
import android.content.*;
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
            web.evaluateJavascript("gpsState("+JSONObject.quote(state)+","+JSONObject.quote(date)+","+meters+","+JSONObject.quote(hint)+")",null);
            if(reviewRequested){
                reviewRequested=false;
                web.evaluateJavascript("if(tracking==='review'&&!document.querySelector('dialog[open]'))review()",null);
            }
            handler.postDelayed(this,1000);
        }
    };
    public void onCreate(Bundle saved){
        super.onCreate(saved);
        reviewRequested=saved==null&&TripWidget.REVIEW.equals(getIntent().getAction());
        drive=getSharedPreferences("odmt_drive",MODE_PRIVATE);
        book=getSharedPreferences("odmt",MODE_PRIVATE);
        web=new WebView(this);
        web.setBackgroundColor(0xff172f3c);
        // Keep the entire WebView inside the usable screen. WebView padding
        // alone does not reliably move the HTML viewport below the status bar.
        FrameLayout viewport=new FrameLayout(this);
        viewport.setBackgroundColor(0xff172f3c);
        viewport.addView(web,new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));
        if(Build.VERSION.SDK_INT>=30){
            getWindow().setDecorFitsSystemWindows(false);
            viewport.setOnApplyWindowInsetsListener((v,insets)->{
                android.graphics.Insets safe=insets.getInsets(
                    WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
                v.setPadding(safe.left,safe.top,safe.right,safe.bottom);
                return WindowInsets.CONSUMED;
            });
        }
        // Older releases use the window's default fitting and adjustResize.
        setContentView(viewport);
        if(Build.VERSION.SDK_INT>=30){
            WindowInsetsController controller=getWindow().getInsetsController();
            if(controller!=null)controller.setSystemBarsAppearance(0,
                WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|
                WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
            viewport.requestApplyInsets();
        }
        WebSettings w=web.getSettings();
        w.setJavaScriptEnabled(true);
        w.setAllowFileAccess(false);
        w.setAllowContentAccess(false);
        w.setBlockNetworkLoads(true);
        w.setGeolocationEnabled(false);
        w.setCacheMode(WebSettings.LOAD_NO_CACHE);
        web.setWebViewClient(new WebViewClient(){
            public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}
            public void onPageFinished(WebView v,String url){ready=true;update.run();}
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
    protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);
        reviewRequested=TripWidget.REVIEW.equals(intent.getAction());
    }
    protected void onResume(){TripWidget.refresh(this);super.onResume();visible=true;update.run();}
    protected void onPause(){visible=false;handler.removeCallbacks(update);super.onPause();}
    protected void onDestroy(){web.destroy();super.onDestroy();}
    public void onBackPressed(){
        web.evaluateJavascript("!!document.querySelector('dialog[open]')",v->{
            if("true".equals(v))web.evaluateJavascript("document.querySelector('dialog[open]')?.close()",null);
            else moveTaskToBack(true);
        });
    }
    public final class Bridge {
        @JavascriptInterface public String theme(){return book.getString("theme","EVA-UI");}
        @JavascriptInterface public void setTheme(String name){book.edit().putString("theme",name).apply();}
        @JavascriptInterface public String read(){return book.getString("trips",null);}
        @JavascriptInterface public boolean write(String data){boolean ok=book.edit().putString("trips",data).commit();if(ok)handler.post(()->TripWidget.refresh(Home.this));return ok;}
        @JavascriptInterface public void begin(){runOnUiThread(()->start());}
        @JavascriptInterface public void end(){runOnUiThread(()->{if(Drive.current!=null)Drive.current.finishTrip(false);update.run();});}
        @JavascriptInterface public void clearDraft(){runOnUiThread(()->{if(Drive.current==null)drive.edit().clear().commit();TripWidget.refresh(Home.this);update.run();});}
        @JavascriptInterface public void save(String name,String data){
            runOnUiThread(()->{
                export=data.getBytes(StandardCharsets.UTF_8);
                try{startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType(name.endsWith(".csv")?"text/csv":"application/json").putExtra(Intent.EXTRA_TITLE,name),3);}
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
