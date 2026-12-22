package id.arahin.app;

import java.util.UUID;

final class Trip {
    final String session=UUID.randomUUID().toString();
    long sequence, lastSent=-1;
    private String last="", step="", lastInstruction="";
    private int previous=-1, warned;
    boolean pulse;
    /** Two equal turns in a row each get their own warning. */
    void next(){step="";}
    boolean update(Guide guide, String summary, long now) {
        return update(guide,summary,now,false);
    }
    boolean update(Guide guide,String summary,long now,boolean saving) {
        String id=guide.symbol()+guide.glyph+guide.detail;
        String instruction=guide.glyph+guide.title+"\n"+guide.detail;
        String fingerprint=instruction+"\n"+summary;
        pulse=false;
        if(last.equals(fingerprint) && now-lastSent<45000) return false;
        // Never delay a changed maneuver or distance. Only coalesce ETA-only updates.
        if(saving && instruction.equals(lastInstruction) && now-lastSent<15000) return false;
        lastInstruction=instruction;
        int m=guide.meters();
        if(!id.equals(step) || (previous>=0 && m>previous+150)) warned=0;
        int zone=m<0?0:m<=50?2:m<=200?1:0;
        if(zone>warned && (!guide.symbol().isEmpty() || !guide.glyph.isEmpty()) && guide.move!=Move.STRAIGHT) {
            pulse=true;
            warned=zone;
        }
        step=id; previous=m; lastSent=now; last=fingerprint; sequence++;
        return true;
    }
}
