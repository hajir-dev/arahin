package id.arahin.app;

import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Road lines for the watch, taken from OpenStreetMap vector tiles (Mapbox Vector Tile 2.1).
 * The watch gets metres from a local origin, east and north, as short text.
 */
final class Lines {
    static final class Way {
        final char kind,road;final String name;final List<double[]> points;
        Way(char kind,char road,String name,List<double[]> points){this.kind=kind;this.road=road;this.name=name;this.points=points;}
    }
    // Drawn in this order: water, small, local, main, motorway.
    static final String KINDS="wsatm";
    private final byte[] data;
    private int at,end;
    private Lines(byte[] data,int from,int to){this.data=data;at=from;end=to;}

    private long number(){
        long value=0;
        for(int shift=0;shift<64;shift+=7){
            if(at>=end)throw new IllegalArgumentException("Tile ends early");
            byte b=data[at++];value|=(long)(b&127)<<shift;
            if(b>=0)return value;
        }
        throw new IllegalArgumentException("Bad number");
    }
    private Lines part(){
        long size=number();
        if(size<0 || size>end-at)throw new IllegalArgumentException("Bad length");
        Lines p=new Lines(data,at,at+(int)size);at+=(int)size;return p;
    }
    private String text(){return new String(data,at,end-at,StandardCharsets.UTF_8);}
    private void skip(int tag){
        switch(tag&7){
            case 0:number();break;
            case 1:at+=8;break;
            case 2:part();break;
            case 5:at+=4;break;
            default:throw new IllegalArgumentException("Bad field");
        }
    }
    static String key(int z,int x,int y){return z+"/"+x+"/"+y;}
    static int[] tile(double lat,double lon,int z){
        double n=1<<z,r=Math.toRadians(lat);
        return new int[]{(int)((lon+180)/360*n),(int)((1-Math.log(Math.tan(r)+1/Math.cos(r))/Math.PI)/2*n)};
    }
    static List<Way> decode(byte[] tile,int z,int x,int y){
        List<Way> out=new ArrayList<>();
        Lines all=new Lines(tile,0,tile.length);
        while(all.at<all.end){
            int tag=(int)all.number();
            if(tag==26)all.part().layer(out,z,x,y);else all.skip(tag);
        }
        return out;
    }
    private void layer(List<Way> out,int z,int x,int y){
        String name="";int extent=4096;
        List<String> keys=new ArrayList<>(),values=new ArrayList<>();
        List<Lines> features=new ArrayList<>();
        while(at<end){
            int tag=(int)number();
            if(tag==10)name=part().text();
            else if(tag==18)features.add(part());
            else if(tag==26)keys.add(part().text());
            else if(tag==34){
                Lines v=part();String s="";
                while(v.at<v.end){int t=(int)v.number();if(t==10)s=v.part().text();else v.skip(t);}
                values.add(s);
            }else if(tag==40)extent=(int)number();
            else skip(tag);
        }
        boolean roads=name.equals("transportation"),names=name.equals("transportation_name"),water=name.equals("waterway");
        if(!roads && !names && !water)return;
        for(Lines f:features){
            Map<String,String> tags=new HashMap<>();Lines shape=null;int type=0;
            while(f.at<f.end){
                int tag=(int)f.number();
                if(tag==18){Lines t=f.part();while(t.at<t.end){int k=(int)t.number(),v=(int)t.number();tags.put(keys.get(k),values.get(v));}}
                else if(tag==24)type=(int)f.number();
                else if(tag==34)shape=f.part();
                else f.skip(tag);
            }
            if(type!=2 || shape==null)continue;
            char kind=water?water(tags.get("class")):road(tags.get("class"));
            if(kind==0 && !(names && !tags.containsKey("class")))continue;
            shape.shape(out,names?'n':kind,kind,names?tags.get("name"):null,extent,z,x,y);
        }
    }
    private static char water(String c){return "river".equals(c)||"canal".equals(c)?'w':0;}
    private static char road(String c){
        if(c==null)return 0;
        switch(c){
            case "motorway":case "trunk":return 'm';
            case "primary":case "secondary":return 't';
            case "tertiary":case "minor":return 'a';
            case "service":return 's';
            default:return 0;
        }
    }
    private void shape(List<Way> out,char kind,char road,String name,int extent,int z,int x,int y){
        List<double[]> line=null;long px=0,py=0;double n=1<<z;
        while(at<end){
            int command=(int)number();
            if((command&7)==7)continue;
            for(int i=command>>>3;i>0;i--){
                long dx=number(),dy=number();
                px+=(dx>>>1)^-(dx&1);py+=(dy>>>1)^-(dy&1);
                if((command&7)==1){line=new ArrayList<>();out.add(new Way(kind,road,name,line));}
                if(line==null)throw new IllegalArgumentException("Bad shape");
                double u=(x+px/(double)extent)/n,v=(y+py/(double)extent)/n;
                line.add(new double[]{Math.toDegrees(Math.atan(Math.sinh(Math.PI*(1-2*v)))),u*360-180});
            }
        }
    }

    /** Roads within a square around the origin, then a few street names. */
    static String area(List<Way> ways,double lat,double lon,double radius){
        StringBuilder out=new StringBuilder();
        for(char kind:KINDS.toCharArray()){
            List<List<double[]>> parts=new ArrayList<>();
            for(Way w:ways)if(w.kind==kind)parts.addAll(clip(local(w.points,lat,lon),radius));
            for(List<double[]> p:join(parts))write(out,kind,simplify(p,2));
        }
        // The screen shows about 330 m, so a long street needs its name more than once.
        List<double[]> spots=new ArrayList<>();List<String> labels=new ArrayList<>();
        // Large roads first: there is room for 40 names.
        for(char size:new char[]{'m','t','a','s',0})for(Way w:ways){
            if(w.kind!='n' || w.road!=size || w.name==null || w.name.isEmpty())continue;
            for(List<double[]> p:clip(local(w.points,lat,lon),radius)){
                double length=0,since=0;
                for(int i=1;i<p.size();i++)length+=Math.hypot(p.get(i)[0]-p.get(i-1)[0],p.get(i)[1]-p.get(i-1)[1]);
                if(length<60)continue;
                double next=length<220?length/2:110;
                for(int i=1;i<p.size() && labels.size()<40;i++){
                    double[] a=p.get(i-1),b=p.get(i);double step=Math.hypot(b[0]-a[0],b[1]-a[1]);
                    while(step>0 && since+step>=next){
                        double t=(next-since)/step;double[] spot={a[0]+t*(b[0]-a[0]),a[1]+t*(b[1]-a[1])};
                        boolean near=false;
                        for(int k=0;k<labels.size();k++)near|=labels.get(k).equals(w.name) && Math.hypot(spot[0]-spots.get(k)[0],spot[1]-spots.get(k)[1])<200;
                        if(!near && labels.size()<40){spots.add(spot);labels.add(w.name);}
                        next+=220;
                    }
                    since+=step;
                }
            }
        }
        for(int k=0;k<labels.size();k++){
            String clean=labels.get(k).replaceAll("[!\\p{Cntrl}]"," ").replaceFirst("^Jalan ","Jl. ").trim();
            write(out,'n',Collections.singletonList(spots.get(k)));
            out.setLength(out.length()-1);
            if(clean.codePointCount(0,clean.length())>24)clean=clean.substring(0,clean.offsetByCodePoints(0,23)).trim()+"…";
            out.append(' ').append(clean).append('!');
        }
        return out.toString();
    }
    static String route(List<double[]> points,double lat,double lon,double radius){
        StringBuilder out=new StringBuilder();
        for(List<double[]> p:clip(local(points,lat,lon),radius))write(out,'r',simplify(p,1.5));
        return out.toString();
    }
    static double[] local(double lat,double lon,double lat0,double lon0){
        return new double[]{(lon-lon0)*111320*Math.cos(Math.toRadians(lat0)),(lat-lat0)*111320};
    }
    private static List<double[]> local(List<double[]> points,double lat,double lon){
        List<double[]> out=new ArrayList<>(points.size());
        for(double[] p:points)out.add(local(p[0],p[1],lat,lon));
        return out;
    }
    private static List<List<double[]>> clip(List<double[]> p,double r){
        List<List<double[]>> out=new ArrayList<>();List<double[]> now=null;
        for(int i=1;i<p.size();i++){
            double[] a=p.get(i-1),b=p.get(i);
            double t0=0,t1=1,dx=b[0]-a[0],dy=b[1]-a[1];
            double[] d={-dx,dx,-dy,dy},q={a[0]+r,r-a[0],a[1]+r,r-a[1]};
            for(int k=0;k<4;k++){
                if(d[k]==0){if(q[k]<0)t1=-1;}
                else if(d[k]<0)t0=Math.max(t0,q[k]/d[k]);
                else t1=Math.min(t1,q[k]/d[k]);
            }
            if(t0>t1){now=null;continue;}
            if(now==null || t0>0){now=new ArrayList<>();now.add(new double[]{a[0]+t0*dx,a[1]+t0*dy});out.add(now);}
            now.add(new double[]{a[0]+t1*dx,a[1]+t1*dy});
            if(t1<1)now=null;
        }
        return out;
    }
    /** Tiles split roads at every attribute change. Joining them again saves most of the overhead. */
    private static List<List<double[]>> join(List<List<double[]>> parts){
        Map<Long,List<double[]>> tails=new HashMap<>();
        List<List<double[]>> out=new ArrayList<>();
        for(List<double[]> p:parts){
            List<double[]> before=tails.remove(spot(p.get(0)));
            if(before!=null && before!=p){before.addAll(p.subList(1,p.size()));p=before;}
            else out.add(p=new ArrayList<>(p));
            tails.put(spot(p.get(p.size()-1)),p);
        }
        return out;
    }
    private static long spot(double[] p){return Math.round(p[0])*100003+Math.round(p[1]);}
    private static List<double[]> simplify(List<double[]> p,double limit){
        boolean[] keep=new boolean[p.size()];
        keep[0]=keep[p.size()-1]=true;
        ArrayDeque<int[]> todo=new ArrayDeque<>();todo.push(new int[]{0,p.size()-1});
        while(!todo.isEmpty()){
            int[] s=todo.pop();double far=limit;int pick=-1;
            double[] a=p.get(s[0]),b=p.get(s[1]);
            double dx=b[0]-a[0],dy=b[1]-a[1],size=dx*dx+dy*dy;
            for(int i=s[0]+1;i<s[1];i++){
                double ex=p.get(i)[0]-a[0],ey=p.get(i)[1]-a[1],t=size==0?0:Math.max(0,Math.min(1,(ex*dx+ey*dy)/size));
                double d=Math.hypot(ex-t*dx,ey-t*dy);
                if(d>far){far=d;pick=i;}
            }
            if(pick>0){keep[pick]=true;todo.push(new int[]{s[0],pick});todo.push(new int[]{pick,s[1]});}
        }
        List<double[]> out=new ArrayList<>();
        for(int i=0;i<keep.length;i++)if(keep[i])out.add(p.get(i));
        return out;
    }
    /** Kind letter, then whole-metre steps in the common encoded-polyline alphabet, then '!'. */
    private static void write(StringBuilder out,char kind,List<double[]> points){
        int from=out.length(),steps=0;long x=0,y=0;
        out.append(kind);
        for(double[] p:points){
            long nx=Math.round(p[0]),ny=Math.round(p[1]);
            if(steps>0 && nx==x && ny==y)continue;
            number(out,nx-x);number(out,ny-y);x=nx;y=ny;steps++;
        }
        if(steps<2 && kind!='n'){out.setLength(from);return;}
        out.append('!');
    }
    private static void number(StringBuilder out,long value){
        long v=value<0?~(value<<1):value<<1;
        do{
            int c=(int)(v&31);v>>=5;
            c+=(v>0?32:0)+63;
            // A backslash would double in JSON.
            out.append(c==92?'$':(char)c);
        }while(v>0);
    }
}
