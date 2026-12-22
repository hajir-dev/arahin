package id.arahin.app;

import android.graphics.*;
import android.os.Bundle;
import org.maplibre.android.MapLibre;
import org.maplibre.android.annotations.*;
import org.maplibre.android.camera.CameraUpdateFactory;
import org.maplibre.android.geometry.*;
import org.maplibre.android.location.*;
import org.maplibre.android.location.modes.*;
import org.maplibre.android.maps.*;
import java.util.*;

final class Atlas {
    final Home home;
    final MapView view;
    private MapLibreMap map;
    private static final LatLng CENTER=new LatLng(-6.17539,106.82715);
    LatLng destination;
    String name="";
    private Road shown;
    private final java.util.List<org.maplibre.android.annotations.Polyline> path=new ArrayList<>();
    private LatLng framed;
    boolean dark,ready,dead;
    private boolean fitted;
    private Marker pin;
    private final Runnable timeout=()->{if(!ready&&!dead)offerPreview();};
    Atlas(Home h,Bundle state){
        home=h;
        MapLibre.getInstance(h);
        view=new MapView(h);
        view.onCreate(state);
        dark=Relay.pref(h,"darkMap",false);
        if(state!=null && state.containsKey("lat"))
        {destination=new LatLng(state.getDouble("lat"),state.getDouble("lon"));name=state.getString("name","");}
        if(Trail.goal!=null){destination=Trail.goal;name=Trail.name;}
        view.addOnDidFailLoadingMapListener(msg->view.post(()->{if(!dead&&!ready)offline();}));
        view.getMapAsync(m->{
            if(dead)return;
            map=m;
            UiSettings ui=m.getUiSettings();
            ui.setLogoEnabled(false);ui.setAttributionEnabled(false);ui.setCompassEnabled(false);
            ui.setRotateGesturesEnabled(false);ui.setTiltGesturesEnabled(false);
            m.setMaxZoomPreference(19);
            m.addOnCameraMoveStartedListener(why->{if(why==MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE)home.foldCredit();});
            m.addOnMapClickListener(point->{
                home.hideSearch();
                // A stray touch must not replace the goal of a running route.
                if(!ready||Trail.going)return false;
                home.end();
                destination=point;name="";place();home.picked();return true;
            });
            m.setOnMarkerClickListener(marker->{
                if(Trail.going || marker.getPosition().equals(destination))return true;
                home.end();
                destination=marker.getPosition();place();home.picked();return true;
            });
            fitted=state!=null;
            if(!fitted)m.moveCamera(CameraUpdateFactory.newLatLngZoom(CENTER,14));
            style();
        });
    }
    void save(Bundle bundle){
        view.onSaveInstanceState(bundle);
        if(destination!=null){
            bundle.putString("name",name);
            bundle.putDouble("lat",destination.getLatitude());
            bundle.putDouble("lon",destination.getLongitude());
        }
    }
    void destroy(){dead=true;view.removeCallbacks(timeout);view.onDestroy();}
    void style(){
        if(map==null)return;
        ready=false;map.clear();pin=null;
        home.mapState(false,false);
        view.removeCallbacks(timeout);view.postDelayed(timeout,12000);
        map.setStyle("https://tiles.openfreemap.org/styles/"+(dark?"dark":"bright"),s->loaded(false));
    }
    void offerPreview(){
        home.progress.setVisibility(android.view.View.GONE);
        home.theme.setEnabled(true);
        home.theme.setImageResource(R.drawable.m_map);
        home.theme.setContentDescription(Lang.t("View the path without a map","Lihat jalur tanpa peta"));
        home.theme.setTooltipText(home.theme.getContentDescription());
        home.theme.setOnClickListener(v->offline());
        home.mapNote(Lang.t("Loading map…","Memuat peta…"));
    }
    private boolean switchingOffline;
    void offline(){
        if(switchingOffline || map==null || dead)return;
        switchingOffline=true;
        view.removeCallbacks(timeout);
        map.setStyle(new Style.Builder().fromJson("{\"version\":8,\"sources\":{},\"layers\":[{\"id\":\"ground\",\"type\":\"background\",\"paint\":{\"background-color\":\"#e1eae6\"}}]}"),s->loaded(true));
    }
    private boolean plain;
    /** The street map is on screen, not the plain background. */
    boolean online(){return ready && !plain;}
    void loaded(boolean offline){
        if(dead)return;
        switchingOffline=false;
        ready=true;plain=offline;
        view.removeCallbacks(timeout);
        home.mapState(true,offline);
        render();
        boolean first=!fitted;
        if(first){fitted=true;fit(false);}
        locate(Trail.going||first&&idle());
    }
    /** No destination or GPX route is competing for the camera. */
    boolean idle(){return destination==null&&Gpx.active==null;}
    private LocationComponent puck(){
        LocationComponent c=map==null?null:map.getLocationComponent();
        return c!=null&&c.isLocationComponentActivated()?c:null;
    }
    boolean tracking(){LocationComponent c=puck();return c!=null&&(c.getCameraMode()==CameraMode.TRACKING||c.getCameraMode()==CameraMode.TRACKING_GPS);}
    boolean located(){LocationComponent c=puck();return c!=null&&c.getLastKnownLocation()!=null;}
    private void untrack(){LocationComponent c=puck();if(c!=null)c.setCameraMode(CameraMode.NONE);}
    private boolean resumed;
    private final Fixes fixes=new Fixes(next->{
        LocationComponent c=puck();
        Trail.update(Atlas.this.home,next);
        if(c!=null&&!dead)c.forceLocationUpdate(facing(next));
        trim();
    });
    android.location.Location position(){return fixes.last;}
    /** While driving the arrow sits on the route, as on the watch, and faces along it when GPS gives no direction. */
    private static android.location.Location facing(android.location.Location fix){
        Road line=Trail.line();
        if(line==null)return fix;
        Road.Near near=line.near(fix.getLatitude(),fix.getLongitude());
        if(near.distance>Math.max(20,Math.min(40,fix.getAccuracy())))return fix;
        android.location.Location out=new android.location.Location(fix);
        out.setLatitude(near.lat);out.setLongitude(near.lon);
        if(!fix.hasBearing() || fix.getSpeed()<=1.5f)out.setBearing(near.bearing);
        return out;
    }
    void resume(){resumed=true;view.onResume();locate(false);}
    /** A route started while standing still must not wait for the next position. */
    void last(){if(fixes.last!=null && Fixes.age(fixes.last)<60000)Trail.update(home,fixes.last);}
    void pause(){
        resumed=false;
        fixes.stop();view.onPause();
    }
    /** Shows the device position. Updates run only while the screen is resumed. */
    @android.annotation.SuppressLint("MissingPermission")
    void locate(boolean follow){
        if(!ready||dead||!home.canLocate())return;
        LocationComponent c=map.getLocationComponent();
        if(!c.isLocationComponentActivated()){
            c.activateLocationComponent(LocationComponentActivationOptions.builder(home,map.getStyle()).useDefaultLocationEngine(false).build());
            c.addOnCameraTrackingChangedListener(new OnCameraTrackingChangedListener(){
                public void onCameraTrackingDismissed(){home.tracking(false);}
                public void onCameraTrackingChanged(int mode){home.tracking(mode==CameraMode.TRACKING||mode==CameraMode.TRACKING_GPS);}
            });
        }
        c.setLocationComponentEnabled(true);
        c.setRenderMode(Trail.going?RenderMode.GPS:RenderMode.COMPASS);
        if(Trail.going && fixes.last!=null)c.forceLocationUpdate(facing(fixes.last));
        if(resumed)fixes.start(home);
        if(!follow)return;
        double zoom=Trail.going?17.5:Math.max(15,map.getCameraPosition().zoom);
        int wanted=Trail.going?CameraMode.TRACKING_GPS:CameraMode.TRACKING;
        if(c.getCameraMode()==wanted)c.zoomWhileTracking(zoom);
        else{
            // The route overview leaves its margins on the camera, which would put the arrow off centre.
            map.moveCamera(CameraUpdateFactory.paddingTo(0,0,0,0));
            c.setCameraMode(wanted,600,zoom,Trail.going?null:0.0,0.0,null);
        }
    }
    void theme(){
        dark=!dark;
        home.getSharedPreferences("options",0).edit().putBoolean("darkMap",dark).apply();
        style();
    }
    void zoom(int delta){
        if(tracking())puck().zoomWhileTracking(map.getCameraPosition().zoom+delta,220);
        else if(map!=null)map.easeCamera(CameraUpdateFactory.zoomBy(delta),220);
    }
    void fit(boolean animate){
        if(map==null)return;
        if(idle()&&located()){locate(true);return;}
        untrack();
        Road road=Trail.road;
        int pad=home.dp(40);
        org.maplibre.android.camera.CameraUpdate update;
        if(road!=null){
            LatLngBounds.Builder bounds=new LatLngBounds.Builder();
            for(double[] p:road.points)bounds.include(new LatLng(p[0],p[1]));
            update=CameraUpdateFactory.newLatLngBounds(bounds.build(),0,0,pad,home.dp(84),pad+home.dp(44),pad);
        }else if(destination!=null)update=flat(destination,15);
        else if(Gpx.active!=null){
            LatLngBounds.Builder bounds=new LatLngBounds.Builder();
            for(double[] p:Gpx.active.points)bounds.include(new LatLng(p[0],p[1]));
            int vertical=Math.min(home.dp(88),view.getHeight()/5);
            update=CameraUpdateFactory.newLatLngBounds(bounds.build(),0,0,pad,vertical,pad+home.dp(22),vertical);
        }else update=flat(CENTER,14);
        if(animate)map.easeCamera(update,340);else map.moveCamera(update);
    }
    private static org.maplibre.android.camera.CameraUpdate flat(LatLng at,double zoom){
        return CameraUpdateFactory.newCameraPosition(new org.maplibre.android.camera.CameraPosition.Builder().target(at).zoom(zoom).bearing(0).tilt(0).padding(0,0,0,0).build());
    }
    private Marker dot(LatLng point,int color,boolean selected){
        int size=home.dp(selected?30:20);
        Bitmap b=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b);Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);float r=size/2f;
        paint.setColor(0x35000000);c.drawCircle(r,r,r,paint);
        paint.setColor(Color.WHITE);c.drawCircle(r,r,r*.91f,paint);
        paint.setColor(color);c.drawCircle(r,r,r*.71f,paint);
        if(selected){paint.setColor(Color.WHITE);c.drawCircle(r,r,r*.25f,paint);}
        return map.addMarker(new MarkerOptions().position(point).icon(IconFactory.getInstance(home).fromBitmap(b)));
    }
    void place(){
        if(!ready)return;
        if(pin!=null)map.removeMarker(pin);
        pin=destination==null?null:dot(destination,0xffd3492e,true);
    }
    /** Draws a new or recalculated route. Moves the camera only the first time. */
    void route(){
        if(!ready || shown==Trail.road)return;
        render();
        if(Trail.goal==null)framed=null;
        else if(Trail.road!=null && framed!=Trail.goal){framed=Trail.goal;if(!Trail.going)fit(true);}
    }
    LatLng centre(){LatLng c=map==null?null:map.getCameraPosition().target;return c==null?CENTER:c;}
    /** While driving only the road ahead stays drawn, as on the watch. */
    private void trim(){
        Road line=Trail.line();
        if(dead || !ready || line==null || line!=shown || fixes.last==null)return;
        Road.Near near=line.near(fixes.last.getLatitude(),fixes.last.getLongitude());
        // Away from the route the last known part stays until a new route arrives.
        if(near.distance>40)return;
        ArrayList<LatLng> pts=new ArrayList<>();
        for(double[] p:line.ahead(near,Double.MAX_VALUE))pts.add(new LatLng(p[0],p[1]));
        for(org.maplibre.android.annotations.Polyline p:path)p.setPoints(pts);
    }
    void render(){
        if(!ready)return;
        map.clear();pin=null;path.clear();
        shown=Trail.road;
        if(shown!=null){
            ArrayList<LatLng> pts=new ArrayList<>();
            for(double[] p:shown.points)pts.add(new LatLng(p[0],p[1]));
            path.add(map.addPolyline(new PolylineOptions().addAll(pts).width(9).color(0xff2516a0)));
            path.add(map.addPolyline(new PolylineOptions().addAll(pts).width(6).color(0xff6a5dff)));
            trim();
        }else if(Gpx.active!=null){
            ArrayList<LatLng> pts=new ArrayList<>();
            for(double[] p:Gpx.active.points)pts.add(new LatLng(p[0],p[1]));
            map.addPolyline(new PolylineOptions().addAll(pts).width(9).color(Color.WHITE));
            map.addPolyline(new PolylineOptions().addAll(pts).width(5).color(Home.GREEN));
            dot(pts.get(0),Home.GREEN,false);
            dot(pts.get(pts.size()-1),0xfff6853c,false);
        }
        place();
    }
    String coordinates(){
        return String.format(Locale.US,"%.5f, %.5f",destination.getLatitude(),destination.getLongitude());
    }
}
