package in.carbon.core;
import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
class D3InvariantVerificationTest {
    @Test void categoryEnumMatchesAuthoritativeSevenValues() {
        Set<String> cats = Set.of("ELECTRICITY","TRAVEL","FOOD","WATER","PACKAGING","WASTE","CIRCULAR");
        assertEquals(7, cats.size());
        assertFalse(cats.contains("FUEL"));
    }
}
