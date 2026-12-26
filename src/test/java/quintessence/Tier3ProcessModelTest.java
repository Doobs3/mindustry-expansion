package quintessence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import quintessence.world.production.Tier3ProcessModel;

import static org.junit.jupiter.api.Assertions.*;

class Tier3ProcessModelTest {

    @ParameterizedTest(name = "purified={0}, brine={1} -> efficiency={2}")
    @CsvSource({
        "false, false, 0.00",
        "false, true,  0.65",
        "true,  false, 1.00",
        "true,  true,  0.65"
    })
    @DisplayName("Efficienza Pneumatic Drill condizionata da acqua purificata/salamoia (§9.2.E)")
    void testPneumaticDrillEfficiency(boolean hasPurified, boolean hasBrine, float expected) {
        assertEquals(expected, Tier3ProcessModel.computePneumaticDrillEfficiency(hasPurified, hasBrine), 1e-5f);
    }

    @ParameterizedTest(name = "hasLpg={0}, hasOzone={1} -> mult={2}")
    @CsvSource({
        "false, false, 0.00",
        "false, true,  0.00",
        "true,  false, 1.00",
        "true,  true,  1.25"
    })
    @DisplayName("Booster Ozono su Turbina a Gas GPL (§5.1)")
    void testGasTurbineMultiplier(boolean hasLpg, boolean hasOzone, float expected) {
        assertEquals(expected, Tier3ProcessModel.computeGasTurbineMultiplier(hasLpg, hasOzone), 1e-5f);
    }
}
