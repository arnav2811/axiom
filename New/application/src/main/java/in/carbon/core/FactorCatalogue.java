package in.carbon.core;

import java.math.BigDecimal;

/** Bundled model assumptions offered in Increment 1. */
public final class FactorCatalogue {
    private static final Factor ELECTRICITY_FIXTURE = new Factor(
            new BigDecimal("0.820"), "kWh", "CO2E",
            "Footprint Lens D3 synthetic electricity fixture", "2026",
            "Bengaluru, India (fictional household)", "Purchased household electricity use only",
            FactorStatus.ILLUSTRATIVE);

    private FactorCatalogue() { }

    public static Factor electricityFixture() {
        return ELECTRICITY_FIXTURE;
    }
}
