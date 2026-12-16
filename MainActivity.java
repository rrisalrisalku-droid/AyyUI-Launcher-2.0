package id.ayyui.launcher;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import android.text.*;
import java.util.*;
import java.text.SimpleDateFormat;

public class MainActivity extends Activity {
    LinearLayout root, appList, favoritesRow;
    EditText searchBox;
    ArrayList<AppEntry> apps = new ArrayList<>();
    LinkedHashSet<String> favorites = new LinkedHashSet<>();
    SharedPreferences prefs;
    boolean dark=false, drawer=false;
    int bg, panel, fg, muted, accent=Color.rgb(75,105,225);
    Handler handler=new Handler();
    Runnable clockTask;
    static class AppEntry {
        String name, pkg; Drawable icon;
        AppEntry(String n,String p,Drawable d){name=n;pkg=p;icon=d;}
    }
    int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    @Override public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("ayyui",0);dark=prefs.getBoolean("dark",false);favorites.addAll(prefs.getStringSet("favorites",new HashSet<String>()));loadApps();home();}
    void palette(){
        bg=dark?Color.rgb(17,20,28):Color.rgb(244,246,251);
        panel=dark?Color.rgb(34,39,50):Color.WHITE;
        fg=dark?Color.WHITE:Color.rgb(29,34,45);
        muted=dark?Color.rgb(177,185,200):Color.rgb(111,119,135);
        getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);
        getWindow().getDecorView().setSystemUiVisibility(dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
    }
    GradientDrawable rounded(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));return d;}
    TextView label(String s,int size,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(fg);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;
    }
    LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    void base(){palette();root=col();root.setPadding(dp(20),dp(20),dp(20),dp(12));root.setBackgroundColor(bg);setContentView(root);}
    void loadApps(){
        apps.clear();Intent q=new Intent(Intent.ACTION_MAIN,null);q.addCategory(Intent.CATEGORY_LAUNCHER);
        PackageManager pm=getPackageManager();
        for(ResolveInfo r:pm.queryIntentActivities(q,0)){
            String p=r.activityInfo.packageName;if(!p.equals(getPackageName()))apps.add(new AppEntry(r.loadLabel(pm).toString(),p,r.loadIcon(pm)));
        }
        Collections.sort(apps,(a,b)->a.name.compareToIgnoreCase(b.name));
    }
    void persist(){prefs.edit().putBoolean("dark",dark).putStringSet("favorites",new HashSet<>(favorites)).apply();}
    void home(){
        drawer=false;base();
        LinearLayout bar=row();
        TextView logo=label("AyyUI",25,true);logo.setTextColor(accent);bar.addView(logo,new LinearLayout.LayoutParams(0,-2,1));
        TextView settings=label("⚙",25,true);settings.setGravity(Gravity.CENTER);bar.addView(settings,new LinearLayout.LayoutParams(dp(44),dp(44)));
        settings.setOnClickListener(v->settings());
        root.addView(bar);
        TextView date=label(new SimpleDateFormat("EEEE, d MMMM yyyy",new Locale("id","ID")).format(new Date()),13,false);
        date.setTextColor(muted);date.setPadding(0,dp(8),0,0);root.addView(date);
        TextView clock=label(new SimpleDateFormat("HH:mm",Locale.getDefault()).format(new Date()),48,true);
        clock.setPadding(0,0,0,dp(2));root.addView(clock);
        TextView welcome=label("Selamat datang",14,false);welcome.setTextColor(muted);welcome.setPadding(0,0,0,dp(18));root.addView(welcome);
        clockTask=()->{if(!drawer&&!isFinishing()){clock.setText(new SimpleDateFormat("HH:mm",Locale.getDefault()).format(new Date()));handler.postDelayed(clockTask,15000);}};
        handler.removeCallbacksAndMessages(null);handler.postDelayed(clockTask,15000);
        searchBox=new EditText(this);searchBox.setSingleLine(true);searchBox.setTextColor(fg);searchBox.setHintTextColor(muted);
        searchBox.setHint("Cari aplikasi");searchBox.setPadding(dp(14),0,dp(14),0);searchBox.setBackground(rounded(panel,18));
        root.addView(searchBox,new LinearLayout.LayoutParams(-1,dp(50)));
        TextView favTitle=label("Favorit",18,true);favTitle.setPadding(0,dp(22),0,dp(8));root.addView(favTitle);
        favoritesRow=row();root.addView(favoritesRow,new LinearLayout.LayoutParams(-1,dp(82)));renderFavorites();
        LinearLayout appHeader=row();TextView at=label("Aplikasi",18,true);appHeader.addView(at,new LinearLayout.LayoutParams(0,-2,1));
        TextView see=label("Semua aplikasi  ›",13,true);see.setTextColor(accent);appHeader.addView(see);see.setOnClickListener(v->openDrawer(""));
        appHeader.setPadding(0,dp(18),0,dp(8));root.addView(appHeader);
        TextView tip=label("Pilih Semua aplikasi untuk membuka daftar aplikasi.",12,false);tip.setTextColor(muted);root.addView(tip);
        searchBox.setOnEditorActionListener((v,a,e)->{openDrawer(searchBox.getText().toString());return true;});
        searchBox.setOnClickListener(v->{searchBox.setFocusableInTouchMode(true);});
        searchBox.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int st,int c,int a){}
            public void onTextChanged(CharSequence s,int st,int before,int count){if(s.length()>0)openDrawer(s.toString());}
            public void afterTextChanged(Editable e){}
        });
    }
    AppEntry byPkg(String p){for(AppEntry a:apps)if(a.pkg.equals(p))return a;return null;}
    View tile(AppEntry a){
        LinearLayout box=col();box.setGravity(Gravity.CENTER);box.setPadding(dp(2),dp(4),dp(2),dp(4));
        ImageView iv=new ImageView(this);iv.setImageDrawable(a.icon);box.addView(iv,new LinearLayout.LayoutParams(dp(42),dp(42)));
        TextView name=label(a.name,10,false);name.setGravity(Gravity.CENTER);name.setMaxLines(1);box.addView(name,new LinearLayout.LayoutParams(-1,-2));
        box.setOnClickListener(v->launch(a));box.setOnLongClickListener(v->{appMenu(a);return true;});return box;
    }
    void renderFavorites(){
        favoritesRow.removeAllViews();int n=0;
        for(String p:favorites){AppEntry a=byPkg(p);if(a!=null&&n<5){favoritesRow.addView(tile(a),new LinearLayout.LayoutParams(0,dp(76),1));n++;}}
        if(n==0){TextView t=label("Belum ada favorit. Tekan lama aplikasi untuk menambahkan.",12,false);t.setTextColor(muted);favoritesRow.addView(t);}
    }
    void openDrawer(String query){
        drawer=true;handler.removeCallbacks(clockTask);base();
        LinearLayout head=row();TextView back=label("‹",32,true);back.setTextColor(accent);head.addView(back,new LinearLayout.LayoutParams(dp(42),dp(48)));
        back.setOnClickListener(v->home());head.addView(label("Semua aplikasi",21,true));root.addView(head);
        EditText filter=new EditText(this);filter.setSingleLine(true);filter.setTextColor(fg);filter.setHintTextColor(muted);filter.setHint("Cari aplikasi...");
        filter.setPadding(dp(14),0,dp(14),0);filter.setBackground(rounded(panel,16));root.addView(filter,new LinearLayout.LayoutParams(-1,dp(48)));
        ScrollView scroll=new ScrollView(this);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        appList=col();appList.setPadding(0,dp(12),0,dp(12));scroll.addView(appList);
        renderApps(query);filter.setText(query);
        filter.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int b,int c){renderApps(s.toString());}public void afterTextChanged(Editable e){}});
    }
    void renderApps(String query){
        appList.removeAllViews();ArrayList<AppEntry> found=new ArrayList<>();
        for(AppEntry a:apps)if(a.name.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))found.add(a);
        for(int i=0;i<found.size();i+=4){LinearLayout line=row();line.setGravity(Gravity.TOP);
            for(int j=i;j<Math.min(i+4,found.size());j++)line.addView(tile(found.get(j)),new LinearLayout.LayoutParams(0,dp(94),1));
            appList.addView(line);}
        if(found.isEmpty())appList.addView(label("Aplikasi tidak ditemukan.",14,false));
    }
    void launch(AppEntry a){Intent i=getPackageManager().getLaunchIntentForPackage(a.pkg);if(i!=null)try{startActivity(i);}catch(Exception ignored){}}
    void appMenu(AppEntry a){
        String fav=favorites.contains(a.pkg)?"Hapus dari favorit":"Tambah ke favorit";
        new AlertDialog.Builder(this).setTitle(a.name).setItems(new String[]{fav,"Info aplikasi"},(d,w)->{
            if(w==0){if(favorites.contains(a.pkg))favorites.remove(a.pkg);else if(favorites.size()<5)favorites.add(a.pkg);persist();if(drawer)openDrawer("");else{home();}}
            else{Intent i=new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);i.setData(android.net.Uri.parse("package:"+a.pkg));startActivity(i);}
        }).show();
    }
    void settings(){
        base();LinearLayout top=row();TextView back=label("‹",32,true);back.setTextColor(accent);top.addView(back,new LinearLayout.LayoutParams(dp(42),dp(48)));back.setOnClickListener(v->home());top.addView(label("Pengaturan AyyUI",21,true));root.addView(top);
        TextView theme=label("Tampilan",17,true);theme.setPadding(0,dp(24),0,dp(8));root.addView(theme);
        Button toggle=new Button(this);toggle.setText(dark?"Gunakan tema terang":"Gunakan tema gelap");root.addView(toggle);toggle.setOnClickListener(v->{dark=!dark;persist();settings();});
        TextView wall=label("Wallpaper",17,true);wall.setPadding(0,dp(24),0,dp(8));root.addView(wall);
        Button pick=new Button(this);pick.setText("Pilih wallpaper perangkat");root.addView(pick);pick.setOnClickListener(v->{try{startActivity(new Intent(Intent.ACTION_SET_WALLPAPER));}catch(Exception e){Toast.makeText(this,"Pilihan wallpaper tidak tersedia",0).show();}});
        TextView def=label("Jadikan launcher bawaan",17,true);def.setPadding(0,dp(24),0,dp(8));root.addView(def);
        Button homeBtn=new Button(this);homeBtn.setText("Buka pengaturan aplikasi Home");root.addView(homeBtn);homeBtn.setOnClickListener(v->{try{startActivity(new Intent("android.settings.HOME_SETTINGS"));}catch(Exception e){startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));}});
        TextView about=label("AyyUI Launcher 2.0\nDirancang untuk Android 6.0 ke atas.\nWidget pihak ketiga belum didukung pada versi ini.",13,false);about.setTextColor(muted);about.setPadding(0,dp(28),0,0);root.addView(about);
    }
    @Override public void onBackPressed(){if(drawer)home();else super.onBackPressed();}
    @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);super.onDestroy();}
}