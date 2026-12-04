package in.carbon.core;

import java.math.BigDecimal;
import java.util.Objects;

/** An offline preset carries a quantity in the category's unit. */
public record EntryPreset(Category category, BigDecimal quantity) {
    private static final EntryPreset ELECTRICITY_FIXTURE =
            new EntryPreset(Category.ELECTRICITY, new BigDecimal("120"));

    public EntryPreset {
        Objects.requireNonNull(category, "Category");
        Activity.requireValidQuantity(category, quantity);
    }

    public static EntryPreset electricityFixture() {
        return ELECTRICITY_FIXTURE;
    }

    public String unit() {
        return category.unit();
    }
}
