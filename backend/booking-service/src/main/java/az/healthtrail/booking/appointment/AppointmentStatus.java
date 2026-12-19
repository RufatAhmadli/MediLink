package az.healthtrail.booking.appointment;

import java.util.Set;

public enum AppointmentStatus {
    /** Asked for; waits for the doctor to approve it. */
    PENDING,
    BOOKED,
    DECLINED,
    CANCELLED,
    FULFILLED;

    /** These hold their time, so nobody else can book it. */
    public static final Set<AppointmentStatus> HOLDING_TIME = Set.of(PENDING, BOOKED);

    /** What a doctor's day shows: everything except visits that were cancelled or declined. */
    public static final Set<AppointmentStatus> ON_AGENDA = Set.of(PENDING, BOOKED, FULFILLED);
}
