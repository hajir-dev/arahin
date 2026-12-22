package id.arahin.app;

import android.app.Activity;
import android.content.Context;
import com.garmin.android.connectiq.*;
import com.garmin.android.connectiq.exception.*;
import org.json.JSONException;
import java.util.*;

/** Connect IQ through Garmin Connect. Main thread only, apart from the callbacks of the SDK. */
final class GarminLink extends Link {
    /** Same id as watch/garmin/manifest.xml. */
    static final String APP="6d1f0c5e8a3b4f27b9c2e47a5d90f813";
    private ConnectIQ sdk;
    private boolean ready;
    private IQApp app;
    private long device;
    GarminLink(){super("garmin","Garmin watch","Jam Garmin","Garmin Connect","com.garmin.android.apps.connectmobile");}

    private void open(Context c,Runnable next,Done done){
        if(ready){next.run();return;}
        sdk=ConnectIQ.getInstance(c,ConnectIQ.IQConnectType.WIRELESS);
        sdk.initialize(c,false,new ConnectIQ.ConnectIQListener(){
            public void onSdkReady(){Watch.main.post(()->{ready=true;next.run();});}
            public void onInitializeError(ConnectIQ.IQSdkErrorStatus error){
                ready=false;
                if(error==ConnectIQ.IQSdkErrorStatus.GCM_NOT_INSTALLED)done.done(false,"Garmin Connect is not installed","Garmin Connect belum terpasang");
                else if(error==ConnectIQ.IQSdkErrorStatus.GCM_UPGRADE_NEEDED)done.done(false,"Update Garmin Connect","Perbarui Garmin Connect");
                else done.done(false,"Garmin Connect does not respond","Garmin Connect tidak menjawab");
            }
            public void onSdkShutDown(){ready=false;app=null;}
        });
    }
    private interface Found{void use(IQDevice device,IQApp app) throws InvalidStateException,ServiceUnavailableException;}
    private void find(Context c,Found use,Done done){
        open(c,()->{
            try{
                List<IQDevice> all=sdk.getConnectedDevices();
                if(all==null || all.isEmpty()){done.done(false,"No Garmin watch connected","Jam Garmin tidak terhubung");return;}
                if(all.size()>1){done.done(false,"Two Garmin watches are connected","Ada dua jam Garmin terhubung");return;}
                IQDevice one=all.get(0);
                if(app!=null && device==one.getDeviceIdentifier()){use.use(one,app);return;}
                sdk.getApplicationInfo(APP,one,new ConnectIQ.IQApplicationInfoListener(){
                    public void onApplicationInfoReceived(IQApp found){Watch.main.post(()->{
                        app=found;device=one.getDeviceIdentifier();
                        try{use.use(one,found);}catch(InvalidStateException|ServiceUnavailableException e){lost(done);}
                    });}
                    public void onApplicationNotInstalled(String id){done.done(false,"Arahin is not on the Garmin watch yet","Arahin belum ada di jam Garmin");}
                });
            }catch(InvalidStateException|ServiceUnavailableException e){lost(done);}
        },done);
    }
    private void lost(Done done){ready=false;app=null;done.done(false,"Garmin Connect disconnected","Garmin Connect terputus");}
    @Override void connect(Activity a,Done done){find(a.getApplicationContext(),(d,found)->done.done(true,"Garmin watch connected. Open Arahin on the watch.","Jam Garmin tersambung. Buka Arahin di jam."),done);}
    @Override void send(Context c,byte[] data,Done done){
        Map<String,Object> body;
        try{body=Packet.fields(data);}catch(JSONException e){done.done(false,"Message format failed","Format pesan gagal");return;}
        find(c,(d,found)->sdk.sendMessage(d,found,body,(to,with,result)->{
            boolean ok=result==ConnectIQ.IQMessageStatus.SUCCESS;
            if(!ok)Watch.main.post(()->app=null);
            done.done(ok,ok?"Message sent":"Open Arahin on the Garmin watch",ok?"Pesan terkirim":"Buka Arahin di jam Garmin");
        }),done);
    }
    @Override void stop(Context c){
        if(ready)try{sdk.shutdown(c);}catch(InvalidStateException|RuntimeException ignored){}
        ready=false;app=null;
    }
    @Override String help(Context c){return Lang.t("In Garmin Connect, open your device → Notifications, then allow Arahin.\n\nThe direct connection needs the Arahin app on the Garmin watch. Open it on the watch before you leave.",
        "Di Garmin Connect, buka perangkat Anda → Notifikasi, lalu izinkan Arahin.\n\nSambungan langsung memerlukan aplikasi Arahin di jam Garmin. Buka aplikasinya di jam sebelum berangkat.");}
}
