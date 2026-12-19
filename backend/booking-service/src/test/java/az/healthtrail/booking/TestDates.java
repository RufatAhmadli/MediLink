package az.healthtrail.booking;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.time.Instant;

/** Dates far enough ahead that demo appointments and the one-hour notice never get in the way. */
public final class TestDates {

    public static final ZoneId BAKU = ZoneId.of("Asia/Baku");

    private TestDates() {
    }

    /** The given day of the week, {@code weeksAhead} weeks after next week; each test picks its own week. */
    public static LocalDate in(int weeksAhead, DayOfWeek day) {
        return LocalDate.now(BAKU).with(TemporalAdjusters.next(DayOfWeek.MONDAY)).plusWeeks(weeksAhead).with(day);
    }

    public static Instant baku(LocalDate day, int hour, int minute) {
        return day.atTime(LocalTime.of(hour, minute)).atZone(BAKU).toInstant();
    }
}
