package id.arahin.app;

import android.util.Xml;
import org.xmlpull.v1.XmlPullParser;
import java.io.*;
import java.util.*;

final class Gpx {
    static Gpx active;
    final int[] route;
    final List<double[]> points;
    final double km;
    Gpx(List<double[]> input) {
        route=Route.project(input);
        points=input;
        double sum=0;
        for(int i=1;i<input.size();i++){
            double[] a=input.get(i-1), b=input.get(i);
            double dy=Math.toRadians(b[0]-a[0]),dx=Math.toRadians(b[1]-a[1]);
            double h=Math.pow(Math.sin(dy/2),2)+Math.cos(Math.toRadians(a[0]))*Math.cos(Math.toRadians(b[0]))*Math.pow(Math.sin(dx/2),2);
            sum+=12742*Math.asin(Math.sqrt(Math.min(1,h)));
        }
        km=sum;
    }
    static Gpx read(InputStream stream) throws Exception {
        if(stream==null) throw new IOException();
        ByteArrayOutputStream data=new ByteArrayOutputStream();
        byte[] chunk=new byte[8192];
        int n;
        while((n=stream.read(chunk))!=-1) {
            if(data.size()+n>3000000) throw new IOException();
            data.write(chunk,0,n);
        }
        String raw=data.toString("UTF-8");
        if(raw.contains("<!DOCTYPE") || raw.contains("<!ENTITY")) throw new IOException();
        XmlPullParser xml=Xml.newPullParser();
        xml.setInput(new StringReader(raw));
        List<double[]> pts=new ArrayList<>();
        String kind=null;
        for(int e=xml.next();e!=XmlPullParser.END_DOCUMENT;e=xml.next()){
            if(e==XmlPullParser.END_TAG && pts.size()>1 &&
               ("trkseg".equals(xml.getName())||"rte".equals(xml.getName()))) break;
            if(e!=XmlPullParser.START_TAG) continue;
            String tag=xml.getName();
            if(!"trkpt".equals(tag) && !"rtept".equals(tag)) continue;
            if(kind==null) kind=tag;
            if(!tag.equals(kind)) continue;
            if(pts.size()>=50000) throw new IOException();
            pts.add(new double[]{Double.parseDouble(xml.getAttributeValue(null,"lat")),
                                 Double.parseDouble(xml.getAttributeValue(null,"lon"))});
        }
        return new Gpx(pts);
    }
}
