package com.mansytv.player;

import android.content.Context;
import android.view.KeyEvent;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

@RunWith(AndroidJUnit4.class)
public class PlaybackIntegrationTest {
    interface Condition { boolean check(MainActivity a); }
    static void await(ActivityScenario<MainActivity> scenario, Condition test, String message)throws Exception {
        boolean[] ready={false};
        for(int i=0;i<100&&!ready[0];i++){scenario.onActivity(a->ready[0]=test.check(a));if(!ready[0])Thread.sleep(200);}
        assertTrue(message,ready[0]);
    }
    static boolean playing(MainActivity a){
        return a.player!=null&&a.player.getPlaybackState()==Player.STATE_READY&&a.player.isPlaying()&&a.player.getVideoSize().width>0&&a.player.getCurrentPosition()>400;
    }
    @Test public void playsAndZapsTwoStreamsAndRefreshesRealXmltv()throws Exception{
        Context ctx=ApplicationProvider.getApplicationContext();
        ctx.getSharedPreferences("mansytv",Context.MODE_PRIVATE).edit().clear().commit();
        File fixture=new File(ctx.getFilesDir(),"playlist.m3u");
        String host="http://10.0.2.2:8765/";
        String playlist="#EXTM3U x-tvg-url=\""+host+"guide.xml\"\n#EXTINF:-1 tvg-id=\"fixture.one\" group-title=\"Test\",Fixture One\n"+host+"one.mp4\n#EXTINF:-1 tvg-id=\"fixture.two\" group-title=\"Test\",Fixture Two\n"+host+"two.mp4\n";
        try(OutputStream out=new FileOutputStream(fixture)){out.write(playlist.getBytes(StandardCharsets.UTF_8));}
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            await(scenario,a->a.loaded&&a.channels.size()==2,"Playlist loads over local fixture");
            await(scenario,a->!a.guideLoading&&a.matchedGuide()==2,"XMLTV downloaded and matched both channels");
            scenario.onActivity(a->{assertTrue(a.guide.summary(a.channels.get(0)).contains("Fixture Morning Show"));a.showGuide();assertNotNull(a.openGuide);assertTrue(a.openGuide.isShowing());a.openGuide.update.performClick();});
            await(scenario,a->!a.guideLoading&&a.matchedGuide()==2,"Manual guide update downloads valid programmes");
            final ExoPlayer[] same={null};
            scenario.onActivity(a->{a.openGuide.dialog.dismiss();a.play(a.channels.get(0));a.setFull(true);same[0]=a.player;});
            await(scenario,PlaybackIntegrationTest::playing,"First HTTP video decodes and playback position advances");
            scenario.onActivity(a->{a.video.hideController();assertTrue(a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_DPAD_UP)));assertTrue(a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP,KeyEvent.KEYCODE_DPAD_UP)));assertEquals("Fixture Two",a.current.name);assertSame(same[0],a.player);});
            await(scenario,a->a.current!=null&&a.current.name.equals("Fixture Two")&&playing(a),"Second HTTP video plays after remote channel switch");
            scenario.onActivity(a->{assertTrue(a.full);a.setFull(false);});
        }finally{fixture.delete();}
    }
}
