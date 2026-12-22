package id.arahin.app;

import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import org.json.JSONException;

/** Sends to the chosen watch platform. Without a direct connection the companion app forwards our notification. */
final class Watch {
    static final Handler main=new Handler(Looper.getMainLooper());
    static final Link[] LINKS={new HuaweiLink(),new ZeppLink(),new GarminLink(),new WearLink(),new XiaomiLink()};
    /** Both languages, because the user can switch while the status stays. */
    private static volatile String[] status={"Not connected yet","Belum tersambung"};
    static String status(){String[] s=status;return Lang.t(s[0],s[1]);}
    static void say(String en,String id){status=new String[]{en,id};}
    static volatile long generation;
    private static volatile Link chosen;
    /** Last time the platform confirmed a message. */
    private static volatile long confirmed;

    static Link link(Context c){
        Link now=chosen;
        if(now!=null)return now;
        String id=c.getSharedPreferences("options",0).getString("watch","");
        for(Link l:LINKS)if(l.id.equals(id))return chosen=l;
        // Nothing chosen yet: follow the companion app that is installed. Not stored, so a later install still counts.
        for(Link l:LINKS)if(l.installed(c)!=null)return l;
        return LINKS[0];
    }
    /** The first launch asks once. A watch chosen in an earlier version counts as an answer. */
    static boolean asked(Context c){
        android.content.SharedPreferences p=c.getSharedPreferences("options",0);
        return p.contains("watch") || p.getBoolean("watchLater",false);
    }
    static void later(Context c){c.getSharedPreferences("options",0).edit().putBoolean("watchLater",true).apply();}
    static void choose(Context c,Link next){
        Link old=link(c);
        c.getSharedPreferences("options",0).edit().putString("watch",next.id).apply();
        chosen=next;
        if(old==next)return;
        c.getSharedPreferences("options",0).edit().putBoolean("direct",false).apply();
        generation++;confirmed=0;say("Not connected yet","Belum tersambung");
        old.stop(c.getApplicationContext());
    }
    static boolean enabled(Context c){return Relay.pref(c,"direct",false) && link(c).missing()==null;}
    /** The watch app really receives messages, so the notification is not needed as a fallback. */
    static boolean reached(Context c){return enabled(c) && confirmed!=0 && SystemClock.elapsedRealtime()-confirmed<60000;}
    /** Wear OS copies phone notifications by itself, which would show every instruction twice. */
    static boolean phoneOnly(Context c){return link(c) instanceof WearLink && reached(c);}

    /** Notification mode, chosen by the user. */
    static void disconnect(Context c){result(c,false,"Notification mode","Mode notifikasi");link(c).stop(c.getApplicationContext());}
    private static void result(Context c,boolean active,String en,String id){
        generation++;confirmed=0;say(en,id);
        c.getSharedPreferences("options",0).edit().putBoolean("direct",active).apply();
    }
    /** Tries the direct connection of the chosen watch and answers once. After a failure notifications stay in use. */
    static void connect(Activity a,Link.Done report){
        Context c=a.getApplicationContext();
        Link l=link(c);
        boolean[] told={false};
        Link.Done once=(ok,en,id)->main.post(()->{
            if(told[0])return;
            told[0]=true;
            if(l!=link(c))return;
            result(c,ok,en,id);
            if(!ok)l.stop(c);
            report.done(ok,en,id);
        });
        // Wear OS has no single companion app, Google Play services answers for it.
        if(l.installed(c)==null && !(l instanceof WearLink)){once.done(false,l.companion()+" is not installed on this phone",l.companion()+" belum terpasang di HP ini");return;}
        main.postDelayed(()->once.done(false,"No answer from "+l.companion(),"Tidak ada jawaban dari "+l.companion()),l.patience());
        try{if(l.missing()==null)l.connect(a,once);else l.look(c,once);}
        catch(RuntimeException e){once.done(false,l.companion()+" is not available",l.companion()+" tidak tersedia");}
    }
    /** Links that wait for the watch must be open before the first message. */
    static void resume(Context c){if(enabled(c) && link(c) instanceof ZeppLink)((ZeppLink)link(c)).open(c.getApplicationContext());}

    static void send(Context context,Trip trip,Guide g,String summary,boolean demo,boolean buzz){
        if(!enabled(context))return;
        Context c=context.getApplicationContext();
        try{
            byte[] body=Packet.encode(trip,g,summary,demo,buzz,Relay.pref(c,"street",true),
                                      Relay.saving(c)||Gpx.active==null?new int[0]:Gpx.active.route,System.currentTimeMillis());
            attempt(c,link(c),body,++generation,0);
        }catch(JSONException e){say("Message format failed","Format pesan gagal");}
    }
    private static void attempt(Context c,Link l,byte[] data,long token,int count){
        if(token!=generation || !enabled(c))return;
        say("Sending to "+l.label(),"Mengirim ke "+l.label());
        Link.Done done=(ok,en,id)->main.post(()->{
            if(token!=generation)return;
            say(en,id);
            if(ok){confirmed=SystemClock.elapsedRealtime();return;}
            confirmed=0;
            if(count<2)main.postDelayed(()->attempt(c,l,data,token,count+1),count==0?1200:3500);
        });
        try{l.send(c,data,done);}catch(RuntimeException e){done.done(false,"Check "+l.companion(),"Periksa "+l.companion());}
    }
}
