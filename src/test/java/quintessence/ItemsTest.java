package quintessence;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ItemsTest {

    @Test
    void testIronOreHardness() {
        assertEquals(1, Balance.IRON_ORE_HARDNESS, "Durezza del minerale di ferro deve essere 1 (§2)");
    }

    @Test
    void testCopperOreHardness() {
        assertEquals(1, Balance.COPPER_ORE_HARDNESS, "Durezza del minerale di rame deve essere 1 (§2)");
    }

    @Test
    void testIronCost() {
        assertEquals(1.0f, Balance.IRON_COST, 1e-6f, "Costo di costruzione ferro raffinato deve essere 1.0f (§2)");
    }

    @Test
    void testBrineViscosity() {
        assertEquals(0.55f, Balance.BRINE_VISCOSITY, 1e-6f, "Viscosità salamoia deve essere 0.55f (§3.1)");
        assertTrue(Balance.BRINE_VISCOSITY >= 0.0f && Balance.BRINE_VISCOSITY <= 1.0f, "Viscosità deve essere nel range 0.0-1.0");
    }

    @Test
    void testBrineTemperature() {
        assertEquals(0.5f, Balance.BRINE_TEMPERATURE, 1e-6f, "Temperatura salamoia deve essere 0.5f (§3.1)");
    }
}

