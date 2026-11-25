package quintessence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TechTreeIntegrityTest {

    @Test
    @DisplayName("Verifica costanti costi di ricerca Tier 1")
    void testResearchCostConstants() {
        assertEquals(20, Balance.TECH_COST_CONVEYOR_IRON);
        assertEquals(50, Balance.TECH_COST_DRILL_IRON);
        assertEquals(80, Balance.TECH_COST_SMELTER_IRON);
        assertEquals(30, Balance.TECH_COST_POWER_NODE_COPPER);
        assertEquals(100, Balance.TECH_COST_COAL_GEN_IRON);

        assertTrue(Balance.TECH_COST_COAL_GEN_IRON > Balance.TECH_COST_SMELTER_IRON,
            "Il generatore termico deve avere un costo di ricerca superiore alla fonderia");
        assertTrue(Balance.TECH_COST_SMELTER_IRON > Balance.TECH_COST_DRILL_IRON,
            "La fonderia deve avere un costo di ricerca superiore alla trivella");
        assertTrue(Balance.TECH_COST_DRILL_IRON > Balance.TECH_COST_CONVEYOR_IRON,
            "La trivella deve avere un costo di ricerca superiore al nastro trasportatore");
    }

    @Test
    @DisplayName("Verifica costanti costi di ricerca Tier 2 Fase 1")
    void testResearchCostConstantsTier2() {
        assertEquals(80, Balance.TECH_COST_DESALINATOR_IRON);
        assertEquals(60, Balance.TECH_COST_DESALINATOR_COPPER);
        assertEquals(90, Balance.TECH_COST_SILICON_FURNACE_IRON);
        assertEquals(70, Balance.TECH_COST_SILICON_FURNACE_COPPER);

        assertTrue(Balance.TECH_COST_SILICON_FURNACE_IRON >= Balance.TECH_COST_DESALINATOR_IRON,
            "La fornace silicio ha costo di ricerca uguale o superiore al dissalatore");
    }

    @Test
    @DisplayName("Verifica costanti costi di ricerca Tier 2 Fase 2 (M2-2)")
    void testResearchCostConstantsTier2Phase2() {
        assertEquals(100, Balance.TECH_COST_STEEL_SMELTER_IRON);
        assertEquals(40, Balance.TECH_COST_STEEL_SMELTER_SILICON);
        assertEquals(80, Balance.TECH_COST_GRAPHITE_PRESS_IRON);
        assertEquals(50, Balance.TECH_COST_GRAPHITE_PRESS_COPPER);
        assertEquals(90, Balance.TECH_COST_GLASS_KILN_IRON);
        assertEquals(40, Balance.TECH_COST_GLASS_KILN_SALT);
        assertEquals(30, Balance.TECH_COST_STEEL_CONVEYOR_STEEL);
        assertEquals(20, Balance.TECH_COST_STEEL_CONVEYOR_METAGLASS);
        assertEquals(30, Balance.TECH_COST_STEEL_CONDUIT_STEEL);
        assertEquals(30, Balance.TECH_COST_STEEL_CONDUIT_METAGLASS);
    }

    @Test
    @DisplayName("Verifica costanti costi di ricerca Tier 2 Fase 3 (M2-3)")
    void testResearchCostConstantsTier2Phase3() {
        assertEquals(70, Balance.TECH_COST_SODIUM_BATTERY_IRON);
        assertEquals(50, Balance.TECH_COST_SODIUM_BATTERY_SALT);
        assertEquals(50, Balance.TECH_COST_FLYWHEEL_STEEL);
        assertEquals(30, Balance.TECH_COST_FLYWHEEL_SILICON);
        assertEquals(40, Balance.TECH_COST_BREAKER_STEEL);
        assertEquals(35, Balance.TECH_COST_BREAKER_SILICON);
        assertEquals(45, Balance.TECH_COST_DUMP_LOAD_STEEL);
        assertEquals(40, Balance.TECH_COST_DUMP_LOAD_GRAPHITE);
    }

    @Test
    @DisplayName("Verifica costanti costi di ricerca Tier 2 Fase 4 (M2-4)")
    void testResearchCostConstantsTier2Phase4() {
        assertEquals(90, Balance.TECH_COST_HIGH_PRESSURE_PLANT_STEEL);
        assertEquals(60, Balance.TECH_COST_HIGH_PRESSURE_PLANT_METAGLASS);
        assertEquals(50, Balance.TECH_COST_HIGH_PRESSURE_PLANT_SILICON);
        assertEquals(60, Balance.TECH_COST_STEAM_TURBINE_STEEL);
        assertEquals(70, Balance.TECH_COST_STEAM_TURBINE_COPPER);
        assertEquals(50, Balance.TECH_COST_COOLING_TOWER_STEEL);
        assertEquals(50, Balance.TECH_COST_COOLING_TOWER_METAGLASS);
        assertEquals(35, Balance.TECH_COST_STEEL_BEAM_NODE_STEEL);
        assertEquals(25, Balance.TECH_COST_STEEL_BEAM_NODE_SILICON);
        assertEquals(80, Balance.TECH_COST_STEEL_BEAM_TOWER_STEEL);
        assertEquals(50, Balance.TECH_COST_STEEL_BEAM_TOWER_GRAPHITE);
    }
}

