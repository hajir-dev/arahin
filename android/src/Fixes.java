package id.arahin.app;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.*;
import android.os.*;
import java.util.function.Consumer;

/** GPS and network positions. A recent precise fix is not replaced by a coarser one. */
final class Fixes implements LocationListener {
    private final Consumer<Location> out;
    private LocationManager manager;
    Location last;
    Fixes(Consumer<Location> out){this.out=out;}
    static long age(Location fix){return (SystemClock.elapsedRealtimeNanos()-fix.getElapsedRealtimeNanos())/1000000;}
    @SuppressLint("MissingPermission")
    void start(Context c){
        if(manager!=null)return;
        LocationManager m=c.getSystemService(LocationManager.class);
        for(String name:new String[]{"gps","network"}){
            if(!m.getAllProviders().contains(name))continue;
            try{
                Location known=m.getLastKnownLocation(name);
                if(known!=null && age(known)<600000)onLocationChanged(known);
                m.requestLocationUpdates(name,1000,0,this,Looper.getMainLooper());
                manager=m;
            }catch(SecurityException approximateOnly){}
        }
    }
    void stop(){if(manager!=null)manager.removeUpdates(this);manager=null;}
    public void onLocationChanged(Location next){
        if(last!=null){
            long newer=(next.getElapsedRealtimeNanos()-last.getElapsedRealtimeNanos())/1000000;
            if(newer<0||(newer<10000&&next.getAccuracy()>last.getAccuracy()*1.5f))return;
        }
        // Some GPS drivers report exactly 0 when the direction is unknown.
        if(next.hasBearing() && next.getBearing()==0){next=new Location(next);next.removeBearing();}
        last=next;out.accept(next);
    }
    // Before API 30 these callbacks have no default implementation.
    public void onProviderEnabled(String name){}
    public void onProviderDisabled(String name){}
    public void onStatusChanged(String name,int status,Bundle extras){}
}
