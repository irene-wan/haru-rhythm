package com.harurhythm.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Local village growth is a quiet acknowledgement of recording, not a measure of health.
 * A date/category is worth exactly one leaf, forever. Values, notes, doses and schedule IDs
 * are never copied to the ledger. These keys are not diary rows and never enter reports.
 */
public final class VillageProgress {
    private VillageProgress() {}

    private static final String ROOT = "village.v1.";
    private static final String DAY = ROOT + "seen:", TOTAL = ROOT + "total",
            THROUGH = ROOT + "reviewedThrough", OWN = ROOT + "decor:";
    private static final String FIRST_DAY = "0001-01-01";
    private static final int MED = 1, MIND = 2, REST = 4, OUTDOOR = 8;
    private static final int[] LEVELS = {0, 2, 5, 10, 18, 30, 50};

    public static final class Decoration {
        public final String id, name;
        public final int cost;
        private Decoration(String id, String name, int cost) {
            this.id = id; this.name = name; this.cost = cost;
        }
    }

    private static final List<Decoration> CATALOG = Collections.unmodifiableList(Arrays.asList(
            new Decoration("flowerbed", "꽃밭", 2),
            new Decoration("lantern", "등불", 3),
            new Decoration("bench", "벤치", 4)));

    public static List<Decoration> decorations() { return CATALOG; }

    public static final class Snapshot {
        public final int earned, available, stage, nextThreshold, todayEarned;
        private final int owned;

        private Snapshot(int earned, int available, int todayEarned, int owned) {
            this.earned = earned;
            this.available = available;
            this.todayEarned = todayEarned;
            this.owned = owned;
            int level = 1;
            while (level < LEVELS.length && earned >= LEVELS[level]) level++;
            this.stage = level;
            this.nextThreshold = level < LEVELS.length ? LEVELS[level] : -1;
        }

        public boolean hasDecoration(String id) {
            int index = catalogIndex(id);
            return index >= 0 && (owned & (1 << index)) != 0;
        }
    }

    private static int catalogIndex(String id) {
        for (int i = 0; i < CATALOG.size(); i++)
            if (CATALOG.get(i).id.equals(id)) return i;
        return -1;
    }

    private static boolean inRange(JSONObject row, String key, int low, int high) {
        Object value = row.opt(key);
        if (!(value instanceof Number)) return false; // missing, null, strings and booleans are not observations
        double n = ((Number) value).doubleValue();
        return n >= low && n <= high && n == Math.rint(n);
    }

    static int recordedCategories(JSONObject row) {
        int mask = 0;
        JSONArray meds = row.optJSONArray("meds");
        if (meds != null) for (int i = 0; i < meds.length(); i++) {
            JSONObject med = meds.optJSONObject(i);
            if (med == null) continue;
            String status = med.optString("status");
            if ("taken".equals(status) || "skipped".equals(status)) { mask |= MED; break; }
        }
        if (inRange(row, "mood", 1, 5) || inRange(row, "energy", 1, 5)
                || inRange(row, "pleasure", 1, 5)) mask |= MIND;
        if (inRange(row, "sleepMinutes", 0, 1440) || inRange(row, "bedHour", 0, 23)
                || inRange(row, "wakeHour", 0, 23)) mask |= REST;
        if (inRange(row, "walkMinutes", 0, 1440)
                || inRange(row, "sunlightMinutes", 0, 1440)) mask |= OUTDOOR;
        return mask;
    }

    private static int addMask(SharedPreferences prefs, SharedPreferences.Editor edit, String day, int mask) {
        if (mask == 0) return 0;
        int old = prefs.getInt(DAY + day, 0), added = mask & ~old;
        if (added != 0) edit.putInt(DAY + day, old | added);
        return Integer.bitCount(added);
    }

    /**
     * Called while Store.class is held. Mutations before/after editing are both considered:
     * immediately correcting or clearing a pre-upgrade record before the first home visit
     * must not lose its leaf. Persist the ledger atomically with the successful diary write.
     */
    static void accompanyDiaryWrite(SharedPreferences prefs, SharedPreferences.Editor edit,
                                   String day, int mask) {
        if (day.compareTo(FIRST_DAY) < 0 || day.compareTo(Store.today()) > 0) return;
        int delta = addMask(prefs, edit, day, mask);
        if (delta > 0) edit.putInt(TOTAL, prefs.getInt(TOTAL, 0) + delta);
    }

    private static int migrate(Context c, SharedPreferences prefs, SharedPreferences.Editor edit,
                               String from, String today) {
        int delta = 0;
        List<JSONObject> rows;
        try {
            rows = Store.getDays(c, from, today);
        } catch (IllegalStateException | IllegalArgumentException | ClassCastException damagedHistory) {
            // The optional village must not prevent opening the app for one unrelated unreadable
            // legacy row. Do not delete, replace, reinterpret or disclose any corrupt source data.
            for (String key : prefs.getAll().keySet()) {
                if (!key.startsWith("day:")) continue;
                String date = key.substring(4);
                if (date.compareTo(from) < 0 || date.compareTo(today) > 0) continue;
                JSONObject row;
                try { row = Store.getDay(c, date); }
                catch (IllegalStateException | IllegalArgumentException | ClassCastException badRow) { continue; }
                delta += addMask(prefs, edit, date, recordedCategories(row));
            }
            return delta;
        }
        for (JSONObject row : rows)
            delta += addMask(prefs, edit, row.optString("date"), recordedCategories(row));
        return delta;
    }

    private static Snapshot refreshed(Context c) {
        SharedPreferences prefs = Store.prefs(c);
        String today = Store.today(), cursor = prefs.getString(THROUGH, null);
        // Startup on upgrade reconciles all prior diary rows, on subsequent days only new dates.
        // If the device clock moved backwards, move the scan cursor back as well; accrued leaves stay.
        if (!today.equals(cursor)) {
            String from = cursor == null || cursor.compareTo(today) > 0 ? FIRST_DAY : cursor;
            SharedPreferences.Editor edit = prefs.edit();
            int delta = migrate(c, prefs, edit, from, today);
            if (delta > 0) edit.putInt(TOTAL, prefs.getInt(TOTAL, 0) + delta);
            edit.putString(THROUGH, today).apply();
        }

        int earned = prefs.getInt(TOTAL, 0), spent = 0, owned = 0;
        for (int i = 0; i < CATALOG.size(); i++) {
            Decoration item = CATALOG.get(i);
            if (prefs.getBoolean(OWN + item.id, false)) { owned |= 1 << i; spent += item.cost; }
        }
        return new Snapshot(earned, earned - spent, Integer.bitCount(prefs.getInt(DAY + today, 0)), owned);
    }

    public static Snapshot snapshot(Context c) {
        // Same lock as Store writers, including notification actions; no competing lock order.
        synchronized (Store.class) { return refreshed(c); }
    }

    public static boolean buy(Context c, String id) {
        int index = catalogIndex(id);
        if (index < 0) return false;
        synchronized (Store.class) {
            Snapshot now = refreshed(c);
            if (now.hasDecoration(id) || now.available < CATALOG.get(index).cost) return false;
            return Store.prefs(c).edit().putBoolean(OWN + id, true).commit();
        }
    }
}
