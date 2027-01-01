package com.harurhythm.app;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.SystemClock;

/** Short, local pet foley. No music, notifications, microphone, or network. */
final class CatVoice {
    private final Context context;
    private final AudioManager audio;
    private SoundPool pool;
    private int meow,purr,stream,variation;
    private boolean meowReady,purrReady,lastPurr;
    private long lastAt=-10_000;
    CatVoice(Context c){context=c.getApplicationContext();audio=context.getSystemService(AudioManager.class);}
    void attach(){
        if(pool!=null)return;
        try{pool=new SoundPool.Builder().setMaxStreams(1).setAudioAttributes(new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        pool.setOnLoadCompleteListener((sender,id,status)->{
            if(sender!=pool||status!=0)return;
            if(id==meow)meowReady=true;else if(id==purr)purrReady=true;
        });
        meow=pool.load(context,R.raw.cat_meow,1);purr=pool.load(context,R.raw.cat_purr,1);
        }catch(RuntimeException unavailable){release();android.util.Log.w("CatVoice","Pet audio unavailable",unavailable);}
    }
    static boolean enabled(Context c){return c.getSharedPreferences("ui",0).getBoolean("cat_sound",true);}
    boolean play(boolean contented){
        long now=SystemClock.uptimeMillis();
        if(pool==null||!enabled(context)||audio==null||audio.getRingerMode()!=AudioManager.RINGER_MODE_NORMAL)return false;
        if(now-lastAt<(contented==lastPurr?850:180)||!(contented?purrReady:meowReady))return false;
        // Use media volume and obey silent mode. A small range keeps one recognizable voice.
        float rate=contented?1f:new float[]{1f,.94f,1.06f}[variation++%3];
        float volume=contented?.25f:.39f;
        if(stream!=0)pool.stop(stream);
        stream=pool.play(contented?purr:meow,volume,volume,1,0,rate);
        if(stream==0)return false;
        lastAt=now;lastPurr=contented;return true;
    }
    void stop(){if(pool!=null&&stream!=0)pool.stop(stream);stream=0;}
    void release(){stop();if(pool!=null){pool.release();pool=null;}meowReady=purrReady=false;meow=purr=0;}
}
