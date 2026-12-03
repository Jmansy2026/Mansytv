package com.mansytv.player;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;
public class GuideMatchingTest {
 @Test public void exactAndUniqueNameMatch(){Guide g=new Guide();g.registerName(" Example  News ","epg1");g.byChannel.put("epg1",Arrays.asList(new Guide.Programme(1000,3000,"Evening News","")));Playlist.Channel c=new Playlist.Channel("example news","News","missing","https://example.com");assertEquals(1,g.programmes(c).size());assertTrue(g.matches(c,"evening",2000));assertFalse(g.matches(c,"evening",4000));assertEquals(50,g.progress(c,2000));g.registerName("Example News","epg2");assertTrue(g.programmes(c).isEmpty());Playlist.Channel exact=new Playlist.Channel("Different","News","epg1","https://example.com");assertEquals(1,g.programmes(exact).size());}
}
