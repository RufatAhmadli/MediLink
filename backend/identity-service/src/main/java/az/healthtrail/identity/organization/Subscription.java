package az.healthtrail.identity.organization;

import az.healthtrail.shared.domain.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * A clinic's or lab's paid plan. Cancelled subscriptions stay as billing history;
 * the database allows only one live subscription per organization.
 */
@Entity
@Table(name = "subscriptions")
@Getter
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Subscription extends BaseEntity {

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(updatable = false)
    private Organization organization;

    @NotNull
    @Enumerated(EnumType.STRING)
    private Plan plan;

    @NotNull
    @Enumerated(EnumType.STRING)
    private SubscriptionStatus status;

    /** Price agreed at signup; later list-price changes don't affect existing customers. */
    @NotNull
    @PositiveOrZero
    @Digits(integer = 8, fraction = 2)
    private BigDecimal monthlyPriceAzn;

    @NotNull
    private Instant startedAt;

    @NotNull
    private Instant currentPeriodEnd;

    private Instant cancelledAt;

    /** A free pilot: nothing is charged until {@code trialEnd}. */
    public static Subscription trial(Organization organization, Plan plan, Instant start, Instant trialEnd) {
        return start(organization, plan, SubscriptionStatus.TRIAL, start, trialEnd);
    }

    /** A paying subscription at the plan's current list price. */
    public static Subscription active(Organization organization, Plan plan, Instant start, Instant periodEnd) {
        return start(organization, plan, SubscriptionStatus.ACTIVE, start, periodEnd);
    }

    private static Subscription start(Organization organization, Plan plan, SubscriptionStatus status,
                                      Instant start, Instant periodEnd) {
        return builder()
                .organization(organization)
                .plan(plan)
                .status(status)
                .monthlyPriceAzn(plan.monthlyPriceAzn())
                .startedAt(start)
                .currentPeriodEnd(periodEnd)
                .build();
    }

    public boolean isLive() {
        return status.isLive();
    }

    /** Whether this subscription unlocks a feature now. A cancelled one unlocks nothing. */
    public boolean allows(PlanFeature feature) {
        return isLive() && plan.includes(feature);
    }

    public void cancel(Instant when) {
        if (isLive()) {
            status = SubscriptionStatus.CANCELLED;
            cancelledAt = when;
        }
    }

    @AssertTrue(message = "currentPeriodEnd must be after startedAt")
    boolean isPeriodValid() {
        return startedAt == null || currentPeriodEnd == null || currentPeriodEnd.isAfter(startedAt);
    }

    @Override
    protected String idPrefix() {
        return "sub";
    }
}
