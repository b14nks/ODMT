package local.odmt.trips;

// Only a single accepted fix is retained in memory. Never serialize this object.
final class Meter {
    double meters, lat, lon;
    long anchor, last;
    float accuracy;
    boolean gap;

    void sample(long time, double y, double x, float error, float speed) {
        if (error <= 0 || error > 25 || time <= last) return;
        if (anchor != 0 && time-last <= 30000) {
            double dy=Math.toRadians(y-lat), dx=Math.toRadians(x-lon);
            double a=Math.pow(Math.sin(dy/2),2)+Math.cos(Math.toRadians(lat))*Math.cos(Math.toRadians(y))*Math.pow(Math.sin(dx/2),2);
            double distance=12742000*Math.asin(Math.min(1,Math.sqrt(a)));
            if (distance > 70*(time-anchor)/1000.0+error+accuracy) return;
            last=time;
            if (speed >= 0 && speed < 0.9) {
                // Reset the anchor at a stop so jitter doesn't accumulate.
            } else if (distance < Math.max(5, 0.8*(accuracy+error))) {
                return;
            } else {
                meters+=distance;
            }
        } else if (anchor != 0) gap=true;
        anchor=last=time; lat=y; lon=x; accuracy=error;
    }
}
