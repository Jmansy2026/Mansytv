package com.mansytv.player;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.nio.*;
import java.nio.charset.*;
import org.json.*;
final class ProviderEpg {
    static String decode(String v){
        if(v==null||v.isEmpty()||!v.matches("[A-Za-z0-9+/]+={0,2}")||v.length()%4==1)return v==null?"":v;
        try{byte[] b=android.util.Base64.decode(v,android.util.Base64.DEFAULT);
            String s=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(b)).toString();
            for(int i=0;i<s.length();i++)if(Character.isISOControl(s.charAt(i))&&!Character.isWhitespace(s.charAt(i)))return v;return s.isEmpty()?v:s;
        }catch(Exception e){return v;}
    }
    static long epoch(JSONObject o,String key){try{long n=Long.parseLong(o.optString(key,""));return n>0?(n<100000000000L?n*1000:n):-1;}catch(Exception e){return -1;}}
    static List<Guide.Programme> parse(String raw){
        ArrayList<Guide.Programme> out=new ArrayList<>();try{
            JSONArray list=new JSONObject(raw).optJSONArray("epg_listings");if(list==null)return out;
            for(int i=0;i<list.length();i++){JSONObject p=list.optJSONObject(i);if(p==null)continue;long start=epoch(p,"start_timestamp"),end=epoch(p,"stop_timestamp");if(end<0)end=epoch(p,"end_timestamp");String title=decode(p.optString("title",""));if(start>0&&end>start&&!title.trim().isEmpty())out.add(new Guide.Programme(start,end,title,decode(p.optString("description",""))));}
        }catch(Exception ignored){}out.sort(Comparator.comparingLong(p->p.start));return out;
    }
}
