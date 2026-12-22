package id.arahin.app;

import android.app.*;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.content.ComponentName;
import android.content.Context;
import android.os.*;
import android.service.notification.*;
import java.util.ArrayList;

public class Relay extends NotificationListenerService {
    static final int LIVE=31;
    static final String CHANNEL="directions";
    static Guide current;
    static String info="";
    static Relay active;
    static Runnable onTripChange;
    static boolean saving(Context c){return pref(c,"powerSave",false);}
    static void changed(){if(onTripChange!=null)onTripChange.run();}
    /** Android can keep the permission while the service stays unbound, for example after HyperOS refuses autostart. */
    static void reconnect(Context c){
        ComponentName me=new ComponentName(c,Relay.class);
        if(active!=null || !manager(c).isNotificationListenerAccessGranted(me))return;
        try{
            // A plain rebind is ignored unless the listener was unbound on request first.
            if(Build.VERSION.SDK_INT>=34)requestUnbind(me);
            requestRebind(me);
        }catch(RuntimeException ignored){}
    }
    final Handler handler=new Handler(Looper.getMainLooper());
    Trip trip=new Trip();
    String key;
    long timestamp;
    /** A quiet but still active Maps notification remains valid, for example at a red light. */
    final Runnable expire=this::renew;
    void renew(){
        if(key!=null && current!=null && listed(key)){
            trip.sequence++;trip.pulse=false;
            Watch.send(this,trip,current,info,false,false);
            Mirror.nav(this,trip,current,info,false,false);
            handler.postDelayed(expire,QUIET);
        }else clear();
    }
    private boolean listed(String wanted){
        try{
            StatusBarNotification[] found=getActiveNotifications(new String[]{wanted});
            return found!=null && found.length>0;
        }catch(RuntimeException e){return false;}
    }
    // Trip may suppress a repeat for 45 s and the watch drops data after 90 s, so renew before that.
    static final int QUIET=40000;
    /** Newer Maps versions leave the category empty and use this group instead. */
    static boolean navigating(Notification n){
        String group=n.getGroup();
        return Notification.CATEGORY_NAVIGATION.equals(n.category) || (group!=null && group.startsWith("navigation_status"));
    }
    static boolean pref(Context c,String name,boolean fallback) {
        return c.getSharedPreferences("options",0).getBoolean(name,fallback);
    }
    static NotificationManager manager(Context c){return c.getSystemService(NotificationManager.class);}
    static void channel(Context c){
        NotificationChannel ch=new NotificationChannel(CHANNEL,Lang.t("Directions","Petunjuk arah"),NotificationManager.IMPORTANCE_DEFAULT);
        ch.setSound(null,null);
        manager(c).createNotificationChannel(ch);
    }
    static void show(Context c, Guide guide,String summary,int id,Trip trip) {
        boolean pulse=trip.pulse && pref(c,"buzz",true);
        Watch.send(c,trip,guide,summary,false,pulse);
        Mirror.nav(c,trip,guide,summary,false,pulse);
        boolean saving=saving(c);
        if(saving && Watch.reached(c)){
            manager(c).cancel(id);
            return;
        }
        if(!saving && pulse && pref(c,"phoneBuzz",false)) {
            Vibrator v=c.getSystemService(Vibrator.class);
            if(v!=null && v.hasVibrator()) v.vibrate(VibrationEffect.createOneShot(guide.meters()<=50?380:140,-1));
        }
        channel(c);
        NotificationManager nm=manager(c);
        if(!nm.areNotificationsEnabled()) return;
        String body=pref(c,"street",true)?guide.detail:"";
        if(!summary.isEmpty()) body+=(body.isEmpty()?"":"  •  ")+summary;
        String title=guide.symbol()+" "+guide.title;
        Notification msg=new Notification.Builder(c,CHANNEL)
            .setLargeIcon(original).setSmallIcon(R.drawable.m_notification).setContentTitle(title)
            .setContentText(body).setStyle(new Notification.BigTextStyle().bigText(body))
            .setCategory(Notification.CATEGORY_NAVIGATION).setVisibility(Notification.VISIBILITY_PRIVATE)
            .setLocalOnly(Watch.phoneOnly(c)).setTimeoutAfter(90000).setOnlyAlertOnce(saving || !pulse).build();
        nm.notify(id,msg);
    }
    /** Shows whether the watch app on the phone forwards our notifications. */
    static void test(Context c){
        channel(c);
        manager(c).notify(43,new Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.m_notification)
            .setContentTitle(Lang.t("Arahin test","Uji Arahin")).setContentText(Lang.t("Directions will look like this on your watch.","Petunjuk arah akan tampil seperti ini di jam."))
            .setCategory(Notification.CATEGORY_NAVIGATION).setTimeoutAfter(60000).build());
    }
    static Bitmap original;
    void readIcon(Notification n,Guide g) {
        original=null;
        if(!g.symbol().isEmpty() || n.getLargeIcon()==null)return;
        try {
            Icon icon=n.getLargeIcon();
            if(Build.VERSION.SDK_INT>=28 && icon.getType()!=Icon.TYPE_BITMAP &&
               icon.getType()!=Icon.TYPE_ADAPTIVE_BITMAP && icon.getType()!=Icon.TYPE_RESOURCE)return;
            Drawable drawable=icon.loadDrawable(this);
            if(drawable==null)return;
            Bitmap image=Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888);
            drawable.setBounds(0,0,96,96);
            drawable.draw(new Canvas(image));
            int[] pixels=new int[576];
            Bitmap.createScaledBitmap(image,24,24,true).getPixels(pixels,0,24,0,0,24,24);
            g.glyph=Glyph.pack(pixels);
            original=image;
        }catch(RuntimeException ignored){ original=null; }
    }
    void clear(){
        handler.removeCallbacks(expire);
        if(key!=null){ trip.sequence++; Watch.send(this,trip,null,"",false,false); Mirror.nav(this,trip,null,"",false,false); }
        original=null; key=null; timestamp=0; current=null; info=""; trip=new Trip();
        manager(this).cancel(LIVE);changed();
    }
    @Override public void onListenerConnected(){
        active=this; clear(); Watch.resume(this); scan();
    }
    void scan(){
        if(!pref(this,"enabled",true))return;
        StatusBarNotification[] list=getActiveNotifications();
        if(list!=null) for(StatusBarNotification item:list)
            onNotificationPosted(item);
    }
    @Override public void onListenerDisconnected(){active=null;clear();}
    @Override public void onDestroy(){if(active==this){active=null;clear();}super.onDestroy();}
    @Override public void onNotificationRemoved(StatusBarNotification item){
        if(item.getKey().equals(key)){
            handler.removeCallbacks(expire);
            handler.postDelayed(expire,900);
        }
    }
    @Override public void onNotificationPosted(StatusBarNotification item){
        if(!Guide.MAPS.equals(item.getPackageName()) || !pref(this,"enabled",true) || item.getPostTime()<timestamp)return;
        Notification n=item.getNotification();
        if((n.flags & Notification.FLAG_GROUP_SUMMARY)!=0 || n.extras==null)return;
        ArrayList<String> lines=new ArrayList<>();
        for(String field:new String[]{Notification.EXTRA_TITLE,Notification.EXTRA_TEXT,Notification.EXTRA_BIG_TEXT}){
            CharSequence text=n.extras.getCharSequence(field);
            if(text!=null) lines.add(text.toString());
        }
        CharSequence[] more=n.extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES);
        if(more!=null)for(CharSequence text:more)if(text!=null)lines.add(text.toString());
        Guide g=Guide.read(item.getPackageName(),item.isOngoing(),navigating(n),lines.toArray(new String[0]));
        if(g==null){if(item.getKey().equals(key))clear();return;}
        readIcon(n,g);
        if(g.detail.isEmpty() && original==null){if(item.getKey().equals(key))clear();return;}
        String extra="";
        for(String field:new String[]{Notification.EXTRA_SUB_TEXT,Notification.EXTRA_INFO_TEXT}){
            CharSequence text=n.extras.getCharSequence(field);
            if(text!=null)extra+=" "+text;
        }
        info=pref(this,"eta",true)?Guide.summary(extra):"";
        boolean started=current==null;
        current=g; key=item.getKey(); timestamp=item.getPostTime();
        handler.removeCallbacks(expire);
        handler.postDelayed(expire,QUIET);
        if(trip.update(g,info,SystemClock.elapsedRealtime(),saving(this)))show(this,g,info,LIVE,trip);
        if(started)changed();
    }
}
