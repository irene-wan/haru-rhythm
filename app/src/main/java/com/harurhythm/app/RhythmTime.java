package com.harurhythm.app;

import java.time.*;
import java.time.zone.ZoneRules;
import java.util.List;

/** Calendar-day operations shared by the reminder and its local JVM checks. */
public final class RhythmTime {
    private RhythmTime() {}

    public static ZonedDateTime next(ZonedDateTime now, int hour, int minute) {
        LocalTime requested = LocalTime.of(hour, minute);
        LocalDate day = now.toLocalDate();
        // Only the first occurrence of an ambiguous local hour is scheduled; never two alerts.
        ZonedDateTime candidate = at(day, requested, now.getZone());
        return candidate.isAfter(now) ? candidate : at(day.plusDays(1), requested, now.getZone());
    }
    private static ZonedDateTime at(LocalDate day, LocalTime time, ZoneId zone) {
        LocalDateTime local = day.atTime(time);
        ZoneRules rules = zone.getRules();
        List<ZoneOffset> offsets = rules.getValidOffsets(local);
        // Clock jumps forward: notify at the first valid time after the gap.
        if (offsets.isEmpty()) return rules.getTransition(local).getDateTimeAfter().atZone(zone);
        return ZonedDateTime.ofLocal(local, zone, offsets.get(0));
    }
    /** Evening occurrences can still be recorded until 06:00 next day. This is only a
     * diary/notification window, never medication timing advice. */
    static boolean overnightEligible(String type,int scheduledHour) {
        return "MEDICATION".equals(type) && scheduledHour>=17 && scheduledHour<=23;
    }
    static boolean overnight(String type,int scheduledHour,LocalDate scheduledDay,ZonedDateTime now) {
        return overnightEligible(type,scheduledHour) && now.toLocalDate().equals(scheduledDay.plusDays(1))
                && now.toLocalTime().isBefore(LocalTime.of(6,0));
    }
    static boolean reminderDateValid(String type,int scheduledHour,LocalDate scheduledDay,ZonedDateTime now) {
        return now.toLocalDate().equals(scheduledDay) || overnight(type,scheduledHour,scheduledDay,now);
    }
    static ZonedDateTime reminderExpiry(String type,int scheduledHour,LocalDate scheduledDay,ZoneId zone) {
        return scheduledDay.plusDays(1).atTime(overnightEligible(type,scheduledHour)?LocalTime.of(6,0):LocalTime.MIDNIGHT).atZone(zone);
    }
    public static int hour24(int dialHour, boolean afternoon) {
        if (dialHour < 1 || dialHour > 12) throw new IllegalArgumentException("hour must be 1..12");
        return (dialHour % 12) + (afternoon ? 12 : 0);
    }
    public static int overnightMinutes(int bh, int bm, int wh, int wm) {
        int bed = LocalTime.of(bh, bm).toSecondOfDay()/60;
        int wake = LocalTime.of(wh, wm).toSecondOfDay()/60;
        return Math.floorMod(wake-bed, 24*60);
    }
}
