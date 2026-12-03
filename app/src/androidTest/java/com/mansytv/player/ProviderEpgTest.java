package com.mansytv.player;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;
public class ProviderEpgTest {
 @Test public void providerListings(){List<Guide.Programme> p=ProviderEpg.parse("{\"epg_listings\":[{\"title\":\"TmV3cw==\",\"start_timestamp\":\"1800000000\",\"stop_timestamp\":\"1800003600\"}]}");assertEquals(1,p.size());assertEquals("News",p.get(0).title);assertEquals(1800000000000L,p.get(0).start);}
 @Test public void fallbackMatchesStream(){Guide g=new Guide();Playlist.Channel c=new Playlist.Channel("Example","News","","https://example.com","live","42","");g.perStream.put("42",Arrays.asList(new Guide.Programme(1,1000,"News","")));assertEquals("News",g.programmes(c).get(0).title);}
}
