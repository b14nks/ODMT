package local.odmt.trips;

import android.os.*;
import android.content.Intent;
import android.widget.TextView;
import android.view.Gravity;

// The user opens this short-lived activity so while-in-use GPS works on Android 14+.
public final class WidgetStart extends TripAccess {
    private boolean requested;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        TextView label=new TextView(this);
        label.setText("ODMT · Starting trip…");
        label.setGravity(Gravity.CENTER);
        label.setPadding(48,40,48,40);
        setContentView(label);
        setFinishOnTouchOutside(false);
    }
    @Override public void onWindowFocusChanged(boolean focused){
        super.onWindowFocusChanged(focused);
        if(focused&&!requested&&!isFinishing()){
            requested=true;
            start();
        }
    }
    @Override void done(){TripWidget.refresh(this);finish();}
    @Override void prepare(Intent service){
        service.putExtra("started",new ResultReceiver(new Handler(Looper.getMainLooper())){
            protected void onReceiveResult(int code,Bundle data){if(!isDestroyed())finish();}
        });
        new Handler(Looper.getMainLooper()).postDelayed(()->{if(!isDestroyed()&&!isFinishing())done();},5000);
    }
}
