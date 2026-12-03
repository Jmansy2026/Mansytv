package com.mansytv.player;
import android.app.Dialog;
import android.graphics.Typeface;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.text.SimpleDateFormat;

final class GuideScreen {
    interface Tune{void play(Playlist.Channel c);}
    final MainActivity a;final List<Playlist.Channel> original;final List<Playlist.Channel> all=new ArrayList<>();final Tune tune;
    Dialog dialog;LinearLayout grid;TextView heading,meta;Button update;int page=0;long start;final int pageSize=8;
    static final long HALF=30*60*1000L,WINDOW=4*HALF;
    GuideScreen(MainActivity a,List<Playlist.Channel> all,Guide guide,Tune tune){this.a=a;this.original=new ArrayList<>(all);this.all.addAll(all);this.tune=tune;start=System.currentTimeMillis()/HALF*HALF;}
    void show(){
        dialog=new Dialog(a,R.style.AppTheme);LinearLayout root=a.col();root.setBackgroundResource(R.drawable.cinema_background);root.setPadding(a.dp(20),a.dp(12),a.dp(20),a.dp(12));dialog.setContentView(root);
        heading=a.text("TV GUIDE",24,MainActivity.WHITE);heading.setTypeface(null,Typeface.BOLD);LinearLayout top=a.row();root.addView(top);top.addView(heading,new LinearLayout.LayoutParams(0,-2,1));update=a.button("Update TV guide",a::refreshGuide);top.addView(update);meta=a.text("",14,MainActivity.MUTED);root.addView(meta);
        HorizontalScrollView scroll=new HorizontalScrollView(a);LinearLayout bar=a.row();scroll.addView(bar);root.addView(scroll);
        bar.addView(a.button("◀ 2 hours",()->{start-=WINDOW;render();}));bar.addView(a.button("Now",()->{start=System.currentTimeMillis()/HALF*HALF;render();}));bar.addView(a.button("2 hours ▶",()->{start+=WINDOW;render();}));bar.addView(a.button("Prev channels",()->{page=Math.max(0,page-1);render();fetchPage();}));bar.addView(a.button("Next channels",()->{page=Math.min(Math.max(0,(all.size()-1)/pageSize),page+1);render();fetchPage();}));bar.addView(a.button("Previous day",()->{start-=24*60*60*1000L;render();}));bar.addView(a.button("Next day",()->{start+=24*60*60*1000L;render();}));bar.addView(a.button("Find programme",this::findProgramme));bar.addView(a.button("Close",()->dialog.dismiss()));
        ScrollView vertical=new ScrollView(a);HorizontalScrollView horizontal=new HorizontalScrollView(a);grid=a.col();horizontal.addView(grid);vertical.addView(horizontal);root.addView(vertical,new LinearLayout.LayoutParams(-1,0,1));
        dialog.show();if(dialog.getWindow()!=null)dialog.getWindow().setLayout(-1,-1);dialog.setOnDismissListener(d->{if(a.openGuide==this)a.openGuide=null;});render();fetchPage();
    }
    boolean isShowing(){return dialog!=null&&dialog.isShowing();}
    void onGuideChanged(){if(isShowing())render();}
    void fetchPage(){int from=page*pageSize;if(from<all.size())a.fetchChannelGuide(all.subList(from,Math.min(all.size(),from+pageSize)));}
    void findProgramme(){
        EditText field=a.field("Programme title or channel","",false);
        new android.app.AlertDialog.Builder(a).setTitle("Search TV guide").setView(field).setPositiveButton("Search",(d,i)->{
            all.clear();long now=System.currentTimeMillis();String q=field.getText().toString();
            for(Playlist.Channel c:original)if(a.guide.matches(c,q,now))all.add(c);
            page=0;render();
        }).setNeutralButton("Clear",(d,i)->{all.clear();all.addAll(original);page=0;render();}).setNegativeButton("Cancel",null).show();
    }
    String time(long t){return new SimpleDateFormat("HH:mm",Locale.getDefault()).format(new Date(t));}
    TextView cell(String label,int width,int height,int color){TextView t=a.text(label,15,MainActivity.WHITE);t.setPadding(a.dp(6),a.dp(5),a.dp(4),a.dp(4));t.setGravity(Gravity.CENTER_VERTICAL);t.setMaxLines(2);t.setEllipsize(android.text.TextUtils.TruncateAt.END);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(Math.max(1,width),a.dp(height));p.setMargins(1,1,1,1);t.setLayoutParams(p);t.setBackground(a.bg(color));return t;}
    void clickable(TextView v,Runnable click){v.setFocusable(true);v.setClickable(true);v.setOnClickListener(w->click.run());android.graphics.drawable.Drawable original=v.getBackground();v.setOnFocusChangeListener((w,f)->{if(f){android.graphics.drawable.GradientDrawable focus=a.bg(0xff37665f);focus.setStroke(a.dp(2),MainActivity.ACC);w.setBackground(focus);}else w.setBackground(original);});}
    void render(){
        meta.setText(a.guideMessage+(a.guideUpdated>0?"  •  Last updated "+time(a.guideUpdated):""));update.setText(a.guideLoading?"Updating…":"Update TV guide");grid.removeAllViews();if(all.isEmpty()){heading.setText("TV GUIDE  •  No matching channels or programmes");return;}int from=page*pageSize,to=Math.min(all.size(),from+pageSize);heading.setText("TV GUIDE  •  "+new SimpleDateFormat("EEE dd MMM",Locale.getDefault()).format(new Date(start))+"  "+time(start)+"–"+time(start+WINDOW)+"  •  "+(from+1)+"–"+to+" / "+all.size());
        int nameWidth=a.dp(180),slot=Math.max(a.dp(110),(a.getResources().getDisplayMetrics().widthPixels-a.dp(65)-nameWidth)/4),total=4*slot;
        LinearLayout header=a.row();header.addView(cell("CHANNEL",nameWidth,36,0xff234c50));for(int i=0;i<4;i++)header.addView(cell(time(start+i*HALF),slot,36,0xff234c50));grid.addView(header);
        for(int i=from;i<to;i++){
            Playlist.Channel c=all.get(i);LinearLayout row=a.row();TextView label=cell(c.name,nameWidth,59,MainActivity.PANEL);clickable(label,()->{dialog.dismiss();tune.play(c);});row.addView(label);
            FrameLayout timeline=new FrameLayout(a);timeline.setBackgroundColor(0xff101d2a);row.addView(timeline,new LinearLayout.LayoutParams(total+8,a.dp(61)));
            List<Guide.Programme> ps=a.guide.programmes(c);boolean found=false;long now=System.currentTimeMillis(),until=start+WINDOW;
            if(ps!=null)for(Guide.Programme p:ps){if(p.end<=start||p.start>=until)continue;long s=Math.max(p.start,start),e=Math.min(p.end,until);int left=(int)((s-start)*total/WINDOW),right=(int)((e-start)*total/WINDOW);
                TextView t=a.text(time(p.start)+"  "+p.title,14,MainActivity.WHITE);t.setMaxLines(2);t.setEllipsize(android.text.TextUtils.TruncateAt.END);t.setPadding(a.dp(5),a.dp(5),a.dp(3),0);t.setGravity(Gravity.CENTER_VERTICAL);t.setBackground(a.bg(p.start<=now&&now<p.end?0xff245b54:MainActivity.PANEL));FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(Math.max(1,right-left-2),a.dp(57));lp.leftMargin=left;lp.topMargin=2;timeline.addView(t,lp);
                clickable(t,()->new android.app.AlertDialog.Builder(a).setTitle(p.title).setMessage(c.name+"\n"+time(p.start)+" – "+time(p.end)+(p.description.isEmpty()?"":"\n\n"+p.description)).setPositiveButton("Watch channel",(d,w)->{dialog.dismiss();tune.play(c);}).setNegativeButton("Back",null).show());found=true;
            }
            if(!found){TextView empty=a.text(a.guideLoading?"Updating programme data…":"No listings for this time",14,MainActivity.MUTED);empty.setGravity(Gravity.CENTER_VERTICAL);empty.setPadding(a.dp(8),0,0,0);timeline.addView(empty,new FrameLayout.LayoutParams(-1,-1));}
            if(now>=start&&now<until){View marker=new View(a);marker.setBackgroundColor(MainActivity.ACC);FrameLayout.LayoutParams mp=new FrameLayout.LayoutParams(a.dp(2),-1);mp.leftMargin=(int)((now-start)*total/WINDOW);timeline.addView(marker,mp);}
            grid.addView(row);
        }
    }
}
