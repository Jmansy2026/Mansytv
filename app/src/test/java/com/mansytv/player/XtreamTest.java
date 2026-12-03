package com.mansytv.player;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;
public class XtreamTest {
 @Test public void loginAndCatalogue()throws Exception{
  Xtream x=new Xtream("https://example.com/","user name","p&x");
  JSONObject info=new JSONObject("{\"user_info\":{\"auth\":1,\"status\":\"Active\",\"allowed_output_formats\":[\"m3u8\"]}}");
  x.verify(info);
  assertEquals("https://example.com/player_api.php?username=user%20name&password=p%26x&action=get_live_streams",x.api("get_live_streams"));
  Playlist p=x.live(new JSONArray("[{\"category_id\":\"1\",\"category_name\":\"News\"}]"),new JSONArray("[{\"stream_id\":42,\"name\":\"Demo\",\"category_id\":\"1\",\"epg_channel_id\":\"abc\"}]"),info);
  assertEquals(1,p.channels.size());assertEquals("News",p.channels.get(0).group);assertEquals("abc",p.channels.get(0).id);
  assertEquals("https://example.com/live/user%20name/p%26x/42.m3u8",p.channels.get(0).url);
 }
 @Test(expected=Xtream.LoginException.class) public void rejected()throws Exception{
  new Xtream("https://example.com","u","p").verify(new JSONObject("{\"user_info\":{\"auth\":0}}"));
 }
 @Test public void validServers(){assertEquals("https://example.com",Xtream.server("example.com"));assertEquals("",Xtream.server("file:///tmp/a"));assertEquals("",Xtream.server("https://u:p@example.com"));}
}
