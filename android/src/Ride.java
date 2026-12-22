package id.arahin.app;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.os.*;

/** Keeps the position coming while a route runs, so that directions continue with the screen off or another app open. */
public class Ride extends Service {
    private static final int NOTE=42;
    private static final String STOP="stop";
    private static Ride running;
    private final Fixes fixes=new Fixes(now->Trail.update(this,now));

    /** Android allows this only while the app is visible, so it belongs to the Start button. */
    static void start(Context c){if(running==null)c.startForegroundService(new Intent(c,Ride.class));}
    static void stop(){if(running!=null)running.stopSelf();}
    /** The notification in the current language. */
    static void speak(){if(running!=null)Relay.manager(running).notify(NOTE,running.note());}
    @Override public IBinder onBind(Intent i){return null;}
    private Notification note(){
        Relay.manager(this).createNotificationChannel(new NotificationChannel("ride",Lang.t("Active route","Rute aktif"),NotificationManager.IMPORTANCE_LOW));
        PendingIntent stop=PendingIntent.getService(this,0,new Intent(this,Ride.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this,"ride").setSmallIcon(R.drawable.m_notification)
            .setContentTitle(Lang.t("Route is active","Rute aktif")).setContentText(Lang.t("Location is used for the directions","Lokasi dipakai untuk petunjuk arah"))
            .setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,Home.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE))
            .addAction(new Notification.Action.Builder(null,Lang.t("Stop","Berhenti"),stop).build())
            .setLocalOnly(true).setOngoing(true).setOnlyAlertOnce(true).build();
    }
    @Override public void onCreate(){
        super.onCreate();
        try{
            if(Build.VERSION.SDK_INT>=29)startForeground(NOTE,note(),ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
            else startForeground(NOTE,note());
        }catch(SecurityException e){stopSelf();return;}
        // Stopped again before Android created the service.
        if(!Trail.going){stopSelf();return;}
        running=this;fixes.start(this);
    }
    @Override public int onStartCommand(Intent i,int flags,int id){
        if(i!=null && STOP.equals(i.getAction())){Trail.stop();stopSelf();}
        return START_NOT_STICKY;
    }
    @Override public void onDestroy(){
        if(running==this)running=null;
        fixes.stop();super.onDestroy();
    }
}
