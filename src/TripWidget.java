package local.odmt.trips;

import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;
import java.time.YearMonth;
import java.util.Locale;
import org.json.*;

public class TripWidget extends AppWidgetProvider {
    static final String REVIEW="local.odmt.trips.REVIEW";
    private static final int FLAGS=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;

    @Override public void onReceive(Context c,Intent i){
        if(Drive.END.equals(i.getAction())){
            Drive d=Drive.current;
            if(d!=null && d.session==i.getLongExtra("session",-1))d.finishTrip(false);
            refresh(c);
        }else super.onReceive(c,i);
    }

    @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){refresh(c);}

    static void refresh(Context c){
        try{
            AppWidgetManager m=AppWidgetManager.getInstance(c);
            int[] ids=m.getAppWidgetIds(new ComponentName(c,TripWidget.class));
            if(ids.length==0)return;
            SharedPreferences prefs=c.getSharedPreferences("odmt_drive",0);
            Drive d=Drive.current;
            boolean review=d==null&&prefs.contains("date");
            Intent open=new Intent(c,Home.class).setAction(review?REVIEW:Intent.ACTION_MAIN);
            PendingIntent launch=PendingIntent.getActivity(c,10,open,FLAGS);
            PendingIntent action;
            String title,label,value;
            if(d!=null){
                title=d.widgetStatus();
                value=mi(d.distance()/1609.344);
                label="Stop trip";
                Intent end=new Intent(c,TripWidget.class).setAction(Drive.END).putExtra("session",d.session);
                action=PendingIntent.getBroadcast(c,(int)d.session,end,FLAGS);
            }else if(review){
                title=prefs.getBoolean("gap",false)?"Check distance":"Trip ended";
                value=mi(prefs.getLong("meters",0)/1609.344);
                label="Review trip";
                action=launch;
            }else{
                title="This month";
                value=mi(TripTotal.month(c.getSharedPreferences("odmt",0).getString("trips","[]"),YearMonth.now().toString()));
                label="Start trip";
                action=PendingIntent.getActivity(c,11,new Intent(c,WidgetStart.class),FLAGS);
            }
            RemoteViews views=new RemoteViews(c.getPackageName(),R.layout.trip_widget);
            views.setTextViewText(R.id.trip_title,"ODMT · "+title);
            views.setTextViewText(R.id.trip_miles,value);
            views.setTextViewText(R.id.trip_action,label);
            views.setOnClickPendingIntent(R.id.trip_open,launch);
            views.setOnClickPendingIntent(R.id.trip_action,action);
            m.updateAppWidget(ids,views);
        }catch(RuntimeException ignored){/* Host unavailable. Never interrupt recording. */}
    }
    private static String mi(double n){return Double.isNaN(n)?"Open log":String.format(Locale.US,"%,.2f mi",n);}
}
