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
}

