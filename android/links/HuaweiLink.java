package id.arahin.app;

import android.app.Activity;
import android.content.Context;
import com.huawei.wearengine.*;
import com.huawei.wearengine.auth.AuthCallback;
import com.huawei.wearengine.auth.Permission;
import com.huawei.wearengine.common.WearEngineErrorCode;
import com.huawei.wearengine.device.Device;
import com.huawei.wearengine.p2p.*;

/** Wear Engine. Needs an app id from Huawei and the certificate of our watch app. */
final class HuaweiLink extends Link {
    HuaweiLink(){super("huawei","Huawei watch","Jam Huawei","Huawei Health","com.huawei.health");}
    @Override String missing(){return BuildConfig.HUAWEI_READY?null:Lang.t("The Huawei app identity is not set up yet","Identitas aplikasi Huawei belum dikonfigurasi");}
    /** Without an app id Huawei Health 17 answers with an internal error. Other errors, such as a missing sign-in, are still useful. */
    @Override void look(Context c,Done done){
        HiWear.getDeviceClient(c).hasAvailableDevices().addOnSuccessListener(found->{
            if(Boolean.TRUE.equals(found))done.done(false,"Huawei Health has a paired watch. A direct connection is not possible yet, because Arahin has no Huawei app ID.",
                "Huawei Health memiliki jam yang dipasangkan. Sambungan langsung belum bisa, karena Arahin belum punya ID aplikasi Huawei.");
            else done.done(false,"Huawei Health has no paired watch","Belum ada jam yang dipasangkan di Huawei Health");
        }).addOnFailureListener(e->{
            if(e instanceof WearEngineException && ((WearEngineException)e).getErrorCode()==WearEngineErrorCode.ERROR_CODE_INTERNAL_ERROR)
                done.done(false,"Huawei Health answered but refused the direct connection. Arahin has no Huawei app ID yet.",
                    "Huawei Health menjawab, tetapi menolak sambungan langsung. Arahin belum punya ID aplikasi Huawei.");
            else failed(e,done);
        });
    }
    @Override long patience(){return missing()==null?60000:20000;}
    /** Permission, then the connected watch, then a ping to our watch app. */
    @Override void connect(Activity a,Done done){
        Context c=a.getApplicationContext();
        HiWear.getAuthClient(a).checkPermission(Permission.DEVICE_MANAGER).addOnSuccessListener(has->{
            if(Boolean.TRUE.equals(has)){ping(c,done);return;}
            HiWear.getAuthClient(a).requestPermission(new AuthCallback(){
                public void onOk(Permission[] granted){
                    for(Permission p:granted)if(Permission.DEVICE_MANAGER.equals(p)){ping(c,done);return;}
                    onCancel();
                }
                public void onCancel(){done.done(false,"Device access not granted yet","Izin perangkat belum diberikan");}
            },Permission.DEVICE_MANAGER).addOnFailureListener(e->failed(e,done));
        }).addOnFailureListener(e->failed(e,done));
    }
    private interface Found{void use(Device device);}
    private void find(Context c,Found use,Done done){
        HiWear.getDeviceClient(c).getBondedDevices().addOnSuccessListener(devices->{
            Device match=null;
            for(Device d:devices)if(d.isConnected()){
                if(match!=null){done.done(false,"Two Huawei watches are connected","Ada dua jam Huawei terhubung");return;}
                match=d;
            }
            if(match==null)done.done(false,"No Huawei watch connected","Jam Huawei tidak terhubung");
            else use.use(match);
        }).addOnFailureListener(e->failed(e,done));
    }
    private static P2pClient peer(Context c){
        return HiWear.getP2pClient(c).setPeerPkgName("id.arahin.watch").setPeerFingerPrint(BuildConfig.WATCH_CERT);
    }
    private void ping(Context c,Done done){
        find(c,watch->{
            try{
                peer(c).ping(watch,code->{
                    if(code==WearEngineErrorCode.ERROR_CODE_P2P_WATCH_APP_RUNNING)done.done(true,"Huawei watch connected","Jam Huawei tersambung");
                    else if(code==WearEngineErrorCode.ERROR_CODE_P2P_WATCH_APP_NOT_RUNNING)done.done(true,"Huawei watch connected. Open Arahin on the watch.","Jam Huawei tersambung. Buka Arahin di jam.");
                    else if(code==WearEngineErrorCode.ERROR_CODE_P2P_WATCH_APP_NOT_EXIT)done.done(false,"Arahin is not on the Huawei watch yet","Arahin belum ada di jam Huawei");
                    else done.done(false,"The Huawei watch does not answer","Jam Huawei tidak menjawab");
                }).addOnFailureListener(e->failed(e,done));
            }catch(RuntimeException e){failed(e,done);}
        },done);
    }
    private static void failed(Exception e,Done done){
        switch(e instanceof WearEngineException?((WearEngineException)e).getErrorCode():-1){
            case WearEngineErrorCode.ERROR_CODE_UNINSTALL_HEALTH:done.done(false,"Huawei Health is not installed","Huawei Health belum terpasang");break;
            case WearEngineErrorCode.ERROR_CODE_HEALTH_LOGOUT:done.done(false,"Sign in to Huawei Health first","Masuk dulu ke Huawei Health");break;
            case WearEngineErrorCode.ERROR_CODE_UNBOUND_DEVICE:done.done(false,"Huawei Health has no paired watch","Belum ada jam yang dipasangkan di Huawei Health");break;
            case WearEngineErrorCode.ERROR_CODE_HEALTH_VERSION_IS_LOW:done.done(false,"Update Huawei Health","Perbarui Huawei Health");break;
            case WearEngineErrorCode.ERROR_CODE_HEALTH_NOT_AUTO_START:case WearEngineErrorCode.ERROR_CODE_SERVER_REMOTE_BINDER:
                done.done(false,"Huawei Health is not running. Open it once, then try again.","Huawei Health tidak berjalan. Buka sekali, lalu coba lagi.");break;
            case WearEngineErrorCode.ERROR_CODE_DEVICE_IS_NOT_CONNECTED:done.done(false,"No Huawei watch connected","Jam Huawei tidak terhubung");break;
            case WearEngineErrorCode.ERROR_CODE_SCOPE_UNAUTHORIZED:done.done(false,"Huawei has not approved Arahin for a direct connection yet","Huawei belum menyetujui sambungan langsung untuk Arahin");break;
            case WearEngineErrorCode.ERROR_CODE_USER_UNAUTHORIZED_IN_HEALTH:case WearEngineErrorCode.ERROR_CODE_USER_UNAUTHORIZED_IN_WEAR_ENGINE:
                done.done(false,"Device access not granted yet","Izin perangkat belum diberikan");break;
            default:done.done(false,"Check Huawei Health and the watch","Periksa Huawei Health dan jam");
        }
    }
    @Override void send(Context c,byte[] data,Done done){
        find(c,watch->{
            try{
                peer(c).send(watch,new Message.Builder().setPayload(data).build(),new SendCallback(){
                    public void onSendProgress(long bytes){}
                    public void onSendResult(int code){done.done(code==207,code==207?"Message sent":"Open Arahin on the watch",code==207?"Pesan terkirim":"Buka Arahin di jam");}
                }).addOnFailureListener(e->failed(e,done));
            }catch(RuntimeException e){failed(e,done);}
        },done);
    }
    @Override String help(Context c){return Lang.t("In Huawei Health, open Devices → your watch → Notifications, then turn on Arahin.\n\nThe direct connection uses Wear Engine and the Arahin watch app for the GT and Fit series.",
        "Di Huawei Health, buka Perangkat → jam Anda → Notifikasi, lalu aktifkan Arahin.\n\nSambungan langsung memakai Wear Engine dan aplikasi jam Arahin untuk seri GT dan Fit.");}
}
