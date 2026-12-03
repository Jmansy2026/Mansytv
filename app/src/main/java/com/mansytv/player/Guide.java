package com.mansytv.player;
import android.util.Xml;
import org.xmlpull.v1.XmlPullParser;
import java.io.*;
import java.text.*;
import java.util.*;

final class Guide {
    static final class Programme {
        final long start,end; final String title,description;
        Programme(long start,long end,String title,String description){this.start=start;this.end=end;this.title=title;this.description=description;}
    }
    final Map<String,List<Programme>> byChannel=new HashMap<>();
    static long time(String s){if(s==null)return -1; try{String v=s.trim(); if(v.length()==14)v+=" +0000"; SimpleDateFormat f=new SimpleDateFormat("yyyyMMddHHmmss Z",Locale.US); f.setLenient(false); Date d=f.parse(v);return d==null?-1:d.getTime();}catch(Exception e){return -1;}}
    static Guide parse(InputStream in) throws Exception {
        Guide g=new Guide(); XmlPullParser x=Xml.newPullParser(); x.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL,false);x.setInput(in,null);
        String id=null,title="",description=""; long start=-1,end=-1; long now=System.currentTimeMillis();
        for(int event=x.getEventType();event!=XmlPullParser.END_DOCUMENT;event=x.next()){
            if(event==XmlPullParser.START_TAG){String tag=x.getName();if(tag.equals("programme")){id=x.getAttributeValue(null,"channel");start=time(x.getAttributeValue(null,"start"));end=time(x.getAttributeValue(null,"stop"));title="";description="";}else if(id!=null&&tag.equals("desc")){String t=x.nextText();if(description.isEmpty())description=t;}else if(id!=null&&tag.equals("title")){String t=x.nextText();if(title.isEmpty())title=t;}}
            else if(event==XmlPullParser.END_TAG&&x.getName().equals("programme")){if(id!=null&&start>=0&&end>start&&end>now-172800000L&&start<now+604800000L&&!title.isEmpty())g.byChannel.computeIfAbsent(id,k->new ArrayList<>()).add(new Programme(start,end,title,description));id=null;}
        }
        for(List<Programme> ps:g.byChannel.values())ps.sort(Comparator.comparingLong(p->p.start));return g;
    }
    String summary(String id){List<Programme> ps=byChannel.get(id);if(ps==null)return "No guide data";long now=System.currentTimeMillis();String current="",next="";for(Programme p:ps){if(p.start<=now&&now<p.end)current=p.title;else if(p.start>now){next=p.title;break;}}return "Now: "+(current.isEmpty()?"—":current)+"  •  Next: "+(next.isEmpty()?"—":next);}
}
