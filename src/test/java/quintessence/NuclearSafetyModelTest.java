package quintessence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import quintessence.world.power.NuclearSafetyModel;

import static org.junit.jupiter.api.Assertions.*;

class NuclearSafetyModelTest {

    @Test
    @DisplayName("Surriscaldamento reattore fissione porta al meltdown senza criofluid o con scorie piene")
    void testFissionHeatAndMeltdown() {
        float heat = 0.0f;
        heat = NuclearSafetyModel.stepCoreHeat(heat, true, false, false, 10.0f);
        assertEquals(0.5f, heat, 1e-5f);
        assertFalse(NuclearSafetyModel.isMeltdownTriggered(heat));

        heat = NuclearSafetyModel.stepCoreHeat(heat, true, true, false, 5.0f);
        assertEquals(0.1f, heat, 1e-5f);

        heat = NuclearSafetyModel.stepCoreHeat(heat, true, true, true, 20.0f);
        assertEquals(1.0f, heat, 1e-5f);
        assertTrue(NuclearSafetyModel.isMeltdownTriggered(heat));

        assertEquals(0.6f, NuclearSafetyModel.stepCoreHeat(1.0f, false, false, false, 5.0f), 1e-5f);
    }

    @Test
    @DisplayName("Vasca scorie bolle a secco dopo 30s senza acqua purificata")
    void testWastePoolBoilout() {
        float dry = NuclearSafetyModel.stepPoolBoilTimer(0.0f, true, false, 15.0f);
        assertEquals(15.0f, dry, 1e-5f);
        assertFalse(NuclearSafetyModel.isPoolBoiloutTriggered(dry));

        dry = NuclearSafetyModel.stepPoolBoilTimer(dry, true, true, 5.0f);
        assertEquals(5.0f, dry, 1e-5f);

        dry = NuclearSafetyModel.stepPoolBoilTimer(dry, true, false, 30.0f);
        assertEquals(30.0f, dry, 1e-5f);
        assertTrue(NuclearSafetyModel.isPoolBoiloutTriggered(dry));
    }

    @Test
    @DisplayName("Cratere fallout vincolato a 12-16 tile e geometria circolare corretta (Dec. 0004)")
    void testFalloutCraterBounds() {
        assertEquals(12, NuclearSafetyModel.clampFalloutRadius(4));
        assertEquals(14, NuclearSafetyModel.clampFalloutRadius(14));
        assertEquals(16, NuclearSafetyModel.clampFalloutRadius(25));

        assertTrue(NuclearSafetyModel.isWithinCrater(0, 0, 14));
        assertTrue(NuclearSafetyModel.isWithinCrater(14, 0, 14));
        assertFalse(NuclearSafetyModel.isWithinCrater(15, 0, 14));
        assertFalse(NuclearSafetyModel.isWithinCrater(10, 10, 14));
        assertFalse(NuclearSafetyModel.isWithinCrater(0, 0, 0));
    }

    @Test
    @DisplayName("Bonifica Hazmat con Soda Caustica è 3.5x più rapida dell'Acqua Purificata (Dec. 0004)")
    void testHazmatDecontaminationRates() {
        float waterRate = NuclearSafetyModel.decontaminateRate(false, true);
        float sodaRate = NuclearSafetyModel.decontaminateRate(true, false);
        assertEquals(0.0f, NuclearSafetyModel.decontaminateRate(false, false), 1e-6f);
        assertEquals(3.5f, sodaRate / waterRate, 1e-5f);

        float p = NuclearSafetyModel.advanceDecontamination(0.0f, true, false, 3.0f);
        assertEquals(1.0f, p, 1e-5f);
    }
}
