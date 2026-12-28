package quintessence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import quintessence.world.production.Tier5ProcessModel;

import static org.junit.jupiter.api.Assertions.*;

class Tier5ProcessModelTest {

    @Test
    @DisplayName("Stechiometria Surge Alloy calcola i cicli completi su 3 Cu + 3 Si + 4 Pb + 2 Ti")
    void testSurgeAlloyCraftableCycles() {
        assertEquals(0, Tier5ProcessModel.surgeAlloyCraftableCycles(2, 3, 4, 2));
        assertEquals(0, Tier5ProcessModel.surgeAlloyCraftableCycles(3, 2, 4, 2));
        assertEquals(0, Tier5ProcessModel.surgeAlloyCraftableCycles(3, 3, 3, 2));
        assertEquals(0, Tier5ProcessModel.surgeAlloyCraftableCycles(3, 3, 4, 1));
        assertEquals(1, Tier5ProcessModel.surgeAlloyCraftableCycles(3, 3, 4, 2));
        assertEquals(2, Tier5ProcessModel.surgeAlloyCraftableCycles(9, 6, 12, 8));
        assertEquals(0, Tier5ProcessModel.surgeAlloyCraftableCycles(-3, 3, 4, 2));
    }

    @Test
    @DisplayName("Potenza baie 4x4 scala tra modalità T4 e T5 senza valori negativi o NaN")
    void testBayPowerScaling() {
        assertEquals(1200.0f, Tier5ProcessModel.bayPowerKw(false, 1200.0f, 3200.0f), 1e-6f);
        assertEquals(3200.0f, Tier5ProcessModel.bayPowerKw(true, 1200.0f, 3200.0f), 1e-6f);
        assertEquals(0.0f, Tier5ProcessModel.bayPowerKw(true, 1200.0f, -50.0f), 1e-6f);
        assertEquals(0.0f, Tier5ProcessModel.bayPowerKw(false, Float.NaN, 3200.0f), 1e-6f);
    }

    @Test
    @DisplayName("Cascata T4 -> T5 accetta solo il macromodulo richiesto e blocca duplicati o tipi errati")
    void testTier5CascadePayloadChecks() {
        assertTrue(Tier5ProcessModel.isTier5CascadeSatisfied(null, null));
        assertFalse(Tier5ProcessModel.isTier5CascadeSatisfied("heavy-mech-frame", null));
        assertFalse(Tier5ProcessModel.isTier5CascadeSatisfied("heavy-mech-frame", "avionics-guidance-module"));
        assertTrue(Tier5ProcessModel.isTier5CascadeSatisfied("heavy-mech-frame", "heavy-mech-frame"));

        assertFalse(Tier5ProcessModel.canAcceptBayInputPayload(null, null, "heavy-mech-frame"));
        assertTrue(Tier5ProcessModel.canAcceptBayInputPayload("heavy-mech-frame", null, "heavy-mech-frame"));
        assertFalse(Tier5ProcessModel.canAcceptBayInputPayload("heavy-mech-frame", "heavy-mech-frame", "heavy-mech-frame"));
        assertFalse(Tier5ProcessModel.canAcceptBayInputPayload("heavy-mech-frame", null, "superconducting-coil"));
    }
}
