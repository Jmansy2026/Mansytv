package com.mansytv.player;
import java.util.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

final class ViewingHistory {
    static String key(String scope,String item){
        try{byte[] hash=MessageDigest.getInstance("SHA-256").digest((scope+"\n"+item).getBytes(StandardCharsets.UTF_8));StringBuilder b=new StringBuilder();for(byte x:hash)b.append(String.format(Locale.ROOT,"%02x",x&255));return b.toString();}catch(Exception e){throw new IllegalStateException(e);}
    }
    static long resume(long pos,long duration){
        if(pos<10000||duration<=0||pos>=duration-30000||pos>=duration*0.95)return 0;
        return pos;
    }
    static List<String> touch(List<String> previous,String key,int limit){
        ArrayList<String> next=new ArrayList<>();if(limit<=0)return next;next.add(key);
        for(String old:previous)if(!next.contains(old)&&next.size()<limit)next.add(old);return next;
    }
}
