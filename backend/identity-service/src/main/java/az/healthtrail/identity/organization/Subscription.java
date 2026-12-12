package az.healthtrail.identity.organization;

import az.healthtrail.shared.domain.BaseEntity;
import az.healthtrail.shared.domain.Ids;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * A clinic's or lab's paid plan. Old subscriptions are kept as billing history; the database
 * allows only one live (not cancelled) subscription per organization.
 */
@Entity
@Table(name = "subscriptions")
public class Subscription extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false, updatable = false)
    private Organization organization;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Plan plan;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private SubscriptionStatus status;

    /** Price agreed at signup; later list-price changes don't affect existing customers. */
    @Column(name = "monthly_price_azn", nullable = false, precision = 10, scale = 2)
    private BigDecimal monthlyPriceAzn;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "current_period_end", nullable = false)
    private Instant currentPeriodEnd;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    protected Subscription() {
        // for JPA
    }

    private Subscription(Organization organization, Plan plan, SubscriptionStatus status,
                         BigDecimal monthlyPriceAzn, Instant startedAt, Instant currentPeriodEnd) {
        super(Ids.newId("sub"));
        this.organization = Objects.requireNonNull(organization, "organization");
        this.plan = Objects.requireNonNull(plan, "plan");
        this.status = status;
        this.monthlyPriceAzn = Objects.requireNonNull(monthlyPriceAzn, "monthlyPriceAzn");
        this.startedAt = Objects.requireNonNull(startedAt, "startedAt");
        this.currentPeriodEnd = Objects.requireNonNull(currentPeriodEnd, "currentPeriodEnd");
        if (!currentPeriodEnd.isAfter(startedAt)) {
            throw new IllegalArgumentException("currentPeriodEnd must be after startedAt");
        }
    }

    /** A free pilot: nothing is charged until {@code trialEnd}. */
    public static Subscription trial(Organization organization, Plan plan, Instant start, Instant trialEnd) {
        return new Subscription(organization, plan, SubscriptionStatus.TRIAL, plan.monthlyPriceAzn(), start, trialEnd);
    }

    /** A paying subscription at the plan's current list price. */
    public static Subscription active(Organization organization, Plan plan, Instant start, Instant periodEnd) {
        return new Subscription(organization, plan, SubscriptionStatus.ACTIVE, plan.monthlyPriceAzn(), start, periodEnd);
    }

    public boolean isLive() {
        return status.isLive();
    }

    /** Whether this subscription currently unlocks a feature. A cancelled one unlocks nothing. */
    public boolean allows(PlanFeature feature) {
        return isLive() && plan.includes(feature);
    }

    public void cancel(Instant when) {
        if (status == SubscriptionStatus.CANCELLED) {
            return;
        }
        status = SubscriptionStatus.CANCELLED;
        cancelledAt = Objects.requireNonNull(when, "when");
    }

    public Organization getOrganization() {
        return organization;
    }

    public Plan getPlan() {
        return plan;
    }

    public SubscriptionStatus getStatus() {
        return status;
    }

    public BigDecimal getMonthlyPriceAzn() {
        return monthlyPriceAzn;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getCurrentPeriodEnd() {
        return currentPeriodEnd;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }
}
