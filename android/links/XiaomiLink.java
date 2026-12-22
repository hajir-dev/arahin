package id.arahin.app;

import android.app.Activity;
import android.content.Context;
import com.xiaomi.xms.wearable.Wearable;
import com.xiaomi.xms.wearable.auth.Permission;
import com.xiaomi.xms.wearable.node.Node;
import java.util.List;

/** Xiaomi wearable SDK through Mi Fitness. The watch app has our package name and is signed with the same key. */
final class XiaomiLink extends Link {
    XiaomiLink(){super("xiaomi","Xiaomi / Redmi watch","Jam Xiaomi / Redmi","Mi Fitness","com.xiaomi.wearable","com.mi.health");}
    /** Mi Fitness may ask for permission first. */
    @Override long patience(){return 60000;}
    private interface Found{void use(Node node);}
    private void find(Context c,Found use,Done done){
        if(installed(c)==null){done.done(false,"Mi Fitness is not installed","Mi Fitness belum terpasang");return;}
        Wearable.getNodeApi(c).getConnectedNodes().addOnSuccessListener(nodes->{
            if(nodes==null || nodes.isEmpty())done.done(false,"No Xiaomi watch connected","Jam Xiaomi tidak terhubung");
            else use.use(nodes.get(0));
        }).addOnFailureListener(e->done.done(false,"Check Mi Fitness and the watch","Periksa Mi Fitness dan jam"));
    }
    @Override void connect(Activity a,Done done){
        Context c=a.getApplicationContext();
        find(c,node->Wearable.getAuthApi(c).requestPermission(node.id,Permission.DEVICE_MANAGER).addOnSuccessListener(granted->{
            if(granted==null || granted.length==0){done.done(false,"Device access not granted yet","Izin perangkat belum diberikan");return;}
            Wearable.getNodeApi(c).isWearAppInstalled(node.id)
                .addOnSuccessListener(has->{
                    if(Boolean.TRUE.equals(has))done.done(true,"Xiaomi watch connected. Open Arahin on the watch.","Jam Xiaomi tersambung. Buka Arahin di jam.");
                    else done.done(false,"Arahin is not on the Xiaomi watch yet","Arahin belum ada di jam Xiaomi");
                })
                .addOnFailureListener(e->done.done(false,"The watch app could not be checked","Aplikasi jam tidak dapat diperiksa"));
        }).addOnFailureListener(e->done.done(false,"Device access not granted yet","Izin perangkat belum diberikan")),done);
    }
    @Override void send(Context c,byte[] data,Done done){
        find(c,node->Wearable.getMessageApi(c).sendMessage(node.id,data)
            .addOnSuccessListener(v->done.done(true,"Message sent","Pesan terkirim"))
            .addOnFailureListener(e->done.done(false,"Open Arahin on the Xiaomi watch","Buka Arahin di jam Xiaomi")),done);
    }
    @Override String help(Context c){return Lang.t("In Mi Fitness, open Device → App notifications, then turn on Arahin.\n\nThe direct connection needs the Arahin app on the watch. Not every Xiaomi watch or band accepts third-party apps. Notification mode still works.",
        "Di Mi Fitness, buka Perangkat → Notifikasi aplikasi, lalu aktifkan Arahin.\n\nSambungan langsung memerlukan aplikasi Arahin di jam. Tidak semua jam dan gelang Xiaomi menerima aplikasi pihak ketiga. Mode notifikasi tetap bisa dipakai.");}
}
