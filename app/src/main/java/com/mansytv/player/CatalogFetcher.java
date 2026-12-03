package com.mansytv.player;

import org.json.*;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Provider response compatibility; no credentials or network calls in fixtures. */
final class CatalogFetcher {
    interface Read { String read(String url) throws Exception; }
    interface Progress { void update(List<Playlist.Channel> entries,int done,int total); }
    static final class Result {
        final List<Playlist.Channel> entries; final int failed, attempted;
        Result(List<Playlist.Channel> e,int f,int a){entries=e;failed=f;attempted=a;}
    }
    static JSONArray array(String raw,String... keys)throws JSONException{
        if(raw==null||raw.trim().isEmpty())throw new JSONException("Empty response");
        Object v=new JSONTokener(raw.trim().replaceFirst("^\uFEFF","")).nextValue();
        return unpack(v,0,keys);
    }
    static JSONArray unpack(Object v,int depth,String... keys)throws JSONException{
        if(v instanceof JSONArray)return (JSONArray)v;
        if(!(v instanceof JSONObject)||depth>3)throw new JSONException("Expected catalogue array");
        JSONObject o=(JSONObject)v;
        for(String k:keys){Object child=o.opt(k);if(child instanceof JSONArray||child instanceof JSONObject){try{return unpack(child,depth+1,keys);}catch(JSONException ignored){}}}
        if(o.length()==0)return new JSONArray();
        JSONArray out=new JSONArray();Iterator<String> it=o.keys();
        while(it.hasNext()){String key=it.next();if(!key.matches("[0-9]+")||!(o.opt(key) instanceof JSONObject))throw new JSONException("Unexpected catalogue response");out.put(o.optJSONObject(key));}
        return out;
    }
    static Result load(Xtream account,String kind,Read read,BooleanSupplier cancelled,Progress progress)throws Exception{
        String stem=kind.equals("movie")?"vod":"series", action=kind.equals("movie")?"get_vod_streams":"get_series";
        JSONArray cats;
        try{cats=array(read.read(account.api("get_"+stem+"_categories")),"categories","data","result","items");}
        catch(Exception e){cats=new JSONArray();}
        if(cancelled.getAsBoolean())throw new InterruptedException();
        List<Playlist.Channel> bulk=Collections.emptyList();boolean bulkOk=false;
        try{bulk=MediaCatalog.catalog(account,kind,cats,array(read.read(account.api(action)),"streams","series","movies","vod","data","result","items"));bulkOk=true;}catch(Exception ignored){}
        if(cancelled.getAsBoolean())throw new InterruptedException();
        if(!bulk.isEmpty())return new Result(bulk,0,1);
        if(cats.length()==0){if(bulkOk)return new Result(bulk,0,1);throw new java.io.IOException("Provider catalogue unavailable");}
        LinkedHashMap<String,Playlist.Channel> combined=new LinkedHashMap<>();
        int failed=0,done=0,attempted=0;
        for(int i=0;i<cats.length();i++){
            if(cancelled.getAsBoolean())throw new InterruptedException();
            JSONObject cat=cats.optJSONObject(i);if(cat==null)continue;
            String id=MediaCatalog.value(cat,"category_id",MediaCatalog.value(cat,"id",""));
            if(id.isEmpty())continue;
            attempted++;
            try{
                JSONArray entries=array(read.read(account.categoryApi(action,id)),"streams","series","movies","vod","data","result","items");
                for(Playlist.Channel c:MediaCatalog.catalog(account,kind,cats,entries,id))combined.putIfAbsent(c.group+"\n"+c.key(),c);
            }catch(Exception e){failed++;}
            done++;if(!cancelled.getAsBoolean())progress.update(new ArrayList<>(combined.values()),done,cats.length());
        }
        if(cancelled.getAsBoolean())throw new InterruptedException();
        if(attempted==0&&!bulkOk)throw new java.io.IOException("No usable provider categories");
        return new Result(new ArrayList<>(combined.values()),failed,attempted);
    }
}
