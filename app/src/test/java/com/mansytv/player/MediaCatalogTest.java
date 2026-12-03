package com.mansytv.player;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;
public class MediaCatalogTest{
 final Xtream x=new Xtream("https://example.com","u","p");
 @Test public void movies()throws Exception{
  java.util.List<Playlist.Channel> a=MediaCatalog.catalog(x,"movie",new JSONArray("[{\"category_id\":\"1\",\"category_name\":\"Action\"}]"),new JSONArray("[{\"stream_id\":42,\"name\":\"Movie\",\"category_id\":\"1\",\"container_extension\":\"mkv\"}]"));
  assertEquals("Action",a.get(0).group);assertEquals("https://example.com/movie/u/p/42.mkv",a.get(0).url);assertEquals("movie:42",a.get(0).key());
 }
 @Test public void series()throws Exception{
  java.util.List<Playlist.Channel> a=MediaCatalog.catalog(x,"series",new JSONArray(),new JSONArray("[{\"series_id\":12,\"name\":\"Show\"}]"));
  assertEquals("series:12",a.get(0).key());assertEquals("",a.get(0).url);assertTrue(x.seriesInfo("12").endsWith("action=get_series_info&series_id=12"));
 }
 @Test public void episodesSorted()throws Exception{
  java.util.List<Playlist.Channel> a=MediaCatalog.episodes(x,new JSONObject("{\"episodes\":{\"2\":[{\"id\":\"3\",\"episode_num\":1,\"title\":\"Three\"}],\"1\":[{\"id\":\"2\",\"episode_num\":2,\"title\":\"Two\"},{\"id\":\"1\",\"episode_num\":1,\"title\":\"One\",\"container_extension\":\"mkv\"}]}}"));
  assertEquals(3,a.size());assertEquals("Season 1",a.get(0).group);assertEquals("E1 · One",a.get(0).name);assertEquals("https://example.com/series/u/p/1.mkv",a.get(0).url);
 }
 @Test public void skipsInvalid()throws Exception{
  assertTrue(MediaCatalog.catalog(x,"movie",new JSONArray(),new JSONArray("[{\"stream_id\":\"bad\"}]")).isEmpty());
 }
}
