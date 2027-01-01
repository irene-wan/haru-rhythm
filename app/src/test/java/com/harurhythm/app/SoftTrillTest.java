package com.harurhythm.app;

import android.content.Context;
import android.media.AudioManager;
import android.media.SoundPool;
import java.time.Duration;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadow.api.Shadow;
import org.robolectric.shadows.ShadowSoundPool;
import org.robolectric.shadows.ShadowSystemClock;
import org.robolectric.util.ReflectionHelpers;
import static org.junit.Assert.*;

/** The real bundled resource is loaded once; a touch voice must not become a shrill alert. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=33)
public class SoftTrillTest {
    @Test public void greetingUsesQuietNaturalPitchAndPurrDoesNotSpikeVolume() throws Exception {
        Context c=RuntimeEnvironment.getApplication();
        c.getSharedPreferences("ui",0).edit().putBoolean("cat_sound",true).commit();
        AudioManager audio=c.getSystemService(AudioManager.class);audio.setRingerMode(AudioManager.RINGER_MODE_NORMAL);
        CatVoice voice=new CatVoice(c);
        try(java.io.InputStream in=c.getResources().openRawResource(R.raw.cat_meow)){
            assertTrue(in.available()>1000);
            voice.attach();
            SoundPool pool=ReflectionHelpers.getField(voice,"pool");assertNotNull(pool);
            ShadowSoundPool shadow=Shadow.extract(pool);
            shadow.notifyResourceLoaded(R.raw.cat_meow,true);
            shadow.notifyResourceLoaded(R.raw.cat_purr,true);
            assertTrue(voice.play(false));
            ShadowSoundPool.Playback greeting=shadow.getResourcePlaybacks(R.raw.cat_meow).get(0);
            assertEquals(.25f,greeting.leftVolume,.001f);assertEquals(.25f,greeting.rightVolume,.001f);
            assertEquals(1f,greeting.rate,0);assertEquals(0,greeting.loop);
            assertFalse("rapid re-tap must not layer sound",voice.play(false));
            ShadowSystemClock.advanceBy(Duration.ofSeconds(1));
            assertTrue(voice.play(true));
            ShadowSoundPool.Playback purr=shadow.getResourcePlaybacks(R.raw.cat_purr).get(0);
            assertEquals(.18f,purr.leftVolume,.001f);assertEquals(1f,purr.rate,0);assertEquals(0,purr.loop);
            c.getSharedPreferences("ui",0).edit().putBoolean("cat_sound",false).commit();
            ShadowSystemClock.advanceBy(Duration.ofSeconds(1));assertFalse(voice.play(false));
        }finally{voice.release();}
    }
}
