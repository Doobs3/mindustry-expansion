package quintessence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import quintessence.world.liquid.HydraulicPressureModel;

import static org.junit.jupiter.api.Assertions.*;

class HydraulicPressureModelTest {

    @ParameterizedTest(name = "neighbor={0}, max={1}, isSource={2} -> {3}")
    @CsvSource({
        "0,  48, true,  48",
        "10, 48, true,  48",
        "48, 48, false, 47",
        "1,  48, false, 0",
        "0,  48, false, 0",
        "-3, 48, false, 0",
        "60, 48, false, 47",
        "10, 0,  true,  0"
    })
    @DisplayName("Propagazione locale discreta dei hop idraulici (§8)")
    void testComputeNextHops(int neighborHops, int maxHops, boolean isSource, int expected) {
        assertEquals(expected, HydraulicPressureModel.computeNextHops(neighborHops, maxHops, isSource));
    }

    @Test
    @DisplayName("Soglia flusso in avanti e frazione di pressione")
    void testFlowAndFraction() {
        assertFalse(HydraulicPressureModel.canFlowForward(0));
        assertFalse(HydraulicPressureModel.canFlowForward(-2));
        assertTrue(HydraulicPressureModel.canFlowForward(1));
        assertEquals(0.0f, HydraulicPressureModel.pressureFraction(0, 48), 1e-6f);
        assertEquals(0.5f, HydraulicPressureModel.pressureFraction(24, 48), 1e-6f);
        assertEquals(1.0f, HydraulicPressureModel.pressureFraction(99, 48), 1e-6f);
        assertEquals(0.0f, HydraulicPressureModel.pressureFraction(10, 0), 1e-6f);
    }

    @Test
    @DisplayName("Separazione netta tra pompa idraulica (solo liquidi) e compressore (solo gas)")
    void testAcceptsFluid() {
        assertTrue(HydraulicPressureModel.acceptsFluid(false, false));
        assertFalse(HydraulicPressureModel.acceptsFluid(false, true));
        assertFalse(HydraulicPressureModel.acceptsFluid(true, false));
        assertTrue(HydraulicPressureModel.acceptsFluid(true, true));
    }

    @Test
    @DisplayName("Valvola di sfogo serbatoio sopra soglia overflowRatio")
    void testTankOverflowVent() {
        assertEquals(0.0f, HydraulicPressureModel.computeTankOverflowVent(1400.0f, 1500.0f, 0.995f, 1.0f, 2.0f), 1e-5f);
        assertEquals(2.0f, HydraulicPressureModel.computeTankOverflowVent(1500.0f, 1500.0f, 0.995f, 1.0f, 2.0f), 1e-5f);
        assertEquals(0.5f, HydraulicPressureModel.computeTankOverflowVent(1493.0f, 1500.0f, 0.995f, 1.0f, 2.0f), 1e-5f);
        assertEquals(0.0f, HydraulicPressureModel.computeTankOverflowVent(Float.NaN, 1500.0f, 0.995f, 1.0f, 1.0f), 1e-5f);
        assertEquals(0.0f, HydraulicPressureModel.computeTankOverflowVent(1500.0f, 0.0f, 0.995f, 1.0f, 1.0f), 1e-5f);
    }
}
