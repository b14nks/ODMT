package local.odmt.trips;

import android.app.*;
import android.os.*;
import android.location.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import java.time.LocalDate;
import java.util.Locale;

public class Drive extends Service implements LocationListener {
    static volatile Drive current;
    static final String END="local.odmt.trips.END";
    private LocationManager gps;
    private Meter meter;
    private long started, checkpoint;
    private float lastAccuracy;
    long elapsedSeconds(){return Math.max(0,SystemClock.elapsedRealtime()-started)/1000;}
    long fixAge(){return meter==null||meter.last==0?-1:Math.max(0,SystemClock.elapsedRealtime()-meter.last)/1000;}
    int accuracyMeters(){return Math.round(lastAccuracy);}
    long session;
    private SharedPreferences prefs;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private String previous="";
    private final Runnable tick=new Runnable(){
        public void run(){
            if(current!=Drive.this)return;
            if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=0){finishTrip(true);return;}
            String line=status();
            if(!line.equals(previous)){
                getSystemService(NotificationManager.class).notify(1,notice(line));
                previous=line;
            }
            TripWidget.refresh(Drive.this);
            handler.postDelayed(this,4000);
        }
    };
    public IBinder onBind(Intent i){return null;}
    public void onCreate(){
        super.onCreate();
        prefs=getSharedPreferences("odmt_drive",MODE_PRIVATE);
        gps=getSystemService(LocationManager.class);
        getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel("drive","Trip tracking",NotificationManager.IMPORTANCE_LOW));
    }
    private Notification notice(String line){
        int flags=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
        PendingIntent open=PendingIntent.getActivity(this,1,new Intent(this,Home.class),flags);
        PendingIntent stop=PendingIntent.getService(this,2,new Intent(this,Drive.class).setAction(END),flags);
        Notification.Builder b=new Notification.Builder(this,"drive")
            .setSmallIcon(R.drawable.mono).setContentTitle("ODMT • Trip active")
            .setContentText(line).setContentIntent(open).setOnlyAlertOnce(true).setOngoing(true)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .addAction(new Notification.Action.Builder(null,"End trip",stop).build());
        if(Build.VERSION.SDK_INT>=31)b.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        return b.build();
    }
    public int onStartCommand(Intent intent,int flags,int id){
        ResultReceiver callback=intent==null?null:intent.getParcelableExtra("started");
        try{return handle(intent);}
        finally{if(callback!=null)callback.send(0,null);}
    }
    private int handle(Intent intent){
        if(intent==null||END.equals(intent.getAction())){finishTrip(false);return START_NOT_STICKY;}
        if(current!=null)return START_NOT_STICKY;
        if(prefs.contains("date")){stopSelf();return START_NOT_STICKY;}
        try{
            Notification n=notice("Waiting for GPS");
            if(Build.VERSION.SDK_INT>=29)startForeground(1,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
            else startForeground(1,n);
            meter=new Meter();
            session=SystemClock.elapsedRealtimeNanos();
            started=SystemClock.elapsedRealtime();
            if(!prefs.edit().putString("date",LocalDate.now().toString()).putLong("meters",0).putBoolean("gap",true).commit())
                throw new IllegalStateException();
            current=this;
            gps.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000,0,this);
            handler.post(tick);
        }catch(RuntimeException ex){
            android.widget.Toast.makeText(this,"Could not start GPS. Check location permissions.",1).show();
            finishTrip(true);
        }
        return START_NOT_STICKY;
    }
    String widgetStatus(){
        if(meter==null||meter.last==0)return "Waiting for GPS";
        if(SystemClock.elapsedRealtime()-meter.last>12000)return "Weak GPS";
        return meter.gap?"GPS restored":"Tracking";
    }
    String status(){
        if(meter==null||meter.last==0)return "Waiting for GPS • Try open sky";
        if(SystemClock.elapsedRealtime()-meter.last>12000)return "Weak GPS • Check mileage at end";
        return meter.gap?"GPS restored • Check mileage":"GPS ready • Tracking";
    }
    double distance(){return meter==null?0:meter.meters;}
    public void onLocationChanged(Location l){
        long t=l.getElapsedRealtimeNanos()/1000000;
        if(current!=this||t<started||SystemClock.elapsedRealtime()-t>10000)return;
        long previousFix=meter.last;
        meter.sample(t,l.getLatitude(),l.getLongitude(),l.getAccuracy(),l.hasSpeed()?l.getSpeed():-1);
        if(meter.last!=previousFix)lastAccuracy=l.getAccuracy();
        if(t-checkpoint>5000){
            prefs.edit().putLong("meters",Math.round(distance())).apply();
            checkpoint=t;
        }
    }
    public void onProviderDisabled(String p){if(current==this)finishTrip(true);}
    public void onProviderEnabled(String p){}
    public void onStatusChanged(String p,int s,Bundle b){}
    void finishTrip(boolean interrupted){
        if(current==this){
            current=null;
            handler.removeCallbacks(tick);
            try{gps.removeUpdates(this);}catch(RuntimeException ignored){}
            prefs.edit().putLong("meters",Math.round(distance())).putBoolean("gap",interrupted||meter.gap||meter.last==0||SystemClock.elapsedRealtime()-meter.last>12000).commit();
            meter=null;
        }
        TripWidget.refresh(this);
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }
    public void onDestroy(){if(current==this)finishTrip(true);super.onDestroy();}
}
