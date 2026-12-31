package com.harurhythm.app;

import android.content.Context;
import android.content.SharedPreferences;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=33)
public class VillageProgressTest {
    private Context c;
    private String today, yesterday, tomorrow;
    private SharedPreferences prefs;
    @Before public void start() {
        c=RuntimeEnvironment.getApplication();today=Store.today();
        yesterday=LocalDate.parse(today).minusDays(1).toString();
        tomorrow=LocalDate.parse(today).plusDays(1).toString();
        prefs=c.getSharedPreferences("haru_diary_v1", Context.MODE_PRIVATE);
        assertTrue(prefs.edit().clear().commit());
    }
    private VillageProgress.Snapshot view() { return VillageProgress.snapshot(c); }
    private void set(String day, String key, Object value) throws Exception {
        Store.updateDay(c,day,new JSONObject().put(key,value));
    }
    private void legacy(String day, JSONObject row) {
        assertTrue(prefs.edit().putString("day:"+day,row.toString()).commit());
    }

    @Test public void firstOpenMigratesAndLeavesOriginalRecordsAlone() throws Exception {
        JSONObject row=new JSONObject().put("energy",1).put("sleepMinutes",0)
                .put("walkMinutes",0).put("sunlightMinutes",15)
                .put("meds",new JSONArray().put(new JSONObject().put("status","skipped")))
                .put("note","synthetic sample");
        legacy(yesterday,row); legacy(today,new JSONObject().put("wakeHour",0));
        legacy(tomorrow,new JSONObject().put("mood",5));
        assertEquals(5,view().earned);assertEquals(1,view().todayEarned);
        assertEquals(3,view().stage);assertEquals(10,view().nextThreshold);
        assertEquals(row.toString(),prefs.getString("day:"+yesterday,null));
        assertEquals(5,view().earned);
        assertEquals(2,Store.getDays(c,"0001-01-01",today).size());
        assertFalse(Store.getDay(c,yesterday).has("earned"));
    }

    @Test public void nothingIsEarnedForOpeningDefaultsNotesNullOrFutureEntries() throws Exception {
        Store.ensureDefaults(c);Store.appendNote(c,today,"test note");set(today,"mood",JSONObject.NULL);
        set(today,"bedMinute",15); // minute component alone is not an actual time.
        set(tomorrow,"energy",3);Store.saveMedication(c,tomorrow,"a","",0,"taken");
        assertEquals(0,view().earned);assertEquals(0,view().todayEarned);
        assertEquals(1,view().stage);assertEquals(2,view().nextThreshold);
    }

    @Test public void invalidLegacyFieldsDoNotInventEvidence() throws Exception {
        legacy(today,new JSONObject().put("mood","3").put("energy",0).put("pleasure",9)
                .put("wakeHour",24).put("sleepMinutes",-1).put("bedMinute",30)
                .put("sunlightMinutes","0").put("walkMinutes",1.3)
                .put("meds",new JSONArray().put(new JSONObject().put("status","scheduled"))));
        assertEquals(0,view().earned);
    }

    @Test public void unrelatedUnreadableHistoryDoesNotBreakVillageOrOverwriteTheDiary() throws Exception {
        assertTrue(prefs.edit().putString("day:"+yesterday,"broken data").commit());
        legacy(today,new JSONObject().put("wakeHour",0));
        assertEquals(1,view().earned);
        assertEquals("broken data",prefs.getString("day:"+yesterday,null));
    }

    @Test public void everyStateIsEqualAndDeletingOrCorrectingNeverUndoGrowth() throws Exception {
        Store.saveMedication(c,today,"morning","",99,"skipped");
        Store.removeMedication(c,today,"morning"); // no home open between write and remove
        assertEquals(1,view().earned);assertFalse(Store.getDay(c,today).has("meds"));
        Store.saveMedication(c,today,"morning","",8,"taken");
        Store.saveMedication(c,today,"evening","",20,"taken");
        set(today,"mood",1);set(today,"mood",5);set(today,"energy",4);set(today,"pleasure",3);
        assertEquals(2,view().earned);
        set(today,"walkMinutes",0);set(today,"sunlightMinutes",0);
        set(today,"bedHour",0);set(today,"wakeHour",8);set(today,"sleepMinutes",0);
        assertEquals(4,view().todayEarned);
        set(today,"mood",JSONObject.NULL);set(today,"energy",JSONObject.NULL);set(today,"pleasure",JSONObject.NULL);
        assertEquals(4,view().earned);
        set(yesterday,"mood",1);assertEquals(5,view().earned);assertEquals(4,view().todayEarned);
    }

    @Test public void beforeFirstHomeLegacyEntryCanBeClearedWithoutLoss() throws Exception {
        legacy(yesterday,new JSONObject().put("mood",2)
                .put("meds",new JSONArray().put(new JSONObject().put("scheduleId","test").put("status","skipped"))));
        set(yesterday,"mood",JSONObject.NULL);Store.removeMedication(c,yesterday,"test");
        assertEquals(new JSONObject().put("date",yesterday).toString(), Store.getDay(c,yesterday).toString());
        assertEquals(2,view().earned);assertEquals(0,view().todayEarned);
    }

    @Test public void exactStageBoundariesNeverDecayDespiteDaysApart() throws Exception {
        int[] thresholds={0,2,5,10,18,30,50};
        for(int n=0;n<=52;n++) {
            if(n>0)set(LocalDate.parse(today).minusDays((long)n*4).toString(),"mood",3);
            int stage=1;while(stage<thresholds.length && n>=thresholds[stage])stage++;
            VillageProgress.Snapshot v=view();
            assertEquals(n,v.earned);assertEquals(n,v.available);assertEquals(0,v.todayEarned);
            assertEquals(stage,v.stage);assertEquals(stage<thresholds.length?thresholds[stage]:-1,v.nextThreshold);
        }
    }

    @Test public void futureRecordsBecomeEligibleWhenLocalDateArrivesWithoutDoubleGrantOnClockRollback() throws Exception {
        java.util.TimeZone original=java.util.TimeZone.getDefault();
        try {
            java.util.TimeZone east=java.util.TimeZone.getTimeZone("GMT+14:00");
            java.util.TimeZone west=java.util.TimeZone.getTimeZone("GMT-12:00");
            java.util.TimeZone.setDefault(east);String next=Store.today();
            java.util.TimeZone.setDefault(west);assertTrue(next.compareTo(Store.today())>0);
            assertEquals(0,view().earned);
            set(next,"mood",3);assertEquals(0,view().earned);
            java.util.TimeZone.setDefault(east);assertEquals(1,view().earned);assertEquals(1,view().todayEarned);
            java.util.TimeZone.setDefault(west);assertEquals(1,view().earned);assertEquals(0,view().todayEarned);
            java.util.TimeZone.setDefault(east);assertEquals(1,view().earned);
        } finally { java.util.TimeZone.setDefault(original); }
    }

    @Test public void decorationsAreOptionalPermanentFixedPriceAndDontDrainLifetime() throws Exception {
        assertFalse(VillageProgress.buy(c,"flowerbed"));assertFalse(VillageProgress.buy(c,"unknown"));
        assertFalse(VillageProgress.buy(c,null));assertFalse(view().hasDecoration("unknown"));
        List<VillageProgress.Decoration> cat=VillageProgress.decorations();
        assertEquals(3,cat.size());assertEquals("flowerbed",cat.get(0).id);assertEquals(2,cat.get(0).cost);
        assertEquals("lantern",cat.get(1).id);assertEquals(3,cat.get(1).cost);
        assertEquals("bench",cat.get(2).id);assertEquals(4,cat.get(2).cost);
        for(int n=0;n<9;n++)set(LocalDate.parse(today).minusDays(n).toString(),"mood",2);
        assertTrue(VillageProgress.buy(c,"lantern"));assertEquals(6,view().available);
        assertFalse(VillageProgress.buy(c,"lantern"));assertEquals(6,view().available);
        assertTrue(VillageProgress.buy(c,"flowerbed"));assertTrue(VillageProgress.buy(c,"bench"));
        assertEquals(9,view().earned);assertEquals(0,view().available);assertEquals(3,view().stage);
        for(VillageProgress.Decoration d:cat)assertTrue(view().hasDecoration(d.id));
        set(today,"mood",JSONObject.NULL);assertEquals(9,view().earned);assertEquals(0,view().available);
    }

    @Test public void concurrentNotificationWritesAndDecorTapsNeverDoubleChargeOrLoseLeaves() throws Exception {
        set(yesterday,"mood",2);set(yesterday,"walkMinutes",0);
        ExecutorService pool=Executors.newFixedThreadPool(4);
        List<Callable<Boolean>> work=new ArrayList<>();
        for(int i=0;i<12;i++) {
            work.add(()->VillageProgress.buy(c,"flowerbed"));
            work.add(()->{Store.saveMedication(c,today,"morning","",8,"taken");return false;});
            work.add(()->{view();return false;});
        }
        try {
            int purchases=0;
            for(Future<Boolean> job:pool.invokeAll(work,10,TimeUnit.SECONDS))if(job.get())purchases++;
            assertEquals(1,purchases);
        } finally { pool.shutdownNow(); }
        assertEquals(3,view().earned);assertEquals(1,view().available);assertEquals(1,view().todayEarned);
    }
}
