package az.healthtrail.identity.organization;

import static az.healthtrail.identity.organization.PlanFeature.ANALYTICS;
import static az.healthtrail.identity.organization.PlanFeature.DOCTOR_PORTAL;
import static az.healthtrail.identity.organization.PlanFeature.E_REFERRALS;
import static az.healthtrail.identity.organization.PlanFeature.FULL_HISTORY;
import static az.healthtrail.identity.organization.PlanFeature.RESULT_DELIVERY;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.Set;

/**
 * The subscription tiers from the business model (pillar 2). Each plan includes everything in the one below.
 * Prices are monthly list prices in AZN; Enterprise is the starting price ("299+").
 */
public enum Plan {
    STARTER("79.00", EnumSet.of(RESULT_DELIVERY, DOCTOR_PORTAL)),
    PRO("152.00", EnumSet.of(RESULT_DELIVERY, DOCTOR_PORTAL, FULL_HISTORY, E_REFERRALS, ANALYTICS)),
    ENTERPRISE("299.00", EnumSet.allOf(PlanFeature.class));

    private final BigDecimal monthlyPriceAzn;
    private final Set<PlanFeature> features;

    Plan(String monthlyPriceAzn, EnumSet<PlanFeature> features) {
        this.monthlyPriceAzn = new BigDecimal(monthlyPriceAzn);
        this.features = Set.copyOf(features);
    }

    public BigDecimal monthlyPriceAzn() {
        return monthlyPriceAzn;
    }

    public Set<PlanFeature> features() {
        return features;
    }

    public boolean includes(PlanFeature feature) {
        return features.contains(feature);
    }
}
