import java.util.Objects;

public class Uji {
    static int jumlah;
    static void cek(String harapan, String hasil) {
        if (!Objects.equals(harapan, hasil)) throw new AssertionError(harapan + " != " + hasil);
        jumlah++;
        if (hasil != null) System.out.println(hasil);
    }
    public static void main(String[] args) {
        String p = "com.google.android.apps.maps";
        Panduan sesi = new Panduan();
        cek(null, sesi.baca("lain", 1, "100 m", "Belok kanan"));
        cek(null, sesi.baca(p, 2, null, null));
        cek(null, sesi.baca(p, 3, "20 km", "Perjalanan 35 menit"));
        cek("1  KIRI · 1200 m", sesi.baca(p, 4, "Dalam 1,2 km", "Belok kiri ke Jl. Merdeka"));
        cek(null, sesi.baca(p, 6, "1.2 km", "Turn left"));
        cek(null, sesi.baca(p, 5, "900 m", "Belok kanan"));
        cek("2  KIRI · 150 m", sesi.baca(p, 7, "150 m · Belok kiri", null));
        cek("3  KANAN · 80 m", sesi.baca(p, 8, "In 80 m", "Turn right"));
        cek("4  LURUS · 50 m", sesi.baca(p, 9, "50m", "Lurus"));
        cek("5  PUTAR BALIK · 20 m", sesi.baca(p, 10, "20 m", "Putar balik"));
        cek("6  TIBA", sesi.baca(p, 11, "Anda telah tiba", ""));
        cek(null, sesi.baca(p, 12, "50m", "Lurus"));
        System.out.println(jumlah + " pengujian lulus");
    }
}
