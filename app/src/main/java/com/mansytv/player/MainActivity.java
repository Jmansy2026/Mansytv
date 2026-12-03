package com.mansytv.player;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import androidx.media3.common.*;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.GZIPInputStream;

@androidx.annotation.OptIn(markerClass=androidx.media3.common.util.UnstableApi.class)
public class MainActivity extends Activity {
    static final int BG=0xff090e18,PANEL=0xff182235,ACC=0xff50e3c2,WHITE=0xfff5f8fa,MUTED=0xffb2bfd0;
    static final int OPEN=101;
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    final ExecutorService catalogWorker=Executors.newFixedThreadPool(2),guideWorker=Executors.newSingleThreadExecutor();
    final ArrayList<Playlist.Channel> movies=new ArrayList<>(),series=new ArrayList<>(),episodes=new ArrayList<>();
    String section="live",seriesTitle=""; boolean moviesReady=false,seriesReady=false,catalogBusy=false; volatile int catalogGeneration=0;
    ListView categoryList; ArrayAdapter<String> categoryAdapter; final ArrayList<String> categoryNames=new ArrayList<>();
    TextView sectionLabel,headerClock; Button liveTab,movieTab,seriesTab,guideTab; FrameLayout shell,fullscreenLayer;
    final ArtworkLoader artwork=new ArtworkLoader(); final Handler clock=new Handler(Looper.getMainLooper()); boolean recentOnly=false; int retryCount=0; long playbackToken=0; String scope="";
    final Runnable tick=new Runnable(){public void run(){updateClock();savePosition();if(loaded&&!full&&current!=null)updateNow();clock.postDelayed(this,15000);}};
    final ArrayList<Playlist.Channel> channels=new ArrayList<>(),visible=new ArrayList<>();
    final HashSet<String> favourites=new HashSet<>();
    Guide guide=new Guide(); GuideScreen openGuide; String guideSource="",guideMessage="Guide not loaded"; boolean guideLoading=false; long guideUpdated=0; final Set<String> epgAttempted=new HashSet<>(); final ExecutorService shortGuideWorker=Executors.newFixedThreadPool(2); TextView zapInfo; Player.Listener playbackListener; final Runnable hideZap=()->{if(zapInfo!=null)zapInfo.setVisibility(View.GONE);};
    android.content.SharedPreferences prefs;
    LinearLayout root,body,side,watch,header; ListView list; PlayerView video; ExoPlayer player; TextView title,status,now; Button favButton; ArrayAdapter<Playlist.Channel> adapter;
    Playlist.Channel current; String group="All channels",query=""; boolean favOnly=false,full=false,loaded=false; int generation=0,epgGeneration=0;
    int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle saved){super.onCreate(saved);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);prefs=getSharedPreferences("mansytv",MODE_PRIVATE);favourites.addAll(prefs.getStringSet("favourites",Collections.emptySet()));build();scope=sourceScope();loadScopedFavourites(true);reloadSource();if(!hasSource())xtreamDialog();clock.postDelayed(tick,15000);}
    TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setFontFeatureSettings("kern");return t;}
    GradientDrawable bg(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(9));return d;}
    StateListDrawable buttonBg(){StateListDrawable d=new StateListDrawable();d.addState(new int[]{android.R.attr.state_focused},bg(ACC));d.addState(new int[]{android.R.attr.state_pressed},bg(ACC));d.addState(new int[]{android.R.attr.state_activated},bg(0xff234c50));d.addState(new int[]{},bg(PANEL));return d;}
    Button button(String s,Runnable action){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(15);b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));b.setGravity(Gravity.CENTER);b.setSingleLine(true);b.setEllipsize(android.text.TextUtils.TruncateAt.END);b.setTextColor(new android.content.res.ColorStateList(new int[][]{new int[]{android.R.attr.state_focused},new int[]{}},new int[]{BG,WHITE}));b.setBackground(buttonBg());b.setPadding(dp(12),dp(5),dp(12),dp(5));b.setMinHeight(dp(46));b.setFocusable(true);b.setOnClickListener(v->action.run());LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,dp(48));p.setMargins(dp(3),dp(3),dp(3),dp(3));b.setLayoutParams(p);return b;}
    LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    void build(){
        shell=new FrameLayout(this);shell.setBackgroundColor(Color.BLACK);root=col();root.setBackgroundResource(R.drawable.cinema_background);root.setPadding(dp(20),dp(12),dp(20),dp(12));shell.addView(root,new FrameLayout.LayoutParams(-1,-1));fullscreenLayer=new FrameLayout(this);fullscreenLayer.setBackgroundColor(Color.BLACK);fullscreenLayer.setVisibility(View.GONE);shell.addView(fullscreenLayer,new FrameLayout.LayoutParams(-1,-1));setContentView(shell);
        if(Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets z=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(dp(20)+z.left,dp(12)+z.top,dp(20)+z.right,dp(12)+z.bottom);return i;});
        header=col();root.addView(header,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout mast=row();header.addView(mast);ImageView brandIcon=new ImageView(this);brandIcon.setImageResource(R.drawable.icon);LinearLayout.LayoutParams logoParams=new LinearLayout.LayoutParams(dp(38),dp(38));logoParams.rightMargin=dp(8);mast.addView(brandIcon,logoParams);TextView brand=text("MANSY",26,WHITE);brand.setTypeface(Typeface.create("sans-serif-medium",Typeface.BOLD));brand.setLetterSpacing(.06f);mast.addView(brand);TextView mark=text("TV",26,ACC);mark.setTypeface(null,Typeface.BOLD);mast.addView(mark);
        headerClock=text("",15,MUTED);headerClock.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);mast.addView(headerClock,new LinearLayout.LayoutParams(0,dp(38),1));updateClock();
        LinearLayout tabs=row();header.addView(tabs);
        liveTab=button("Live TV",()->switchSection("live"));movieTab=button("Movies",()->switchSection("movie"));seriesTab=button("Series",()->switchSection("series"));guideTab=button("TV guide",this::showGuide);
        for(Button tab:new Button[]{liveTab,movieTab,seriesTab,guideTab}){LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,dp(46),1);tp.setMargins(dp(3),dp(3),dp(3),dp(3));tabs.addView(tab,tp);}
        HorizontalScrollView scroll=new HorizontalScrollView(this);scroll.setHorizontalScrollBarEnabled(false);LinearLayout toolbar=row();scroll.addView(toolbar);header.addView(scroll);
        toolbar.addView(button("Update TV guide",this::refreshGuide));toolbar.addView(button("Search",this::search));toolbar.addView(button("Favourites",()->{favOnly=!favOnly;recentOnly=false;group="All channels";refresh();}));toolbar.addView(button("Recent",()->{recentOnly=!recentOnly;favOnly=false;group="All channels";refresh();}));toolbar.addView(button("Sort",this::sortDialog));toolbar.addView(button("Settings",this::settingsDialog));toolbar.addView(button("Refresh",()->{if(section.equals("movie")||section.equals("series")){if(section.equals("movie"))moviesReady=false;else seriesReady=false;switchSection(section);}else if(section.equals("episode"))switchSection("series");else if(hasSource())reloadSource();else xtreamDialog();}));
        View line=new View(this);line.setBackgroundColor(0xff26374a);LinearLayout.LayoutParams divider=new LinearLayout.LayoutParams(-1,dp(1));divider.setMargins(0,dp(6),0,dp(10));header.addView(line,divider);
        body=new LinearLayout(this);root.addView(body,new LinearLayout.LayoutParams(-1,0,1));side=col();watch=col();
        sectionLabel=text("LIVE TV",20,WHITE);sectionLabel.setTypeface(null,Typeface.BOLD);side.addView(sectionLabel);
        status=text("Sign in to your IPTV account to start.",13,MUTED);status.setPadding(dp(8),dp(6),dp(8),dp(6));side.addView(status);
        LinearLayout browsing=row();browsing.setGravity(Gravity.TOP);side.addView(browsing,new LinearLayout.LayoutParams(-1,0,1));
        categoryList=new ListView(this);categoryList.setDivider(null);categoryList.setChoiceMode(ListView.CHOICE_MODE_SINGLE);
        categoryAdapter=new ArrayAdapter<String>(this,android.R.layout.simple_list_item_1,categoryNames){
            @Override public View getView(int pos,View convert,android.view.ViewGroup parent){TextView t=text(getItem(pos).equals("All channels")?"All categories":getItem(pos),15,WHITE);t.setMaxLines(2);t.setEllipsize(android.text.TextUtils.TruncateAt.END);t.setMinHeight(dp(48));t.setGravity(Gravity.CENTER_VERTICAL);t.setPadding(dp(12),dp(8),dp(8),dp(8));t.setBackground(bg(getItem(pos).equals(group)?0xff24524c:0xff101a29));return t;}
        };
        categoryList.setAdapter(categoryAdapter);categoryList.setDrawSelectorOnTop(true);categoryList.setSelector(focusOutline());categoryList.setOnItemClickListener((p,v,i,id)->{group=categoryNames.get(i);favOnly=false;recentOnly=false;refresh();list.requestFocus();});
        LinearLayout.LayoutParams catParams=new LinearLayout.LayoutParams(0,-1,0.34f);catParams.rightMargin=dp(8);browsing.addView(categoryList,catParams);
        list=new ListView(this);list.setDivider(null);list.setItemsCanFocus(false);list.setChoiceMode(ListView.CHOICE_MODE_SINGLE);list.setDrawSelectorOnTop(true);list.setSelector(focusOutline());list.setId(View.generateViewId());categoryList.setId(View.generateViewId());list.setNextFocusLeftId(categoryList.getId());categoryList.setNextFocusRightId(list.getId());browsing.addView(list,new LinearLayout.LayoutParams(0,-1,0.66f));list.setDivider(new android.graphics.drawable.ColorDrawable(BG));list.setDividerHeight(dp(3));
        adapter=new ArrayAdapter<Playlist.Channel>(this,android.R.layout.simple_list_item_2,android.R.id.text1,visible){
            @Override public View getView(int pos,View convert,android.view.ViewGroup parent){
                LinearLayout card;ImageView poster;TextView n,e;
                if(convert instanceof LinearLayout){card=(LinearLayout)convert;poster=(ImageView)card.getChildAt(0);LinearLayout info=(LinearLayout)card.getChildAt(1);n=(TextView)info.getChildAt(0);e=(TextView)info.getChildAt(1);}
                else{card=row();card.setPadding(dp(10),dp(7),dp(10),dp(7));card.setMinimumHeight(dp(64));poster=new ImageView(MainActivity.this);poster.setScaleType(ImageView.ScaleType.FIT_CENTER);poster.setBackground(bg(0xff0a1725));card.addView(poster,new LinearLayout.LayoutParams(dp(52),dp(58)));LinearLayout info=col();info.setPadding(dp(10),0,0,0);card.addView(info,new LinearLayout.LayoutParams(0,-2,1));n=text("",17,WHITE);n.setSingleLine(true);n.setEllipsize(android.text.TextUtils.TruncateAt.END);n.setTypeface(null,Typeface.BOLD);info.addView(n);e=text("",13,MUTED);e.setMaxLines(2);e.setEllipsize(android.text.TextUtils.TruncateAt.END);info.addView(e);}
                Playlist.Channel c=getItem(pos);n.setText((favourites.contains(c.key())?"★  ":"")+c.name);
                e.setText(c.kind.equals("live")?guide.summary(c):c.group+(c.detail.isEmpty()?"":"  ·  "+c.detail));
                poster.setVisibility(c.artwork.isEmpty()?View.GONE:View.VISIBLE);poster.setScaleType(c.kind.equals("live")?ImageView.ScaleType.FIT_CENTER:ImageView.ScaleType.CENTER_CROP);artwork.load(c.artwork,poster);
                card.setBackground(bg(c==current?0xff244e4b:PANEL));return card;
            }};
        list.setAdapter(adapter);list.setOnItemClickListener((p,v,i,id)->{Playlist.Channel c=visible.get(i);if(c==current&&player!=null)setFull(true);else play(c);});
        list.setOnItemLongClickListener((p,v,i,id)->{itemMenu(visible.get(i));return true;});
        watch.setPadding(dp(14),dp(4),0,0);title=text("Ready to watch",24,WHITE);title.setMaxLines(2);title.setEllipsize(android.text.TextUtils.TruncateAt.END);title.setTypeface(null,Typeface.BOLD);watch.addView(title);now=text("Choose a channel to start watching.",14,MUTED);now.setMaxLines(3);now.setPadding(0,dp(4),0,dp(10));watch.addView(now);
        video=new PlayerView(this);video.setUseController(true);video.setControllerShowTimeoutMs(3000);video.setKeepScreenOn(true);video.setBackgroundColor(Color.BLACK);watch.addView(video,new LinearLayout.LayoutParams(-1,0,1));
        HorizontalScrollView playerScroll=new HorizontalScrollView(this);playerScroll.setHorizontalScrollBarEnabled(false);LinearLayout controls=row();playerScroll.addView(controls);watch.addView(playerScroll);controls.addView(button("Fullscreen",()->setFull(!full)));controls.addView(button("Previous",()->step(-1)));controls.addView(button("Next",()->step(1)));favButton=button("☆ Favourite",()->{if(current!=null)toggleFav(current);});controls.addView(favButton);controls.addView(button("Retry",()->{if(current!=null)play(current);}));controls.addView(button("Picture",this::pictureDialog));
        layout();refresh();
    }
    void updateClock(){if(headerClock!=null)headerClock.setText(new java.text.SimpleDateFormat("EEE d MMM  •  HH:mm",Locale.getDefault()).format(new Date()));}
    void layout(){body.removeAllViews();boolean landscape=getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE;body.setOrientation(landscape?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);if(landscape){body.addView(side,new LinearLayout.LayoutParams(0,-1,0.56f));body.addView(watch,new LinearLayout.LayoutParams(0,-1,0.44f));}else{body.addView(watch,new LinearLayout.LayoutParams(-1,0,0.40f));body.addView(side,new LinearLayout.LayoutParams(-1,0,0.60f));}side.setVisibility(View.VISIBLE);header.setVisibility(View.VISIBLE);}
    @Override public void onConfigurationChanged(Configuration c){super.onConfigurationChanged(c);layout();}
    void setFull(boolean f){
        if(full==f)return;full=f;
        ((android.view.ViewGroup)video.getParent()).removeView(video);
        if(f){
            root.setVisibility(View.GONE);fullscreenLayer.setVisibility(View.VISIBLE);
            fullscreenLayer.addView(video,new FrameLayout.LayoutParams(-1,-1));
            applyPictureMode();
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
            if(Build.VERSION.SDK_INT>=30){getWindow().setDecorFitsSystemWindows(false);android.view.WindowInsetsController c=getWindow().getInsetsController();if(c!=null){c.setSystemBarsBehavior(android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);c.hide(WindowInsets.Type.systemBars());}}
            video.requestFocus();video.hideController();showZap();
        }else{
            fullscreenLayer.setVisibility(View.GONE);if(zapInfo!=null)zapInfo.setVisibility(View.GONE);root.setVisibility(View.VISIBLE);
            watch.addView(video,2,new LinearLayout.LayoutParams(-1,0,1));
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);getWindow().getDecorView().setSystemUiVisibility(0);
            if(Build.VERSION.SDK_INT>=30){getWindow().setDecorFitsSystemWindows(true);android.view.WindowInsetsController c=getWindow().getInsetsController();if(c!=null)c.show(WindowInsets.Type.systemBars());}
            root.requestApplyInsets();list.requestFocus();
        }
    }
    @Override public boolean dispatchKeyEvent(KeyEvent e){
        if(full&&e.getAction()==KeyEvent.ACTION_DOWN&&e.getKeyCode()==KeyEvent.KEYCODE_BACK){setFull(false);return true;}
        if(full&&current!=null&&current.kind.equals("live")){
            int k=e.getKeyCode();boolean zap=k==KeyEvent.KEYCODE_CHANNEL_UP||k==KeyEvent.KEYCODE_CHANNEL_DOWN||(!video.isControllerFullyVisible()&&(k==KeyEvent.KEYCODE_DPAD_UP||k==KeyEvent.KEYCODE_DPAD_DOWN));
            if(zap){if(e.getAction()==KeyEvent.ACTION_DOWN&&e.getRepeatCount()==0)stepLive(k==KeyEvent.KEYCODE_CHANNEL_UP||k==KeyEvent.KEYCODE_DPAD_UP?1:-1);return true;}
            if(k==KeyEvent.KEYCODE_DPAD_LEFT&&!video.isControllerFullyVisible()){if(e.getAction()==KeyEvent.ACTION_DOWN&&e.getRepeatCount()==0)showGuide();return true;}
        }
        if(full&&e.getAction()==KeyEvent.ACTION_DOWN&&e.getKeyCode()==KeyEvent.KEYCODE_MENU){playerMenu();return true;}
        return super.dispatchKeyEvent(e);
    }
    List<Playlist.Channel> active(){switch(section){case "movie":return movies;case "series":return series;case "episode":return episodes;default:return channels;}}
    String sectionName(){switch(section){case "movie":return "MOVIES / VOD";case "series":return "TV SERIES";case "episode":return seriesTitle;default:return "LIVE TV";}}
    void resetFilters(){group="All channels";query="";favOnly=false;recentOnly=false;}
    void invalidateCatalogs(){catalogGeneration++;catalogBusy=false;moviesReady=false;seriesReady=false;movies.clear();series.clear();episodes.clear();section="live";seriesTitle="";resetFilters();}
    void switchSection(String next){
        catalogGeneration++;catalogBusy=false;section=next;resetFilters();
        if(full)setFull(false);
        refresh();list.requestFocus();
        if((next.equals("movie")&&!moviesReady)||(next.equals("series")&&!seriesReady))loadCatalog(next);
    }
    @Override public void onBackPressed(){if(full)setFull(false);else if(section.equals("episode"))switchSection("series");else if(favOnly||recentOnly||!query.isEmpty()||!group.equals("All channels")){resetFilters();refresh();}else if(!section.equals("live"))switchSection("live");else super.onBackPressed();}
    void refresh(){
        visible.clear();List<Playlist.Channel> source=active();
        TreeSet<String> groups=new TreeSet<>(String.CASE_INSENSITIVE_ORDER);for(Playlist.Channel c:source)groups.add(c.group);
        categoryNames.clear();categoryNames.add("All channels");categoryNames.addAll(groups);categoryAdapter.notifyDataSetChanged();
        Set<String> recentSet=recentOnly?new HashSet<>(recentKeys()):Collections.emptySet();for(Playlist.Channel c:source){if(favOnly&&!favourites.contains(c.key()))continue;if(recentOnly&&!recentSet.contains(historyKey(c)))continue;if(!group.equals("All channels")&&!group.equals(c.group))continue;if(!query.isEmpty()&&!(section.equals("live")?guide.matches(c,query,System.currentTimeMillis()):c.name.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))))continue;visible.add(c);}
        if(recentOnly){List<String> recent=recentKeys();visible.sort(Comparator.comparingInt(c->recent.indexOf(historyKey(c))));}else if(!section.equals("episode")){int sort=prefs.getInt("sort_"+section,0);if(sort==1)visible.sort(Comparator.comparing((Playlist.Channel c)->c.name,String.CASE_INSENSITIVE_ORDER));else if(sort==2)visible.sort(Comparator.comparing((Playlist.Channel c)->c.name,String.CASE_INSENSITIVE_ORDER).reversed());}adapter.notifyDataSetChanged();sectionLabel.setText(sectionName());
        liveTab.setActivated(section.equals("live"));movieTab.setActivated(section.equals("movie"));seriesTab.setActivated(section.equals("series")||section.equals("episode"));
        if(loaded&&!catalogBusy)status.setText((recentOnly?"Recently watched":favOnly?"★ Favourites":group.equals("All channels")?"All categories":group)+"  ·  "+visible.size()+(section.equals("live")?" channels":" titles")+(query.isEmpty()?"":"  ·  Search: "+query));
        if(current!=null)updateNow();
    }
    void toggleFav(Playlist.Channel c){if(!favourites.remove(c.key()))favourites.add(c.key());prefs.edit().putStringSet("favourites_"+ViewingHistory.key(scope,"favourites"),new HashSet<>(favourites)).apply();refresh();}
    void step(int d){if(visible.isEmpty()||section.equals("series"))return;int i=visible.indexOf(current);i=i<0?0:(i+d+visible.size())%visible.size();play(visible.get(i));list.setSelection(i);}
    void sortDialog(){if(section.equals("episode")){toast("Episodes are sorted by season and episode number.");return;}new AlertDialog.Builder(this).setTitle("Sort "+sectionName()).setSingleChoiceItems(new String[]{"Provider order","Name A–Z","Name Z–A"},prefs.getInt("sort_"+section,0),(d,i)->{prefs.edit().putInt("sort_"+section,i).apply();refresh();d.dismiss();}).setNegativeButton("Cancel",null).show();}
    void chooseGroup(){new AlertDialog.Builder(this).setTitle("Categories · "+sectionName()).setItems(categoryNames.toArray(new String[0]),(d,i)->{group=categoryNames.get(i);favOnly=false;refresh();}).show();}
    Xtream savedAccount(){return new Xtream(prefs.getString("account_server",""),prefs.getString("account_user",""),prefs.getString("account_pass",""));}
    void loadCatalog(String kind){
        if(!prefs.contains("account_server")){status.setText("Sign in with your account to browse movies and series.");return;}
        final Xtream account=savedAccount();final int job=++catalogGeneration;catalogBusy=true;status.setText("Loading "+sectionName()+"…");
        catalogWorker.execute(()->{
            try{
                CatalogFetcher.Result result=CatalogFetcher.load(account,kind,this::readJson,()->job!=catalogGeneration||Thread.currentThread().isInterrupted(),(entries,done,total)->runOnUiThread(()->{
                    if(job!=catalogGeneration||isFinishing()||isDestroyed())return;
                    ArrayList<Playlist.Channel> target=kind.equals("movie")?movies:series;target.clear();target.addAll(entries);refresh();
                    status.setText("Loading categories "+done+"/"+total+" · "+entries.size()+" titles");
                }));
                runOnUiThread(()->{
                    if(job!=catalogGeneration||isFinishing()||isDestroyed())return;
                    ArrayList<Playlist.Channel> target=kind.equals("movie")?movies:series;target.clear();target.addAll(result.entries);
                    boolean complete=result.failed==0&&!result.entries.isEmpty();
                    if(kind.equals("movie"))moviesReady=complete;else seriesReady=complete;
                    catalogBusy=false;refresh();
                    if(result.failed>0)status.setText(result.entries.size()+" titles loaded; "+result.failed+" categories unavailable. Refresh to retry.");
                    else if(result.entries.isEmpty())status.setText("Provider returned no "+(kind.equals("movie")?"movies":"series")+". Refresh to retry.");
                });
            }catch(InterruptedException ignored){}catch(Exception e){catalogFailed(job,"Provider catalogue unavailable. Press Refresh to retry.");}
        });
    }
    void catalogFailed(int job,String message){runOnUiThread(()->{if(job==catalogGeneration&&!isFinishing()&&!isDestroyed()){catalogBusy=false;status.setText(message);toast(message);}});}
    void openSeries(Playlist.Channel show){
        final Xtream account=savedAccount();int job=++catalogGeneration;catalogBusy=true;status.setText("Loading seasons and episodes…");
        catalogWorker.execute(()->{try{
            org.json.JSONObject info=new org.json.JSONObject(readJson(account.seriesInfo(show.mediaId)));
            List<Playlist.Channel> data=MediaCatalog.episodes(account,info);
            runOnUiThread(()->{if(job!=catalogGeneration||isFinishing()||isDestroyed())return;episodes.clear();episodes.addAll(data);section="episode";seriesTitle=show.name;resetFilters();catalogBusy=false;refresh();if(data.isEmpty())status.setText("No episodes returned for this series.");list.requestFocus();});
        }catch(Exception e){catalogFailed(job,"Could not load episodes. Select the series again to retry.");}});
    }
    void showGuide(){
        if(channels.isEmpty()){toast("Sign in and load live TV first.");return;}
        ArrayList<Playlist.Channel> rows=new ArrayList<>();
        for(Playlist.Channel c:channels)if(!section.equals("live")||group.equals("All channels")||group.equals(c.group))rows.add(c);
        if(rows.isEmpty())rows.addAll(channels);
        openGuide=new GuideScreen(this,rows,guide,c->{switchSection("live");play(c);setFull(true);});openGuide.show();
    }
    EditText field(String hint,String value,boolean password){EditText e=new EditText(this);e.setSingleLine(true);e.setHint(hint);e.setText(value);e.setInputType(password?InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD:InputType.TYPE_CLASS_TEXT);return e;}
    LinearLayout dialogBox(){LinearLayout b=col();b.setPadding(dp(22),dp(10),dp(22),dp(10));return b;}
    void search(){EditText e=field(section.equals("live")?"Channel or programme title":"Name or title",query,false);new AlertDialog.Builder(this).setTitle("Search "+sectionName()).setView(e).setPositiveButton("Search",(d,i)->{query=e.getText().toString().trim();refresh();}).setNeutralButton("Clear",(d,i)->{query="";refresh();}).setNegativeButton("Cancel",null).show();}
    void addMenu(){new AlertDialog.Builder(this).setTitle("Add your IPTV service").setItems(new String[]{"M3U playlist URL","Xtream Codes login","Open local M3U file","Remove saved playlist"},(d,i)->{if(i==0)urlDialog();if(i==1)xtreamDialog();if(i==2){Intent it=new Intent(Intent.ACTION_OPEN_DOCUMENT);it.addCategory(Intent.CATEGORY_OPENABLE);it.setType("*/*");try{startActivityForResult(it,OPEN);}catch(Exception ex){toast("No file picker available.");}}if(i==3)new AlertDialog.Builder(this).setTitle("Remove playlist and guide?").setPositiveButton("Remove",(x,y)->clear()).setNegativeButton("Cancel",null).show();}).show();}
    void urlDialog(){EditText e=field("https://provider.example/playlist.m3u","",false);new AlertDialog.Builder(this).setTitle("M3U playlist URL").setView(e).setPositiveButton("Import",(d,i)->load(e.getText().toString().trim(),true)).setNegativeButton("Cancel",null).show();}
    boolean hasSource(){return prefs.contains("account_server")||!prefs.getString("source","").isEmpty()||new File(getFilesDir(),"playlist.m3u").exists();}
    void reloadSource(){
        if(prefs.contains("account_server"))loadAccount(prefs.getString("account_server",""),prefs.getString("account_user",""),prefs.getString("account_pass",""),false);
        else if(!prefs.getString("source","").isEmpty())load(prefs.getString("source",""),false);
        else if(new File(getFilesDir(),"playlist.m3u").exists())loadFile(false);
    }
    void clearAccount(android.content.SharedPreferences.Editor e){e.remove("account_server").remove("account_user").remove("account_pass");}
    void xtreamDialog(){
        LinearLayout b=dialogBox();
        EditText server=field("Server address",prefs.getString("account_server","http://cf.business-cloud-8.ru"),false);
        EditText user=field("Username",prefs.getString("account_user",""),false),pass=field("Password","",true);
        b.addView(text("Welcome to MansyTV",24,ACC));b.addView(text("Sign in to your IPTV provider",15,MUTED));b.addView(user);b.addView(pass);b.addView(server);
        b.addView(text("Server is prefilled but can be changed. Enter your own username and password. Your login is saved on this device. HTTP is unencrypted; use HTTPS if your provider supports it.",13,MUTED));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Account login").setView(b).setPositiveButton("Sign in",null).setNegativeButton("Cancel",null).setNeutralButton("Use M3U",(d,i)->urlDialog()).create();
        dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String s=server.getText().toString().trim(),u=user.getText().toString().trim(),p=pass.getText().toString();
            if(Xtream.server(s).isEmpty()||u.isEmpty()||p.isEmpty()){toast("Enter a valid server address, username and password.");return;}
            dialog.dismiss();loadAccount(s,u,p,true);
        }));dialog.show();user.requestFocus();
    }
    void loadAccount(String server,String username,String password,boolean replace){
        int job=++generation;status.setText("Signing in to provider…");
        worker.execute(()->{
            try{
                Xtream account=new Xtream(server,username,password);
                org.json.JSONObject info=new org.json.JSONObject(readJson(account.api("")));
                account.verify(info);
                org.json.JSONArray groups,streams;
                try{groups=new org.json.JSONArray(readJson(account.api("get_live_categories")));}catch(Exception e){groups=new org.json.JSONArray();}
                try{streams=new org.json.JSONArray(readJson(account.api("get_live_streams")));}catch(Exception e){streams=new org.json.JSONArray();}
                Playlist p=account.live(groups,streams,info);
                runOnUiThread(()->{
                    if(job!=generation||isFinishing())return;
                    prefs.edit().putString("account_server",account.base).putString("account_user",username).putString("account_pass",password).remove("source").apply();storeProfile(account.base,username,password);
                    if(replace)new File(getFilesDir(),"playlist.m3u").delete();
                    applyPlaylist(p,replace,"");if(p.channels.isEmpty())status.setText("Signed in. No live channels returned; try Movies or TV Series.");
                });
            }catch(Xtream.LoginException e){fail(job,"Provider rejected the login or account is inactive.");}
            catch(Exception e){fail(job,"Account API unavailable or no live channels. Check provider address or try M3U.");}
        });
    }
    String readJson(String url)throws Exception{
        try(InputStream in=capped(unzip(net(url)),96L*1024*1024);Reader r=new InputStreamReader(in,StandardCharsets.UTF_8)){
            StringBuilder b=new StringBuilder();char[] chunk=new char[8192];int n;
            while((n=r.read(chunk))!=-1)b.append(chunk,0,n);
            return b.toString();
        }
    }
    void guideDialog(){EditText e=field("Optional XMLTV URL",prefs.getString("epg_override",""),false);new AlertDialog.Builder(this).setTitle("TV guide source").setMessage("Leave blank to use your IPTV provider automatically.").setView(e).setPositiveButton("Save & update",(d,i)->{String u=e.getText().toString().trim();if(!u.isEmpty()&&Playlist.httpUrl(u,"").isEmpty()){toast("Enter a valid HTTP or HTTPS URL.");return;}prefs.edit().putString("epg_override",u).apply();refreshGuide();}).setNeutralButton("Update now",(d,i)->refreshGuide()).setNegativeButton("Cancel",null).show();}
    void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
    void clear(){generation++;epgGeneration++;invalidateCatalogs();if(full)setFull(false);release();current=null;channels.clear();guide=new Guide();guideSource="";guideLoading=false;guideUpdated=0;guideMessage="Guide not loaded";epgAttempted.clear();favourites.clear();android.content.SharedPreferences.Editor editor=prefs.edit().remove("source").remove("epg").remove("epg_override");clearAccount(editor);editor.apply();new File(getFilesDir(),"playlist.m3u").delete();loaded=false;refresh();status.setText("Add a playlist to start.");title.setText("Ready to watch");now.setText("Select a channel to begin.");}
    static InputStream net(String url) throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();c.setConnectTimeout(12000);c.setReadTimeout(25000);c.setInstanceFollowRedirects(true);c.setRequestProperty("User-Agent","MansyTV/0.4");InputStream in;try{in=c.getInputStream();}catch(Exception e){c.disconnect();throw e;}return new FilterInputStream(in){@Override public void close()throws IOException{try{super.close();}finally{c.disconnect();}}};}
    static InputStream capped(InputStream in,long limit){return new FilterInputStream(in){long n=0;void count(int k)throws IOException{if(k>0&&(n+=k)>limit)throw new IOException("File too large");}@Override public int read()throws IOException{int r=super.read();if(r>=0)count(1);return r;}@Override public int read(byte[] b,int off,int len)throws IOException{int k=super.read(b,off,len);count(k);return k;}};}
    static InputStream unzip(InputStream in)throws IOException{PushbackInputStream p=new PushbackInputStream(in,2);byte[] b=new byte[2];int n=p.read(b);if(n>0)p.unread(b,0,n);return n==2&&(b[0]&255)==31&&(b[1]&255)==139?new GZIPInputStream(p):p;}
    void load(String url,boolean replace){load(url,replace,"");}
    void load(String url,boolean replace,String fallbackEpg){if(Playlist.httpUrl(url,"").isEmpty()){toast("Enter a valid HTTP or HTTPS URL.");return;}int job=++generation;status.setText("Importing playlist…");worker.execute(()->{try(InputStream in=capped(net(url),64L*1024*1024);Reader r=new InputStreamReader(in,StandardCharsets.UTF_8)){Playlist p=Playlist.parse(r,url);if(p.channels.isEmpty())throw new IOException();runOnUiThread(()->{if(job!=generation||isFinishing())return;android.content.SharedPreferences.Editor editor=prefs.edit().putString("source",url);clearAccount(editor);editor.apply();if(replace)new File(getFilesDir(),"playlist.m3u").delete();applyPlaylist(p,replace,fallbackEpg);});}catch(Exception e){fail(job,"Playlist could not be loaded. Check your provider or URL.");}});}
    void fail(int job,String msg){runOnUiThread(()->{if(job==generation&&!isFinishing()){status.setText(msg);toast(msg);}});}
    void loadFile(boolean replace){int job=++generation;status.setText("Loading local playlist…");worker.execute(()->{try(Reader r=new InputStreamReader(capped(new FileInputStream(new File(getFilesDir(),"playlist.m3u")),64L*1024*1024),StandardCharsets.UTF_8)){Playlist p=Playlist.parse(r,"");if(p.channels.isEmpty())throw new IOException();runOnUiThread(()->{if(job==generation&&!isFinishing())applyPlaylist(p,replace,"");});}catch(Exception e){fail(job,"Local playlist is invalid.");}});}
    @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(req!=OPEN||result!=RESULT_OK||data==null||data.getData()==null)return;Uri uri=data.getData();int job=++generation;status.setText("Importing file…");worker.execute(()->{File tmp=new File(getFilesDir(),"import-"+job+".m3u");try{try(InputStream in=capped(getContentResolver().openInputStream(uri),64L*1024*1024);OutputStream out=new FileOutputStream(tmp)){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}Playlist p;try(Reader r=new InputStreamReader(new FileInputStream(tmp),StandardCharsets.UTF_8)){p=Playlist.parse(r,"");}if(p.channels.isEmpty())throw new IOException();runOnUiThread(()->{if(job!=generation||isFinishing()){tmp.delete();return;}if(!tmp.renameTo(new File(getFilesDir(),"playlist.m3u"))){tmp.delete();toast("Could not save playlist.");return;}android.content.SharedPreferences.Editor editor=prefs.edit().remove("source");clearAccount(editor);editor.apply();applyPlaylist(p,true,"");});}catch(Exception e){tmp.delete();fail(job,"Could not import M3U file.");}});}
    void applyPlaylist(Playlist p,boolean replace,String fallback){invalidateCatalogs();if(full)setFull(false);release();current=null;scope=sourceScope();loadScopedFavourites(false);title.setText("Ready to watch");now.setText("Select a channel to begin.");channels.clear();channels.addAll(p.channels);loaded=true;group="All channels";query="";favOnly=false;if(replace){guide=new Guide();epgGeneration++;guideLoading=false;guideUpdated=0;epgAttempted.clear();prefs.edit().remove("epg").remove("epg_override").apply();}refresh();guideSource=p.guideUrl.isEmpty()?fallback:p.guideUrl;if(guideSource.isEmpty())guideSource=prefs.getString("epg","");if(!guideSource.isEmpty()||prefs.contains("account_server"))refreshGuide();else guideMessage="No EPG source configured.";list.requestFocus();}
    void refreshGuide(){
        if(!loaded){toast("Load your IPTV account or playlist first.");return;}
        String url=prefs.getString("epg_override","");if(url.isEmpty())url=guideSource;
        if(url.isEmpty()&&prefs.contains("account_server")){try{Xtream x=savedAccount();url=x.base+"/xmltv.php?"+x.credentials();}catch(Exception ignored){}}
        if(url.isEmpty()){guideDialog();return;}loadGuide(url);
    }
    void guideChanged(){if(openGuide!=null&&openGuide.isShowing())openGuide.onGuideChanged();}
    int matchedGuide(){int n=0;for(Playlist.Channel c:channels)if(!guide.programmes(c).isEmpty())n++;return n;}
    void loadGuide(String url){
        if(Playlist.httpUrl(url,"").isEmpty()){toast("Enter a valid XMLTV URL.");return;}
        if(guideLoading){toast("Guide update already running.");return;}
        int job=++epgGeneration;epgAttempted.clear();guideLoading=true;guideMessage="Updating provider guide…";guideChanged();
        guideWorker.execute(()->{Guide result=null;try(InputStream in=capped(unzip(net(url)),256L*1024*1024)){result=Guide.parse(in);}catch(Exception ignored){}
            Guide data=result;runOnUiThread(()->{if(job!=epgGeneration||isFinishing()||isDestroyed())return;guideLoading=false;int matched=0;if(data!=null)for(Playlist.Channel c:channels)if(!data.programmes(c).isEmpty())matched++;
                if(matched>0){guide=data;guideUpdated=System.currentTimeMillis();guideMessage="Provider guide updated • "+matched+" / "+channels.size()+" channels";prefs.edit().putString("epg",url).apply();}
                else guideMessage=prefs.contains("account_server")?"XMLTV unavailable • trying individual channel guides":"No matched programmes returned. Check source.";
                refresh();guideChanged();if(openGuide!=null&&openGuide.isShowing())openGuide.fetchPage();else if(current!=null&&current.kind.equals("live"))fetchChannelGuide(Collections.singletonList(current));
            });
        });
    }
    void fetchChannelGuide(List<Playlist.Channel> rows){
        if(guideLoading||!prefs.contains("account_server"))return;Xtream account;try{account=savedAccount();}catch(Exception e){return;}
        int job=epgGeneration;long now=System.currentTimeMillis();ArrayList<Playlist.Channel> request=new ArrayList<>();
        for(Playlist.Channel c:rows){boolean covered=false;for(Guide.Programme p:guide.programmes(c))if(p.start<=now&&now<p.end){covered=true;break;}if(c.mediaId.matches("[0-9]+")&&!covered&&epgAttempted.add(c.mediaId))request.add(c);}
        if(request.isEmpty())return;guideMessage="Fetching individual channel guides…";guideChanged();
        shortGuideWorker.execute(()->{int success=0;for(Playlist.Channel c:request){if(Thread.currentThread().isInterrupted())return;List<Guide.Programme> ps=Collections.emptyList();
            try{ps=ProviderEpg.parse(readShortGuide(account.api("get_short_epg")+"&stream_id="+Xtream.enc(c.mediaId)+"&limit=12"));}catch(Exception ignored){}
            if(ps.isEmpty())try{ps=ProviderEpg.parse(readShortGuide(account.api("get_simple_data_table")+"&stream_id="+Xtream.enc(c.mediaId)));}catch(Exception ignored){}
            List<Guide.Programme> data=ps;if(!data.isEmpty()){success++;runOnUiThread(()->{if(job!=epgGeneration||isFinishing()||isDestroyed())return;guide.perStream.put(c.mediaId,data);guideUpdated=System.currentTimeMillis();guideChanged();});}
        }int count=success;runOnUiThread(()->{if(job!=epgGeneration||isFinishing()||isDestroyed())return;guideMessage=count==0?"No additional programmes returned by provider":"Channel guide updated • "+matchedGuide()+" / "+channels.size()+" channels";refresh();guideChanged();});});
    }
    String readShortGuide(String url)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();c.setConnectTimeout(4500);c.setReadTimeout(6500);try(InputStream in=capped(c.getInputStream(),4L*1024*1024);Reader r=new InputStreamReader(in,StandardCharsets.UTF_8)){StringBuilder b=new StringBuilder();char[] buf=new char[4096];int n;while((n=r.read(buf))!=-1)b.append(buf,0,n);return b.toString();}finally{c.disconnect();}}
    GradientDrawable focusOutline(){GradientDrawable d=bg(0x104ce0be);d.setStroke(dp(3),ACC);return d;}
    String sourceScope(){return prefs.getString("account_server","")+"\n"+prefs.getString("account_user","")+"\n"+prefs.getString("source","");}
    void loadScopedFavourites(boolean migrate){String key="favourites_"+ViewingHistory.key(scope,"favourites");if(migrate&&!prefs.contains(key)&&prefs.contains("favourites"))prefs.edit().putStringSet(key,new HashSet<>(prefs.getStringSet("favourites",Collections.emptySet()))).remove("favourites").apply();favourites.clear();favourites.addAll(prefs.getStringSet(key,Collections.emptySet()));}
    String historyKey(Playlist.Channel c){return ViewingHistory.key(scope,c.key());}
    List<String> recentKeys(){ArrayList<String> out=new ArrayList<>();try{org.json.JSONArray a=new org.json.JSONArray(prefs.getString("recent_"+ViewingHistory.key(scope,"recent"),"[]"));for(int i=0;i<a.length();i++)out.add(a.getString(i));}catch(Exception ignored){}return out;}
    void remember(Playlist.Channel c){prefs.edit().putString("recent_"+ViewingHistory.key(scope,"recent"),new org.json.JSONArray(ViewingHistory.touch(recentKeys(),historyKey(c),100)).toString()).apply();}
    void savePosition(){if(player==null||current==null||current.kind.equals("live"))return;long duration=player.getDuration();if(duration<=0)return;long pos=ViewingHistory.resume(player.getCurrentPosition(),duration);prefs.edit().putLong("resume_"+historyKey(current),pos).apply();}
    void updateNow(){if(current==null)return;now.setText(current.kind.equals("live")?guide.summary(current):(current.detail.isEmpty()?current.group:current.detail));favButton.setText(favourites.contains(current.key())?"★ Favourite":"☆ Favourite");}
    void itemMenu(Playlist.Channel c){
        new AlertDialog.Builder(this).setTitle(c.name).setItems(new String[]{c.kind.equals("series")?"Browse seasons":"Play",favourites.contains(c.key())?"Remove favourite":"Add favourite","Details","Play from beginning"},(d,i)->{if(i==0)play(c);if(i==1)toggleFav(c);if(i==2)new AlertDialog.Builder(this).setTitle(c.name).setMessage(c.group+"\n\n"+(c.kind.equals("live")?guide.summary(c):c.detail)).setPositiveButton("OK",null).show();if(i==3){if(c.kind.equals("series"))openSeries(c);else startPlayback(c,0);}}).show();
    }
    void settingsDialog(){new AlertDialog.Builder(this).setTitle("MansyTV settings").setItems(new String[]{"Accounts & profiles","Manage playlist","Programme guide source","Picture size","Playback buffer","About MansyTV"},(d,i)->{if(i==0)profilesDialog();if(i==1)addMenu();if(i==2)guideDialog();if(i==3)pictureDialog();if(i==4)bufferDialog();if(i==5)new AlertDialog.Builder(this).setTitle("MansyTV 0.6.0").setMessage("Independent IPTV player. No content included. Use only authorised streams. Provider controls catalogue, guide and stream quality.").setPositiveButton("OK",null).show();}).show();}
    List<AccountProfiles.Profile> profiles(){return AccountProfiles.parse(prefs.getString("profiles","[]"));}
    void storeProfile(String s,String u,String p){prefs.edit().putString("profiles",AccountProfiles.encode(AccountProfiles.save(profiles(),new AccountProfiles.Profile(s,u,p)))).apply();}
    void profilesDialog(){
        List<AccountProfiles.Profile> items=profiles();ArrayList<String> names=new ArrayList<>();names.add("+ Add account");for(AccountProfiles.Profile p:items)names.add(p.label());
        new AlertDialog.Builder(this).setTitle("Switch IPTV account").setItems(names.toArray(new String[0]),(d,i)->{if(i==0){xtreamDialog();return;}AccountProfiles.Profile p=items.get(i-1);
            new AlertDialog.Builder(this).setTitle(p.label()).setItems(new String[]{"Switch to this account","Remove saved account"},(x,j)->{
                if(j==0)loadAccount(p.server,p.user,p.password,true);
                if(j==1)new AlertDialog.Builder(this).setTitle("Remove saved account?").setMessage("This removes the saved login from this device. If it is active, you will be signed out.").setPositiveButton("Remove",(y,k)->{items.remove(i-1);prefs.edit().putString("profiles",AccountProfiles.encode(items)).apply();if(p.server.equals(prefs.getString("account_server",""))&&p.user.equals(prefs.getString("account_user","")))clear();}).setNegativeButton("Cancel",null).show();
            }).show();
        }).setNegativeButton("Close",null).show();
    }
    void bufferDialog(){String[] labels={"Fast channel changes","Balanced","Unstable connection"};new AlertDialog.Builder(this).setTitle("Playback buffer (next stream)").setSingleChoiceItems(labels,prefs.getInt("buffer",1),(d,i)->{prefs.edit().putInt("buffer",i).apply();d.dismiss();toast("Buffer setting saved.");}).setNegativeButton("Cancel",null).show();}
    void applyPictureMode(){int i=prefs.getInt("picture",0);video.setResizeMode(i==1?androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM:i==2?androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FILL:androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT);}
    void pictureDialog(){new AlertDialog.Builder(this).setTitle("Picture size").setSingleChoiceItems(new String[]{"Original aspect ratio","Zoom to fill (crop)","Stretch to fill"},prefs.getInt("picture",0),(d,i)->{prefs.edit().putInt("picture",i).apply();applyPictureMode();d.dismiss();}).setNegativeButton("Cancel",null).show();}
    void playerMenu(){new AlertDialog.Builder(this).setTitle(current==null?"Player":current.name).setItems(new String[]{"Picture size","TV guide","Previous channel","Next channel","Audio / subtitles","Exit fullscreen"},(d,i)->{if(i==0)pictureDialog();if(i==1)showGuide();if(i==2)stepLive(-1);if(i==3)stepLive(1);if(i==4)trackMenu();if(i==5)setFull(false);}).show();}
    void trackMenu(){new AlertDialog.Builder(this).setTitle("Playback tracks").setItems(new String[]{"Audio language / track","Subtitles","Video quality"},(d,i)->trackDialog(i==0?C.TRACK_TYPE_AUDIO:i==1?C.TRACK_TYPE_TEXT:C.TRACK_TYPE_VIDEO)).setNegativeButton("Close",null).show();}
    void trackDialog(int type){
        if(player==null){toast("Start playback first.");return;}ExoPlayer activePlayer=player;
        ArrayList<String> labels=new ArrayList<>();ArrayList<TrackSelectionOverride> overrides=new ArrayList<>();labels.add("Automatic");overrides.add(null);if(type==C.TRACK_TYPE_TEXT){labels.add("Off");overrides.add(null);}
        int selected=0;
        for(Tracks.Group group:activePlayer.getCurrentTracks().getGroups())if(group.getType()==type)for(int i=0;i<group.length;i++){
            if(!group.isTrackSupported(i))continue;Format f=group.getTrackFormat(i);
            String label=f.label!=null&&!f.label.isEmpty()?f.label:f.language!=null&&!f.language.equals("und")?new Locale(f.language).getDisplayLanguage():"Track "+(labels.size());
            if(type==C.TRACK_TYPE_VIDEO&&f.height>0)label=f.height+"p"+(f.bitrate>0?" · "+f.bitrate/1000+" kbps":"");
            if(type==C.TRACK_TYPE_AUDIO&&f.channelCount>0)label+=" · "+f.channelCount+" ch";
            if(group.isTrackSelected(i))selected=labels.size();labels.add(label);overrides.add(new TrackSelectionOverride(group.getMediaTrackGroup(),i));
        }
        new AlertDialog.Builder(this).setTitle(type==C.TRACK_TYPE_AUDIO?"Audio tracks":type==C.TRACK_TYPE_TEXT?"Subtitles":"Video quality").setSingleChoiceItems(labels.toArray(new String[0]),selected,(d,i)->{if(player==activePlayer){TrackSelectionParameters.Builder builder=player.getTrackSelectionParameters().buildUpon().clearOverridesOfType(type).setTrackTypeDisabled(type,type==C.TRACK_TYPE_TEXT&&i==1);if(overrides.get(i)!=null)builder.setOverrideForType(overrides.get(i));player.setTrackSelectionParameters(builder.build());}d.dismiss();}).setNegativeButton("Cancel",null).show();
    }
    void stepLive(int direction){if(channels.isEmpty()||current==null||!current.kind.equals("live"))return;List<Playlist.Channel> candidates=section.equals("live")&&!visible.isEmpty()&&visible.contains(current)?visible:channels;int i=candidates.indexOf(current);i=i<0?0:(i+direction+candidates.size())%candidates.size();play(candidates.get(i));}
    void showZap(){if(!full||current==null||!current.kind.equals("live"))return;
        if(zapInfo==null){zapInfo=text("",18,WHITE);zapInfo.setPadding(dp(20),dp(15),dp(20),dp(15));zapInfo.setMaxLines(4);zapInfo.setBackground(bg(0xed101a29));}
        if(zapInfo.getParent()!=null)((ViewGroup)zapInfo.getParent()).removeView(zapInfo);
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);p.setMargins(dp(20),0,dp(20),dp(20));fullscreenLayer.addView(zapInfo,p);
        zapInfo.setText((channels.indexOf(current)+1)+"   "+current.name+"\n"+guide.summary(current)+"\n↑ ↓ Change channel    •    ← Guide    •    OK Controls");zapInfo.setVisibility(View.VISIBLE);clock.removeCallbacks(hideZap);clock.postDelayed(hideZap,3500);
    }
    void play(Playlist.Channel c){
        if(c.kind.equals("series")){openSeries(c);return;}
        long resume=c.kind.equals("live")?0:prefs.getLong("resume_"+historyKey(c),0);
        if(resume>0&&c!=current){new AlertDialog.Builder(this).setTitle(c.name).setMessage("Continue from "+(resume/60000)+" min?").setPositiveButton("Resume",(d,i)->startPlayback(c,resume)).setNeutralButton("Start over",(d,i)->startPlayback(c,0)).setNegativeButton("Cancel",null).show();return;}
        startPlayback(c,resume);
    }
    void startPlayback(Playlist.Channel c,long resume){
        boolean reuse=player!=null&&current!=null&&current.kind.equals("live")&&c.kind.equals("live");if(!reuse)release();else if(playbackListener!=null)player.removeListener(playbackListener);current=c;remember(c);title.setText(c.name);refresh();retryCount=0;long token=++playbackToken;
        int mode=prefs.getInt("buffer",1),min=mode==0?5000:mode==2?30000:15000,max=mode==2?60000:30000;
        androidx.media3.exoplayer.DefaultLoadControl control=new androidx.media3.exoplayer.DefaultLoadControl.Builder().setBufferDurationsMs(min,max,mode==0?500:1500,mode==2?5000:2500).build();
        if(!reuse){player=new ExoPlayer.Builder(this).setLoadControl(control).build();video.setPlayer(player);}applyPictureMode();
        playbackListener=new Player.Listener(){
            @Override public void onPlayerError(PlaybackException e){if(token!=playbackToken)return;if(retryCount<2){retryCount++;now.setText("Reconnecting ("+retryCount+"/2)…");clock.postDelayed(()->{if(token==playbackToken&&player!=null){player.prepare();player.play();}},retryCount*1500L);}else{now.setText("Playback failed — try another stream or Retry.");toast("Playback failed after two retries.");}}
            @Override public void onPlaybackStateChanged(int s){if(token!=playbackToken)return;if(s==Player.STATE_READY)updateNow();if(s==Player.STATE_ENDED&&!c.kind.equals("live"))prefs.edit().remove("resume_"+historyKey(c)).apply();}
        };player.addListener(playbackListener);
        MediaItem.Builder item=new MediaItem.Builder().setUri(c.url);String path=Uri.parse(c.url).getPath();if(path!=null&&path.toLowerCase(Locale.ROOT).endsWith(".m3u8"))item.setMimeType(MimeTypes.APPLICATION_M3U8);player.setMediaItem(item.build());if(resume>0)player.seekTo(resume);player.prepare();player.play();if(c.kind.equals("live")){fetchChannelGuide(Collections.singletonList(c));if(full){video.hideController();showZap();}}else if(!full)setFull(true);
    }
    void release(){playbackToken++;if(player!=null){savePosition();video.setPlayer(null);player.release();player=null;}}
    @Override protected void onStart(){super.onStart();if(current!=null&&player==null)play(current);}
    @Override protected void onStop(){release();super.onStop();}
    @Override protected void onDestroy(){generation++;epgGeneration++;catalogGeneration++;clock.removeCallbacksAndMessages(null);artwork.close();worker.shutdownNow();catalogWorker.shutdownNow();guideWorker.shutdownNow();shortGuideWorker.shutdownNow();release();super.onDestroy();}
}
