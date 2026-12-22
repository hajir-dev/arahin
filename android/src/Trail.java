package id.arahin.app;

import android.content.Context;
import android.location.Location;
import android.os.*;
import org.json.JSONException;
import org.maplibre.android.geometry.LatLng;
import java.io.IOException;
import java.util.Locale;
import java.util.concurrent.*;

/** First a preview on the phone, then after begin() the running route. Shared by the phone map and the watch mirror. Main thread only. */
final class Trail {
    static LatLng goal;
    static String name="";
    static Road road;
    static boolean failed,going;
    static Runnable changed;
    /** Current instruction, null while waiting for a route. */
    static Guide guide;
    private static final int OWN=33;
    private static Context app;
    private static Trip trip=new Trip();
    private static int step=-1;
    private static boolean sent;
    private static Location at;
    private static boolean fetching;
    private static long nextTry,strayed;
    private static final Handler main=new Handler(Looper.getMainLooper());
    private static final ExecutorService network=Executors.newSingleThreadExecutor();

    static void find(LatLng to,String label){
        silence();going=false;Ride.stop();goal=to;name=label;road=null;at=null;failed=false;nextTry=0;strayed=0;tell();
    }
    /** Motorcycle unless the car was chosen. */
    static boolean car(Context c){return Relay.pref(c,"car",false);}
    private static int plans;
    /** Asks again for the other vehicle at the next position. */
    static void replan(){
        plans++;
        if(goal==null)return;
        silence();road=null;failed=false;nextTry=0;strayed=0;tell();
    }
    /** Repeats the current instruction in the new language. */
    static void speak(){if(going)advise();tell();}
    /** The watch and the instructions start here. */
    static void begin(){going=true;strayed=0;advise();tell();}
    /** What the watch may show: nothing before the start. */
    static LatLng target(){return going?goal:null;}
    static Road line(){return going?road:null;}
    static void stop(){silence();going=false;Ride.stop();goal=null;name="";road=null;at=null;failed=false;tell();}
    private static void tell(){if(changed!=null)changed.run();}
    /** Ends our own instructions on the watch and in the notification. */
    private static void silence(){
        if(sent && app!=null){
            trip.sequence++;trip.pulse=false;
            Watch.send(app,trip,null,"",false,false);Mirror.nav(app,trip,null,"",false,false);
            Relay.manager(app).cancel(OWN);
        }
        sent=false;guide=null;step=-1;trip=new Trip();
    }
    /** For a mirror that starts after the instruction was sent. */
    static void renew(){
        if(!sent || guide==null)return;
        trip.sequence++;Mirror.nav(app,trip,guide,info(),false,false);
    }
    static String info(){
        if(road==null || at==null || arrived() || !Relay.pref(app,"eta",true))return "";
        return title()+" · "+eta();
    }
    private static void advise(){
        if(road==null || at==null)return;
        double left=left();
        int now=road.next(left);
        if(arrived())guide=new Guide(Move.ARRIVED,"",name);
        else if(strayed!=0 && SystemClock.elapsedRealtime()-strayed>=5000)guide=Guide.recalculating();
        else if(now>=0){
            guide=road.guide(now,left);
            if(guide.move==Move.ARRIVE)guide=new Guide(Move.ARRIVE,guide.distance,name);
            if(now!=step){step=now;trip.next();}
        }else guide=null;
        // A running Google Maps trip has its own instructions. Never mix the two.
        if(guide==null || Relay.current!=null || !Relay.pref(app,"enabled",true)){
            if(sent){Guide keep=guide;int at=step;
                if(Relay.current==null)silence();else{Relay.manager(app).cancel(OWN);sent=false;trip=new Trip();}
                guide=keep;step=at;}
            return;
        }
        if(trip.update(guide,info(),SystemClock.elapsedRealtime())){Relay.show(app,guide,info(),OWN,trip);sent=true;}
    }
    static void update(Context c,Location now){
        app=c.getApplicationContext();
        plan(c,now);
        if(going)advise();
    }
    /** Asks for a route once, then again only after leaving the line for 5 s. */
    private static void plan(Context c,Location now){
        if(goal==null || now==null)return;
        at=now;
        long time=SystemClock.elapsedRealtime();
        if(road!=null){
            if(!going || arrived() || road.near(now.getLatitude(),now.getLongitude()).distance<=Math.max(50,now.getAccuracy()*1.5)){strayed=0;return;}
            if(strayed==0)strayed=time;
            if(time-strayed<5000)return;
        }
        if(fetching || time<nextTry || now.getAccuracy()>200)return;
        fetching=true;nextTry=time+15000;
        LatLng to=goal;int plan=plans;boolean car=car(c);
        double lat=now.getLatitude(),lon=now.getLongitude();
        network.execute(()->{
            Road found=null;
            try{found=Road.fetch(lat,lon,to.getLatitude(),to.getLongitude(),car);}catch(IOException|JSONException|RuntimeException ignored){}
            Road result=found;
            main.post(()->{
                fetching=false;
                // Stopped, changed or another vehicle meanwhile: the next position asks again.
                if(to!=goal || plan!=plans){nextTry=0;return;}
                failed=result==null;
                if(result!=null){road=result;strayed=0;step=-1;trip.next();if(going)advise();}
                tell();
            });
        });
    }
    private static double left(){return road.left(road.near(at.getLatitude(),at.getLongitude()));}
    private static boolean arrived(){return road!=null && at!=null && left()<30;}
    static String state(){return target()==null?"none":road!=null?"on":failed?"error":"wait";}
    /** Remaining distance and driving time. */
    static String title(){
        if(road==null)return failed?Lang.t("Route failed to load","Rute gagal dimuat"):at==null?Lang.t("Finding location…","Mencari lokasi…"):Lang.t("Calculating route…","Menghitung rute…");
        if(at==null)return Lang.t("Route ready","Rute siap");
        if(arrived())return Move.ARRIVED.text();
        return Road.distance(left())+" · "+Road.duration(seconds());
    }
    private static double seconds(){return road.metres==0?0:road.seconds*left()/road.metres;}
    static String eta(){
        if(road==null || at==null || arrived())return "";
        return "ETA "+new java.text.SimpleDateFormat("HH:mm",Locale.ROOT).format(System.currentTimeMillis()+(long)(seconds()*1000));
    }
}
