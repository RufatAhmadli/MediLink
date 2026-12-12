package az.healthtrail.identity.organization;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PlanTest {

    @Test
    void pricesMatchTheBusinessModel() {
        assertThat(Plan.STARTER.monthlyPriceAzn()).isEqualByComparingTo(new BigDecimal("79"));
        assertThat(Plan.PRO.monthlyPriceAzn()).isEqualByComparingTo(new BigDecimal("152"));
        assertThat(Plan.ENTERPRISE.monthlyPriceAzn()).isEqualByComparingTo(new BigDecimal("299"));
    }

    @Test
    void eachPlanIncludesEverythingInTheOneBelow() {
        assertThat(Plan.PRO.features()).containsAll(Plan.STARTER.features());
        assertThat(Plan.ENTERPRISE.features()).containsAll(Plan.PRO.features());
    }

    @Test
    void testOrderingNeedsPro() {
        assertThat(Plan.STARTER.includes(PlanFeature.E_REFERRALS)).isFalse();
        assertThat(Plan.PRO.includes(PlanFeature.E_REFERRALS)).isTrue();
    }

    @Test
    void labSystemIntegrationIsEnterpriseOnly() {
        assertThat(Plan.PRO.includes(PlanFeature.LIS_HIS_API)).isFalse();
        assertThat(Plan.ENTERPRISE.includes(PlanFeature.LIS_HIS_API)).isTrue();
    }
}
