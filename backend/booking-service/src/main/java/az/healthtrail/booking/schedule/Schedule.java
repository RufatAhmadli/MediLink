package az.healthtrail.booking.schedule;

import az.healthtrail.shared.domain.BaseEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.DayOfWeek;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/** A doctor's weekly working hours. The id is the doctor's practitioner id, e.g. {@code pr-hasanova}. */
@Entity
@Table(name = "practitioner_schedules")
@Getter
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Schedule extends BaseEntity {

    /** Used for doctors who have no schedule yet. */
    public static final ZoneId DEFAULT_ZONE = ZoneId.of("Asia/Baku");

    private String practitionerName;

    private String organizationId;

    private String timeZone;

    @Builder.Default
    @ElementCollection
    @CollectionTable(name = "weekly_hours", joinColumns = @JoinColumn(name = "schedule_id"))
    private List<WorkingHours> hours = new ArrayList<>();

    public ZoneId zone() {
        return ZoneId.of(timeZone);
    }

    /** The hours worked on that day, earliest first; empty on a day off. */
    public List<WorkingHours> hoursOn(DayOfWeek day) {
        return hours.stream().filter(h -> h.dayOfWeek() == day.getValue())
                .sorted(Comparator.comparing(WorkingHours::opensAt)).toList();
    }

    @Override
    protected String idPrefix() {
        return "pr";
    }
}
