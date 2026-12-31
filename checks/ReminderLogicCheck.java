import com.harurhythm.app.RhythmTime;
import java.time.*;

/** Local JVM checks (no Android SDK or private data). */
public class ReminderLogicCheck {
    static int n;
    static void expect(Object actual,Object expected){
        n++;
        if(!java.util.Objects.equals(actual,expected))throw new AssertionError("check "+n+": "+actual+" != "+expected);
    }
    public static void main(String[] args){
        expect(RhythmTime.hour24(12,false),0);expect(RhythmTime.hour24(12,true),12);
        expect(RhythmTime.hour24(1,true),13);expect(RhythmTime.hour24(11,false),11);
        expect(RhythmTime.overnightMinutes(23,30,7,15),465);
        expect(RhythmTime.overnightMinutes(1,0,8,30),450);
        expect(RhythmTime.overnightMinutes(0,0,0,0),0);
        expect(RhythmTime.confirmed("ㅇㅇ"),true);expect(RhythmTime.confirmed(" 네 "),true);
        expect(RhythmTime.confirmed("아니요"),false);expect(RhythmTime.confirmed("아직 안먹음"),false);expect(RhythmTime.confirmed(null),false);
        ZoneId k=ZoneId.of("Asia/Seoul"), nys=ZoneId.of("America/New_York");
        ZonedDateTime a=ZonedDateTime.of(2026,12,31,11,59,0,0,k);
        expect(RhythmTime.next(a,12,0),ZonedDateTime.of(2026,12,31,12,0,0,0,k));
        expect(RhythmTime.next(a.plusMinutes(1),12,0),ZonedDateTime.of(2027,1,1,12,0,0,0,k));
        expect(RhythmTime.next(ZonedDateTime.of(2027,3,14,0,0,0,0,nys),2,30),ZonedDateTime.of(2027,3,14,3,0,0,0,nys));
        ZonedDateTime repeated=ZonedDateTime.of(2027,11,7,1,30,0,0,nys).withEarlierOffsetAtOverlap();
        expect(RhythmTime.next(repeated.minusMinutes(1),1,30),repeated);
        expect(RhythmTime.next(repeated.plusMinutes(1),1,30).toLocalDate(),LocalDate.of(2027,11,8));
        System.out.println("Reminder logic: "+n+" checks passed.");
    }
}
