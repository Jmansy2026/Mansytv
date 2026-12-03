package com.mansytv.player;

import java.io.*;
import java.net.URI;
import java.util.*;
import java.util.regex.*;

/** M3U reader; independent of Android so it can be tested with javac. */
public final class Playlist {
    public static final class Channel {
        public final String name, group, id, url, kind, mediaId, detail;
        public String artwork="";
        public Channel(String name, String group, String id, String url) {
            this(name,group,id,url,"live","","");
        }
        public Channel(String name,String group,String id,String url,String kind,String mediaId,String detail){
            this.name=name;this.group=group;this.id=id;this.url=url;this.kind=kind;this.mediaId=mediaId;this.detail=detail;
        }
        public String key() { return !kind.equals("live") ? kind+":"+mediaId : (id.isEmpty() ? group+"\n"+name : id+"\n"+name); }
    }
    public final List<Channel> channels = new ArrayList<>();
    public String guideUrl = "";
    private static final Pattern ATTR=Pattern.compile("([\\w-]+)\\s*=\\s*\"([^\"]*)\"");
    private static Map<String,String> attrs(String line) {
        Map<String,String> out=new HashMap<>(); Matcher m=ATTR.matcher(line);
        while(m.find()) out.put(m.group(1).toLowerCase(Locale.ROOT),m.group(2)); return out;
    }
    private static int comma(String line) { boolean q=false; for(int i=0;i<line.length();i++){char c=line.charAt(i); if(c=='"')q=!q; if(c==','&&!q)return i;} return -1; }
    public static String httpUrl(String value, String base) {
        try { URI u=new URI(value.trim()); if(!u.isAbsolute()&&!base.isEmpty())u=new URI(base).resolve(u); String s=u.getScheme(); if(s!=null&&(s.equalsIgnoreCase("http")||s.equalsIgnoreCase("https"))&&u.getHost()!=null)return u.toString(); } catch(Exception ignored){} return "";
    }
    public static Playlist parse(Reader reader, String base) throws IOException {
        Playlist p=new Playlist(); BufferedReader b=new BufferedReader(reader); String line, name="", group="Other", id="", artwork=""; boolean pending=false;
        while((line=b.readLine())!=null){ line=line.replace("\uFEFF", "").trim(); if(line.isEmpty())continue;
            if(line.startsWith("#EXTM3U")){Map<String,String>a=attrs(line); String epg=a.getOrDefault("x-tvg-url",a.getOrDefault("url-tvg","")); if(!epg.isEmpty())p.guideUrl=httpUrl(epg.split(",")[0],base);}
            else if(line.startsWith("#EXTINF:")){int c=comma(line); Map<String,String>a=attrs(c<0?line:line.substring(0,c)); name=c<0?"":line.substring(c+1).trim(); if(name.isEmpty())name=a.getOrDefault("tvg-name","Channel"); group=a.getOrDefault("group-title","Other"); if(group.isEmpty())group="Other"; id=a.getOrDefault("tvg-id",""); artwork=httpUrl(a.getOrDefault("tvg-logo",""),base); pending=true;}
            else if(line.startsWith("#EXTGRP:")&&pending)group=line.substring(8).trim();
            else if(!line.startsWith("#")&&pending){String u=httpUrl(line,base); if(!u.isEmpty()){Channel channel=new Channel(name,group,id,u);channel.artwork=artwork;p.channels.add(channel);} pending=false;}
        }
        return p;
    }
}
