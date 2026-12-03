import com.mansytv.player.Playlist;
import java.io.StringReader;
public class PlaylistTest {
    static int tests=0;
    static void check(boolean b){if(!b)throw new AssertionError("Test "+(tests+1));tests++;}
    public static void main(String[] args)throws Exception{
        String m="\uFEFF#EXTM3U x-tvg-url=\"guide.xml\"\n#EXTINF:-1 tvg-id=\"one\" group-title=\"News, UK\",Channel One\n/live/1.ts\n#EXTINF:-1 tvg-name=\"Fallback\",\nhttps://tv.example/2.m3u8\n#EXTINF:-1,Invalid\nfile:///secret\n#EXTINF:-1,Third\n#EXTGRP:Sport\nhttps://tv.example/3\n";
        Playlist p=Playlist.parse(new StringReader(m),"https://tv.example/list.m3u");
        check(p.channels.size()==3);check(p.guideUrl.equals("https://tv.example/guide.xml"));check(p.channels.get(0).group.equals("News, UK"));check(p.channels.get(0).id.equals("one"));check(p.channels.get(0).url.equals("https://tv.example/live/1.ts"));check(p.channels.get(1).name.equals("Fallback"));check(p.channels.get(2).group.equals("Sport"));check(Playlist.httpUrl("javascript:alert(1)","").isEmpty());check(Playlist.httpUrl("/relative","").isEmpty());check(Playlist.parse(new StringReader("#EXTM3U\n#EXT-X-TARGETDURATION:4\n"),"").channels.isEmpty());System.out.println(tests+" playlist tests passed");
    }
}
