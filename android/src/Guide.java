package id.arahin.app;

import java.util.Locale;
import java.util.regex.*;

final class Guide {
    static final String MAPS = "com.google.android.apps.maps";
    private static final Pattern STEP = Pattern.compile(
        "^(?:(?:dalam|in) +)?([0-9]{1,4}(?:[.,][0-9]{1,2})?) *(km|m|ft|mi|yd)\\b[ .·•|:–—-]*(.*)$", Pattern.CASE_INSENSITIVE);
    private static final Object[][] MOVES = {
        {Move.SLIGHT_LEFT,"belok sedikit ke kiri","slight left","turn slight left"},
        {Move.SLIGHT_RIGHT,"belok sedikit ke kanan","slight right","turn slight right"},
        {Move.SHARP_LEFT,"belok tajam ke kiri","sharp left","turn sharp left"},
        {Move.SHARP_RIGHT,"belok tajam ke kanan","sharp right","turn sharp right"},
        {Move.EXIT_LEFT,"ambil jalan keluar di kiri","take the exit on the left"},
        {Move.EXIT_RIGHT,"ambil jalan keluar di kanan","take the exit on the right"},
        {Move.LEFT,"belok kiri","belok ke kiri","turn left"},
        {Move.RIGHT,"belok kanan","belok ke kanan","turn right"},
        {Move.UTURN,"putar balik","putar arah","make a u-turn"},
        {Move.KEEP_LEFT,"ambil kiri","tetap di kiri","keep left"},
        {Move.KEEP_RIGHT,"ambil kanan","tetap di kanan","keep right"},
        {Move.ROUNDABOUT,"di bundaran","at the roundabout","masuki bundaran"},
        {Move.STRAIGHT,"terus lurus","lurus","continue straight","go straight","head"}
    };
    /** Null when the wording is unknown. */
    final Move move;
    final String title, detail, distance;
    String glyph="";
    Guide(String title, String detail) { move = null; distance = ""; this.title = title; this.detail = detail; }
    Guide(Move move, String distance, String detail) {
        this.move = move; this.distance = distance; title = move.text()+(distance.isEmpty() ? "" : " · "+distance); this.detail = detail;
    }
    static Guide recalculating() { return new Guide(Move.RECALCULATE, "", Lang.t("Wait for new directions","Tunggu petunjuk baru")); }
    static final Pattern TIME = Pattern.compile("(?<![0-9])(?:[01]?[0-9]|2[0-3])[:.][0-5][0-9](?![0-9])(?: *[ap]m)?(?! *(?:km|mi|m|ft)\\b)", Pattern.CASE_INSENSITIVE);
    static final Pattern LENGTH = Pattern.compile("(?<![0-9.,])([0-9]+(?:[.,][0-9]+)?) *(km|mi|m|yd|ft)\\b", Pattern.CASE_INSENSITIVE);
    static final Pattern DURATION = Pattern.compile("(?:[0-9]+ *(?:jam|hr|hours?|h)\\b *)?(?:[0-9]+ *(?:menit|mnt|min|mins|minutes?)\\b)|[0-9]+ *(?:jam|hr|hours?|h)\\b", Pattern.CASE_INSENSITIVE);
    static String match(Pattern p, String text) {
        Matcher m=p.matcher(text);
        return m.find()?m.group().trim():"";
    }
    static String summary(String raw) {
        String s=clean(raw), left=match(LENGTH,s), duration=match(DURATION,s);
        String eta=match(TIME,LENGTH.matcher(s).replaceAll(" "));
        return (left+(left.isEmpty()||duration.isEmpty()?"":" · ")+duration+
            (eta.isEmpty()?"":(left.isEmpty()&&duration.isEmpty()?"":" · ")+"ETA "+eta)).trim();
    }
    int meters() {
        Matcher m=LENGTH.matcher(title);
        if(!m.find()) return -1;
        double value=Double.parseDouble(m.group(1).replace(',','.'));
        switch(m.group(2).toLowerCase(Locale.ROOT)) {
            case "km":value*=1000;break;
            case "ft":value*=0.3048;break;
            case "mi":value*=1609.344;break;
            case "yd":value*=0.9144;break;
        }
        return (int)Math.round(value);
    }
    String symbol() { return move==null?"":move.symbol; }
    static String clean(String s) {
        if (s == null) return "";
        return s.substring(0, Math.min(s.length(), 300)).replaceAll("[\\s\\p{Z}]+"," ").trim();
    }
    static Move direction(String line) {
        for (Object[] group : MOVES)
            for (int i=1; i<group.length; i++)
                if (line.equals(group[i]) || line.startsWith(group[i]+" ") || line.startsWith(group[i]+","))
                    return (Move)group[0];
        return null;
    }
    static Guide read(String app, boolean ongoing, boolean navigation, String... fields) {
        if (!MAPS.equals(app) || !ongoing) return null;
        String distance="", instruction="", fallback="";
        Move action=null;
        for (String raw : fields) {
            String part = clean(raw);
            String lower = part.toLowerCase(Locale.ROOT);
            if (lower.startsWith("mencari rute") || lower.startsWith("menghitung ulang") ||
                lower.startsWith("rerouting") || lower.startsWith("finding a better route"))
                return navigation ? recalculating() : null;
            if (navigation && (lower.equals("anda telah tiba") || lower.equals("you have arrived")))
                return new Guide(Move.ARRIVED, "", Lang.t("Trip finished","Perjalanan selesai"));
            Matcher m = STEP.matcher(part);
            if (m.matches()) {
                if (DURATION.matcher(part).find()) continue;
                if (distance.isEmpty()) distance = m.group(1)+" "+m.group(2);
                part = m.group(3);
                lower = part.toLowerCase(Locale.ROOT);
            }
            if (part.isEmpty() || DURATION.matcher(part).find()) continue;
            Move found = direction(lower);
            if (found != null && action == null) {
                action = found;
                instruction = part;
            }
            if (fallback.isEmpty()) fallback = part;
        }
        if (action == null) {
            if (!navigation || (distance.isEmpty() && fallback.isEmpty())) return null;
            // Unknown wording: pass it on unchanged and never guess a direction.
            return new Guide(distance.isEmpty() ? "Google Maps" : distance, fallback);
        }
        if (!navigation && distance.isEmpty()) return null;
        return new Guide(action, distance, instruction);
    }
}
