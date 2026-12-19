package az.healthtrail.shared.mapping;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.mapstruct.Mapping;

/**
 * Put on a MapStruct method that builds a new entity: leaves the fields {@code BaseEntity} manages itself
 * (creation and update times, the saved flag) to JPA.
 */
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.METHOD)
@Mapping(target = "createdAt", ignore = true)
@Mapping(target = "updatedAt", ignore = true)
@Mapping(target = "persisted", ignore = true)
public @interface ToNewEntity {
}
