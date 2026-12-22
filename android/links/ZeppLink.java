package id.arahin.app;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import java.io.IOException;

/** Zepp OS has no phone SDK. Our part inside the Zepp app collects the newest message from this phone. */
final class ZeppLink extends Link {
    private Feed feed;
    private volatile Done waiting;
    ZeppLink(){super("zepp","Amazfit watch","Jam Amazfit","Zepp","com.huami.watch.hmwatchmanager");}
    /** Other apps on the phone can also open the local port, so every request must carry this code. */
    static String code(Context c){
        SharedPreferences p=c.getSharedPreferences("options",0);
        String code=p.getString("zeppCode","");
        if(code.isEmpty()){code=Feed.code();p.edit().putString("zeppCode",code).apply();}
        return code;
    }
    synchronized boolean open(Context c){
        if(feed!=null)return true;
        try{
            feed=new Feed(Feed.PORT,code(c),()->{
                Done now=waiting;waiting=null;
                if(now!=null)now.done(true,"Received by the watch","Diambil oleh jam");
            });
            return true;
        }catch(IOException e){return false;}
    }
    @Override void connect(Activity a,Done done){
        boolean open=open(a.getApplicationContext());
        if(open)done.done(true,"Open Arahin on the Amazfit watch","Buka Arahin di jam Amazfit");
        else done.done(false,"The local connection could not be opened","Sambungan lokal gagal dibuka");
    }
    @Override synchronized void send(Context c,byte[] data,Done done){
        if(!open(c)){done.done(false,"The local connection could not be opened","Sambungan lokal gagal dibuka");return;}
        Watch.say("Waiting for the Amazfit watch","Menunggu jam Amazfit");
        waiting=done;feed.put(data);
    }
    @Override synchronized void stop(Context c){waiting=null;if(feed!=null)feed.close();feed=null;}
    @Override String help(Context c){return Lang.t("In Zepp, open Profile → your watch → App notifications, then turn on Arahin.\n\nThe direct connection needs the Arahin app on a watch with Zepp OS 3 or newer. In Zepp, open the settings of the Arahin app and enter this code once:\n\n",
        "Di Zepp, buka Profil → jam Anda → Notifikasi aplikasi, lalu aktifkan Arahin.\n\nSambungan langsung memerlukan aplikasi Arahin di jam dengan Zepp OS 3 atau lebih baru. Di Zepp, buka pengaturan aplikasi Arahin dan masukkan kode ini sekali:\n\n")+code(c)+"\n\n"+Lang.t("Zepp must keep running in the background.","Zepp harus tetap berjalan di latar belakang.");}
}
