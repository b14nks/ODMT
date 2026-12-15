package local.odmt.trips;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.location.LocationManager;
import android.os.Build;
import android.widget.Toast;

abstract class TripAccess extends Activity {
    void done(){}
    void prepare(Intent service){}
    void message(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    private void failed(String s){message(s);done();}
    final void start(){
        if(isFinishing()||Drive.current!=null||getSharedPreferences("odmt_drive",0).contains("date")){done();return;}
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=0){
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION},1);return;
        }
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=0){
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},2);return;
        }
        if(!getSystemService(NotificationManager.class).areNotificationsEnabled()){
            failed("Enable ODMT notifications to see when tracking is active.");return;
        }
        if(!getSystemService(LocationManager.class).isProviderEnabled(LocationManager.GPS_PROVIDER)){
            failed("Turn on Location, then start the trip again.");return;
        }
        try{Intent i=new Intent(this,Drive.class);prepare(i);startForegroundService(i);}
        catch(RuntimeException e){failed("GPS unavailable. Check your location settings.");}
    }
    public void onRequestPermissionsResult(int code,String[] names,int[] results){
        super.onRequestPermissionsResult(code,names,results);
        if(code!=1&&code!=2)return;
        if(code==1&&checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=0)
            failed("Allow precise location while using ODMT for GPS trips. Manual entry stays available.");
        else if(code==2&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=0)
            failed("Enable notifications for visible trip tracking and the End trip action.");
        else start();
    }
}
