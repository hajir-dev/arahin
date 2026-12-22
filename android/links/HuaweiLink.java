package id.arahin.app;

import android.app.Activity;
import android.content.Context;
import com.huawei.wearengine.HiWear;
import com.huawei.wearengine.auth.AuthCallback;
import com.huawei.wearengine.auth.Permission;
import com.huawei.wearengine.device.Device;
import com.huawei.wearengine.p2p.*;

/** Wear Engine. Needs an app id from Huawei and the certificate of our watch app. */
final class HuaweiLink extends Link {
    HuaweiLink(){super("huawei","Huawei watch","Jam Huawei","Huawei Health","com.huawei.health");}
    @Override String missing(){return BuildConfig.HUAWEI_READY?null:Lang.t("The Huawei app identity is not set up yet","Identitas aplikasi Huawei belum dikonfigurasi");}
    @Override void connect(Activity a,Done done){
        HiWear.getAuthClient(a).requestPermission(new AuthCallback(){
            public void onOk(Permission[] granted){
                for(Permission p:granted)if(Permission.DEVICE_MANAGER.equals(p)){done.done(true,"Access granted. Open Arahin on the watch.","Izin diberikan. Buka Arahin di jam.");return;}
                onCancel();
            }
            public void onCancel(){done.done(false,"Device access not granted yet","Izin perangkat belum diberikan");}
        },Permission.DEVICE_MANAGER).addOnFailureListener(e->done.done(false,"Check Huawei Health and device access","Periksa Huawei Health dan izin perangkat"));
    }
    @Override void send(Context c,byte[] data,Done done){
        HiWear.getDeviceClient(c).getBondedDevices().addOnSuccessListener(devices->{
            Device match=null;
            for(Device d:devices)if(d.isConnected()){
                if(match!=null){done.done(false,"Two Huawei watches are connected","Ada dua jam Huawei terhubung");return;}
                match=d;
            }
            if(match==null){done.done(false,"No Huawei watch connected","Jam Huawei tidak terhubung");return;}
            try{
                P2pClient client=HiWear.getP2pClient(c);
                client.setPeerPkgName("id.arahin.watch");
                client.setPeerFingerPrint(BuildConfig.WATCH_CERT);
                client.send(match,new Message.Builder().setPayload(data).build(),new SendCallback(){
                    public void onSendProgress(long bytes){}
                    public void onSendResult(int code){done.done(code==207,code==207?"Message sent":"Open Arahin on the watch",code==207?"Pesan terkirim":"Buka Arahin di jam");}
                }).addOnFailureListener(e->done.done(false,"Check the connection and the watch app","Periksa koneksi dan aplikasi jam"));
            }catch(RuntimeException e){done.done(false,"Check the connection and the watch app","Periksa koneksi dan aplikasi jam");}
        }).addOnFailureListener(e->done.done(false,"Check Huawei Health","Periksa Huawei Health"));
    }
    @Override String help(Context c){return Lang.t("In Huawei Health, open Devices → your watch → Notifications, then turn on Arahin.\n\nThe direct connection uses Wear Engine and the Arahin watch app for the GT and Fit series.",
        "Di Huawei Health, buka Perangkat → jam Anda → Notifikasi, lalu aktifkan Arahin.\n\nSambungan langsung memakai Wear Engine dan aplikasi jam Arahin untuk seri GT dan Fit.");}
}
