package local.odmt.trips;

import android.content.*;
import android.content.pm.*;
import java.util.Arrays;

public final class KrnlLandscapeReceiver extends BroadcastReceiver {
    static final String FOLLOW="followKrnlLandscape";
    static final String LAST="krnlScene";

    @Override public void onReceive(Context context, Intent intent){
        if(intent==null||!"app.krnl.home.LANDSCAPE_V1".equals(intent.getAction())
            ||!new ComponentName(context,KrnlLandscapeReceiver.class).equals(intent.getComponent()))return;
        SharedPreferences book=context.getSharedPreferences("odmt",Context.MODE_PRIVATE);
        if(!book.getBoolean(FOLLOW,false))return;
        try{
            PermissionInfo permission=context.getPackageManager().getPermissionInfo("app.krnl.home.permission.SHARE_THEME",0);
            if(!"app.krnl.home".equals(permission.packageName)||permission.protectionLevel!=PermissionInfo.PROTECTION_SIGNATURE)return;
            String scene=intent.getStringExtra("scene");
            if(Arrays.asList("NONE","MOUNTAINS","CITY","FOREST","WAVES","DUNES","TORII","LUNAR","SYNTH","CASTLE").contains(scene))
                book.edit().putString(LAST,scene).apply();
        }catch(PackageManager.NameNotFoundException|RuntimeException ignored){}
    }
}
