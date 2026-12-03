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
    static final int BG=0xff0b1420,PANEL=0xff15283a,ACC=0xff39d5ba,WHITE=0xfff5f8fa,MUTED=0xffabc0d1;
    static final int OPEN=101;
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    final ArrayList<Playlist.Channel> channels=new ArrayList<>(),visible=new ArrayList<>();
    final HashSet<String> favourites=new HashSet<>();
    Guide guide=new Guide();
    android.content.SharedPreferences prefs;
    LinearLayout root,body,side,watch,header; ListView list; PlayerView video; ExoPlayer player; TextView title,status,now; Button favButton; ArrayAdapter<Playlist.Channel> adapter;
    Playlist.Channel current; String group="All channels",query=""; boolean favOnly=false,full=false,loaded=false; int generation=0,epgGeneration=0;
    int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle saved){super.onCreate(saved);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);prefs=getSharedPreferences("mansytv",MODE_PRIVATE);favourites.addAll(prefs.getStringSet("favourites",Collections.emptySet()));build();reloadSource();if(!hasSource())xtreamDialog();}
    TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    GradientDrawable bg(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(9));return d;}
    StateListDrawable buttonBg(){StateListDrawable d=new StateListDrawable();d.addState(new int[]{android.R.attr.state_focused},bg(ACC));d.addState(new int[]{android.R.attr.state_pressed},bg(ACC));d.addState(new int[]{},bg(PANEL));return d;}
    Button button(String s,Runnable action){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(14);b.setTextColor(new android.content.res.ColorStateList(new int[][]{new int[]{android.R.attr.state_focused},new int[]{}},new int[]{BG,WHITE}));b.setBackground(buttonBg());b.setPadding(dp(12),dp(5),dp(12),dp(5));b.setMinHeight(dp(46));b.setFocusable(true);b.setOnClickListener(v->action.run());LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,dp(48));p.setMargins(dp(3),dp(3),dp(3),dp(3));b.setLayoutParams(p);return b;}
    LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    void build(){
        root=col();root.setBackgroundColor(BG);root.setPadding(dp(12),dp(12),dp(12),dp(12));setContentView(root);
        if(Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets z=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(dp(12)+z.left,dp(12)+z.top,dp(12)+z.right,dp(12)+z.bottom);return i;});
        header=col();root.addView(header,new LinearLayout.LayoutParams(-1,-2));TextView brand=text("MansyTV",28,ACC);brand.setTypeface(null,Typeface.BOLD);header.addView(brand);TextView sub=text("LIVE TV  /  YOUR CHANNELS",12,MUTED);header.addView(sub);
        HorizontalScrollView scroll=new HorizontalScrollView(this);scroll.setHorizontalScrollBarEnabled(false);LinearLayout toolbar=row();scroll.addView(toolbar);header.addView(scroll);
        toolbar.addView(button("Sign in",this::xtreamDialog));toolbar.addView(button("Playlists",this::addMenu));toolbar.addView(button("Groups",this::chooseGroup));toolbar.addView(button("Favourites",()->{favOnly=!favOnly;refresh();}));toolbar.addView(button("Search",this::search));toolbar.addView(button("Guide",this::guideDialog));toolbar.addView(button("Refresh",()->{if(hasSource())reloadSource();else xtreamDialog();}));
        body=new LinearLayout(this);root.addView(body,new LinearLayout.LayoutParams(-1,0,1));side=col();watch=col();
        status=text("Add an M3U playlist or Xtream account to start.",13,MUTED);status.setPadding(dp(8),dp(6),dp(8),dp(6));side.addView(status);
        list=new ListView(this);list.setDivider(null);list.setItemsCanFocus(false);list.setChoiceMode(ListView.CHOICE_MODE_SINGLE);list.setSelector(bg(ACC));side.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        adapter=new ArrayAdapter<Playlist.Channel>(this,android.R.layout.simple_list_item_2,android.R.id.text1,visible){@Override public View getView(int pos,View convert,android.view.ViewGroup parent){LinearLayout l=col();l.setPadding(dp(12),dp(10),dp(12),dp(10));Playlist.Channel c=getItem(pos);TextView n=text((favourites.contains(c.key())?"★  ":"")+c.name,17,WHITE);n.setSingleLine(true);n.setEllipsize(android.text.TextUtils.TruncateAt.END);n.setTypeface(null,Typeface.BOLD);l.addView(n);TextView e=text(c.group+"  ·  "+guide.summary(c.id),12,MUTED);e.setMaxLines(2);l.addView(e);l.setBackground(bg(c==current?0xff234c50:PANEL));return l;}};
        list.setAdapter(adapter);list.setOnItemClickListener((p,v,i,id)->play(visible.get(i)));list.setOnItemLongClickListener((p,v,i,id)->{toggleFav(visible.get(i));return true;});
        title=text("Ready to watch",23,WHITE);title.setTypeface(null,Typeface.BOLD);watch.addView(title);now=text("Select a channel to begin.",14,MUTED);watch.addView(now);
        video=new PlayerView(this);video.setUseController(true);video.setControllerShowTimeoutMs(3000);video.setKeepScreenOn(true);watch.addView(video,new LinearLayout.LayoutParams(-1,0,1));
        HorizontalScrollView playerScroll=new HorizontalScrollView(this);playerScroll.setHorizontalScrollBarEnabled(false);LinearLayout controls=row();playerScroll.addView(controls);watch.addView(playerScroll);controls.addView(button("Previous",()->step(-1)));controls.addView(button("Next",()->step(1)));favButton=button("☆ Favourite",()->{if(current!=null)toggleFav(current);});controls.addView(favButton);controls.addView(button("Fullscreen",()->setFull(!full)));controls.addView(button("Retry",()->{if(current!=null)play(current);}));
        layout();refresh();
    }
    void layout(){body.removeAllViews();boolean landscape=getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE;body.setOrientation(landscape?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);if(landscape){body.addView(side,new LinearLayout.LayoutParams(0,-1,0.40f));body.addView(watch,new LinearLayout.LayoutParams(0,-1,0.60f));}else{body.addView(watch,new LinearLayout.LayoutParams(-1,0,0.50f));body.addView(side,new LinearLayout.LayoutParams(-1,0,0.50f));}side.setVisibility(full?View.GONE:View.VISIBLE);header.setVisibility(full?View.GONE:View.VISIBLE);}
    @Override public void onConfigurationChanged(Configuration c){super.onConfigurationChanged(c);layout();}
    void setFull(boolean f){full=f;header.setVisibility(f?View.GONE:View.VISIBLE);side.setVisibility(f?View.GONE:View.VISIBLE);title.setVisibility(f?View.GONE:View.VISIBLE);now.setVisibility(f?View.GONE:View.VISIBLE);if(f)video.requestFocus();else list.requestFocus();}
    @Override public void onBackPressed(){if(full)setFull(false);else if(favOnly||!query.isEmpty()||!group.equals("All channels")){favOnly=false;query="";group="All channels";refresh();}else super.onBackPressed();}
    void refresh(){visible.clear();for(Playlist.Channel c:channels){if(favOnly&&!favourites.contains(c.key()))continue;if(!group.equals("All channels")&&!group.equals(c.group))continue;if(!query.isEmpty()&&!c.name.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))continue;visible.add(c);}adapter.notifyDataSetChanged();if(loaded)status.setText((favOnly?"★ Favourites":group)+"  ·  "+visible.size()+" channels"+(query.isEmpty()?"":"  ·  Search: "+query));if(current!=null){now.setText(guide.summary(current.id));favButton.setText(favourites.contains(current.key())?"★ Favourite":"☆ Favourite");}}
    void toggleFav(Playlist.Channel c){if(!favourites.remove(c.key()))favourites.add(c.key());prefs.edit().putStringSet("favourites",new HashSet<>(favourites)).apply();refresh();}
    void step(int d){if(visible.isEmpty())return;int i=visible.indexOf(current);i=i<0?0:(i+d+visible.size())%visible.size();play(visible.get(i));list.setSelection(i);}
    void chooseGroup(){TreeSet<String> set=new TreeSet<>(String.CASE_INSENSITIVE_ORDER);for(Playlist.Channel c:channels)set.add(c.group);ArrayList<String>a=new ArrayList<>();a.add("All channels");a.addAll(set);new AlertDialog.Builder(this).setTitle("Channel groups").setItems(a.toArray(new String[0]),(d,i)->{group=a.get(i);favOnly=false;refresh();}).show();}
    EditText field(String hint,String value,boolean password){EditText e=new EditText(this);e.setSingleLine(true);e.setHint(hint);e.setText(value);e.setInputType(password?InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD:InputType.TYPE_CLASS_TEXT);return e;}
    LinearLayout dialogBox(){LinearLayout b=col();b.setPadding(dp(22),dp(10),dp(22),dp(10));return b;}
    void search(){EditText e=field("Channel name",query,false);new AlertDialog.Builder(this).setTitle("Find a channel").setView(e).setPositiveButton("Search",(d,i)->{query=e.getText().toString().trim();refresh();}).setNeutralButton("Clear",(d,i)->{query="";refresh();}).setNegativeButton("Cancel",null).show();}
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
                String groups=readJson(account.api("get_live_categories"));
                String streams=readJson(account.api("get_live_streams"));
                Playlist p=account.live(new org.json.JSONArray(groups),new org.json.JSONArray(streams),info);
                if(p.channels.isEmpty())throw new IOException("No live channels returned");
                runOnUiThread(()->{
                    if(job!=generation||isFinishing())return;
                    prefs.edit().putString("account_server",account.base).putString("account_user",username).putString("account_pass",password).remove("source").apply();
                    if(replace)new File(getFilesDir(),"playlist.m3u").delete();
                    applyPlaylist(p,replace,"");
                });
            }catch(Xtream.LoginException e){fail(job,"Provider rejected the login or account is inactive.");}
            catch(Exception e){fail(job,"Account API unavailable or no live channels. Check provider address or try M3U.");}
        });
    }
    String readJson(String url)throws Exception{
        try(InputStream in=capped(net(url),64L*1024*1024);Reader r=new InputStreamReader(in,StandardCharsets.UTF_8)){
            StringBuilder b=new StringBuilder();char[] chunk=new char[8192];int n;
            while((n=r.read(chunk))!=-1)b.append(chunk,0,n);
            return b.toString();
        }
    }
    void guideDialog(){EditText e=field("XMLTV URL (XML or GZIP)",prefs.getString("epg",""),false);new AlertDialog.Builder(this).setTitle("Programme guide (EPG)").setView(e).setPositiveButton("Load guide",(d,i)->loadGuide(e.getText().toString().trim())).setNeutralButton("Refresh",(d,i)->loadGuide(prefs.getString("epg",""))).setNegativeButton("Cancel",null).show();}
    void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
    void clear(){generation++;epgGeneration++;release();current=null;channels.clear();guide=new Guide();android.content.SharedPreferences.Editor editor=prefs.edit().remove("source").remove("epg");clearAccount(editor);editor.apply();new File(getFilesDir(),"playlist.m3u").delete();loaded=false;refresh();status.setText("Add a playlist to start.");title.setText("Ready to watch");now.setText("Select a channel to begin.");}
    static InputStream net(String url) throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();c.setConnectTimeout(12000);c.setReadTimeout(25000);c.setInstanceFollowRedirects(true);c.setRequestProperty("User-Agent","MansyTV/0.1");InputStream in;try{in=c.getInputStream();}catch(Exception e){c.disconnect();throw e;}return new FilterInputStream(in){@Override public void close()throws IOException{try{super.close();}finally{c.disconnect();}}};}
    static InputStream capped(InputStream in,long limit){return new FilterInputStream(in){long n=0;void count(int k)throws IOException{if(k>0&&(n+=k)>limit)throw new IOException("File too large");}@Override public int read()throws IOException{int r=super.read();if(r>=0)count(1);return r;}@Override public int read(byte[] b,int off,int len)throws IOException{int k=super.read(b,off,len);count(k);return k;}};}
    static InputStream unzip(InputStream in)throws IOException{PushbackInputStream p=new PushbackInputStream(in,2);byte[] b=new byte[2];int n=p.read(b);if(n>0)p.unread(b,0,n);return n==2&&(b[0]&255)==31&&(b[1]&255)==139?new GZIPInputStream(p):p;}
    void load(String url,boolean replace){load(url,replace,"");}
    void load(String url,boolean replace,String fallbackEpg){if(Playlist.httpUrl(url,"").isEmpty()){toast("Enter a valid HTTP or HTTPS URL.");return;}int job=++generation;status.setText("Importing playlist…");worker.execute(()->{try(InputStream in=capped(net(url),64L*1024*1024);Reader r=new InputStreamReader(in,StandardCharsets.UTF_8)){Playlist p=Playlist.parse(r,url);if(p.channels.isEmpty())throw new IOException();runOnUiThread(()->{if(job!=generation||isFinishing())return;android.content.SharedPreferences.Editor editor=prefs.edit().putString("source",url);clearAccount(editor);editor.apply();if(replace)new File(getFilesDir(),"playlist.m3u").delete();applyPlaylist(p,replace,fallbackEpg);});}catch(Exception e){fail(job,"Playlist could not be loaded. Check your provider or URL.");}});}
    void fail(int job,String msg){runOnUiThread(()->{if(job==generation&&!isFinishing()){status.setText(msg);toast(msg);}});}
    void loadFile(boolean replace){int job=++generation;status.setText("Loading local playlist…");worker.execute(()->{try(Reader r=new InputStreamReader(capped(new FileInputStream(new File(getFilesDir(),"playlist.m3u")),64L*1024*1024),StandardCharsets.UTF_8)){Playlist p=Playlist.parse(r,"");if(p.channels.isEmpty())throw new IOException();runOnUiThread(()->{if(job==generation&&!isFinishing())applyPlaylist(p,replace,"");});}catch(Exception e){fail(job,"Local playlist is invalid.");}});}
    @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(req!=OPEN||result!=RESULT_OK||data==null||data.getData()==null)return;Uri uri=data.getData();int job=++generation;status.setText("Importing file…");worker.execute(()->{File tmp=new File(getFilesDir(),"import-"+job+".m3u");try{try(InputStream in=capped(getContentResolver().openInputStream(uri),64L*1024*1024);OutputStream out=new FileOutputStream(tmp)){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}Playlist p;try(Reader r=new InputStreamReader(new FileInputStream(tmp),StandardCharsets.UTF_8)){p=Playlist.parse(r,"");}if(p.channels.isEmpty())throw new IOException();runOnUiThread(()->{if(job!=generation||isFinishing()){tmp.delete();return;}if(!tmp.renameTo(new File(getFilesDir(),"playlist.m3u"))){tmp.delete();toast("Could not save playlist.");return;}android.content.SharedPreferences.Editor editor=prefs.edit().remove("source");clearAccount(editor);editor.apply();applyPlaylist(p,true,"");});}catch(Exception e){tmp.delete();fail(job,"Could not import M3U file.");}});}
    void applyPlaylist(Playlist p,boolean replace,String fallback){release();current=null;title.setText("Ready to watch");now.setText("Select a channel to begin.");channels.clear();channels.addAll(p.channels);loaded=true;group="All channels";query="";favOnly=false;if(replace){guide=new Guide();epgGeneration++;prefs.edit().remove("epg").apply();}refresh();String epg=p.guideUrl.isEmpty()?fallback:p.guideUrl;if(epg.isEmpty())epg=prefs.getString("epg","");if(!epg.isEmpty())loadGuide(epg);list.requestFocus();}
    void loadGuide(String url){if(Playlist.httpUrl(url,"").isEmpty()){toast("Enter a valid XMLTV URL.");return;}int job=++epgGeneration;toast("Loading programme guide…");worker.execute(()->{try(InputStream in=capped(unzip(net(url)),128L*1024*1024)){Guide g=Guide.parse(in);runOnUiThread(()->{if(job!=epgGeneration||isFinishing())return;guide=g;prefs.edit().putString("epg",url).apply();refresh();toast("Guide loaded: "+g.byChannel.size()+" channel IDs");});}catch(Exception e){runOnUiThread(()->{if(job==epgGeneration&&!isFinishing())toast("Unable to load programme guide.");});}});}
    void play(Playlist.Channel c){current=c;title.setText(c.name);refresh();if(player==null){player=new ExoPlayer.Builder(this).build();video.setPlayer(player);player.addListener(new Player.Listener(){@Override public void onPlayerError(PlaybackException e){now.setText("Playback failed — try Retry or another channel.");}});}MediaItem.Builder item=new MediaItem.Builder().setUri(c.url);String path=Uri.parse(c.url).getPath();if(path!=null&&path.toLowerCase(Locale.ROOT).endsWith(".m3u8"))item.setMimeType(MimeTypes.APPLICATION_M3U8);player.setMediaItem(item.build());player.prepare();player.play();}
    void release(){if(player!=null){video.setPlayer(null);player.release();player=null;}}
    @Override protected void onStart(){super.onStart();if(current!=null&&player==null)play(current);}
    @Override protected void onStop(){release();super.onStop();}
    @Override protected void onDestroy(){generation++;epgGeneration++;worker.shutdownNow();release();super.onDestroy();}
}
