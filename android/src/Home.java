package id.arahin.app;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.Locale;
import static id.arahin.app.Lang.t;

public class Home extends Activity {
    static final int INK=0xff102f37,GREEN=0xff007563,MINT=0xff74edc1,SOFT=0xffedf4f1,WHITE=Color.WHITE;
    TextView mode,title,detail,summary,launch,credit;
    ImageView turn;
    ImageButton remove,watch,theme,here,about;
    ProgressBar progress;
    Atlas atlas;
    boolean saving;
    Bundle mapState;
    final Runnable tripListener=this::refresh;
    LinearLayout card;
    Handler handler=new Handler(Looper.getMainLooper());

    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    GradientDrawable box(int color,int radius){
        GradientDrawable shape=new GradientDrawable();shape.setColor(color);shape.setCornerRadius(dp(radius));return shape;
    }
    LinearLayout group(boolean vertical){
        LinearLayout row=new LinearLayout(this);
        row.setOrientation(vertical?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);return row;
    }
    TextView label(String text,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(text);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }
    LinearLayout.LayoutParams flex(){return new LinearLayout.LayoutParams(0,-2,1);}
    ImageButton icon(int res,String desc,View.OnClickListener act){
        ImageButton b=new ImageButton(this);b.setImageResource(res);b.setColorFilter(INK);
        b.setContentDescription(desc);b.setTooltipText(desc);b.setOnClickListener(act);
        b.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x22007465),box(WHITE,15),null));
        b.setLayoutParams(new LinearLayout.LayoutParams(dp(48),dp(48)));return b;
    }
    void gap(LinearLayout row,int width){row.addView(new View(this),dp(width),1);}
    void floatAt(FrameLayout frame,View v,int gravity,int x,int y){
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-2,-2,gravity);
        p.setMargins(dp(x),dp(y),dp(x),dp(y));frame.addView(v,p);v.setElevation(dp(3));
    }
    void info(String topic,String text){
        new AlertDialog.Builder(this).setTitle(topic).setMessage(text).setPositiveButton(t("Close","Tutup"),null).show();
    }
    void power(boolean next){
        if(next==saving || isFinishing())return;
        getSharedPreferences("options",0).edit().putBoolean("powerSave",next).apply();
        if(Watch.enabled(this) && Relay.active!=null && Relay.current!=null){
            Relay.active.trip.sequence++;
            Relay.active.trip.pulse=false;
            Relay.show(this,Relay.current,Relay.info,Relay.LIVE,Relay.active.trip);
        }
        recreate();
    }
    void powerInfo(){
        info(t("Power saving","Mode hemat daya"),t("Start a route, then lock the phone screen. In this mode Arahin does not load the map or vibrate the phone. The route and the watch connection keep running, so GPS stays in use. Tap Back to the map to leave this mode.\n\nThe watch app on the phone still needs notifications. Make sure Arahin is on in its notification settings. Google Maps sound and vibration and the system settings do not change.\n\nThe permission status does not show whether the watch has received the directions.","Mulai rute, lalu kunci layar HP. Arahin tidak memuat peta atau menggetarkan HP dalam mode ini. Rute dan sambungan jam tetap berjalan, jadi GPS tetap dipakai. Ketuk Kembali ke peta untuk keluar dari mode ini.\n\nAplikasi jam di HP tetap memerlukan notifikasi. Pastikan Arahin aktif di pengaturan notifikasinya. Suara dan getaran Google Maps serta pengaturan sistem tidak berubah.\n\nStatus izin tidak menunjukkan apakah jam sudah menerima petunjuk."));
    }
    void help(){
        if(saving){powerInfo();return;}
        info(t("Quick guide","Panduan singkat"),t("Battery\nTap the battery icon next to Find Route to switch to power saving and focus on the watch.\n\nMap\nDrag, pinch or double tap to zoom. Search for a place or tap the map to choose a destination. Press Find Route to see the route, then Start to follow your position and show the route on the watch. Press Stop to end it. Directions appear on the card, in the notification and on the watch. If Google Maps is navigating, its directions are used. Motorcycle routes avoid toll roads. You can change the vehicle in Settings. When you press Find Route, your position and destination are sent to a public route server, and again when you leave the route: FOSSGIS Valhalla for motorcycles, OSRM for cars. The frame icon centres the destination, the route or your location.\n\nMy location\nThe blue dot is the position of the phone. Tap the arrow icon to let the map follow you, and drag the map to stop following. Location is read only while the map is open or a route is running, and is not stored.\n\nGPX route\nThe path icon opens GPX import and an example. Green marks the start, orange the end. This path is only a preview.\n\nWatch\nThe watch icon opens the watch type, connection and permissions. You can choose Huawei, Amazfit, Garmin, Wear OS or Xiaomi.\n\nMap privacy\nOpenFreeMap receives requests for the visible map area, including the area around your location and when you open a GPX file. Search words and your approximate position (about 1 km) are sent to Photon when you stop typing. Notification content and GPX files are not uploaded. Data © OpenStreetMap contributors and OpenMapTiles.","Baterai\nKetuk ikon baterai di samping tombol Cari Rute untuk beralih ke mode hemat daya dan fokus ke jam.\n\nPeta\nGeser, cubit atau ketuk dua kali untuk memperbesar. Cari lokasi atau ketuk peta untuk memilih tujuan. Tekan Cari Rute untuk melihat rutenya, lalu Mulai untuk mengikuti posisi dan menampilkan rute di jam. Tekan Berhenti untuk mengakhirinya. Petunjuk belokan muncul di kartu, notifikasi dan jam. Jika navigasi Google Maps berjalan, petunjuknya yang dipakai. Rute motor tidak melewati jalan tol. Kendaraan dapat diganti di Pengaturan. Saat Anda menekan Cari Rute, posisi dan tujuan dikirim ke server rute publik, juga ketika keluar dari rute: FOSSGIS Valhalla untuk motor, OSRM untuk mobil. Bingkai memusatkan tujuan, rute atau lokasi Anda.\n\nLokasi saya\nTitik biru menunjukkan posisi HP. Ketuk ikon panah agar peta mengikuti posisi, geser peta untuk berhenti mengikuti. Lokasi hanya dibaca saat peta terbuka atau rute berjalan, dan tidak disimpan.\n\nRute GPX\nIkon jalur membuka impor dan contoh GPX. Hijau menandai awal, oranye menandai akhir. Jalur ini hanya pratinjau.\n\nJam\nIkon jam membuka pilihan jenis jam, sambungan dan izin. Huawei, Amazfit, Garmin, Wear OS dan Xiaomi dapat dipilih.\n\nPrivasi peta\nOpenFreeMap menerima permintaan area peta yang terlihat, termasuk area di sekitar lokasi Anda dan saat membuka GPX. Kata pencarian dan perkiraan posisi Anda (sekitar 1 km) dikirim ke Photon saat Anda berhenti mengetik. Isi notifikasi dan file GPX tidak diunggah. Data © OpenStreetMap contributors dan OpenMapTiles."));
    }
    /** Permission alone is not enough: the reader must also be running. */
    boolean reading(){return readAccess() && Relay.active!=null;}
    private int attempts;
    private final Runnable reconnect=new Runnable(){public void run(){
        if(reading() || !readAccess() || attempts++>=4)return;
        Relay.reconnect(Home.this);handler.postDelayed(this,3000);
    }};
    void autostart(){
        try{startActivity(new Intent("miui.intent.action.OP_AUTO_START").addCategory(Intent.CATEGORY_DEFAULT).setPackage("com.miui.securitycenter"));}
        catch(ActivityNotFoundException|SecurityException e){
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.fromParts("package",getPackageName(),null)));
        }
    }
    boolean readAccess(){return Relay.manager(this).isNotificationListenerAccessGranted(new ComponentName(this,Relay.class));}
    void panel(boolean device){
        AlertDialog dialog=new AlertDialog.Builder(this).create();
        LinearLayout list=group(true);list.setPadding(dp(18),dp(16),dp(14),dp(16));
        Link watch=Watch.link(this);
        LinearLayout head=group(false);head.addView(label(device?watch.label():t("Settings","Pengaturan"),21,INK,true),flex());
        head.addView(icon(R.drawable.m_info,"Info",v->{
            if(device)info(watch.label(),watch.help(this)+t("\n\nAllow sending and reading on the phone. Android grants reading access to all notifications. Arahin processes only Google Maps content. Street names can be visible on the watch and in the notification history.","\n\nBeri izin kirim dan baca di HP. Android memberi akses baca semua notifikasi. Arahin hanya memproses isi Google Maps. Nama jalan dapat terlihat di layar jam dan riwayat notifikasi."));
            else info(t("Directions and vibration","Petunjuk dan getaran"),t("Remaining distance and ETA appear when Google Maps provides them. Alerts come at 200 m and 50 m. In notification mode the watch vibrates as set in the watch app on the phone. Phone vibration is optional.","Sisa perjalanan dan ETA muncul bila tersedia di Google Maps. Peringatan memakai ambang 200 m dan 50 m. Getaran jam pada mode notifikasi mengikuti aplikasi jam di HP. Getaran HP bersifat opsional."));
        }));
        head.addView(icon(R.drawable.m_close,t("Close","Tutup"),v->dialog.dismiss()));list.addView(head);
        if(device){
            list.addView(label(Watch.enabled(this)?Watch.status():t("Through notifications of ","Lewat notifikasi ")+watch.companion(),14,GREEN,true));
            option(list,R.drawable.m_layers,t("Watch type","Jenis jam"),(Boolean)null,v->{dialog.dismiss();brands();});
            option(list,R.drawable.m_bell,t("Notifications","Notifikasi"),canSend(),v->{dialog.dismiss();permission();});
            option(list,R.drawable.m_read,t("Read access","Akses baca"),reading(),v->{dialog.dismiss();startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));});
            if("xiaomi".equalsIgnoreCase(Build.MANUFACTURER))option(list,R.drawable.m_refresh,t("Autostart","Mulai otomatis"),(Boolean)null,v->{dialog.dismiss();autostart();});
            option(list,R.drawable.m_go,t("Direct connection","Sambungan langsung"),Watch.enabled(this),v->{
                dialog.dismiss();
                if(Watch.enabled(this)){Watch.disconnect(this);toast(Watch.status());refresh();}else connect(null);
            });
            if(watch instanceof ZeppLink)list.addView(label(t("Code for Zepp: ","Kode untuk Zepp: ")+ZeppLink.code(this),14,INK,true));
        }else{
            option(list,vehicleIcon(),t("Vehicle","Kendaraan"),Trail.car(this)?t("Car","Mobil"):t("Motorcycle","Motor"),v->{dialog.dismiss();vehicle();});
            option(list,R.drawable.m_options,t("Language","Bahasa"),LANGUAGES[language()],v->{dialog.dismiss();languages();});
            Switch eco=new Switch(this);
            eco.setText(t("Power saving","Hemat daya"));eco.setTextSize(15);eco.setTextColor(INK);
            eco.setMinHeight(dp(49));eco.setChecked(saving);
            eco.setOnCheckedChangeListener((v,on)->{dialog.dismiss();power(on);});
            list.addView(eco);
            toggle(list,"enabled",t("Forward navigation","Teruskan navigasi"),true);
            toggle(list,"street",t("Street name","Nama jalan"),true);
            toggle(list,"eta",t("Distance and ETA","Jarak dan ETA"),true);
            toggle(list,"buzz",t("Distance alerts","Peringatan jarak"),true);
            if(!saving)toggle(list,"phoneBuzz",t("Phone vibration","Getaran HP"),false);
            option(list,R.drawable.m_info,t("Guide","Panduan"),(Boolean)null,v->{dialog.dismiss();help();});
            option(list,R.drawable.m_map,t("Map data","Data peta"),(Boolean)null,v->{dialog.dismiss();mapData();});
        }
        ScrollView scroll=new ScrollView(this);scroll.addView(list);dialog.setView(scroll);dialog.show();
    }
    private AlertDialog first;
    /** First launch: which watch does the user have? The location question follows, so only one is on screen. */
    void welcome(){
        LinearLayout list=group(true);list.setPadding(dp(20),dp(20),dp(20),dp(12));
        list.addView(label(t("Choose your watch","Pilih jam Anda"),21,INK,true));
        TextView why=label(t("Directions appear on this watch. You can change it later with the watch icon.","Petunjuk arah akan tampil di jam ini. Anda dapat menggantinya nanti lewat ikon jam."),14,0xff48636a,false);
        why.setPadding(0,dp(6),0,dp(10));list.addView(why);
        for(Link l:Watch.LINKS){
            LinearLayout row=group(false),words=group(true);row.setMinimumHeight(dp(62));row.setPadding(dp(14),dp(8),dp(14),dp(8));
            row.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x22007465),box(SOFT,14),null));
            ImageView mark=new ImageView(this);mark.setImageResource(R.drawable.m_watch);mark.setColorFilter(GREEN);
            row.addView(mark,dp(26),dp(26));gap(row,12);
            boolean here=l.installed(this)!=null;
            words.addView(label(l.label(),16,INK,true));
            words.addView(label(t("Uses ","Memakai ")+l.companion()+(here?t(" · installed"," · terpasang"):""),13,here?GREEN:0xff48636a,here));
            row.addView(words,flex());
            row.setOnClickListener(v->{Watch.choose(this,l);welcomed(true);});
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(8);list.addView(row,p);
        }
        TextView later=label(t("Choose later","Pilih nanti"),15,GREEN,true);
        later.setGravity(Gravity.CENTER);later.setMinHeight(dp(48));
        later.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x22007465),null,box(WHITE,14)));
        later.setOnClickListener(v->{Watch.later(this);welcomed(false);});list.addView(later,-1,-2);
        ScrollView scroll=new ScrollView(this);scroll.addView(list);
        first=new AlertDialog.Builder(this).setView(scroll).setCancelable(false).create();first.show();
    }
    private void welcomed(boolean chosen){
        first.dismiss();first=null;rendered=null;refresh();
        if(atlas.online())creditTimer();
        if(chosen)connect(this::firstLocation);else firstLocation();
    }
    private AlertDialog trying;
    /** Tries the chosen watch and shows what happened. Without a direct connection a test notification shows whether the watch gets them. */
    void connect(Runnable after){
        Link link=Watch.link(this);
        LinearLayout body=group(true);body.setPadding(dp(22),dp(20),dp(22),dp(4));
        body.addView(label(link.label(),21,INK,true));
        TextView text=label(t("Connecting…","Menyambungkan…"),15,INK,false);text.setPadding(0,dp(10),0,dp(10));body.addView(text);
        ProgressBar wait=new ProgressBar(this);body.addView(wait,dp(36),dp(36));
        AlertDialog dialog=new AlertDialog.Builder(this).setView(body)
            .setPositiveButton(t("Close","Tutup"),null).setNegativeButton(t("Try again","Coba lagi"),null)
            .setNeutralButton(t("Test notification","Notifikasi uji"),null).create();
        dialog.setCanceledOnTouchOutside(false);
        dialog.setOnDismissListener(d->{if(trying==dialog)trying=null;if(!isFinishing() && !isDestroyed()){refresh();if(after!=null)after.run();}});
        trying=dialog;dialog.show();
        Button again=dialog.getButton(AlertDialog.BUTTON_NEGATIVE),test=dialog.getButton(AlertDialog.BUTTON_NEUTRAL);
        test.setOnClickListener(v->{
            // The permission screen covers the dialog, so the button can be used again afterwards.
            if(!canSend()){permission();return;}
            Relay.test(this);
            text.setText(t("Test notification sent. Look at your watch.\n\nNothing there? Allow Arahin in the notification settings of ","Notifikasi uji terkirim. Lihat jam Anda.\n\nTidak muncul? Izinkan Arahin di pengaturan notifikasi ")+link.companion()+t(", and check that Do not disturb is off on the watch.",", dan pastikan mode Jangan ganggu di jam mati."));
        });
        Runnable run=()->{
            again.setVisibility(View.GONE);test.setVisibility(View.GONE);wait.setVisibility(View.VISIBLE);
            text.setText(t("Connecting…","Menyambungkan…"));
            Watch.connect(this,(ok,en,id)->{
                if(trying!=dialog)return;
                wait.setVisibility(View.GONE);again.setVisibility(ok?View.GONE:View.VISIBLE);
                // Without the companion app nothing forwards notifications either.
                boolean absent=link.installed(this)==null && !(link instanceof WearLink);
                test.setVisibility(ok || absent?View.GONE:View.VISIBLE);
                text.setText(t(en,id)+(ok?"":absent?t("\n\nInstall it and pair the watch, then try again.","\n\nPasang dan hubungkan jamnya, lalu coba lagi."):t("\n\nDirections go to the watch as notifications.","\n\nPetunjuk dikirim ke jam sebagai notifikasi.")));
            });
        };
        again.setOnClickListener(v->run.run());run.run();
    }
    void brands(){
        String[] names=new String[Watch.LINKS.length];int now=0;
        for(int i=0;i<names.length;i++){names[i]=Watch.LINKS[i].label();if(Watch.LINKS[i]==Watch.link(this))now=i;}
        new AlertDialog.Builder(this).setTitle(t("Watch type","Jenis jam")).setSingleChoiceItems(names,now,(d,i)->{
            d.dismiss();Watch.choose(this,Watch.LINKS[i]);rendered=null;refresh();connect(()->panel(true));
        }).setNegativeButton(t("Cancel","Batal"),null).show();
    }
    private int vehicleIcon(){return Trail.car(this)?R.drawable.m_car:R.drawable.m_motorcycle;}
    void vehicle(){
        new AlertDialog.Builder(this).setTitle(t("Vehicle","Kendaraan")).setSingleChoiceItems(
            new String[]{t("Motorcycle","Motor"),t("Car","Mobil")},Trail.car(this)?1:0,(d,i)->{
            d.dismiss();
            if((i==1)==Trail.car(this))return;
            getSharedPreferences("options",0).edit().putBoolean("car",i==1).apply();
            Trail.replan();
            if(atlas!=null)atlas.last();
            refresh();
        }).setNegativeButton(t("Cancel","Batal"),null).show();
    }
    /** The names of the languages stay in their own language. */
    private static final String[] LANGUAGES={null,"Indonesia","English"};
    private static final String[] CODES={"",Lang.ID,Lang.EN};
    private int language(){
        LANGUAGES[0]=t("Automatic","Otomatis");
        String now=getSharedPreferences("options",0).getString(App.LANGUAGE,"");
        return now.equals(Lang.ID)?1:now.equals(Lang.EN)?2:0;
    }
    void languages(){
        new AlertDialog.Builder(this).setTitle(t("Language","Bahasa")).setSingleChoiceItems(LANGUAGES,language(),(d,i)->{
            d.dismiss();
            getSharedPreferences("options",0).edit().putString(App.LANGUAGE,CODES[i]).apply();
            App.language(this);recreate();
        }).setNegativeButton(t("Cancel","Batal"),null).show();
    }
    void option(LinearLayout list,int id,String text,String value,View.OnClickListener action){
        option(list,id,text,(Boolean)null,action);
        LinearLayout row=(LinearLayout)list.getChildAt(list.getChildCount()-1);
        TextView end=(TextView)row.getChildAt(row.getChildCount()-1);end.setText(value);end.setTextSize(14);
    }
    void option(LinearLayout list,int id,String text,Boolean on,View.OnClickListener action){
        LinearLayout row=group(false);row.setMinimumHeight(dp(58));row.setOnClickListener(action);
        ImageView mark=new ImageView(this);mark.setImageResource(id);row.addView(mark,dp(30),dp(25));
        gap(row,10);row.addView(label(text,16,INK,false),flex());
        row.addView(label(on==null?"›":on?t("On","Aktif"):t("Off","Mati"),on==null?24:14,on==Boolean.FALSE?0xffb04d21:GREEN,true));list.addView(row);
    }
    void press(){
        if(Trail.going)end();
        else if(Trail.goal!=null && Trail.road!=null)begin();
        else find();
    }
    /** Preview on the phone only. This is the moment the position and destination go to the route server, as the guide says. */
    void find(){
        if(atlas==null || atlas.destination==null)return;
        if(!canLocate()){askLocation(5);return;}
        if(!locationOn())return;
        Trail.find(atlas.destination,atlas.name);
        atlas.locate(false);atlas.last();refresh();
    }
    /** Follows the position on the phone and sends directions to the watch, also with the screen off. */
    void begin(){
        Trail.begin();
        if(canLocate())Ride.start(this);
        atlas.locate(true);refresh();
    }
    /** A route can also end from its notification. */
    private boolean drove;
    void end(){
        if(Trail.goal==null)return;
        Trail.stop();
        refresh();
    }
    boolean locationOn(){
        android.location.LocationManager gps=getSystemService(android.location.LocationManager.class);
        if(gps.isProviderEnabled("gps") || gps.isProviderEnabled("network"))return true;
        toast(t("Turn on location on the phone","Aktifkan lokasi HP"));
        startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));return false;
    }
    EditText query;
    LinearLayout results;
    private int searches;
    private boolean filling;
    private String asked="";
    private final Runnable typed=this::search;
    private void fill(String text){filling=true;query.setText(text);filling=false;}
    private void keyboard(){
        query.clearFocus();
        getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(query.getWindowToken(),0);
    }
    LinearLayout searchView(){
        LinearLayout all=group(true),field=group(false);
        field.setBackground(box(WHITE,16));field.setElevation(dp(3));
        query=new EditText(this);query.setHint(t("Search for a place","Cari lokasi"));query.setSingleLine();query.setTextSize(16);
        query.setTextColor(INK);query.setHintTextColor(0xff5b737a);query.setBackground(null);query.setPadding(dp(15),0,0,0);
        query.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH|android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        query.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        query.setOnEditorActionListener((v,id,e)->{if(e==null || e.getAction()==KeyEvent.ACTION_DOWN){search();keyboard();}return true;});
        field.addView(query,new LinearLayout.LayoutParams(0,dp(48),1));
        ImageButton wipe=icon(R.drawable.m_close,t("Clear search","Hapus pencarian"),v->{query.setText("");hideSearch();});
        ImageButton find=icon(R.drawable.m_search,t("Search","Cari"),v->{
            query.requestFocus();
            getSystemService(android.view.inputmethod.InputMethodManager.class).showSoftInput(query,0);
        });
        wipe.setVisibility(View.GONE);field.addView(wipe);
        query.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(android.text.Editable s){
                handler.removeCallbacks(typed);
                if(!filling){
                    searches++;
                    // The free server is for light use: wait until typing pauses.
                    if(s.toString().trim().length()>=3)handler.postDelayed(typed,700);else results.setVisibility(View.GONE);
                }
                wipe.setVisibility(s.length()==0?View.GONE:View.VISIBLE);
                find.setVisibility(s.length()==0?View.VISIBLE:View.GONE);
            }
        });
        field.addView(find);
        all.addView(field,-1,-2);
        results=group(true);results.setBackground(box(WHITE,16));results.setElevation(dp(3));results.setPadding(0,dp(6),0,dp(6));
        results.setVisibility(View.GONE);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(8);all.addView(results,p);
        return all;
    }
    void hideSearch(){
        searches++;
        handler.removeCallbacks(typed);
        results.setVisibility(View.GONE);keyboard();
    }
    private void note(String text){
        results.removeAllViews();
        TextView t=label(text,15,INK,false);t.setPadding(dp(15),dp(10),dp(15),dp(10));results.addView(t);
        results.setVisibility(View.VISIBLE);
    }
    void search(){
        String text=query.getText().toString().trim();
        handler.removeCallbacks(typed);
        if(text.length()<2)return;
        // Enter after the automatic search must not ask again.
        if(text.equals(asked) && results.getVisibility()==View.VISIBLE)return;
        asked=text;
        if(results.getVisibility()!=View.VISIBLE)note(t("Searching…","Mencari…"));
        int id=++searches;
        android.location.Location me=atlas.position();
        org.maplibre.android.geometry.LatLng near=me==null?atlas.centre():new org.maplibre.android.geometry.LatLng(me.getLatitude(),me.getLongitude());
        new Thread(()->{
            java.util.List<Place> found=null;
            try{found=Place.search(text,near.getLatitude(),near.getLongitude());}catch(IOException|org.json.JSONException|RuntimeException ignored){}
            java.util.List<Place> list=found;
            runOnUiThread(()->{
                if(isDestroyed() || id!=searches)return;
                if(list==null){asked="";note(t("Search failed. Check the internet, then try again.","Pencarian gagal. Periksa internet, lalu coba lagi."));return;}
                if(list.isEmpty()){note(t("Not found. Try adding the city name.","Tidak ditemukan. Coba tambahkan nama kota."));return;}
                places(list,Place.close(list));
            });
        }).start();
    }
    private void places(java.util.List<Place> all,java.util.List<Place> shown){
        if(shown.isEmpty())note(t("Nothing within 100 km.","Tidak ada dalam jarak 100 km."));else results.removeAllViews();
        LinearLayout rows=group(true);
        for(Place place:shown){
            LinearLayout row=group(false),words=group(true);row.setPadding(dp(15),dp(8),dp(15),dp(8));row.setMinimumHeight(dp(52));
            row.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x22007465),null,box(WHITE,8)));
            for(TextView t:new TextView[]{label(place.name,16,INK,true),label(place.area,13,0xff48636a,false)}){
                t.setSingleLine();t.setEllipsize(android.text.TextUtils.TruncateAt.END);
                if(t.length()>0)words.addView(t);
            }
            row.addView(words,flex());gap(row,10);
            row.addView(label(Road.distance(place.metres),12,0xff48636a,false));
            row.setOnClickListener(v->choose(place));rows.addView(row,-1,-2);
        }
        ScrollView scroll=new ScrollView(this);scroll.addView(rows);
        results.addView(scroll,-1,shown.size()>6?dp(350):-2);
        if(shown.size()==all.size())return;
        TextView more=label(t("Show all","Tampilkan semua")+" ("+all.size()+")",15,GREEN,true);
        more.setGravity(Gravity.CENTER);more.setMinHeight(dp(48));
        more.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x22007465),null,box(WHITE,8)));
        more.setOnClickListener(v->{keyboard();places(all,all);});results.addView(more,-1,-2);
    }
    void choose(Place place){
        end();
        fill(place.name);hideSearch();
        atlas.destination=new org.maplibre.android.geometry.LatLng(place.lat,place.lon);atlas.name=place.name;
        atlas.place();atlas.fit(true);picked();
    }
    @Override public void onBackPressed(){
        if(results!=null && results.getVisibility()==View.VISIBLE)hideSearch();else super.onBackPressed();
    }
    void toggle(LinearLayout stack,String key,String text,boolean initial){
        Switch control=new Switch(this);control.setText(text);control.setTextColor(INK);control.setTextSize(15);
        control.setMinHeight(dp(49));control.setSwitchPadding(dp(16));control.setChecked(Relay.pref(this,key,initial));
        control.setOnCheckedChangeListener((v,checked)->{
            getSharedPreferences("options",0).edit().putBoolean(key,checked).apply();
            Relay relay=Relay.active;
            if(relay!=null && ("enabled".equals(key) || "street".equals(key) || "eta".equals(key))){
                relay.clear();
                if(Relay.pref(this,"enabled",true))relay.scan();
            }
            refresh();
        });stack.addView(control);
    }
    boolean canSend(){
        return Relay.manager(this).areNotificationsEnabled() && Relay.manager(this).getNotificationChannel(Relay.CHANNEL).getImportance()!=0;
    }
    void permission(){
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=0 &&
            !getPreferences(0).getBoolean("asked",false)){
            getPreferences(0).edit().putBoolean("asked",true).apply();
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},1);
        }else startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
    }
    void toast(String message){Toast.makeText(this,message,Toast.LENGTH_LONG).show();}
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);App.language(this);Relay.channel(this);
        Watch.resume(this);
        saving=Relay.saving(this);
        mapState=saved==null?null:saved.getBundle("atlas");
        getWindow().setStatusBarColor(WHITE);getWindow().setNavigationBarColor(WHITE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        LinearLayout root=group(true);root.setBackgroundColor(WHITE);
        root.setOnApplyWindowInsetsListener((v,w)->{
            v.setPadding(w.getSystemWindowInsetLeft(),w.getSystemWindowInsetTop(),w.getSystemWindowInsetRight(),w.getSystemWindowInsetBottom());return w;
        });
        LinearLayout bar=group(false);bar.setPadding(dp(16),dp(7),dp(6),dp(7));
        ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.logo);
        logo.setBackground(box(INK,12));logo.setPadding(dp(4),dp(4),dp(4),dp(4));bar.addView(logo,dp(37),dp(37));
        gap(bar,8);
        TextView brand=label("Arahin",19,INK,true);brand.setSingleLine();brand.setGravity(Gravity.CENTER_VERTICAL);
        brand.setAutoSizeTextTypeUniformWithConfiguration(12,19,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        bar.addView(brand,new LinearLayout.LayoutParams(0,dp(46),1));
        if(!saving)bar.addView(icon(R.drawable.m_route,t("GPX route","Rute GPX"),v->routes()));
        bar.addView(icon(R.drawable.m_options,t("Settings","Pengaturan"),v->panel(false)));root.addView(bar);
        if(saving){
            powerView(root);
            setContentView(root);
            refresh();
            return;
        }
        FrameLayout frame=new FrameLayout(this);frame.setBackgroundColor(SOFT);
        root.addView(frame,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
        atlas=new Atlas(this,mapState);frame.addView(atlas.view,-1,-1);
        FrameLayout.LayoutParams top=new FrameLayout.LayoutParams(-1,-2,Gravity.TOP);
        top.setMargins(dp(14),dp(14),dp(70),0);
        frame.addView(searchView(),top);
        theme=icon(R.drawable.m_layers,t("Change map style","Ganti gaya peta"),v->atlas.theme());
        floatAt(frame,theme,Gravity.TOP|Gravity.END,14,14);
        LinearLayout controls=group(true);controls.setBackground(box(WHITE,16));
        here=icon(R.drawable.m_go,t("My location","Lokasi saya"),v->locate());
        controls.addView(here);
        controls.addView(icon(R.drawable.m_plus,t("Zoom in","Perbesar"),v->atlas.zoom(1)));
        controls.addView(icon(R.drawable.m_minus,t("Zoom out","Perkecil"),v->atlas.zoom(-1)));
        controls.addView(icon(R.drawable.m_frame,t("Centre the map","Pusatkan peta"),v->atlas.fit(true)));
        floatAt(frame,controls,Gravity.BOTTOM|Gravity.END,14,36);
        credit=label("© OpenStreetMap · OpenMapTiles · OpenFreeMap",10,INK,false);
        credit.setPadding(dp(7),dp(4),dp(7),dp(4));credit.setBackground(box(0xecffffff,7));
        credit.setOnClickListener(v->mapData());
        about=icon(R.drawable.m_info,t("Map data","Data peta"),v->mapData());
        about.setPadding(dp(14),dp(14),dp(14),dp(14));about.setScaleType(ImageView.ScaleType.FIT_CENTER);
        about.setBackground(new InsetDrawable(box(0xd9ffffff,12),dp(12)));about.setVisibility(View.GONE);
        frame.addView(about,new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.BOTTOM|Gravity.START));
        floatAt(frame,credit,Gravity.BOTTOM|Gravity.START,8,6);
        progress=new ProgressBar(this);floatAt(frame,progress,Gravity.CENTER,0,0);
        LinearLayout footer=group(true);footer.setPadding(dp(15),dp(13),dp(15),dp(10));
        card=group(false);card.setPadding(dp(14),dp(14),dp(6),dp(14));card.setBackground(box(INK,21));
        turn=new ImageView(this);turn.setScaleType(ImageView.ScaleType.FIT_CENTER);
        card.addView(turn,dp(42),dp(42));gap(card,12);
        LinearLayout text=group(true);mode=label("",11,MINT,true);mode.setLetterSpacing(.09f);
        title=label("",21,WHITE,true);detail=label("",15,0xffe4f2f1,false);summary=label("",14,MINT,false);
        for(TextView t:new TextView[]{mode,title,detail,summary}){
            t.setMaxLines(t==detail?2:1);t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            text.addView(t);t.setPadding(0,dp(2),0,dp(2));
        }
        card.addView(text,flex());
        remove=icon(R.drawable.m_close,t("Remove destination","Hapus tujuan"),v->{end();atlas.destination=null;atlas.name="";fill("");atlas.place();refresh();});
        remove.setColorFilter(WHITE);remove.setBackground(null);card.addView(remove);
        footer.addView(card);
        LinearLayout actions=group(false);actions.setPadding(0,dp(11),0,0);
        watch=icon(R.drawable.m_watch,t("Watch and permissions","Jam dan izin"),v->panel(true));
        ImageButton battery=icon(R.drawable.m_power,t("Turn on power saving","Aktifkan hemat daya"),v->power(true));
        for(ImageButton b:new ImageButton[]{watch,battery}){
            b.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x26007563),box(SOFT,15),null));
            actions.addView(b);gap(actions,7);
        }
        launch=label(t("Find Route","Cari Rute"),15,WHITE,true);
        launch.setGravity(Gravity.CENTER);launch.setMinHeight(dp(49));launch.setBackground(box(GREEN,16));
        launch.setOnClickListener(v->press());launch.setPadding(dp(12),0,dp(12),0);
        Drawable nav=getDrawable(R.drawable.m_go).mutate();nav.setTint(WHITE);
        launch.setCompoundDrawablesWithIntrinsicBounds(nav,null,null,null);
        actions.addView(launch,flex());footer.addView(actions);
        ScrollView lower=new ScrollView(this);lower.addView(footer);
        root.addView(lower,new LinearLayout.LayoutParams(-1,-2));
        root.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            int max=(int)((v.getHeight()-v.getPaddingTop()-v.getPaddingBottom())*.46);
            int desired=footer.getMeasuredHeight()>max?max:-2;
            if(max>0 && lower.getLayoutParams().height!=desired){
                lower.getLayoutParams().height=desired;lower.requestLayout();
            }
        });
        refresh();
        if(Watch.asked(this))firstLocation();else welcome();
    }
    private void firstLocation(){
        if(canLocate() || getPreferences(0).getBoolean("askedLocation",false))return;
        getPreferences(0).edit().putBoolean("askedLocation",true).apply();
        askLocation(2);
    }
    boolean canLocate(){
        return checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==0 ||
            checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)==0;
    }
    void askLocation(int code){
        requestPermissions(new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION,android.Manifest.permission.ACCESS_COARSE_LOCATION},code);
    }
    void locate(){
        if(!canLocate()){askLocation(3);return;}
        if(!locationOn())return;
        atlas.locate(true);
        if(!atlas.located())toast(t("Finding location…","Mencari lokasi…"));
    }
    void tracking(boolean on){if(here!=null)here.setColorFilter(on?GREEN:INK);}
    @Override public void onRequestPermissionsResult(int code,String[] names,int[] results){
        super.onRequestPermissionsResult(code,names,results);
        if(atlas==null || code<2 || code>5 || names.length==0)return;
        if(canLocate()){if(code==5)find();else if(code==3)locate();else atlas.locate(atlas.idle());}
        else if(code!=2 && !shouldShowRequestPermissionRationale(names[0])){
            toast(t("Allow Location in the app settings","Izinkan Lokasi di pengaturan aplikasi"));
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.fromParts("package",getPackageName(),null)));
        }
    }
    void powerView(LinearLayout root){
        int black=0xff041113;
        root.setBackgroundColor(black);
        ((LinearLayout)root.getChildAt(0)).setBackgroundColor(WHITE);
        getWindow().setNavigationBarColor(black);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        LinearLayout body=group(true);body.setGravity(Gravity.CENTER);
        body.setPadding(dp(20),dp(22),dp(20),dp(22));
        ImageView mark=new ImageView(this);mark.setImageResource(R.drawable.m_watch);mark.setColorFilter(MINT);
        mark.setScaleType(ImageView.ScaleType.FIT_CENTER);
        mark.setPadding(dp(15),dp(15),dp(15),dp(15));mark.setBackground(box(0xff103632,40));
        body.addView(mark,dp(80),dp(80));
        mode=label(t("POWER SAVING","HEMAT DAYA"),12,MINT,true);mode.setLetterSpacing(.14f);
        mode.setPadding(0,dp(22),0,dp(6));body.addView(mode);
        title=label(Watch.link(this).label(),28,WHITE,true);body.addView(title);
        detail=label("",15,0xffb3c9c5,false);detail.setGravity(Gravity.CENTER);
        detail.setPadding(0,dp(8),0,dp(22));body.addView(detail);
        LinearLayout actions=group(false);
        watch=icon(R.drawable.m_watch,t("Watch and permissions","Jam dan izin"),v->panel(true));
        watch.setColorFilter(MINT);watch.setBackground(box(0xff12332f,16));actions.addView(watch);
        launch=label(t("Stop","Berhenti"),15,INK,true);launch.setGravity(Gravity.CENTER);
        launch.setBackground(box(MINT,16));launch.setOnClickListener(v->end());
        launch.setPadding(dp(14),0,dp(14),0);launch.setMinHeight(dp(48));
        LinearLayout.LayoutParams beside=new LinearLayout.LayoutParams(-2,-2);beside.leftMargin=dp(8);actions.addView(launch,beside);body.addView(actions);
        TextView back=label(t("Back to the map","Kembali ke peta"),15,0xffbddbd3,true);
        back.setPadding(dp(16),dp(20),dp(16),dp(20));back.setOnClickListener(v->power(false));
        back.setGravity(Gravity.CENTER);
        mode.setGravity(Gravity.CENTER);
        title.setGravity(Gravity.CENTER);
        actions.setGravity(Gravity.CENTER);
        body.addView(back);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.addView(body);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
    }
    void powerStatus(){
        boolean live=Relay.current!=null;
        boolean notifications=canSend()||Watch.enabled(this);
        String status=!Relay.pref(this,"enabled",true)?t("Forwarding is paused","Penerusan dijeda"):
            !notifications?t("Turn on phone notifications","Aktifkan notifikasi HP"):!readAccess()?t("Turn on read access","Aktifkan akses baca"):
            Relay.active==null?t("Waiting for the Android service","Menunggu layanan Android"):live?t("Navigation is active","Navigasi aktif"):t("No route yet","Belum ada rute");
        boolean going=Trail.going && !live;
        Guide g=live?Relay.current:Trail.guide;
        title.setText(going?g!=null?(g.symbol()+" "+g.title).trim():Trail.title():Watch.link(this).label());
        if(going){
            String street=g==null || !Relay.pref(this,"street",true)?"":g.detail;
            status=street+(street.isEmpty()?"":"\n")+(Trail.info().isEmpty()?t("Route is active","Rute aktif"):Trail.info());
        }
        launch.setVisibility(Trail.going?View.VISIBLE:View.GONE);
        detail.setText(status);
        detail.setOnClickListener(v->panel(true));
        watch.setColorFilter(!notifications || !readAccess()?0xffffbb78:MINT);
    }
    void mapState(boolean loaded,boolean offline){
        if(progress==null)return;
        progress.setVisibility(loaded?View.GONE:View.VISIBLE);
        theme.setEnabled(loaded);theme.setImageResource(offline?R.drawable.m_refresh:R.drawable.m_layers);
        theme.setContentDescription(offline?t("Reload the map","Muat ulang peta"):t("Change map style","Ganti gaya peta"));
        theme.setTooltipText(theme.getContentDescription());
        theme.setOnClickListener(v->{if(offline)atlas.style();else atlas.theme();});
        if(offline)mapNote(t("Map not available","Peta tidak tersedia"));
        else{mapNote(null);if(loaded)creditTimer();}
    }
    private boolean folded;
    private final Runnable fold=this::foldCredit;
    /** A message takes the place of the credit, or null for the credit itself. */
    void mapNote(String text){
        credit.setText(text==null?"© OpenStreetMap · OpenMapTiles · OpenFreeMap":text);
        boolean small=folded && text==null;
        credit.setVisibility(small?View.GONE:View.VISIBLE);about.setVisibility(small?View.VISIBLE:View.GONE);
    }
    /** OpenStreetMap allows a collapsed credit after five seconds or when the map is moved, if the licence stays easy to find. */
    void creditTimer(){
        handler.removeCallbacks(fold);
        if(!folded && first==null)handler.postDelayed(fold,6000);
    }
    void foldCredit(){
        if(folded || !atlas.online())return;
        handler.removeCallbacks(fold);folded=true;mapNote(null);
    }
    void mapData(){
        new AlertDialog.Builder(this).setTitle(t("Map data","Data peta")).setMessage(t(
            "Map, search and routes use data © OpenStreetMap contributors, available under the Open Database License (ODbL).\n\nMap tiles: OpenFreeMap, © OpenMapTiles\nSearch: Photon by komoot\nMotorcycle routes: Valhalla by FOSSGIS\nCar routes: OSRM",
            "Peta, pencarian dan rute memakai data © kontributor OpenStreetMap, tersedia di bawah Open Database License (ODbL).\n\nUbin peta: OpenFreeMap, © OpenMapTiles\nPencarian: Photon oleh komoot\nRute motor: Valhalla oleh FOSSGIS\nRute mobil: OSRM"))
            .setPositiveButton(t("Close","Tutup"),null)
            .setNeutralButton(t("View licence","Lihat lisensi"),(d,i)->{
                try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.openstreetmap.org/copyright")));}
                catch(ActivityNotFoundException e){toast("openstreetmap.org/copyright");}
            }).show();
    }
    void routes(){
        String[] choices=Gpx.active==null?new String[]{t("Import GPX","Impor GPX"),t("Jakarta example","Contoh Jakarta")}:new String[]{t("Import GPX","Impor GPX"),t("Jakarta example","Contoh Jakarta"),t("Show route","Tampilkan rute"),t("Remove route","Hapus rute")};
        new AlertDialog.Builder(this).setTitle(t("GPX route","Rute GPX")).setItems(choices,(dialog,i)->{
            if(i==0)startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),12);
            else if(i==1)load(null);
            else{if(i==3)Gpx.active=null;resetMap();}
        }).show();
    }
    void resetMap(){end();atlas.destination=null;atlas.name="";atlas.render();atlas.fit(true);refresh();}
    void load(Uri uri){
        new Thread(()->{
            try(InputStream in=uri==null?getAssets().open("contoh.gpx"):getContentResolver().openInputStream(uri)){
                Gpx path=Gpx.read(in);
                runOnUiThread(()->{if(!isDestroyed()){Gpx.active=path;resetMap();}});
            }catch(Exception e){runOnUiThread(()->toast(t("Choose a GPX file up to 3 MB with a track or route.","Pilih GPX hingga 3 MB dengan trek atau rute.")));}
        }).start();
    }
    @Override protected void onActivityResult(int code,int result,Intent intent){
        super.onActivityResult(code,result,intent);
        if(code==12 && result==RESULT_OK && intent!=null && intent.getData()!=null)load(intent.getData());
    }
    void picked(){
        refresh();
    }
    private int maneuverIcon(Guide guide,boolean track){
        if(guide==null)return track?R.drawable.m_route:R.drawable.m_pin;
        switch(guide.symbol()){
            case "←":return R.drawable.m_left;
            case "→":return R.drawable.m_right;
            case "↖":return R.drawable.m_slight_left;
            case "↗":return R.drawable.m_slight_right;
            case "↑":return R.drawable.m_straight;
            case "↶":return R.drawable.m_uturn;
            case "⟳":return R.drawable.m_circle;
            case "…":return R.drawable.m_refresh;
            case "⚑":return R.drawable.m_arrive;
            default:return R.drawable.m_pin;
        }
    }
    private String rendered;
    void refresh(){
        if(saving){powerStatus();return;}
        boolean live=Relay.current!=null, pin=atlas.destination!=null, track=Gpx.active!=null;
        Guide g=live?Relay.current:Trail.going?Trail.guide:null;
        boolean enabled=Relay.pref(this,"enabled",true);
        String status=!enabled?t("Paused","Dijeda"):!canSend()?t("Notifications off","Notifikasi mati"):!readAccess()?t("Maps access off","Akses Maps mati"):!reading()?t("Maps reader not running yet","Pembaca Maps belum aktif"):t("Ready","Siap");
        atlas.route();
        if(drove && !Trail.going){atlas.locate(false);atlas.fit(true);}
        drove=Trail.going;
        boolean going=Trail.goal!=null, driving=Trail.going;
        String trail=going?driving+Trail.state()+(Trail.road!=null)+Trail.failed+Trail.title()+"|"+Trail.eta():"";
        String coords=pin?atlas.coordinates():"";
        String state=status+"|"+Watch.link(this).id+"|"+trail+"|"+atlas.name+"|"+coords+"|"+System.identityHashCode(Gpx.active)+"|"+live+"|"+System.identityHashCode(g)+"|"+Relay.info+"|"+Relay.pref(this,"street",true);
        if(state.equals(rendered))return;
        rendered=state;
        watch.setColorFilter(enabled&&canSend()&&reading()?GREEN:0xffa55a22);
        watch.setContentDescription(Watch.link(this).label()+" · "+status);
        mode.setText(live?"GOOGLE MAPS":driving?t("ACTIVE ROUTE","RUTE AKTIF"):going?"":pin?t("DESTINATION","TITIK TUJUAN"):track?t("GPX ROUTE","RUTE GPX"):Watch.link(this).label().toUpperCase(Locale.ROOT));
        // Most riders use a motorcycle, so only the car is marked.
        Drawable vehicle=going && !driving && !live && Trail.car(this)?getDrawable(R.drawable.m_car).mutate():null;
        if(vehicle!=null){vehicle.setTint(MINT);vehicle.setBounds(0,0,dp(24),dp(24));}
        mode.setCompoundDrawablesRelative(vehicle,null,null,null);
        mode.setContentDescription(vehicle==null?null:t("Car route","Rute mobil"));
        mode.setVisibility(vehicle==null && mode.length()==0?View.GONE:View.VISIBLE);
        title.setText(g!=null?g.title:going?Trail.title():pin?(atlas.name.isEmpty()?t("Destination chosen","Tujuan dipilih"):atlas.name):track?String.format(Lang.locale(),"%.2f km",Gpx.active.km):t("Choose a destination","Pilih tujuan"));
        detail.setText(g!=null?Relay.pref(this,"street",true)?g.detail:"":going?(Trail.name.isEmpty()?"":t("To ","Ke ")+Trail.name):pin?atlas.coordinates():track?Gpx.active.points.size()+t(" points"," titik"):status);
        summary.setText(g==null?(going?Trail.eta():""):live?Relay.info:Trail.info());
        for(TextView t:new TextView[]{detail,summary})t.setVisibility(t.length()==0?View.GONE:View.VISIBLE);
        if(live && g.symbol().isEmpty() && Relay.original!=null){
            turn.clearColorFilter();
            turn.setImageBitmap(Relay.original);
        }else{
            turn.setImageResource(maneuverIcon(g,track&&!pin));
            turn.setColorFilter(MINT);
        }
        remove.setVisibility(pin?View.VISIBLE:View.GONE);
        boolean busy=going && Trail.road==null && !Trail.failed;
        launch.setText(driving?t("Stop","Berhenti"):busy?t("Finding route…","Mencari rute…"):going && Trail.road!=null?t("Start","Mulai"):t("Find Route","Cari Rute"));
        launch.setEnabled(pin && !busy);launch.setAlpha(launch.isEnabled()?1:.4f);
    }
    final Runnable tick=new Runnable(){public void run(){refresh();handler.postDelayed(this,1500);}};
    @Override protected void onStart(){super.onStart();if(atlas!=null)atlas.view.onStart();}
    @Override protected void onResume(){
        super.onResume();
        attempts=0;handler.postDelayed(reconnect,1000);
        if(saving){Relay.onTripChange=tripListener;Trail.changed=tripListener;tick.run();}
        else{Trail.changed=tripListener;atlas.resume();tick.run();}
    }
    @Override protected void onPause(){
        if(Relay.onTripChange==tripListener)Relay.onTripChange=null;
        if(Trail.changed==tripListener)Trail.changed=null;
        handler.removeCallbacks(tick);handler.removeCallbacks(reconnect);if(atlas!=null)atlas.pause();super.onPause();
    }
    @Override protected void onStop(){if(atlas!=null)atlas.view.onStop();super.onStop();}
    @Override protected void onDestroy(){handler.removeCallbacks(fold);if(first!=null)first.dismiss();if(trying!=null)trying.dismiss();if(atlas!=null)atlas.destroy();super.onDestroy();}
    @Override public void onLowMemory(){super.onLowMemory();if(atlas!=null)atlas.view.onLowMemory();}
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
        if(atlas!=null){mapState=new Bundle();atlas.save(mapState);}
        if(mapState!=null)out.putBundle("atlas",mapState);
    }
}
