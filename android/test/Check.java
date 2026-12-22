package id.arahin.app;

public class Check {
    static int count;
    static void check(String title, Guide guide) {
        if (title == null ? guide != null : guide == null || !title.equals(guide.title))
            throw new AssertionError("Kasus " + (count+1));
        count++;
    }
    static Guide nav(String... fields) { return Guide.read(Guide.MAPS, true, true, fields); }
    static void ok(boolean value) {
        if(!value) throw new AssertionError("Kasus "+(count+1));
        count++;
    }
    static byte[] field(int tag,byte[] body){
        java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();
        out.write(tag);int n=body.length;
        while(n>127){out.write(n&127|128);n>>=7;}
        out.write(n);out.write(body,0,body.length);return out.toByteArray();
    }
    static byte[] cat(byte[]... all){
        java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();
        for(byte[] b:all)out.write(b,0,b.length);
        return out.toByteArray();
    }
    /** Message for each platform: Connect IQ fields, Wear OS frame and the local feed for Zepp. */
    static void links() throws Exception {
        Trip trip=new Trip();trip.sequence=3;
        long now=1700000000000L;
        byte[] data=Packet.encode(trip,new Guide(Move.RIGHT,"150 m","Jl. Mawar"),"ETA 09:42",false,true,true,new int[]{4,96,96,4},now);
        java.util.Map<String,Object> fields=Packet.fields(data);
        ok(fields.get("at").equals(1700000000) && fields.get("n").equals(3) && fields.get("arrow").equals("→") && fields.get("end").equals(false));
        ok(fields.get("map").equals(java.util.Arrays.asList(4,96,96,4)));
        for(Object v:fields.values())ok(v instanceof String || v instanceof Integer || v instanceof Boolean || v instanceof java.util.List);
        id.arahin.watch.Frame frame=id.arahin.watch.Frame.read(null,data,now+1);
        ok(frame!=null && frame.buzz && frame.map.length==4 && frame.words()[0].equals("150 m") && frame.words()[1].equals("Belok kanan · Jl. Mawar"));
        ok(id.arahin.watch.Frame.read(frame,data,now+1)==null);
        ok(id.arahin.watch.Frame.read(null,data,now+90000)==null && id.arahin.watch.Frame.read(null,data,now-20000)==null);
        ok(id.arahin.watch.Frame.read(null,"{}".getBytes(),now)==null && id.arahin.watch.Frame.read(null,new byte[]{1,2},now)==null);
        trip.sequence=4;
        byte[] end=Packet.encode(trip,null,"",false,false,true,new int[0],now+5);
        ok(id.arahin.watch.Frame.read(frame,end,now+6).end);
        Trip other=new Trip();other.sequence=1;
        ok(id.arahin.watch.Frame.read(frame,Packet.encode(other,null,"",false,false,true,new int[0],now+5),now+6)==null);
        ok(id.arahin.watch.Frame.read(frame,Packet.encode(other,new Guide(Move.STRAIGHT,"",""),"",true,false,true,new int[0],now+5),now+6)==null);
        for(String symbol:new String[]{"↑","↗","→","↶","←","↖","⟳","⚑","…"})ok(id.arahin.watch.Frame.shape(symbol).length>0);
        ok(id.arahin.watch.Frame.shape("").length==0);
        float[] right=id.arahin.watch.Frame.shape("→")[0];
        ok(Math.abs(right[0]-94)<.01 && Math.abs(right[1]-50)<.01);
        int[] taken={0};
        String code=Feed.code();ok(code.length()==8 && !code.equals(Feed.code()));
        try(Feed feed=new Feed(0,code,()->taken[0]++)){
            ok(ask(feed,"/v1/guide",code).equals("200 {}"));
            feed.put(data);
            ok(ask(feed,"/v1/guide",code).equals("200 "+new String(data,"UTF-8")) && taken[0]==2);
            ok(ask(feed,"/v1/guide","SALAH234").equals("403") && ask(feed,"/v1/guide",null).equals("403") && ask(feed,"/lain",code).equals("404") && taken[0]==2);
        }
    }
    static String ask(Feed feed,String path,String code) throws Exception {
        java.net.HttpURLConnection c=(java.net.HttpURLConnection)new java.net.URL("http://127.0.0.1:"+feed.port()+path).openConnection();
        c.setConnectTimeout(2000);c.setReadTimeout(2000);
        if(code!=null)c.setRequestProperty("X-Arahin-Code",code);
        if(c.getResponseCode()!=200)return ""+c.getResponseCode();
        try(java.io.InputStream in=c.getInputStream()){return "200 "+new String(in.readAllBytes(),"UTF-8");}
    }
    /** English words, numbers and the language field, then back to Indonesian for the other checks. */
    static void languages() throws Exception {
        ok(Lang.choose("").equals("en") && Lang.choose("","fr").equals("en") && Lang.choose("","in").equals("id") && Lang.choose("","id").equals("id"));
        ok(Lang.choose("","fr","in","en").equals("id") && Lang.choose("","en","in").equals("en"));
        ok(Lang.choose("en","in").equals("en") && Lang.choose("id","en").equals("id") && Lang.choose("xx","fr").equals("en"));
        Lang.now=Lang.EN;
        check("Turn right · 200 m",nav("200 m","Belok kanan ke Jalan Mawar"));
        check("Recalculating",nav("Mencari rute baru"));check("You have arrived",nav("Anda telah tiba"));
        ok(Road.distance(1200).equals("1.2 km") && Road.duration(4500).equals("1 hr 15 min") && Road.duration(20).equals("1 min"));
        ok(new Road.Turn(0,Move.ROUNDABOUT,3,"Jl. Melati").detail().equals("Exit 3 · Jl. Melati"));
        java.util.Set<String> seen=new java.util.HashSet<>();
        for(Move m:Move.values()){
            String en=m.text();Lang.now=Lang.ID;String local=m.text();Lang.now=Lang.EN;
            ok(!en.equals(local) && seen.add(en) && seen.add(local) && drawn(m));
        }
        Trip trip=new Trip();trip.sequence=1;long now=1700000000000L;
        byte[] data=Packet.encode(trip,new Guide(Move.LEFT,"1.2 km","Jl. A"),"",false,false,true,new int[0],now);
        id.arahin.watch.Frame f=id.arahin.watch.Frame.read(null,data,now);
        ok(f.lang.equals("en") && f.arrow.equals("←") && f.words()[0].equals("1.2 km") && f.words()[1].equals("Turn left · Jl. A"));
        Lang.now=Lang.ID;
        ok(Packet.fields(Packet.encode(trip,null,"",false,false,true,new int[0],now)).get("lang").equals("id"));
        String motor=java.net.URLDecoder.decode(Road.address(-6.1944,106.8229,-6.18,106.83,false),"UTF-8"),car=Road.address(-6.1944,106.8229,-6.18,106.83,true);
        org.json.JSONObject ask=new org.json.JSONObject(motor.substring(motor.indexOf("?json=")+6));
        ok(ask.getString("costing").equals("motorcycle") && ask.getJSONObject("costing_options").getJSONObject("motorcycle").getBoolean("exclude_tolls"));
        ok(ask.getJSONArray("locations").getJSONObject(0).getDouble("lat")==-6.1944 && ask.getJSONArray("locations").getJSONObject(1).getDouble("lon")==106.83);
        ok(car.contains("/driving/106.82290,-6.19440;106.83000,-6.18000?"));
    }
    static boolean drawn(Move m){return id.arahin.watch.Frame.shape(m.symbol).length>0;}
    public static void main(String[] args) throws Exception {
        languages();
        check(null, Guide.read("lain",true,true,"200 m","Belok kanan"));
        check(null, Guide.read(Guide.MAPS,false,true,"200 m","Belok kanan"));
        check(null, Guide.read(Guide.MAPS,true,false,"200 m","Jalan Merdeka"));
        check("Belok kanan · 200 m", nav("200 m","Belok kanan ke Jalan Mawar"));
        check("Belok kiri · 1,2 km", nav("Dalam 1,2 km – Belok kiri"));
        check("Lurus · 80 m", nav(null,"80m", "Terus lurus"));
        check("Putar balik · 20 m", nav("20 m", "Putar balik"));
        check("Bundaran · 250 m", nav("250 m","Di bundaran, ambil jalan keluar kedua"));
        check("Tetap kiri · 400 ft", nav("In 400 ft • Keep left"));
        check("Menghitung ulang", nav("150 m","Turn right","Mencari rute yang lebih baik"));
        check("Tiba di tujuan",nav("Anda telah tiba"));
        check(null,nav(null,""));
        check("200 m",nav("200 m","Jl. Kanan Raya"));
        check("Belok kiri · 100 m", Guide.read(Guide.MAPS,true,false,"100 m","Turn left"));
        check("Serong kanan · 60 m",nav("60 m","Belok sedikit ke kanan"));
        check("Tajam kiri · 80 m",nav("80 m","Sharp left"));
        check("Keluar kanan · 350 m",nav("350 m","Take the exit on the right"));
        ok(nav("1,2 km","Lurus").meters()==1200);
        ok(nav("400 ft","Keep left").meters()==122);
        ok("4,2 km · 14 menit · ETA 09:42".equals(Guide.summary("4,2 km · 14 menit · 09:42")));
        ok("1 hr 30 min · ETA 7:23 PM".equals(Guide.summary("1 hr 30 min · 7:23 PM")));
        ok("1.20 km".equals(Guide.summary("1.20 km")));
        ok("".equals(Guide.summary(null)));
        Trip t=new Trip();
        String turn="Belok kiri ke Jl. Melati";
        ok(t.update(nav("300 m",turn),"",0) && !t.pulse);
        ok(!t.update(nav("300 m",turn),"",50));
        ok(t.update(nav("150 m",turn),"",1000) && t.pulse);
        ok(t.update(nav("130 m",turn),"",1500) && !t.pulse);
        ok(t.update(nav("50 m",turn),"",2000) && t.pulse);
        ok(t.update(nav("30 m",turn),"",2200) && !t.pulse);
        ok(t.update(nav("30 m",turn),"",50000) && !t.pulse);
        int[] path=Route.project(java.util.Arrays.asList(new double[]{0,0},new double[]{1,1}));
        ok(java.util.Arrays.equals(path,new int[]{4,96,96,4}));
        try{Route.project(java.util.Arrays.asList(new double[]{0,0},new double[]{91,0}));throw new AssertionError();}
        catch(IllegalArgumentException expected){count++;}
        Guide next=nav("80 m","Belok kanan ke Jl. Mawar");
        ok(t.update(next,"",52000) && t.pulse);
        byte[] out=Packet.encode(t,next,"ETA 09:42",false,t.pulse,true,path,1000000);
        java.nio.file.Files.write(java.nio.file.Paths.get(args[0]),out);
        ok(!new String(Packet.encode(t,next,"",false,false,false,path,1000000),"UTF-8").contains("Mawar"));
        int[] pixels=new int[576];
        ok(Glyph.pack(pixels).isEmpty());
        java.util.Arrays.fill(pixels,24,48,0xff000000);
        ok(Glyph.pack(pixels).startsWith("000000ffffff"));
        ok(Glyph.pack(pixels).length()==144);
        check("100 m",nav("100 m"));
        check("Belok kiri · 50 m",nav("4 km · 10 min","50 m · Belok kiri"));
        Trip eco=new Trip();
        ok(eco.update(nav("300 m",turn),"ETA 10:00",0,true));
        ok(!eco.update(nav("300 m",turn),"ETA 10:01",3000,true));
        ok(eco.update(nav("300 m",turn),"ETA 10:01",15000,true));
        ok(eco.update(nav("200 m",turn),"ETA 10:01",15100,true) && eco.pulse);
        ok(eco.update(nav("50 m",turn),"ETA 10:01",15200,true) && eco.pulse);
        ok(eco.update(nav("50 m","Belok kanan"),"ETA 10:01",15300,true));
        ok(eco.update(nav("Mencari rute baru"),"",15400,true));
        ok(eco.update(nav("Anda telah tiba"),"",15500,true));
        ok(!eco.update(nav("Anda telah tiba"),"",15600,true));
        ok(eco.update(nav("Anda telah tiba"),"",60500,true));
        Trip normal=new Trip();
        ok(normal.update(nav("300 m",turn),"ETA 10:00",0,false));
        ok(normal.update(nav("300 m",turn),"ETA 10:01",1000,false));
        check("Lurus",nav("Head toward Jl. Perak"));
        ok(nav("Head toward Jl. Perak").symbol().equals("↑"));
        check("Google Maps",nav("Menuju Jl. Perak"));
        ok(nav("Menuju Jl. Perak").symbol().isEmpty());
        check(null,Guide.read(Guide.MAPS,true,false,"Head toward Jl. Perak"));
        ok("ETA 15:12".equals(Guide.summary("Arrive 15:12")));
        Road road=Road.parse("{\"code\":\"Ok\",\"routes\":[{\"geometry\":{\"coordinates\":[[107.0,-6.0],[107.0,-5.99],[107.01,-5.99]]}}]}");
        Road.Near at=road.near(-5.995,107.0001);
        ok(at.index==0 && Math.abs(at.distance-11)<1 && Math.abs(at.lon-107)<1e-9 && at.bearing<1);
        ok(Math.abs(road.near(-5.9901,107.005).bearing-90)<1);
        ok(road.ahead(at,5000).size()==3 && road.ahead(at,100).size()==2);
        ok(Math.abs(road.metres-2221)<15 && Math.abs(road.left(at)-1664)<15);
        ok(Road.distance(154).equals("150 m") && Road.distance(998).equals("1,0 km") && Road.distance(12400).equals("12 km"));
        ok(Road.duration(20).equals("1 menit") && Road.duration(3600).equals("1 jam") && Road.duration(4500).equals("1 jam 15 menit"));
        String route="{\"code\":\"Ok\",\"routes\":[{\"distance\":2000,\"duration\":200,\"legs\":[{\"steps\":["
            +"{\"distance\":1000,\"name\":\"\",\"maneuver\":{\"type\":\"depart\"}},"
            +"{\"distance\":500,\"name\":\"Jalan Mawar\",\"maneuver\":{\"type\":\"turn\",\"modifier\":\"right\"}},"
            +"{\"distance\":500,\"name\":\"Jalan Melati\",\"maneuver\":{\"type\":\"roundabout\",\"modifier\":\"straight\",\"exit\":3}},"
            +"{\"distance\":0,\"name\":\"\",\"maneuver\":{\"type\":\"arrive\"}}]}],"
            +"\"geometry\":{\"coordinates\":[[107.0,-6.0],[107.0,-5.99],[107.01,-5.99]]}}]}";
        Road way=Road.parse(route);
        ok(way.turns.size()==3);
        check("Belok kanan · 550 m",way.guide(way.next(way.left(at)),way.left(at)));
        ok(way.guide(0,1664).detail.equals("Jl. Mawar") && way.guide(0,1664).symbol().equals("→"));
        ok(way.next(way.metres-way.turns.get(0).at-4)==0 && way.next(way.metres-way.turns.get(0).at-6)==1);
        ok(way.guide(1,way.metres).detail.equals("Keluar ke-3 · Jl. Melati") && way.guide(1,way.metres).symbol().equals("⟳"));
        ok(way.next(0)==2 && way.guide(2,0).symbol().equals("⚑"));
        String[][] moves={{"continue","straight",null},{"continue","uturn","Putar balik"},{"new name","slight left",null},{"fork","slight right","Tetap kanan"},
            {"end of road","left","Belok kiri"},{"turn","sharp left","Tajam kiri"},{"off ramp","slight left","Keluar kiri"},{"something new","slight right","Serong kanan"}};
        for(String[] m:moves)ok(m[2]==null?Road.action(m[0],m[1])==null:Road.action(m[0],m[1]).text().equals(m[2]));
        String hit="{\"properties\":{\"name\":\"Stasiun Contoh\",\"street\":\"Jalan A\",\"city\":\"Kota\"},\"geometry\":{\"coordinates\":[106.8,-6.1]}}";
        java.util.List<Place> places=Place.parse("{\"features\":["+hit+","+hit+",{\"properties\":{\"street\":\"Jalan B\",\"housenumber\":\"7\"},\"geometry\":{\"coordinates\":[106.9,-6.2]}},{\"properties\":{},\"geometry\":{\"coordinates\":[1,2]}}]}");
        ok(places.size()==2 && places.get(0).area.equals("Jalan A, Kota") && places.get(0).lat==-6.1 && places.get(1).name.equals("Jalan B 7"));
        Place.nearest(places,"jalan",-6.21,106.9);
        ok(places.get(0).name.equals("Jalan B 7") && Math.abs(places.get(0).metres-1113)<5);
        ok(Place.nearest(places,"stasiun",-6.21,106.9).get(0).name.equals("Stasiun Contoh"));
        java.util.List<Place> many=new java.util.ArrayList<>();
        for(int k=0;k<10;k++)many.add(new Place("Toko "+k,"",-6-k*.2,106.8));
        Place.nearest(many,"toko",-6,106.8);
        ok(many.size()==10 && Place.close(many).size()==5 && Place.close(many).get(4).metres<100000);
        Place.nearest(many,"toko",-20,106.8);ok(Place.close(many).isEmpty() && many.size()==10);
        places.get(1).city=true;
        ok(Place.nearest(places,"jalan b 7",-6.1,106.8).get(0).name.equals("Jalan B 7"));
        try{Road.parse("{\"code\":\"NoRoute\"}");throw new AssertionError();}catch(org.json.JSONException expected){count++;}
        // One tile with a primary road split in two, a footpath that must be dropped, and a street name.
        java.io.ByteArrayOutputStream tile=new java.io.ByteArrayOutputStream();
        tile.write(field(26,cat(field(10,"transportation".getBytes()),field(26,"class".getBytes()),
            field(34,field(10,"primary".getBytes())),field(34,field(10,"path".getBytes())),
            field(18,cat(field(18,new byte[]{0,0}),new byte[]{24,2},field(34,new byte[]{9,0,0,10,(byte)200,1,0}))),
            field(18,cat(field(18,new byte[]{0,0}),new byte[]{24,2},field(34,new byte[]{9,(byte)200,1,0,10,0,(byte)200,1}))),
            field(18,cat(field(18,new byte[]{0,1}),new byte[]{24,2},field(34,new byte[]{9,0,0,10,(byte)200,1,0}))))));
        tile.write(field(26,cat(field(10,"transportation_name".getBytes()),field(26,"name".getBytes()),field(34,field(10,"Jalan Contoh!".getBytes())),
            field(18,cat(field(18,new byte[]{0,0}),new byte[]{24,2},field(34,new byte[]{9,0,0,10,(byte)200,2,0}))))));
        java.util.List<Lines.Way> ways=Lines.decode(tile.toByteArray(),14,13053,8474);
        ok(ways.size()==3 && ways.get(0).kind=='t');
        double[] corner=ways.get(0).points.get(0);
        ok(java.util.Arrays.equals(Lines.tile(corner[0]-1e-5,corner[1]+1e-5,14),new int[]{13053,8474}));
        String lines=Lines.area(ways,corner[0],corner[1],600);
        if(!lines.startsWith("t"))throw new AssertionError(lines);
        ok(lines.chars().filter(c->c=='!').count()==2 && lines.endsWith(" Jl. Contoh!") && !lines.contains("\\"));
        java.nio.file.Files.write(java.nio.file.Paths.get(args[1]),lines.getBytes("UTF-8"));
        try{Lines.decode(new byte[]{26,100,1},14,0,0);throw new AssertionError();}catch(IllegalArgumentException expected){count++;}
        links();
        StringBuilder shapes=new StringBuilder();
        for(String symbol:new String[]{"↑","↗","→","↶","←","↖","⟳","⚑","…"}){
            shapes.append(symbol);
            for(float[] p:id.arahin.watch.Frame.shape(symbol))for(float v:p)shapes.append(' ').append(Math.round(v*10));
            shapes.append('\n');
        }
        java.nio.file.Files.write(java.nio.file.Paths.get(args[0]).resolveSibling("shapes.txt"),shapes.toString().getBytes("UTF-8"));
        System.out.println(count+" pengujian Android lulus");
    }
}
