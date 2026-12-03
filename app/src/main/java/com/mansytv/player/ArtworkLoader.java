package com.mansytv.player;
import android.graphics.*;
import android.os.*;
import android.util.LruCache;
import android.widget.ImageView;
import java.net.*;
import java.io.*;
import java.util.concurrent.*;

final class ArtworkLoader {
    private final ExecutorService pool=Executors.newFixedThreadPool(3);
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final LruCache<String,Bitmap> cache=new LruCache<String,Bitmap>(8*1024*1024){protected int sizeOf(String k,Bitmap v){return v.getByteCount();}};
    private final java.util.Set<String> pending=new java.util.HashSet<>();
    void load(String url,ImageView view){
        view.setTag(url);view.setImageDrawable(null);if(url.isEmpty())return;
        Bitmap hit=cache.get(url);if(hit!=null){view.setImageBitmap(hit);return;}
        // Recycled rows are checked again before the result is applied.
        if(pending.contains(url)||pending.size()>=60)return;pending.add(url);
        java.lang.ref.WeakReference<ImageView> target=new java.lang.ref.WeakReference<>(view);
        pool.execute(()->{Bitmap result=null;HttpURLConnection c=null;try{
            c=(HttpURLConnection)new URL(url).openConnection();c.setConnectTimeout(5000);c.setReadTimeout(5000);
            byte[] data;try(InputStream in=MainActivity.capped(c.getInputStream(),2*1024*1024L);ByteArrayOutputStream b=new ByteArrayOutputStream()){byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1)b.write(buf,0,n);data=b.toByteArray();}
            BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(data,0,data.length,opts);if(opts.outWidth>0&&opts.outHeight>0){opts.inSampleSize=1;while(Math.max(opts.outWidth,opts.outHeight)/opts.inSampleSize>360)opts.inSampleSize*=2;opts.inJustDecodeBounds=false;result=BitmapFactory.decodeByteArray(data,0,data.length,opts);}
        }catch(Exception ignored){}finally{if(c!=null)c.disconnect();}
        Bitmap bitmap=result;ui.post(()->{pending.remove(url);if(bitmap!=null){cache.put(url,bitmap);ImageView v=target.get();if(v!=null&&url.equals(v.getTag()))v.setImageBitmap(bitmap);}});
        });
    }
    void close(){pool.shutdownNow();ui.removeCallbacksAndMessages(null);cache.evictAll();pending.clear();}
}
