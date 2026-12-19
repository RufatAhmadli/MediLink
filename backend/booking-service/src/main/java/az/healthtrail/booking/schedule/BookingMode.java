package az.healthtrail.booking.schedule;

/** INSTANT visits are booked at once; REQUEST visits wait for the doctor to approve them. */
public enum BookingMode {
    INSTANT,
    REQUEST
}
