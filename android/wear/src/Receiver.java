package id.arahin.watch;

import android.app.*;
import android.content.*;
import android.content.res.Resources;
import android.os.*;
import com.google.android.gms.wearable.*;

/** Runs for each message, also while the app is closed. */
public class Receiver extends WearableListenerService {
    static final String PATH="/arahin/guide";
    static final int NOTE=1;
    static volatile Frame latest;
    /** Set while the screen of the app is visible. */
    static volatile Runnable shown;

    /** The language of the phone app once it is known, before that the language of the watch. */
    static String say(Context c,String en,String id){
        String known=c.getSharedPreferences("options",0).getString("lang","");
        if(known.isEmpty()){
            LocaleList list=Resources.getSystem().getConfiguration().getLocales();
            for(int i=0;i<list.size() && known.isEmpty();i++){
                String code=list.get(i).getLanguage();
                if(code.equals("in") || code.equals("id"))known="id";else if(code.equals("en"))known="en";
            }
        }
        return known.equals("id")?id:en;
    }
    @Override public void onMessageReceived(MessageEvent event){if(PATH.equals(event.getPath()))accept(this,event.getData());}
    static synchronized void accept(Context c,byte[] data){
        Frame before=latest,next=Frame.read(before,data,System.currentTimeMillis());
        if(next==null)return;
        latest=next;
        if(next.lang.equals("id") || next.lang.equals("en"))c.getSharedPreferences("options",0).edit().putString("lang",next.lang).apply();
        NotificationManager notes=c.getSystemService(NotificationManager.class);
        if(next.buzz && !next.end){
            Vibrator v=c.getSystemService(Vibrator.class);
            if(v!=null)v.vibrate(VibrationEffect.createOneShot(250,VibrationEffect.DEFAULT_AMPLITUDE));
        }
        Runnable view=shown;
        if(view!=null)new Handler(Looper.getMainLooper()).post(view);
        if(next.end || view!=null){notes.cancel(NOTE);return;}
        // Android does not let a service open the screen by itself. The notification does it with one tap.
        notes.createNotificationChannel(new NotificationChannel("guide",say(c,"Directions","Petunjuk arah"),NotificationManager.IMPORTANCE_HIGH));
        String[] words=next.words();
        notes.notify(NOTE,new Notification.Builder(c,"guide").setSmallIcon(R.drawable.m_notification)
            .setContentTitle((next.arrow+" "+words[0]).trim()).setContentText(words[1])
            .setCategory(Notification.CATEGORY_NAVIGATION).setOnlyAlertOnce(true).setTimeoutAfter(90000)
            .setContentIntent(PendingIntent.getActivity(c,0,new Intent(c,Face.class),PendingIntent.FLAG_IMMUTABLE)).build());
    }
}
