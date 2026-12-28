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

    @Test
    void testPurifiedWaterProperties() {
        assertEquals(0.5f, Balance.PURIFIED_WATER_VISCOSITY, 1e-6f, "Viscosità acqua purificata deve essere 0.5f (§3.1)");
        assertEquals(0.5f, Balance.PURIFIED_WATER_TEMPERATURE, 1e-6f, "Temperatura acqua purificata deve essere 0.5f (§3.1)");
        assertEquals(0.5f, Balance.PURIFIED_WATER_HEAT_CAPACITY, 1e-6f, "Capacità refrigerante acqua purificata deve essere 0.5f (§3.1)");
        assertTrue(Balance.PURIFIED_WATER_VISCOSITY < Balance.BRINE_VISCOSITY,
            "L'acqua purificata deve avere viscosità inferiore alla salamoia non trattata");
    }

    @Test
    void testMineralSaltProperties() {
        assertEquals(0.8f, Balance.MINERAL_SALT_COST, 1e-6f, "Costo di costruzione sale minerale deve essere 0.8f (§4)");
        assertEquals(1, Balance.MINERAL_SALT_HARDNESS, "Durezza sale minerale deve essere 1 (§4)");
    }

    @Test
    void testSteelCost() {
        assertEquals(1.2f, Balance.STEEL_COST, 1e-6f, "Costo di costruzione acciaio deve essere 1.2f (§4.2)");
        assertTrue(Balance.STEEL_COST > Balance.IRON_COST,
            "L'acciaio è una lega T2 e deve avere costo superiore al ferro T1");
    }

    @Test
    void testSteamGasProperties() {
        assertEquals(0.85f, Balance.STEAM_TEMPERATURE, 1e-6f);
        assertEquals(0.60f, Balance.STEAM_HEAT_CAPACITY, 1e-6f);
        assertEquals(0.65f, Balance.EXHAUST_STEAM_TEMPERATURE, 1e-6f);
        assertEquals(0.40f, Balance.EXHAUST_STEAM_HEAT_CAPACITY, 1e-6f);
        assertTrue(Balance.STEAM_TEMPERATURE > Balance.EXHAUST_STEAM_TEMPERATURE,
            "Il vapore di processo ad alta pressione deve essere più caldo del vapore esausto");
    }

    @Test
    void testTier3ItemsAndFluidsProperties() {
        assertEquals(3, Balance.BAUXITE_HARDNESS);
        assertTrue(Balance.HARDENED_STEEL_COST > Balance.STEEL_COST);
        assertTrue(Balance.ALUMINIUM_COST > Balance.IRON_COST);
        assertTrue(Balance.BIOPLASTIC_COST > Balance.IRON_COST);
        assertTrue(Balance.BITUMEN_VISCOSITY > Balance.CRUDE_OIL_VISCOSITY);
        assertTrue(Balance.CRUDE_OIL_VISCOSITY > Balance.NAPHTHA_VISCOSITY);
        assertTrue(Balance.LPG_FLAMMABILITY > Balance.NAPHTHA_FLAMMABILITY);
        assertTrue(Balance.HYDROGEN_FLAMMABILITY > Balance.LPG_FLAMMABILITY);
    }

    @Test
    void testTier4ItemsAndFluidsProperties() {
        assertEquals(4, Balance.TITANIUM_ORE_HARDNESS);
        assertEquals(5, Balance.URANIUM_ORE_HARDNESS);
        assertTrue(Balance.TITANIUM_COST > Balance.STEEL_COST);
        assertTrue(Balance.CARBIDE_COST > Balance.TITANIUM_COST);
        assertTrue(Balance.CRYOFLUID_HEAT_CAPACITY > Balance.PURIFIED_WATER_HEAT_CAPACITY);
        assertTrue(Balance.CRYOFLUID_TEMPERATURE < Balance.HOT_CRYOFLUID_TEMPERATURE);
        assertTrue(Balance.RADIOACTIVE_WASTE_RADIOACTIVITY > Balance.URANIUM_ORE_RADIOACTIVITY);
    }

    @Test
    void testTier5ItemsAndPowerProperties() {
        assertTrue(Balance.SURGE_ALLOY_COST > Balance.CARBIDE_COST);
        assertEquals(20000.0f, Balance.FUSION_REACTOR_KW, 1e-4f);
        assertTrue(Balance.FUSION_REACTOR_KW > Balance.FISSION_PLANT_KW);
        assertEquals(2, Balance.FUSION_PRIMING_COILS_REQUIRED);
        assertEquals(3500.0f, Balance.SURGE_SMELTER_POWER_KW, 1e-4f);
        assertEquals(5000.0f, Balance.UNIT_ASSEMBLER_T5_POWER_KW, 1e-4f);
        assertTrue(Balance.PLASMA_COLOSSUS_T5_HEALTH > Balance.BALLISTIC_TANK_T4_HEALTH);
    }
}

