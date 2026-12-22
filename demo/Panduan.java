import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Satu instance per perjalanan. Panggil berurutan dari satu thread.
public final class Panduan {
    private static final Pattern JARAK = Pattern.compile(
        "^(?:dalam |in )?(\\d{1,4}(?:[.,]\\d{1,2})?) *(km|m)\\b");
    private static final Pattern ARAH = Pattern.compile(
        "^(belok kiri|turn left|belok kanan|turn right|lurus|continue straight|putar balik|make a u-turn)\\b");
    private long terakhir = Long.MIN_VALUE;
    private int urutan;
    private String sebelumnya = "";
    private boolean selesai;

    // Nilai null berarti tampilan jam tidak perlu berubah.
    public String baca(String paket, long waktu, String judul, String teks) {
        if (!"com.google.android.apps.maps".equals(paket) || selesai || waktu < terakhir)
            return null;
        String input = ((judul == null ? "" : judul) + " " + (teks == null ? "" : teks))
            .toLowerCase(Locale.ROOT).replace('\u00a0', ' ').trim().replaceAll("\\s+", " ");
        String tampilan;
        if (input.equals("anda telah tiba") || input.equals("you have arrived")) {
            selesai = true;
            tampilan = "TIBA";
        } else {
            Matcher jarak = JARAK.matcher(input);
            if (!jarak.find()) return null;
            String sisa = input.substring(jarak.end()).replaceFirst("^[ ,·:–—-]+", "");
            Matcher arah = ARAH.matcher(sisa);
            if (!arah.find()) return null;
            boolean km = "km".equals(jarak.group(2));
            String angka = jarak.group(1).replace(',', '.');
            if (!km && angka.contains(".")) return null;
            long meter = Math.round(Double.parseDouble(angka) * (km ? 1000 : 1));
            String gerak;
            switch (arah.group(1)) {
                case "belok kiri": case "turn left": gerak = "KIRI"; break;
                case "belok kanan": case "turn right": gerak = "KANAN"; break;
                case "lurus": case "continue straight": gerak = "LURUS"; break;
                default: gerak = "PUTAR BALIK";
            }
            tampilan = gerak + " · " + meter + " m";
        }
        terakhir = waktu;
        if (sebelumnya.equals(tampilan)) return null;
        sebelumnya = tampilan;
        return (++urutan) + "  " + tampilan;
    }
}
