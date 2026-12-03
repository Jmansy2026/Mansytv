package com.mansytv.player;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;
public class ViewingHistoryTest {
 @Test public void scopedKeys(){assertEquals(ViewingHistory.key("a","b"),ViewingHistory.key("a","b"));assertNotEquals(ViewingHistory.key("a","b"),ViewingHistory.key("c","b"));assertEquals(64,ViewingHistory.key("a","b").length());}
 @Test public void resumeRules(){assertEquals(0,ViewingHistory.resume(2000,100000));assertEquals(20000,ViewingHistory.resume(20000,120000));assertEquals(0,ViewingHistory.resume(95000,100000));assertEquals(0,ViewingHistory.resume(20000,-1));}
 @Test public void recentUnique(){assertEquals(Arrays.asList("b","a"),ViewingHistory.touch(Arrays.asList("a","b","c"),"b",2));assertTrue(ViewingHistory.touch(Arrays.asList("a"),"b",0).isEmpty());}
}
