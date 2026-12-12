package az.healthtrail.shared.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Transient;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.springframework.data.domain.Persistable;

/**
 * Base for every entity: a readable string id such as {@code pt-elshad}, plus creation and update times.
 * If no id is given, one is generated from {@link #idPrefix()} when the entity is first saved.
 */
@Getter
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@MappedSuperclass
public abstract class BaseEntity implements Persistable<String> {

    @Id
    @EqualsAndHashCode.Include
    @Column(updatable = false)
    private String id;

    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    /** Ids are assigned by the application, so Spring Data can't tell new from existing; this flag does. */
    @Transient
    @Getter(AccessLevel.NONE)
    private boolean persisted;

    /** Prefix for generated ids, e.g. {@code "pt"} for patients. */
    protected abstract String idPrefix();

    @Override
    public boolean isNew() {
        return !persisted;
    }

    @PrePersist
    void assignIdIfMissing() {
        if (id == null) {
            id = Ids.newId(idPrefix());
        }
    }

    @PostLoad
    @PostPersist
    void markPersisted() {
        persisted = true;
    }
}
