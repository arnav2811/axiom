package in.carbon.core;

import java.math.BigDecimal;
import java.util.Optional;

/** Voluntary projection of a directly supplied own-room reading for one household utility. */
public final class OwnDataView {
    public record OwnReading(BigDecimal quantity, String unit) { }

    private OwnReading current;

    /** A new grant replaces any previous reading, even if the new request fails validation. */
    public OwnReading grant(Activity householdUtility, BigDecimal directlySupplied) {
        revoke();
        if (householdUtility == null || householdUtility.scope() != Scope.HOUSEHOLD
                || (householdUtility.category() != Category.ELECTRICITY
                && householdUtility.category() != Category.WATER)) {
            throw new IllegalArgumentException("Select a household electricity or water record.");
        }
        CarbonService.requireNonNegative(directlySupplied, "Directly supplied own quantity");
        if (directlySupplied.compareTo(householdUtility.quantity()) > 0) {
            throw new IllegalArgumentException("Own quantity exceeds the selected household quantity.");
        }
        current = new OwnReading(directlySupplied, householdUtility.category().unit());
        return current;
    }

    public Optional<OwnReading> current() {
        return Optional.ofNullable(current);
    }

    public void revoke() {
        current = null;
    }
}
