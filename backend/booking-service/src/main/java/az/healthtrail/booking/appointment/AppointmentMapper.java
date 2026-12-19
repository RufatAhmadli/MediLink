package az.healthtrail.booking.appointment;

import az.healthtrail.shared.mapping.SharedMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = SharedMapperConfig.class)
public interface AppointmentMapper {

    AppointmentDto toDto(Appointment appointment);
}
