package id.arahin.app;

import java.util.ArrayList;
import java.util.List;

// North up. Coordinates are normalized before sending, never raw GPX.
final class Route {
    static int[] project(List<double[]> points) {
        if(points.size()<2) throw new IllegalArgumentException();
        double left=Double.MAX_VALUE,top=Double.MAX_VALUE,right=-left,bottom=-top;
        double xScale=Math.cos(Math.toRadians(points.get(0)[0]));
        List<double[]> projected=new ArrayList<>();
        for(double[] point:points) {
            if(!(Math.abs(point[0])<=90 && Math.abs(point[1])<=180)) throw new IllegalArgumentException();
            double x=point[1]*xScale,y=-point[0];
            projected.add(new double[]{x,y});
            left=Math.min(left,x); right=Math.max(right,x);
            top=Math.min(top,y); bottom=Math.max(bottom,y);
        }
        double scale=Math.max(right-left,bottom-top);
        if(scale<1e-9) throw new IllegalArgumentException();
        int n=Math.min(points.size(),42);
        int[] path=new int[2*n];
        for(int i=0;i<n;i++) {
            double[] p=projected.get((int)Math.round(i*(points.size()-1.0)/(n-1)));
            path[i*2]=(int)Math.round(50+92*(p[0]-(right+left)/2)/scale);
            path[i*2+1]=(int)Math.round(50+92*(p[1]-(top+bottom)/2)/scale);
        }
        return path;
    }
}
