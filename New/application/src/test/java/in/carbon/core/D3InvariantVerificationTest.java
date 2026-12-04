package in.carbon.core;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

class D3InvariantVerificationTest {
    @Test
    void categoryEnumMatchesTheSevenD3Categories() {
        Set<String> actual = Arrays.stream(Category.values())
                .map(Enum::name)
                .collect(Collectors.toSet());
        assertEquals(Set.of("ELECTRICITY", "TRAVEL", "FOOD", "WATER",
                "PACKAGING", "WASTE", "REPAIR_REUSE"), actual);
    }
}
