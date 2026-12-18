package local.odmt.trips;
import org.json.*;

public class TripTotalTest {
    public static void main(String[] args) throws Exception {
        JSONArray rows=new JSONArray();
        for(String mode:new String[]{"manual","total","odo"}){
            rows.put(new JSONObject().put("date","2026-12-30").put("mode",mode)
                .put("round",true).put("distance","9.35").put("start","200.3").put("finish","211.8"));
        }
        rows.put(new JSONObject().put("date","2027-01-01").put("mode","manual").put("distance","10"));
        assert TripTotal.month(rows.toString(),"2026-12")==39.55;
        JSONObject book=new JSONObject().put("version",1).put("trips",rows).put("routes",rows);
        assert TripTotal.month(book.toString(),"2026-12")==39.55;
        assert TripTotal.month(rows.toString(),"2027-01")==10;
        assert TripTotal.month(rows.toString(),"2026-01")==0;
        assert Double.isNaN(TripTotal.month("broken","2026-12"));
        System.out.println("Widget month boundary, manual round trip, GPS total and odometer tests passed");
    }
}
