package id.arahin.app;

/** What the rider has to do. The symbol goes to the watches, the words follow the language. */
enum Move {
    LEFT("←","Turn left","Belok kiri"),RIGHT("→","Turn right","Belok kanan"),
    SLIGHT_LEFT("↖","Bear left","Serong kiri"),SLIGHT_RIGHT("↗","Bear right","Serong kanan"),
    SHARP_LEFT("←","Sharp left","Tajam kiri"),SHARP_RIGHT("→","Sharp right","Tajam kanan"),
    EXIT_LEFT("↖","Exit left","Keluar kiri"),EXIT_RIGHT("↗","Exit right","Keluar kanan"),
    KEEP_LEFT("↖","Keep left","Tetap kiri"),KEEP_RIGHT("↗","Keep right","Tetap kanan"),
    MERGE_LEFT("↖","Merge left","Gabung kiri"),MERGE_RIGHT("↗","Merge right","Gabung kanan"),
    UTURN("↶","Make a U-turn","Putar balik"),ROUNDABOUT("⟳","Roundabout","Bundaran"),
    STRAIGHT("↑","Go straight","Lurus"),RECALCULATE("…","Recalculating","Menghitung ulang"),
    ARRIVE("⚑","Arrive","Tiba"),ARRIVED("⚑","You have arrived","Tiba di tujuan");
    final String symbol;
    private final String en,id;
    Move(String symbol,String en,String id){this.symbol=symbol;this.en=en;this.id=id;}
    String text(){return Lang.t(en,id);}
}
