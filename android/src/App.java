package id.arahin.app;

import android.app.Application;
import android.content.Context;
import android.content.res.*;
import android.os.LocaleList;

public class App extends Application {
    static final String LANGUAGE="language";
    @Override public void onCreate(){super.onCreate();Lang.now=wanted(this);}
    @Override public void onConfigurationChanged(Configuration next){super.onConfigurationChanged(next);language(this);}
    private static String wanted(Context c){
        LocaleList list=Resources.getSystem().getConfiguration().getLocales();
        String[] device=new String[list.size()];
        for(int i=0;i<device.length;i++)device[i]=list.get(i).getLanguage();
        return Lang.choose(c.getSharedPreferences("options",0).getString(LANGUAGE,""),device);
    }
    /** Reads the choice again. A running trip continues in the new language, also on the watch. */
    static void language(Context c){
        String next=wanted(c);
        if(next.equals(Lang.now))return;
        Lang.now=next;
        Relay.channel(c);
        Relay relay=Relay.active;
        if(relay!=null){relay.clear();relay.scan();}
        Trail.speak();
        Ride.speak();
        Mirror.speak();
    }
}
