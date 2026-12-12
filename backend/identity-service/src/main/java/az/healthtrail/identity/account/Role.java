package az.healthtrail.identity.account;

import java.util.Locale;

/** What a login can do. Each role has its own profile table: patients, practitioners or lab_staff. */
public enum Role {
    PATIENT,
    DOCTOR,
    LAB_STAFF;

    /** The value the frontend uses: "patient", "doctor" or "lab". */
    public String clientName() {
        return this == LAB_STAFF ? "lab" : name().toLowerCase(Locale.ROOT);
    }
}
