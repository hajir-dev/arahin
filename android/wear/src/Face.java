package id.arahin.watch;

import android.Manifest;
import android.app.*;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.os.*;
import android.text.*;
import android.view.*;

public class Face extends Activity {
    private final Handler clock=new Handler(Looper.getMainLooper());
    private Picture view;
    private final Runnable tick=new Runnable(){public void run(){refresh();clock.postDelayed(this,1000);}};

    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);
        view=new Picture(this);setContentView(view);
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},1);
        // For the layout check on an emulator without a phone.
        String sample=BuildConfig.DEBUG?getIntent().getStringExtra("frame"):null;
        if(sample!=null)Receiver.accept(this,sample.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
    @Override protected void onStart(){
        super.onStart();Receiver.shown=this::refresh;
        getSystemService(NotificationManager.class).cancel(Receiver.NOTE);tick.run();
    }
    @Override protected void onStop(){Receiver.shown=null;clock.removeCallbacks(tick);super.onStop();}
    private void refresh(){
        Frame f=Receiver.latest;
        boolean live=f!=null && !f.end && System.currentTimeMillis()<f.until;
        if(live)getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        Frame next=live?f:null;String idle=f!=null && f.end?Receiver.say(this,"Finished","Selesai"):Receiver.say(this,"Waiting for phone","Menunggu HP");
        if(next==view.frame && idle.equals(view.idle))return;
        view.frame=next;view.idle=idle;view.invalidate();
        view.setContentDescription(next==null?idle:next.title+". "+next.detail+". "+next.info);
    }

    static final class Picture extends View {
        Frame frame;String idle="";
        private final TextPaint text=new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
        Picture(Context c){super(c);setBackgroundColor(0xff000000);}
        /** Centred lines that stay inside a round screen. Returns the next free height. */
        private float write(Canvas c,String words,float top,float size,int color,int lines){
            if(words.isEmpty())return top;
            float w=getWidth(),h=getHeight(),middle=top+size*lines*.6f-h/2;
            float room=getResources().getConfiguration().isScreenRound()?2*(float)Math.sqrt(Math.max(0,w*w/4-middle*middle))-w*.08f:w*.9f;
            text.setTextSize(size);text.setColor(color);
            StaticLayout l=StaticLayout.Builder.obtain(words,0,words.length(),text,(int)Math.max(w*.3f,room))
                .setAlignment(Layout.Alignment.ALIGN_CENTER).setMaxLines(lines).setEllipsize(TextUtils.TruncateAt.END).build();
            c.save();c.translate((w-l.getWidth())/2f,top);l.draw(c);c.restore();
            return top+l.getHeight();
        }
        @Override protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight();
            text.setTypeface(Typeface.DEFAULT_BOLD);
            if(frame==null){write(c,"Arahin",h*.36f,h*.07f,0xff6af5c5,1);write(c,idle,h*.46f,h*(idle.length()>12?.075f:.1f),0xffffffff,1);return;}
            if(frame.test)write(c,Receiver.say(getContext(),"SIMULATION","SIMULASI"),h*.05f,h*.045f,0xffffbb78,1);
            float size=h*.3f,left=(w-size)/2,top=h*.1f;
            c.save();c.translate(left,top);c.scale(size/100,size/100);
            ink.setColor(0xff6af5c5);ink.setStyle(Paint.Style.FILL);
            float[][] shape=Frame.shape(frame.arrow);
            for(float[] p:shape){
                Path path=new Path();path.moveTo(p[0],p[1]);
                for(int i=2;i<p.length;i+=2)path.lineTo(p[i],p[i+1]);
                path.close();c.drawPath(path,ink);
            }
            if(shape.length==0 && !frame.glyph.isEmpty()){
                for(int i=0;i<576;i++)if((Character.digit(frame.glyph.charAt(i/4),16)&(8>>i%4))!=0)
                    c.drawRect(2+i%24*4,2+i/24*4,6+i%24*4,6+i/24*4,ink);
            }else if(shape.length==0 && frame.map.length>=4){
                Path path=new Path();path.moveTo(frame.map[0],frame.map[1]);
                for(int i=2;i<frame.map.length;i+=2)path.lineTo(frame.map[i],frame.map[i+1]);
                ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(5);c.drawPath(path,ink);
            }
            c.restore();
            String[] words=frame.words();
            float y=write(c,words[0],h*.42f,h*(words[0].length()>8?.095f:.145f),0xffffffff,words[0].length()>8?2:1);
            text.setTypeface(Typeface.DEFAULT);
            write(c,words[1],y+h*.005f,h*.066f,0xffd5e6e8,2);
            write(c,frame.info,h*.81f,h*.05f,0xff6af5c5,2);
        }
    }
}
