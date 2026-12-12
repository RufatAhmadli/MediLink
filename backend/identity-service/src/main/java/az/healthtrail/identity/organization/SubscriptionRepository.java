package az.healthtrail.identity.organization;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SubscriptionRepository extends JpaRepository<Subscription, String> {

    /** The organization's current plan, if it is a partner. */
    @Query("""
            select s from Subscription s
            where s.organization.id = :organizationId
              and s.status <> az.healthtrail.identity.organization.SubscriptionStatus.CANCELLED
            """)
    Optional<Subscription> findLiveByOrganizationId(String organizationId);

    /** Ids of all organizations that are partners now, for listing many organizations with one query. */
    @Query("""
            select s.organization.id from Subscription s
            where s.status <> az.healthtrail.identity.organization.SubscriptionStatus.CANCELLED
            """)
    Set<String> findLiveOrganizationIds();

    /** Billing history, newest first. */
    List<Subscription> findByOrganizationIdOrderByStartedAtDesc(String organizationId);
}
