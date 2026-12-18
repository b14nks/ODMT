package local.odmt.trips;
import org.json.*;

final class TripTotal {
    static double month(String json,String month){
        long hundredths=0;
        try{
            JSONArray rows=json.trim().startsWith("{")?new JSONObject(json).getJSONArray("trips"):new JSONArray(json);
            for(int i=0;i<rows.length();i++){
                JSONObject t=rows.getJSONObject(i);
                if(!t.getString("date").startsWith(month+"-"))continue;
                String mode=t.getString("mode");
                if("odo".equals(mode))hundredths+=Math.round(100*t.getDouble("finish"))-Math.round(100*t.getDouble("start"));
                else hundredths+=Math.round(100*t.getDouble("distance"))*("manual".equals(mode)&&t.optBoolean("round")?2:1);
            }
            return hundredths/100.0;
        }catch(JSONException e){return Double.NaN;}
    }
}
