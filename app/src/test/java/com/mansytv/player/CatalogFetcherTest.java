package com.mansytv.player;

import org.junit.Test;
import static org.junit.Assert.*;

public class CatalogFetcherTest {
 final Xtream x=new Xtream("https://example.com","u","p");
 @Test public void wrappedMovieResponse()throws Exception{
  CatalogFetcher.Result r=CatalogFetcher.load(x,"movie",url->url.contains("categories")?"{\"data\":[{\"category_id\":9,\"category_name\":\"Drama\"}]}":"{\"result\":{\"streams\":[{\"stream_id\":7,\"name\":\"A Movie\",\"category_id\":9}]}}",()->false,(a,b,c)->{});
  assertEquals(1,r.entries.size());assertEquals("Drama",r.entries.get(0).group);assertTrue(r.entries.get(0).url.endsWith("/movie/u/p/7.mp4"));
 }
 @Test public void seriesCategoryFallback()throws Exception{
  CatalogFetcher.Result r=CatalogFetcher.load(x,"series",url->{
   if(url.contains("categories"))return "[{\"category_id\":\"1\",\"category_name\":\"Comedy\"},{\"category_id\":\"2\",\"category_name\":\"Drama\"}]";
   if(url.contains("category_id=1"))return "{\"data\":[{\"series_id\":15,\"name\":\"Show One\"}]}";
   if(url.contains("category_id=2"))return "{\"0\":{\"id\":16,\"title\":\"Show Two\"}}";
   return "[]";
  },()->false,(a,b,c)->{});
  assertEquals(2,r.entries.size());assertEquals("Comedy",r.entries.get(0).group);assertEquals("Drama",r.entries.get(1).group);assertEquals("series:16",r.entries.get(1).key());
 }
 @Test public void partialFailureVisible()throws Exception{
  CatalogFetcher.Result r=CatalogFetcher.load(x,"movie",url->{
   if(url.contains("categories"))return "[{\"category_id\":\"1\",\"category_name\":\"A\"},{\"category_id\":\"2\",\"category_name\":\"B\"}]";
   if(url.contains("category_id=1"))return "[{\"stream_id\":7,\"name\":\"Movie\"}]";
   if(url.contains("category_id=2"))throw new java.io.IOException("fixture failure");
   return "{}";
  },()->false,(a,b,c)->{});
  assertEquals(1,r.entries.size());assertEquals(1,r.failed);assertEquals(2,r.attempted);
 }
 @Test public void cancellation()throws Exception{
  try{CatalogFetcher.load(x,"series",url->"[]",()->true,(a,b,c)->{});fail("Expected cancellation");}catch(InterruptedException expected){}
 }
}
