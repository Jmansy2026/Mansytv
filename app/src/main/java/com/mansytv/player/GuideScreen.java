package com.mansytv.player;
import android.app.Dialog;
import android.graphics.Typeface;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.text.SimpleDateFormat;

final class GuideScreen {
    interface Tune{void play(Playlist.Channel c);}
    final MainActivity a;final List<Playlist.Channel> original;final List<Playlist.Channel> all=new ArrayList<>();final Guide guide;final Tune tune;
    Dialog dialog;LinearLayout grid;TextView heading;int page=0;long start;final int pageSize=20;
    static final long HALF=30*60*1000L,WINDOW=4*HALF;
    GuideScreen(MainActivity a,List<Playlist.Channel> all,Guide guide,Tune tune){this.a=a;this.original=new ArrayList<>(all);this.all.addAll(all);this.guide=guide;this.tune=tune;start=System.currentTimeMillis()/HALF*HALF;}
    void show(){
        dialog=new Dialog(a,android.R.style.Theme_Material_NoActionBar);LinearLayout root=a.col();root.setBackgroundColor(MainActivity.BG);root.setPadding(a.dp(10),a.dp(10),a.dp(10),a.dp(10));dialog.setContentView(root);
        heading=a.text("TV GUIDE",22,MainActivity.ACC);heading.setTypeface(null,Typeface.BOLD);root.addView(heading);
        HorizontalScrollView scroll=new HorizontalScrollView(a);LinearLayout bar=a.row();scroll.addView(bar);root.addView(scroll);
        bar.addView(a.button("◀ 2 hours",()->{start-=WINDOW;render();}));bar.addView(a.button("Now",()->{start=System.currentTimeMillis()/HALF*HALF;render();}));bar.addView(a.button("2 hours ▶",()->{start+=WINDOW;render();}));bar.addView(a.button("Prev channels",()->{page=Math.max(0,page-1);render();}));bar.addView(a.button("Next channels",()->{page=Math.min(Math.max(0,(all.size()-1)/pageSize),page+1);render();}));bar.addView(a.button("Previous day",()->{start-=24*60*60*1000L;render();}));bar.addView(a.button("Next day",()->{start+=24*60*60*1000L;render();}));bar.addView(a.button("Find programme",this::findProgramme));bar.addView(a.button("Close",()->dialog.dismiss()));
        ScrollView vertical=new ScrollView(a);HorizontalScrollView horizontal=new HorizontalScrollView(a);grid=a.col();horizontal.addView(grid);vertical.addView(horizontal);root.addView(vertical,new LinearLayout.LayoutParams(-1,0,1));
        dialog.show();if(dialog.getWindow()!=null)dialog.getWindow().setLayout(-1,-1);render();
    }
    void findProgramme(){
        EditText field=a.field("Programme title or channel","",false);
        new android.app.AlertDialog.Builder(a).setTitle("Search TV guide").setView(field).setPositiveButton("Search",(d,i)->{
            all.clear();long now=System.currentTimeMillis();String q=field.getText().toString();
            for(Playlist.Channel c:original)if(guide.matches(c,q,now))all.add(c);
            page=0;render();
        }).setNeutralButton("Clear",(d,i)->{all.clear();all.addAll(original);page=0;render();}).setNegativeButton("Cancel",null).show();
    }
    String time(long t){return new SimpleDateFormat("HH:mm",Locale.getDefault()).format(new Date(t));}
    TextView cell(String label,int width,int height,int color){TextView t=a.text(label,13,MainActivity.WHITE);t.setPadding(a.dp(6),a.dp(5),a.dp(4),a.dp(4));t.setGravity(Gravity.CENTER_VERTICAL);t.setMaxLines(2);t.setEllipsize(android.text.TextUtils.TruncateAt.END);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(Math.max(1,width),a.dp(height));p.setMargins(1,1,1,1);t.setLayoutParams(p);t.setBackground(a.bg(color));return t;}
    void clickable(TextView v,Runnable click){v.setFocusable(true);v.setClickable(true);v.setOnClickListener(w->click.run());android.graphics.drawable.Drawable original=v.getBackground();v.setOnFocusChangeListener((w,f)->{if(f){android.graphics.drawable.GradientDrawable focus=a.bg(0xff37665f);focus.setStroke(a.dp(2),MainActivity.ACC);w.setBackground(focus);}else w.setBackground(original);});}
    void render(){
        grid.removeAllViews();if(all.isEmpty()){heading.setText("TV GUIDE  •  No matching channels or programmes");return;}int from=page*pageSize,to=Math.min(all.size(),from+pageSize);heading.setText("TV GUIDE  •  "+new SimpleDateFormat("EEE dd MMM",Locale.getDefault()).format(new Date(start))+"  "+time(start)+"–"+time(start+WINDOW)+"  •  "+(from+1)+"–"+to+" / "+all.size());
        int nameWidth=a.dp(176),slot=a.dp(138),total=4*slot;
        LinearLayout header=a.row();header.addView(cell("CHANNEL",nameWidth,36,0xff234c50));for(int i=0;i<4;i++)header.addView(cell(time(start+i*HALF),slot,36,0xff234c50));grid.addView(header);
        for(int i=from;i<to;i++){
            Playlist.Channel c=all.get(i);LinearLayout row=a.row();TextView label=cell(c.name,nameWidth,59,MainActivity.PANEL);clickable(label,()->{dialog.dismiss();tune.play(c);});row.addView(label);
            FrameLayout timeline=new FrameLayout(a);timeline.setBackgroundColor(0xff101d2a);row.addView(timeline,new LinearLayout.LayoutParams(total+8,a.dp(61)));
            List<Guide.Programme> ps=guide.programmes(c);boolean found=false;long now=System.currentTimeMillis(),until=start+WINDOW;
            if(ps!=null)for(Guide.Programme p:ps){if(p.end<=start||p.start>=until)continue;long s=Math.max(p.start,start),e=Math.min(p.end,until);int left=(int)((s-start)*total/WINDOW),right=(int)((e-start)*total/WINDOW);
                TextView t=a.text(time(p.start)+"  "+p.title,12,MainActivity.WHITE);t.setMaxLines(2);t.setEllipsize(android.text.TextUtils.TruncateAt.END);t.setPadding(a.dp(5),a.dp(5),a.dp(3),0);t.setGravity(Gravity.CENTER_VERTICAL);t.setBackground(a.bg(p.start<=now&&now<p.end?0xff234c50:MainActivity.PANEL));FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(Math.max(1,right-left-2),a.dp(57));lp.leftMargin=left;lp.topMargin=2;timeline.addView(t,lp);
                clickable(t,()->new android.app.AlertDialog.Builder(a).setTitle(p.title).setMessage(c.name+"\n"+time(p.start)+" – "+time(p.end)+(p.description.isEmpty()?"":"\n\n"+p.description)).setPositiveButton("Watch channel",(d,w)->{dialog.dismiss();tune.play(c);}).setNegativeButton("Back",null).show());found=true;
            }
            if(!found){TextView empty=a.text("No programme data",13,MainActivity.MUTED);empty.setGravity(Gravity.CENTER_VERTICAL);empty.setPadding(a.dp(8),0,0,0);timeline.addView(empty,new FrameLayout.LayoutParams(-1,-1));}
            if(now>=start&&now<until){View marker=new View(a);marker.setBackgroundColor(MainActivity.ACC);FrameLayout.LayoutParams mp=new FrameLayout.LayoutParams(a.dp(2),-1);mp.leftMargin=(int)((now-start)*total/WINDOW);timeline.addView(marker,mp);}
            grid.addView(row);
        }
    }
}
