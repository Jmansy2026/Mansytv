package com.mansytv.player;
import org.json.*;
import java.util.*;

final class MediaCatalog {
    static Map<String,String> groups(JSONArray cats){
        Map<String,String> out=new LinkedHashMap<>();
        for(int i=0;i<cats.length();i++){JSONObject c=cats.optJSONObject(i);if(c!=null)out.put(value(c,"category_id",value(c,"id","")),value(c,"category_name",value(c,"name","Other")));}
        return out;
    }
    static String value(JSONObject o,String key,String fallback){String v=o.isNull(key)?"":o.optString(key,"");return v.isEmpty()?fallback:v;}
    static String extension(JSONObject s){String ext=value(s,"container_extension","mp4").toLowerCase(Locale.ROOT);return ext.matches("[a-z0-9]{1,8}")?ext:"mp4";}
    static String path(Xtream x,String type,String id,String ext){return x.base+"/"+type+"/"+Xtream.enc(x.user)+"/"+Xtream.enc(x.pass)+"/"+id+"."+ext;}
    static List<Playlist.Channel> catalog(Xtream x,String kind,JSONArray cats,JSONArray items){
        return catalog(x,kind,cats,items,"");
    }
    static List<Playlist.Channel> catalog(Xtream x,String kind,JSONArray cats,JSONArray items,String categoryFallback){
        Map<String,String> g=groups(cats);List<Playlist.Channel> out=new ArrayList<>();
        boolean series=kind.equals("series");
        for(int i=0;i<items.length();i++){
            JSONObject s=items.optJSONObject(i);if(s==null)continue;
            String id=value(s,series?"series_id":"stream_id",value(s,"id",""));
            if(!id.matches("[0-9]+"))continue;
            String name=value(s,"name",value(s,"title","Title "+id));String category=value(s,"category_id",categoryFallback);if(category.equals("0")&&!categoryFallback.isEmpty())category=categoryFallback;
            String group=g.getOrDefault(category,value(s,"category_name","Other"));
            String detail=value(s,"plot",value(s,"genre",value(s,"rating","")));
            Playlist.Channel c=new Playlist.Channel(name,group,"",series?"":path(x,"movie",id,extension(s)),kind,id,detail);c.artwork=Playlist.httpUrl(value(s,series?"cover":"stream_icon",""),"");out.add(c);
        }
        return out;
    }
    static List<Playlist.Channel> episodes(Xtream x,JSONObject info){
        List<Playlist.Channel> out=new ArrayList<>();
        JSONObject seasons=info.optJSONObject("episodes");
        if(seasons!=null){Iterator<String> keys=seasons.keys();while(keys.hasNext()){String k=keys.next();addSeason(x,out,k,seasons.optJSONArray(k));}}
        else {
            JSONArray arr=info.optJSONArray("episodes");
            if(arr!=null)for(int i=0;i<arr.length();i++){JSONArray group=arr.optJSONArray(i);if(group!=null)addSeason(x,out,String.valueOf(i+1),group);else{JSONObject episode=arr.optJSONObject(i);if(episode!=null)addEpisode(x,out,value(episode,"season","1"),episode);}}
        }
        out.sort((a,b)->{int cmp=Integer.compare(number(a.group.replace("Season ","")),number(b.group.replace("Season ","")));if(cmp!=0)return cmp;return Integer.compare(number(a.name.split(" · ",2)[0].replace("E","")),number(b.name.split(" · ",2)[0].replace("E","")));});
        return out;
    }
    static int number(String s){try{return Integer.parseInt(s);}catch(Exception e){return Integer.MAX_VALUE;}}
    static void addSeason(Xtream x,List<Playlist.Channel> out,String season,JSONArray a){if(a!=null)for(int i=0;i<a.length();i++){JSONObject e=a.optJSONObject(i);if(e!=null)addEpisode(x,out,season,e);}}
    static void addEpisode(Xtream x,List<Playlist.Channel> out,String season,JSONObject e){
        String id=value(e,"id","");if(!id.matches("[0-9]+"))return;
        String no=value(e,"episode_num","?"),name="E"+no+" · "+value(e,"title","Episode "+no);
        JSONObject meta=e.optJSONObject("info");String detail=meta==null?"":value(meta,"plot","");
        out.add(new Playlist.Channel(name,"Season "+value(e,"season",season),"",path(x,"series",id,extension(e)),"episode",id,detail));
    }
}
