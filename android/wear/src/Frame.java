package id.arahin.watch;

import org.json.*;
import java.nio.charset.StandardCharsets;

/** One message from the phone. Same rules as receiver.js of the other watches. */
public final class Frame {
    public final String id,title,arrow,detail,info,glyph,lang;
    public final long n,at,until;
    public final boolean end,test,buzz;
    public final int[] map;

    private Frame(JSONObject o) throws JSONException {
        id=o.getString("id");n=o.getLong("n");at=o.getLong("at");
        end=o.getBoolean("end");test=o.getBoolean("test");buzz=o.optBoolean("buzz");
        until=at+(test?20000:90000);
        title=end?"":o.getString("title");arrow=end?"":o.getString("arrow");
        detail=end?"":o.getString("detail");info=end?"":o.getString("info");
        glyph=o.optString("glyph","");lang=o.optString("lang","");
        JSONArray points=end?null:o.optJSONArray("map");
        map=new int[points==null?0:points.length()];
        for(int i=0;i<map.length;i++){
            map[i]=points.getInt(i);
            if(map[i]<0 || map[i]>100)throw new JSONException("map");
        }
        if(o.getInt("v")!=1 || id.isEmpty() || n<1 || map.length>84 || map.length%2!=0
           || !(glyph.isEmpty() || glyph.matches("[0-9a-f]{144}")))throw new JSONException("frame");
    }
    /** Null when the message is broken, late, repeated or belongs to a closed trip. */
    public static Frame read(Frame previous,byte[] data,long now){
        if(data==null || data.length>1024)return null;
        Frame next;
        try{next=new Frame(new JSONObject(new String(data,StandardCharsets.UTF_8)));}catch(JSONException e){return null;}
        if(next.at>now+10000 || next.until<=now)return null;
        if(previous!=null){
            if(next.at<previous.at)return null;
            boolean same=next.id.equals(previous.id);
            if(same && (next.n<=previous.n || previous.end))return null;
            if(!same && next.end)return null;
            if(next.test && !previous.test && !previous.end && previous.until>now)return null;
        }
        return next;
    }
    /** The distance gets its own line: "Belok kanan · 150 m" becomes 150 m, then the rest. */
    public String[] words(){
        int cut=title.lastIndexOf(" · ");
        String far=cut<0?"":title.substring(cut+3);
        if(far.isEmpty() || far.charAt(0)<'0' || far.charAt(0)>'9')return new String[]{title,detail};
        return new String[]{far,title.substring(0,cut)+(detail.isEmpty()?"":" · "+detail)};
    }
    /** Convex pieces in a 100 x 100 box. Same picture as turn.js. Empty for an unknown direction. */
    public static float[][] shape(String arrow){
        int turn="↑↗→↶←↖".indexOf(arrow);
        if(!arrow.isEmpty() && turn>=0){
            double a=Math.toRadians(new int[]{0,45,90,180,270,315}[turn]),c=Math.cos(a),s=Math.sin(a);
            float[][] out={{50,6,86,48,14,48},{39,46,61,46,61,94,39,94}};
            for(float[] p:out)for(int i=0;i<p.length;i+=2){
                double x=p[i]-50,y=p[i+1]-50;
                p[i]=(float)(50+x*c-y*s);p[i+1]=(float)(50+x*s+y*c);
            }
            return out;
        }
        if(arrow.equals("⟳")){
            float[][] out=new float[12][8];
            for(int k=0;k<12;k++)for(int i=0;i<4;i++){
                double a=Math.PI/6*(k+(i==1||i==2?1:0)),r=i<2?42:27;
                out[k][i*2]=(float)(50+r*Math.sin(a));out[k][i*2+1]=(float)(50-r*Math.cos(a));
            }
            return out;
        }
        if(arrow.equals("⚑"))return new float[][]{{26,8,36,8,36,94,26,94},{36,10,84,29,36,48}};
        if(arrow.equals("…"))return new float[][]{{14,43,28,43,28,57,14,57},{43,43,57,43,57,57,43,57},{72,43,86,43,86,57,72,57}};
        return new float[0][];
    }
}
