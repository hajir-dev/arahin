package id.arahin.app;

import android.app.Activity;
import android.content.Context;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.wearable.*;
import java.util.Set;
import java.util.concurrent.atomic.*;

/** Wear OS Data Layer. Reaches only our own watch app with the same package and signature. */
final class WearLink extends Link {
    static final String PATH="/arahin/guide",APP="arahin_watch";
    WearLink(){super("wear","Wear OS watch","Jam Wear OS",null,"com.google.android.apps.wear.companion","com.samsung.android.app.watchmanager","com.google.android.wearable.app","com.google.android.wearable.app.cn");}
    @Override String companion(){return Lang.t("the Wear OS app","aplikasi Wear OS");}
    private Task<CapabilityInfo> find(Context c){
        return Wearable.getCapabilityClient(c).getCapability(APP,CapabilityClient.FILTER_REACHABLE);
    }
    @Override void connect(Activity a,Done done){
        find(a.getApplicationContext()).addOnSuccessListener(found->done.done(!found.getNodes().isEmpty(),
                found.getNodes().isEmpty()?"Arahin is not on the Wear OS watch yet":"Wear OS watch connected",
                found.getNodes().isEmpty()?"Arahin belum ada di jam Wear OS":"Jam Wear OS tersambung"))
            .addOnFailureListener(e->done.done(false,"Check Google Play services and the watch","Periksa layanan Google Play dan jam"));
    }
    @Override void send(Context c,byte[] data,Done done){
        find(c).addOnSuccessListener(found->{
            Set<Node> nodes=found.getNodes();
            if(nodes.isEmpty()){done.done(false,"Wear OS watch out of reach","Jam Wear OS tidak terjangkau");return;}
            // More than one watch may be worn or on a charger. One confirmation is enough.
            AtomicInteger left=new AtomicInteger(nodes.size());AtomicBoolean told=new AtomicBoolean();
            for(Node n:nodes)Wearable.getMessageClient(c).sendMessage(n.getId(),PATH,data).addOnCompleteListener(t->{
                if(t.isSuccessful() && told.compareAndSet(false,true))done.done(true,"Message sent","Pesan terkirim");
                if(left.decrementAndGet()==0 && told.compareAndSet(false,true))done.done(false,"Message to the watch failed","Pesan ke jam gagal");
            });
        }).addOnFailureListener(e->done.done(false,"Check Google Play services and the watch","Periksa layanan Google Play dan jam"));
    }
    @Override String help(Context c){return Lang.t("A Wear OS watch shows phone notifications automatically. Check that Arahin is not turned off in your watch app (Galaxy Wearable, Pixel Watch or another one).\n\nThe direct connection needs the Wear OS version of Arahin on the watch.",
        "Jam Wear OS menampilkan notifikasi HP secara otomatis. Periksa bahwa Arahin tidak dimatikan di aplikasi jam Anda (Galaxy Wearable, Pixel Watch atau lainnya).\n\nSambungan langsung memerlukan aplikasi Arahin versi Wear OS di jam.");}
}
