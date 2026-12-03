package com.mansytv.player;

import org.json.*;
import java.net.URI;
import java.net.URLEncoder;
import java.util.*;

/** Standard Xtream-style API client model. No credentials are included in this app. */
public final class Xtream {
    final String base, user, pass;
    static final class LoginException extends Exception {}
    public Xtream(String server,String user,String pass){
        base=server(server);
        if(base.isEmpty()||user.isEmpty()||pass.isEmpty())throw new IllegalArgumentException("Invalid account");
        this.user=user;this.pass=pass;
    }
    static String server(String raw){
        try{
            String s=raw.trim();
            if(!s.contains("://"))s="https://"+s;
            URI u=new URI(s);
            if(u.getHost()==null||u.getUserInfo()!=null||u.getQuery()!=null||u.getFragment()!=null)return "";
            if(!"https".equalsIgnoreCase(u.getScheme())&&!"http".equalsIgnoreCase(u.getScheme()))return "";
            return s.replaceAll("/+$","");
        }catch(Exception e){return "";}
    }
    static String enc(String s){try{return URLEncoder.encode(s,"UTF-8").replace("+","%20");}catch(java.io.UnsupportedEncodingException impossible){throw new AssertionError(impossible);}}
    String credentials(){return "username="+enc(user)+"&password="+enc(pass);}
    String api(String action){return base+"/player_api.php?"+credentials()+(action.isEmpty()?"":"&action="+enc(action));}
    String categoryApi(String action,String id){return api(action)+"&category_id="+enc(id);}
    String seriesInfo(String id){return api("get_series_info")+"&series_id="+enc(id);}
    void verify(JSONObject info)throws LoginException{
        JSONObject u=info.optJSONObject("user_info");
        if(u==null||!u.optString("auth","0").equals("1"))throw new LoginException();
        String status=u.optString("status","Active");
        if(!status.isEmpty()&&!status.equalsIgnoreCase("Active"))throw new LoginException();
    }
    Playlist live(JSONArray cats,JSONArray streams,JSONObject info){
        Map<String,String> groups=new HashMap<>();
        for(int i=0;i<cats.length();i++){
            JSONObject c=cats.optJSONObject(i);if(c!=null)groups.put(c.optString("category_id"),c.optString("category_name","Other"));
        }
        String ext="ts";
        JSONObject u=info.optJSONObject("user_info");
        JSONArray formats=u==null?null:u.optJSONArray("allowed_output_formats");
        if(formats!=null){
            boolean ts=false,hls=false;
            for(int i=0;i<formats.length();i++){String f=formats.optString(i);ts|=f.equalsIgnoreCase("ts")||f.equalsIgnoreCase("mpegts");hls|=f.equalsIgnoreCase("m3u8")||f.equalsIgnoreCase("hls");}
            if(!ts&&hls)ext="m3u8";
        }
        Playlist p=new Playlist();p.guideUrl=base+"/xmltv.php?"+credentials();
        for(int i=0;i<streams.length();i++){
            JSONObject s=streams.optJSONObject(i);if(s==null)continue;
            String id=s.optString("stream_id","");
            if(!id.matches("[0-9]+"))continue;
            String group=groups.get(s.optString("category_id"));
            if(group==null||group.isEmpty())group="Other";
            String epg=s.isNull("epg_channel_id")?"":s.optString("epg_channel_id","");
            String title=s.optString("name","Channel "+id);
            String url=base+"/live/"+enc(user)+"/"+enc(pass)+"/"+id+"."+ext;
            Playlist.Channel c=new Playlist.Channel(title,group,epg,url,"live",id,"");c.artwork=Playlist.httpUrl(s.optString("stream_icon",""),"");p.channels.add(c);
        }
        return p;
    }
}
