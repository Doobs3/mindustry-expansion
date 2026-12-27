package quintessence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import quintessence.world.production.Tier4ProcessModel;

import static org.junit.jupiter.api.Assertions.*;

class Tier4ProcessModelTest {

    @Test
    @DisplayName("Resa idrometallurgica bauxite 2.5x, riciclo bio-filtro 80% e chiller criogenico 100%")
    void testTier4YieldsAndRecovery() {
        assertEquals(2.5f, Tier4ProcessModel.bauxiteWetVsDryMultiplier(), 1e-6f);
        assertEquals(0.20f, Tier4ProcessModel.bioFilterWaterRecovered(0.25f), 1e-6f);
        assertEquals(0.0f, Tier4ProcessModel.bioFilterWaterRecovered(-1.0f), 1e-6f);
        assertEquals(0.30f, Tier4ProcessModel.cryoChillerOutput(0.30f), 1e-6f);
        assertEquals(0.0f, Tier4ProcessModel.cryoChillerOutput(Float.NaN), 1e-6f);
    }

    @Test
    @DisplayName("Regola Non-Core esclude chemical-slag e radioactive-waste")
    void testNonCoreEnforcement() {
        assertFalse(Tier4ProcessModel.isCoreStorageAllowed("chemical-slag"));
        assertFalse(Tier4ProcessModel.isCoreStorageAllowed("radioactive-waste"));
        assertFalse(Tier4ProcessModel.isCoreStorageAllowed(null));
        assertTrue(Tier4ProcessModel.isCoreStorageAllowed("titanium"));
        assertTrue(Tier4ProcessModel.isCoreStorageAllowed("iron"));
    }
}
