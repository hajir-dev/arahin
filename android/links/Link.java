package id.arahin.app;

import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;

/** One watch platform. Watch picks the link, retries and keeps only the newest message. */
abstract class Link {
    interface Done {void done(boolean ok,String en,String id);}
    /** Stored in the settings, never shown. */
    final String id;
    private final String en,name;
    /** App of the watch maker on the phone. */
    private final String companion;
    final String[] packages;
    Link(String id,String en,String name,String companion,String... packages){
        this.id=id;this.en=en;this.name=name;this.companion=companion;this.packages=packages;
    }
    String label(){return Lang.t(en,name);}
    String companion(){return companion;}
    /** Installed companion app, or null. */
    String installed(Context c){
        for(String name:packages)try{
            c.getPackageManager().getPackageInfo(name,0);return name;
        }catch(PackageManager.NameNotFoundException ignored){}
        return null;
    }
    /** Why this build cannot connect directly, or null. */
    String missing(){return null;}
    /** Asks for the permission of the platform and looks for the watch. */
    abstract void connect(Activity a,Done done);
    abstract void send(Context c,byte[] data,Done done);
    void stop(Context c){}
    /** Steps for the notification mode and for the watch app. */
    abstract String help(Context c);
}
