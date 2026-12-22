package id.arahin.app;

import org.json.*;
import java.io.*;
import java.net.*;
import java.util.*;

/** Route for a motorcycle or a car. It is our own estimate and can differ from the Google Maps route. */
final class Road {
    /** A manoeuvre, placed in metres from the start of the line. */
    static final class Turn {
        final double at;final Move move;final int exit;final String street;
        Turn(double at,Move move,int exit,String street){this.at=at;this.move=move;this.exit=exit;this.street=street;}
        String detail(){
            if(move!=Move.ROUNDABOUT || exit<1)return street;
            return Lang.t("Exit ","Keluar ke-")+exit+(street.isEmpty()?"":" · "+street);
        }
    }
    static final class Near {int index;double lat,lon,distance=Double.MAX_VALUE;float bearing;}
    final double[][] points;
    final double metres,seconds;
    final List<Turn> turns=new ArrayList<>();
    Road(double[][] points,double seconds){
        if(points.length<2)throw new IllegalArgumentException();
        this.points=points;this.seconds=seconds;
        double sum=0;for(int i=1;i<points.length;i++)sum+=gap(points[i-1],points[i]);
        metres=sum;
    }
    private static double gap(double[] a,double[] b){
        return Math.hypot((b[1]-a[1])*111320*Math.cos(Math.toRadians(a[0])),(b[0]-a[0])*111320);
    }
    /** Metres from a place on the line to the end. */
    double left(Near from){
        double sum=gap(new double[]{from.lat,from.lon},points[from.index+1]);
        for(int i=from.index+2;i<points.length;i++)sum+=gap(points[i-1],points[i]);
        return sum;
    }
    static String distance(double m){
        if(m<995)return Math.round(m/10)*10+" m";
        return String.format(Lang.locale(),m<9950?"%.1f km":"%.0f km",m/1000);
    }
    static String duration(double s){
        long minutes=Math.max(1,Math.round(s/60));
        String m=Lang.t(" min"," menit");
        return minutes<60?minutes+m:minutes/60+Lang.t(" hr"," jam")+(minutes%60==0?"":" "+minutes%60+m);
    }

    /** Motorcycles use Valhalla, which knows where they are banned. OSRM offers only cars. Both answer in the same format. */
    static String address(double lat,double lon,double toLat,double toLon,boolean car){
        if(car)return String.format(Locale.US,"https://router.project-osrm.org/route/v1/driving/%.5f,%.5f;%.5f,%.5f?overview=full&steps=true&geometries=geojson",lon,lat,toLon,toLat);
        // Some toll roads lack the ban in the map data, so tolls are excluded as well.
        String ask=String.format(Locale.US,"{\"locations\":[{\"lat\":%.5f,\"lon\":%.5f},{\"lat\":%.5f,\"lon\":%.5f}],\"costing\":\"motorcycle\","
            +"\"costing_options\":{\"motorcycle\":{\"exclude_tolls\":true}},\"format\":\"osrm\",\"shape_format\":\"geojson\"}",lat,lon,toLat,toLon);
        try{return "https://valhalla1.openstreetmap.de/route?json="+URLEncoder.encode(ask,"UTF-8");}
        catch(UnsupportedEncodingException e){throw new IllegalStateException(e);}
    }
    static Road fetch(double lat,double lon,double toLat,double toLon,boolean car) throws IOException,JSONException {
        return parse(new String(get(address(lat,lon,toLat,toLon,car)),"UTF-8"));
    }
    static byte[] get(String address) throws IOException {
        HttpURLConnection link=(HttpURLConnection)new URL(address).openConnection();
        link.setConnectTimeout(8000);link.setReadTimeout(12000);
        link.setRequestProperty("User-Agent","navigation-prototype");
        try(InputStream in=link.getInputStream()){
            ByteArrayOutputStream data=new ByteArrayOutputStream();
            byte[] part=new byte[8192];int n;
            while((n=in.read(part))>0){
                if(data.size()+n>6000000)throw new IOException();
                data.write(part,0,n);
            }
            return data.toByteArray();
        }finally{link.disconnect();}
    }
    static Road parse(String json) throws JSONException {
        JSONObject all=new JSONObject(json);
        if(!"Ok".equals(all.getString("code")))throw new JSONException("No route");
        JSONObject route=all.getJSONArray("routes").getJSONObject(0);
        JSONArray line=route.getJSONObject("geometry").getJSONArray("coordinates");
        if(line.length()<2)throw new JSONException("Empty route");
        double[][] points=new double[line.length()][];
        for(int i=0;i<points.length;i++)points[i]=new double[]{line.getJSONArray(i).getDouble(1),line.getJSONArray(i).getDouble(0)};
        Road road=new Road(points,route.optDouble("duration",0));
        JSONArray legs=route.optJSONArray("legs");
        JSONArray steps=legs==null||legs.length()==0?null:legs.getJSONObject(0).optJSONArray("steps");
        double total=route.optDouble("distance",0),sum=0;
        // The server measures slightly differently, so its distances are scaled to our line.
        for(int i=0;steps!=null && i<steps.length();i++){
            JSONObject step=steps.getJSONObject(i),move=step.getJSONObject("maneuver");
            Move action=action(move.getString("type"),move.optString("modifier"));
            if(action!=null){
                String street=step.optString("name");
                if(street.isEmpty())street=step.optString("ref");
                street=street.replaceFirst("^Jalan ","Jl. ");
                road.turns.add(new Turn(total>0?sum*road.metres/total:0,action,move.optInt("exit"),street));
            }
            sum+=step.optDouble("distance",0);
        }
        return road;
    }
    /** Null when there is nothing to do. Unknown types follow the direction, as OSRM asks. */
    static Move action(String type,String way){
        boolean left=way.contains("left"),right=way.contains("right"),side=left||right;
        switch(type){
            case "arrive":return Move.ARRIVE;
            case "depart":case "notification":case "use lane":case "exit roundabout":case "exit rotary":return null;
            case "roundabout":case "rotary":return Move.ROUNDABOUT;
            case "new name":case "continue":
                if(!side && !way.equals("uturn") || type.equals("new name") && way.startsWith("slight"))return null;break;
            case "fork":return left?Move.KEEP_LEFT:right?Move.KEEP_RIGHT:Move.STRAIGHT;
            case "merge":return left?Move.MERGE_LEFT:right?Move.MERGE_RIGHT:null;
            case "off ramp":return left?Move.EXIT_LEFT:right?Move.EXIT_RIGHT:Move.STRAIGHT;
        }
        if(way.equals("uturn"))return Move.UTURN;
        if(!side)return Move.STRAIGHT;
        if(way.startsWith("slight"))return left?Move.SLIGHT_LEFT:Move.SLIGHT_RIGHT;
        if(way.startsWith("sharp"))return left?Move.SHARP_LEFT:Move.SHARP_RIGHT;
        return left?Move.LEFT:Move.RIGHT;
    }
    /** The next manoeuvre, or -1. One just reached stays until it is 5 m behind. */
    int next(double left){
        for(int i=0;i<turns.size();i++)if(turns.get(i).at>metres-left-5)return i;
        return -1;
    }
    Guide guide(int index,double left){
        Turn turn=turns.get(index);
        double gap=Math.max(0,turn.at-(metres-left));
        // Coarser steps far away keep the number of messages low.
        if(gap>=100 && gap<975)gap=Math.round(gap/50)*50;
        return new Guide(turn.move,distance(gap),turn.detail());
    }
    /** Closest place on the line, in metres, and the direction of travel there. */
    Near near(double lat,double lon){
        Near best=new Near();
        double sx=111320*Math.cos(Math.toRadians(lat)),sy=111320;
        for(int i=0;i<points.length-1;i++){
            double ax=(points[i][1]-lon)*sx,ay=(points[i][0]-lat)*sy;
            double dx=(points[i+1][1]-points[i][1])*sx,dy=(points[i+1][0]-points[i][0])*sy,size=dx*dx+dy*dy;
            if(size==0)continue;
            double t=Math.max(0,Math.min(1,-(ax*dx+ay*dy)/size)),x=ax+t*dx,y=ay+t*dy,d=Math.hypot(x,y);
            if(d<best.distance){
                best.distance=d;best.index=i;best.lat=lat+y/sy;best.lon=lon+x/sx;
                best.bearing=(float)((Math.toDegrees(Math.atan2(dx,dy))+360)%360);
            }
        }
        return best;
    }
    /** The part still ahead, up to a distance in metres. */
    List<double[]> ahead(Near from,double limit){
        List<double[]> out=new ArrayList<>();
        out.add(new double[]{from.lat,from.lon});
        double sx=111320*Math.cos(Math.toRadians(from.lat)),sum=0;
        for(int i=from.index+1;i<points.length && sum<limit;i++){
            double[] last=out.get(out.size()-1);
            sum+=Math.hypot((points[i][1]-last[1])*sx,(points[i][0]-last[0])*111320);
            out.add(points[i]);
        }
        return out;
    }
}
