package id.arahin.app;

import org.json.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class Packet {
    static byte[] encode(Trip trip,Guide guide,String summary,boolean test,boolean pulse,
                         boolean street,int[] route,long now) throws JSONException {
        JSONObject obj=new JSONObject();
        obj.put("v",1).put("id",trip.session).put("n",trip.sequence).put("at",now)
           .put("end",guide==null).put("test",test).put("buzz",pulse).put("lang",Lang.now);
        if(guide!=null){
            String text=street?guide.detail:"";
            int end=text.offsetByCodePoints(0,Math.min(64,text.codePointCount(0,text.length())));
            JSONArray points=new JSONArray();
            for(int i:route)points.put(i);
            obj.put("title",guide.title).put("arrow",guide.symbol()).put("detail",text.substring(0,end))
               .put("glyph",guide.glyph).put("info",summary).put("map",points);
        }
        byte[] data=obj.toString().getBytes(StandardCharsets.UTF_8);
        if(data.length>950){obj.remove("map");data=obj.toString().getBytes(StandardCharsets.UTF_8);}
        return data;
    }
    /** The same message for Connect IQ, which has no JSON reader. Whole seconds fit its 32 bit numbers. */
    static Map<String,Object> fields(byte[] data) throws JSONException {
        JSONObject obj=new JSONObject(new String(data,StandardCharsets.UTF_8));
        Map<String,Object> out=new HashMap<>();
        for(Iterator<String> i=obj.keys();i.hasNext();){
            String key=i.next();Object value=obj.get(key);
            if(key.equals("at"))out.put(key,(int)(obj.getLong(key)/1000));
            else if(value instanceof Number)out.put(key,((Number)value).intValue());
            else if(value instanceof JSONArray){
                List<Integer> points=new ArrayList<>();
                for(int k=0;k<((JSONArray)value).length();k++)points.add(((JSONArray)value).getInt(k));
                out.put(key,points);
            }else out.put(key,value);
        }
        return out;
    }
}
