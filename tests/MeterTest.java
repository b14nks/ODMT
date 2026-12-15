package local.odmt.trips;
public class MeterTest {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        Meter m=new Meter();
        for(int i=0;i<=100;i++)m.sample(1000L+i*1000,0,0.0001*i,4,11);
        check(Math.abs(m.meters-1111.95)<0.1);
        double d=m.meters;
        m.sample(102000,0,0.5,3,10);
        m.sample(103000,0,0.0102,50,10);
        m.sample(104000,0,0.01001,3,0);
        m.sample(105000,0,0.01002,3,-1);
        check(m.meters==d);
        m.sample(140000,0,0.015,3,12);
        check(m.gap&&m.meters==d);
        m.sample(141000,0,0.0151,3,12);
        check(m.meters>d+11&&m.meters<d+12);
        System.out.println("Distance, stationary drift, outlier, poor accuracy, gap and recovery passed");
    }
}
