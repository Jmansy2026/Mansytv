package com.mansytv.player;
import android.content.Context;
import android.view.View;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

@RunWith(AndroidJUnit4.class)
public class UiSmokeTest {
 @Test public void localFixtureNavigationAndFullscreen()throws Exception{
  Context c=ApplicationProvider.getApplicationContext();
  c.getSharedPreferences("mansytv",Context.MODE_PRIVATE).edit().clear().commit();
  File fixture=new File(c.getFilesDir(),"playlist.m3u");
  try(OutputStream out=new FileOutputStream(fixture)){out.write(("#EXTM3U\n#EXTINF:-1 group-title=\"News\",Demo News\nhttps://example.com/news.ts\n#EXTINF:-1 group-title=\"Sport\",Demo Sport\nhttps://example.com/sport.ts\n").getBytes(StandardCharsets.UTF_8));}
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   boolean[] ready={false};for(int i=0;i<40&&!ready[0];i++){scenario.onActivity(a->ready[0]=a.loaded);if(!ready[0])Thread.sleep(200);}
   assertTrue("Fixture should load",ready[0]);
   scenario.onActivity(a->{
     assertNotNull(a.guideTab);assertEquals("TV guide",a.guideTab.getText().toString());assertEquals(a.categoryList.getId(),a.list.getNextFocusLeftId());assertEquals(2,a.channels.size());assertTrue(a.categoryNames.contains("News"));assertTrue(a.categoryNames.contains("Sport"));
     a.group="News";a.refresh();assertEquals(1,a.visible.size());
     a.setFull(true);assertEquals(View.GONE,a.root.getVisibility());assertSame(a.fullscreenLayer,a.video.getParent());
     a.setFull(false);assertEquals(View.VISIBLE,a.root.getVisibility());assertSame(a.watch,a.video.getParent());
     a.switchSection("movie");assertEquals("movie",a.section);assertEquals(0,a.visible.size());
     a.switchSection("series");assertEquals("series",a.section);
     a.switchSection("live");assertEquals(2,a.visible.size());
     a.toggleFav(a.channels.get(0));a.favOnly=true;a.refresh();assertEquals(1,a.visible.size());
     a.showGuide(); // ensure the fixture can open the guide without any network data.
   });
  }finally{fixture.delete();}
 }
}
