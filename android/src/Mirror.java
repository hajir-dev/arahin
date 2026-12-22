package id.arahin.app;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.hardware.*;
import android.location.Location;
import android.net.*;
import android.os.*;
import android.system.Os;
import org.json.*;
import org.maplibre.android.geometry.LatLng;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.*;

/**
 * Prototype: sends the roads around the phone, the route and the position as lines to the simulator on a computer. The watch draws them.
 * Debug builds only. The local socket accepts adb, never other apps on the phone.
 */
public class Mirror extends Service {
    static final String SOCKET="id.arahin.app.mirror",STOP="stop";
    static final int NOTE=41;
    static Mirror running;
    static byte[] nav;

    private final Handler main=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final ExecutorService network=Executors.newSingleThreadExecutor();
    private float compass=-1;
    // Line map: an area is sent once, then only positions.
    private static final double AREA=600,EDGE_LEFT=300;
    private final java.util.Map<String,List<Lines.Way>> tiles=new java.util.LinkedHashMap<String,List<Lines.Way>>(16,.75f,true){
        @Override protected boolean removeEldestEntry(java.util.Map.Entry<String,List<Lines.Way>> e){return size()>12;}
    };
    private String tileUrl;
    private LatLng area;
    private int areaId,routeSerial;
    private boolean loading;
    private long nextArea;
    private Object sentRoad;
    private String sentPose="";
    // Used only when standing still away from a route.
    private final SensorEventListener turns=new SensorEventListener(){
        private final float[] matrix=new float[9],angles=new float[3];
        public void onSensorChanged(SensorEvent e){
            SensorManager.getRotationMatrixFromVector(matrix,e.values);
            SensorManager.getOrientation(matrix,angles);
            float now=(float)(Math.toDegrees(angles[0])+360)%360;
            // Ignore small jitter so that a phone at rest does not keep sending positions.
            if(compass<0 || Math.abs((now-compass+540)%360-180)>20)compass=now;
        }
        public void onAccuracyChanged(Sensor s,int level){}
    };
    private final Fixes fixes=new Fixes(this::moved);
    private LocalServerSocket server;
    private volatile LocalSocket client;
    private boolean moving;
    private float heading;
    private Location anchor;

    static void toggle(Context c){
        if(running!=null)running.stopSelf();
        else c.startForegroundService(new Intent(c,Mirror.class));
    }
    static void stop(){if(running!=null)running.stopSelf();}
    /** Same message as the watch receiver gets, see Packet. */
    static void nav(Context c,Trip trip,Guide guide,String summary,boolean demo,boolean buzz){
        Mirror m=running;
        if(m==null)return;
        try{
            nav=Packet.encode(trip,guide,summary,demo,buzz,Relay.pref(c,"street",true),new int[0],System.currentTimeMillis());
            byte[] body=nav;m.worker.execute(()->m.write('N',body));
        }catch(JSONException|RejectedExecutionException ignored){}
    }
    @Override public IBinder onBind(Intent i){return null;}
    private Notification note(){
        NotificationChannel ch=new NotificationChannel("mirror",Lang.t("Map mirror","Mirror peta"),NotificationManager.IMPORTANCE_LOW);
        Relay.manager(this).createNotificationChannel(ch);
        PendingIntent stop=PendingIntent.getService(this,0,new Intent(this,Mirror.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this,"mirror").setSmallIcon(R.drawable.m_notification)
            .setContentTitle(Lang.t("Map mirror is on","Mirror peta aktif")).setContentText(Lang.t("Location is used to draw the map","Lokasi dipakai untuk menggambar peta"))
            .setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,Home.class),PendingIntent.FLAG_IMMUTABLE))
            .addAction(new Notification.Action.Builder(null,Lang.t("Stop","Hentikan"),stop).build()).setOngoing(true).setOnlyAlertOnce(true).build();
    }
    /** The notification in the current language. */
    static void speak(){if(running!=null)Relay.manager(running).notify(NOTE,running.note());}
    @Override public void onCreate(){
        super.onCreate();
        Notification note=note();
        try{
            if(Build.VERSION.SDK_INT>=29)startForeground(NOTE,note,ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
            else startForeground(NOTE,note);
            server=new LocalServerSocket(SOCKET);
        }catch(SecurityException|IOException e){stopSelf();return;}
        running=this;
        LocalServerSocket open=server;
        new Thread(()->listen(open),"mirror").start();
        fixes.start(this);
        SensorManager sensors=getSystemService(SensorManager.class);
        Sensor rotation=sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        if(rotation!=null)sensors.registerListener(turns,rotation,SensorManager.SENSOR_DELAY_UI);
        if(Relay.active!=null && Relay.current!=null)nav(this,Relay.active.trip,Relay.current,Relay.info,false,false);
        else Trail.renew();
        tick.run();
    }
    @Override public int onStartCommand(Intent i,int flags,int id){
        if(i!=null && STOP.equals(i.getAction()))stopSelf();
        return START_NOT_STICKY;
    }
    @Override public void onDestroy(){
        if(running==this){running=null;nav=null;}
        main.removeCallbacksAndMessages(null);
        fixes.stop();
        getSystemService(SensorManager.class).unregisterListener(turns);
        worker.shutdownNow();network.shutdownNow();
        if(server!=null)try{
            // close() alone does not wake a blocked accept().
            Os.shutdown(server.getFileDescriptor(),android.system.OsConstants.SHUT_RDWR);
            server.close();
        }catch(Exception ignored){}
        drop(client);
        super.onDestroy();
    }
    private void listen(LocalServerSocket open){
        while(running==this)try{
            LocalSocket next=open.accept();
            int uid=next.getPeerCredentials().getUid();
            if(uid!=2000 && uid!=0){next.close();continue;}
            drop(client);client=next;
            byte[] last=nav;
            if(last!=null)worker.execute(()->write('N',last));
            main.post(()->{area=null;sentRoad=null;sentPose="";draw();});
        }catch(IOException|RejectedExecutionException e){return;}
    }
    private void drop(LocalSocket s){
        if(s==null)return;
        if(client==s)client=null;
        try{s.shutdownOutput();}catch(IOException ignored){}
        try{s.close();}catch(IOException ignored){}
    }
    /** One type byte, four length bytes, then the body. Worker thread only. */
    private void write(char type,byte[]... parts){
        LocalSocket s=client;
        if(s==null)return;
        try{
            int size=0;for(byte[] p:parts)size+=p.length;
            DataOutputStream out=new DataOutputStream(new BufferedOutputStream(s.getOutputStream(),8192));
            out.writeByte(type);out.writeInt(size);
            for(byte[] p:parts)out.write(p);
            out.flush();
        }catch(IOException e){drop(s);}
    }
    /** Lets the watch tell a stationary phone from a lost connection or a stale position. */
    private final Runnable tick=new Runnable(){public void run(){
        if(client!=null){
            String body="{\"at\":"+System.currentTimeMillis()+",\"fix\":"+(fixes.last==null?-1:Fixes.age(fixes.last))+",\"reader\":"+(Relay.active!=null)+",\"route\":\""+Trail.state()+"\""+(Trail.target()==null?"":",\"left\":"+JSONObject.quote(Trail.title())+",\"eta\":"+JSONObject.quote(Trail.eta())+",\"name\":"+JSONObject.quote(Trail.name))+"}";
            worker.execute(()->write('P',body.getBytes(StandardCharsets.UTF_8)));
            draw();
        }
        main.postDelayed(this,3000);
    }};
    private void moved(Location now){
        if(now.hasSpeed())moving=now.getSpeed()>1.5f;
        if(now.hasBearing() && moving)heading=now.getBearing();
        else if(anchor!=null && moving && anchor.distanceTo(now)>8)heading=(anchor.bearingTo(now)+360)%360;
        if(anchor==null || anchor.distanceTo(now)>8)anchor=now;
        Trail.update(this,now);
        draw();
    }
    private void draw(){
        Location at=fixes.last;
        if(client==null || at==null || running!=this)return;
        Trail.update(this,at);
        Road road=Trail.line();LatLng target=Trail.target();
        LatLng here=new LatLng(at.getLatitude(),at.getLongitude());
        Road.Near near=road==null?null:road.near(here.getLatitude(),here.getLongitude());
        if(near!=null && near.distance>Math.max(20,Math.min(40,at.getAccuracy())))near=null;
        // On the route: sit on the line, and face along it while standing still.
        if(near!=null){
            here=new LatLng(near.lat,near.lon);
            if(!moving)heading=near.bearing;
        }
        float facing=moving||near!=null||compass<0?heading:compass;
        boolean lower=moving||near!=null;
        lines(here,facing,lower);
    }
    private void lines(LatLng here,float facing,boolean lower){
        double[] now=area==null?null:Lines.local(here.getLatitude(),here.getLongitude(),area.getLatitude(),area.getLongitude());
        if((now==null || Math.hypot(now[0],now[1])>EDGE_LEFT) && !loading && SystemClock.elapsedRealtime()>=nextArea){
            // Look ahead while moving, so that one area lasts longer.
            double lead=moving?200:0,angle=Math.toRadians(heading);
            LatLng next=new LatLng(here.getLatitude()+lead*Math.cos(angle)/111320,
                here.getLongitude()+lead*Math.sin(angle)/(111320*Math.cos(Math.toRadians(here.getLatitude()))));
            loading=true;
            network.execute(()->{
                String found=null;
                try{found=roads(next);}catch(IOException|JSONException|RuntimeException ignored){}
                String text=found;
                main.post(()->{
                    loading=false;
                    if(running!=this)return;
                    if(text==null){nextArea=SystemClock.elapsedRealtime()+10000;return;}
                    area=next;areaId++;sentRoad=null;sentPose="";
                    parts("a",text,",\"lat\":"+next.getLatitude()+",\"lon\":"+next.getLongitude());
                    draw();
                });
            });
        }
        if(now==null)return;
        // Without a started route an imported GPX track is shown.
        Object path=Trail.line()!=null?Trail.line():Trail.target()==null?Gpx.active:null;
        if(path!=sentRoad){
            sentRoad=path;
            parts("r",path==null?"":Lines.route(path instanceof Road?java.util.Arrays.asList(((Road)path).points):Gpx.active.points,area.getLatitude(),area.getLongitude(),AREA),"");
        }
        StringBuilder pose=new StringBuilder("{\"k\":\"p\",\"id\":"+areaId+",\"x\":"+Math.round(now[0])+",\"y\":"+Math.round(now[1])+
            ",\"h\":"+Math.round(heading/3)*3+",\"f\":"+Math.round(facing/3)*3+",\"l\":"+(lower?1:0));
        LatLng target=Trail.target();
        if(target!=null){
            double[] g=Lines.local(target.getLatitude(),target.getLongitude(),area.getLatitude(),area.getLongitude());
            if(Math.hypot(g[0],g[1])<AREA*1.5)pose.append(",\"g\":[").append(Math.round(g[0])).append(',').append(Math.round(g[1])).append(']');
        }
        String text=pose.append('}').toString();
        if(text.equals(sentPose))return;
        sentPose=text;
        worker.execute(()->write('V',text.getBytes(StandardCharsets.UTF_8)));
    }
    /** Short messages, below the 1 KB limit already used for instructions. */
    private void parts(String kind,String text,String extra){
        int size=720,count=Math.max(1,(text.length()+size-1)/size),serial=++routeSerial;
        for(int i=0;i<count;i++){
            String part=text.substring(i*size,Math.min(text.length(),(i+1)*size));
            String body="{\"k\":\""+kind+"\",\"id\":"+areaId+",\"s\":"+serial+",\"i\":"+i+",\"n\":"+count+extra+",\"d\":"+JSONObject.quote(part)+"}";
            worker.execute(()->write('V',body.getBytes(StandardCharsets.UTF_8)));
        }
    }
    /** Network thread. Same provider as the map on the phone. */
    private String roads(LatLng centre) throws IOException,JSONException {
        if(tileUrl==null)tileUrl=new JSONObject(new String(Road.get("https://tiles.openfreemap.org/planet"),StandardCharsets.UTF_8)).getJSONArray("tiles").getString(0);
        double dy=AREA/111320,dx=dy/Math.cos(Math.toRadians(centre.getLatitude()));
        int[] a=Lines.tile(centre.getLatitude()+dy,centre.getLongitude()-dx,14),b=Lines.tile(centre.getLatitude()-dy,centre.getLongitude()+dx,14);
        List<Lines.Way> ways=new java.util.ArrayList<>();
        for(int x=a[0];x<=b[0];x++)for(int y=a[1];y<=b[1];y++){
            String key=Lines.key(14,x,y);
            List<Lines.Way> known=tiles.get(key);
            if(known==null){
                known=Lines.decode(Road.get(tileUrl.replace("{z}","14").replace("{x}",""+x).replace("{y}",""+y)),14,x,y);
                tiles.put(key,known);
            }
            ways.addAll(known);
        }
        return Lines.area(ways,centre.getLatitude(),centre.getLongitude(),AREA);
    }
}
