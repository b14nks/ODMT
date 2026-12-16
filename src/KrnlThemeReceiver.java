package local.odmt.trips;

import android.content.*;
import java.util.Arrays;

public final class KrnlThemeReceiver extends BroadcastReceiver {
    static final String LAST="krnlPreset";
    static final String MODE="krnl";
    static final String ACTION="app.krnl.home.THEME_V1";

    static boolean allowed(String name){
        return Arrays.asList("Paper","Nothing","EVA-UI","Frost","Phosphor","Amber","Blueprint","Sakura","Midnight","Monochrome","Solaris","Industrial","Ocean","Bonsai","Vapor","Oxide","EVA-UI Modern","EVA-UI Mono","Gameboy","Frutiger Aero").contains(name);
    }

    @Override public void onReceive(Context context, Intent intent){
        if(!ACTION.equals(intent.getAction()))return;
        SharedPreferences book=context.getSharedPreferences("odmt",Context.MODE_PRIVATE);
        if(!MODE.equals(book.getString("theme","device")))return;
        String name=intent.getStringExtra("theme");
        if(allowed(name))book.edit().putString(LAST,name).apply();
    }
}
