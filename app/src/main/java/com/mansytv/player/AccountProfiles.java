package com.mansytv.player;
import org.json.*;
import java.util.*;

final class AccountProfiles {
    static final class Profile{
        final String server,user,password;
        Profile(String s,String u,String p){server=s;user=u;password=p;}
        String key(){return server+"\n"+user;}
        String label(){return user+"  •  "+androidFreeHost(server);}
        static String androidFreeHost(String s){try{return new java.net.URI(s).getHost();}catch(Exception e){return s;}}
    }
    static List<Profile> parse(String json){
        ArrayList<Profile> out=new ArrayList<>();
        try{JSONArray a=new JSONArray(json);for(int i=0;i<a.length()&&out.size()<15;i++){JSONObject p=a.optJSONObject(i);if(p==null)continue;String server=p.optString("server",""),user=p.optString("user",""),password=p.optString("password","");if(!Xtream.server(server).isEmpty()&&!user.isEmpty()&&!password.isEmpty())out.add(new Profile(server,user,password));}}catch(Exception ignored){}
        return out;
    }
    static String encode(List<Profile> profiles){
        JSONArray arr=new JSONArray();for(Profile p:profiles){JSONObject j=new JSONObject();try{j.put("server",p.server);j.put("user",p.user);j.put("password",p.password);arr.put(j);}catch(JSONException ignored){}}
        return arr.toString();
    }
    static List<Profile> save(List<Profile> profiles,Profile newProfile){
        ArrayList<Profile> out=new ArrayList<>();out.add(newProfile);for(Profile p:profiles)if(!p.key().equals(newProfile.key())&&out.size()<15)out.add(p);return out;
    }
}
