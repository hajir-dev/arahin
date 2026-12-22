package id.arahin.app;

import org.json.*;
import java.io.*;
import java.net.URLEncoder;
import java.util.*;

/** Place search by Photon, on OpenStreetMap data. The free server is for occasional searches: so requests wait until typing pauses. */
final class Place {
    final String name,area;
    final double lat,lon;
    double metres;
    boolean city;
    Place(String name,String area,double lat,double lon){this.name=name;this.area=area;this.lat=lat;this.lon=lon;}
    /** Matching names first, then nearest. The position is rounded to about 1 km before it is sent. */
    static List<Place> search(String text,double lat,double lon) throws IOException,JSONException {
        List<Place> out=parse(new String(Road.get(String.format(Locale.US,"https://photon.komoot.io/api/?q=%s&limit=20&lat=%.2f&lon=%.2f&zoom=14&location_bias_scale=0.1",
            URLEncoder.encode(text,"UTF-8"),lat,lon)),"UTF-8"));
        return nearest(out,text,lat,lon);
    }
    static List<Place> nearest(List<Place> out,String text,double lat,double lon){
        for(Place p:out){double[] d=Lines.local(p.lat,p.lon,lat,lon);p.metres=Math.hypot(d[0],d[1]);}
        out.sort(Comparator.<Place>comparingInt(p->p.rank(text)).thenComparingDouble(p->p.metres));
        return out;
    }
    static final double FAR=100000;
    /** The short list: at most six places within 100 km. The rest waits behind "Show all". */
    static List<Place> close(List<Place> all){
        List<Place> out=new ArrayList<>();
        for(Place p:all)if(p.metres<=FAR && out.size()<6)out.add(p);
        return out;
    }
    /** A city searched by name comes before a hamlet of the same name. Loose matches come last. */
    private int rank(String text){
        String mine=name.toLowerCase(Locale.ROOT);
        text=text.trim().toLowerCase(Locale.ROOT);
        if(city && mine.equals(text))return 0;
        String all=mine+" "+area.toLowerCase(Locale.ROOT);
        int rank=1;
        for(String word:text.split("\\s+")){
            if(!all.contains(word))return 3;
            if(!mine.contains(word))rank=2;
        }
        return rank;
    }
    static List<Place> parse(String json) throws JSONException {
        JSONArray all=new JSONObject(json).getJSONArray("features");
        List<Place> out=new ArrayList<>();
        for(int i=0;i<all.length();i++){
            JSONObject item=all.getJSONObject(i),p=item.getJSONObject("properties");
            JSONArray at=item.getJSONObject("geometry").getJSONArray("coordinates");
            double lat=at.getDouble(1),lon=at.getDouble(0);
            if(!(Math.abs(lat)<=85 && Math.abs(lon)<=180))continue;
            String street=(p.optString("street")+" "+p.optString("housenumber")).trim(),name=p.optString("name");
            if(name.isEmpty())name=street;
            if(name.isEmpty())continue;
            LinkedHashSet<String> parts=new LinkedHashSet<>();
            for(String s:new String[]{street,p.optString("district"),p.optString("city"),p.optString("state")})
                if(!s.isEmpty() && !s.equals(name))parts.add(s);
            String area=String.join(", ",parts);
            // The same place often appears as a point and as a building.
            boolean known=false;
            for(Place q:out){double[] d=Lines.local(q.lat,q.lon,lat,lon);known|=q.name.equals(name) && Math.hypot(d[0],d[1])<150;}
            if(known)continue;
            Place place=new Place(name,area,lat,lon);
            place.city="place".equals(p.optString("osm_key")) && "city".equals(p.optString("osm_value"));
            out.add(place);
        }
        return out;
    }
}
