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
    final Map<String,List<Programme>> perStream=new HashMap<>();
    final Map<String,String> displayNames=new HashMap<>();
    final Set<String> ambiguousNames=new HashSet<>();
    static String normalized(String s){return s.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+"," ");}
    void registerName(String name,String id){String key=normalized(name);if(key.isEmpty()||id==null||id.isEmpty()||ambiguousNames.contains(key))return;String old=displayNames.putIfAbsent(key,id);if(old!=null&&!old.equals(id)){displayNames.remove(key);ambiguousNames.add(key);}}
    List<Programme> programmes(Playlist.Channel c){List<Programme> direct=perStream.get(c.mediaId);if(direct!=null&&!direct.isEmpty())return direct;List<Programme> exact=byChannel.get(c.id);if(exact!=null&&!exact.isEmpty())return exact;String match=displayNames.get(normalized(c.name));if(match==null)match=displayNames.get(normalized(c.id));return match==null?Collections.emptyList():byChannel.getOrDefault(match,Collections.emptyList());}
    boolean matches(Playlist.Channel c,String query,long now){String needle=normalized(query);if(needle.isEmpty())return true;if(normalized(c.name).contains(needle))return true;for(Programme p:programmes(c))if(p.end>now&&normalized(p.title).contains(needle))return true;return false;}
    String summary(Playlist.Channel c){return summaryOf(programmes(c),System.currentTimeMillis());}
    int progress(Playlist.Channel c,long now){for(Programme p:programmes(c))if(p.start<=now&&now<p.end)return (int)((now-p.start)*100/(p.end-p.start));return -1;}
    static long time(String s){if(s==null)return -1; try{String v=s.trim(); if(v.length()==14)v+=" +0000";else if(v.matches("[0-9]{14}[+-][0-9]{4}"))v=v.substring(0,14)+" "+v.substring(14); SimpleDateFormat f=new SimpleDateFormat("yyyyMMddHHmmss Z",Locale.US); f.setLenient(false); Date d=f.parse(v);return d==null?-1:d.getTime();}catch(Exception e){return -1;}}
    static Guide parse(InputStream in) throws Exception {
        Guide g=new Guide(); XmlPullParser x=Xml.newPullParser(); x.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL,false);x.setInput(in,null);
        String id=null,channelId=null,title="",description=""; long start=-1,end=-1; long now=System.currentTimeMillis();
        for(int event=x.getEventType();event!=XmlPullParser.END_DOCUMENT;event=x.next()){
            if(event==XmlPullParser.START_TAG){String tag=x.getName();if(tag.equals("channel")){channelId=x.getAttributeValue(null,"id");}else if(tag.equals("display-name")&&channelId!=null){g.registerName(x.nextText(),channelId);}else if(tag.equals("programme")){id=x.getAttributeValue(null,"channel");start=time(x.getAttributeValue(null,"start"));end=time(x.getAttributeValue(null,"stop"));title="";description="";}else if(id!=null&&tag.equals("desc")){String t=x.nextText();if(description.isEmpty())description=t;}else if(id!=null&&tag.equals("title")){String t=x.nextText();if(title.isEmpty())title=t;}}
            else if(event==XmlPullParser.END_TAG&&x.getName().equals("channel")){channelId=null;}else if(event==XmlPullParser.END_TAG&&x.getName().equals("programme")){if(id!=null&&start>=0&&end>start&&end>now-172800000L&&start<now+604800000L&&!title.isEmpty())g.byChannel.computeIfAbsent(id,k->new ArrayList<>()).add(new Programme(start,end,title,description));id=null;}
        }
        for(List<Programme> ps:g.byChannel.values())ps.sort(Comparator.comparingLong(p->p.start));return g;
    }
    String summary(String id){return summaryOf(byChannel.get(id),System.currentTimeMillis());}
    String summaryOf(List<Programme> ps,long now){if(ps==null||ps.isEmpty())return "No guide data";String current="",next="";for(Programme p:ps){if(p.start<=now&&now<p.end)current=p.title;else if(p.start>now){next=p.title;break;}}return "Now: "+(current.isEmpty()?"—":current)+"  •  Next: "+(next.isEmpty()?"—":next);}
}
