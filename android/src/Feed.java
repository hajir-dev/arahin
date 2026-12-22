package id.arahin.app;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.*;

/** Hands the newest message to a reader on this phone. Loopback only, one request per connection. */
final class Feed implements Closeable {
    static final int PORT=47931;
    static final String PATH="/v1/guide",HEADER="x-arahin-code:";
    private final ServerSocket server;
    private final byte[] code;
    private final Runnable taken;
    private volatile byte[] body="{}".getBytes(StandardCharsets.UTF_8);

    Feed(int port,String code,Runnable taken) throws IOException {
        this.code=code.getBytes(StandardCharsets.UTF_8);this.taken=taken;
        server=new ServerSocket();
        try{
            server.setReuseAddress(true);
            server.bind(new InetSocketAddress(InetAddress.getByAddress(new byte[]{127,0,0,1}),port),8);
        }catch(IOException e){server.close();throw e;}
        Thread t=new Thread(this::listen,"feed");t.setDaemon(true);t.start();
    }
    int port(){return server.getLocalPort();}
    void put(byte[] next){body=next;}
    /** Without letters and digits that look alike. */
    static String code(){
        String from="ABCDEFGHJKMNPQRSTUVWXYZ23456789";
        SecureRandom random=new SecureRandom();
        StringBuilder out=new StringBuilder();
        for(int i=0;i<8;i++)out.append(from.charAt(random.nextInt(from.length())));
        return out.toString();
    }
    private void listen(){
        while(!server.isClosed())try(Socket s=server.accept()){
            s.setSoTimeout(1500);answer(s);
        }catch(IOException|RuntimeException ignored){}
    }
    private void answer(Socket s) throws IOException {
        InputStream in=new BufferedInputStream(s.getInputStream());
        String first=line(in),given="";
        for(int i=0;i<40;i++){
            String next=line(in);
            if(next.isEmpty())break;
            if(next.regionMatches(true,0,HEADER,0,HEADER.length()))given=next.substring(HEADER.length()).trim();
        }
        boolean known=MessageDigest.isEqual(code,given.getBytes(StandardCharsets.UTF_8));
        boolean right=first.startsWith("GET "+PATH+" ");
        byte[] data=known&&right?body:"{}".getBytes(StandardCharsets.UTF_8);
        String head="HTTP/1.1 "+(!known?"403 Forbidden":right?"200 OK":"404 Not Found")
            +"\r\nContent-Type: application/json; charset=utf-8\r\nCache-Control: no-store\r\nConnection: close\r\nContent-Length: "+data.length+"\r\n\r\n";
        OutputStream out=s.getOutputStream();
        out.write(head.getBytes(StandardCharsets.US_ASCII));out.write(data);out.flush();
        if(known && right)taken.run();
    }
    private static String line(InputStream in) throws IOException {
        StringBuilder out=new StringBuilder();
        for(int c;(c=in.read())!='\n';){
            if(c<0 || out.length()>1000)throw new IOException();
            if(c!='\r')out.append((char)c);
        }
        return out.toString();
    }
    @Override public void close(){try{server.close();}catch(IOException ignored){}}
}
