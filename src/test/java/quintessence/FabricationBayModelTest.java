package quintessence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import quintessence.world.production.FabricationBayModel;
import quintessence.world.production.FabricationBayModel.BayRecipeId;
import quintessence.world.production.FabricationBayModel.BayType;

import static org.junit.jupiter.api.Assertions.*;

class FabricationBayModelTest {

    @Test
    @DisplayName("Catalogo ricette baie 4x4 assegna macromoduli T4, wafer di silicio e cascata T5 (§4.3)")
    void testBayRecipesAndValidation() {
        assertEquals(3, FabricationBayModel.recipesForBay(BayType.MECHANICAL_WORKSHOP).size());
        assertEquals(3, FabricationBayModel.recipesForBay(BayType.CLEAN_ROOM).size());
        assertEquals(3, FabricationBayModel.recipesForBay(BayType.ORDNANCE_YARD).size());
        assertTrue(FabricationBayModel.recipesForBay(null).isEmpty());

        assertTrue(FabricationBayModel.isValidSelection(BayType.MECHANICAL_WORKSHOP, BayRecipeId.HEAVY_MECH_FRAME));
        assertTrue(FabricationBayModel.isValidSelection(BayType.MECHANICAL_WORKSHOP, BayRecipeId.COLOSSAL_CHASSIS));
        assertTrue(FabricationBayModel.isValidSelection(BayType.CLEAN_ROOM, BayRecipeId.SUPERCONDUCTING_COIL));
        assertTrue(FabricationBayModel.isValidSelection(BayType.ORDNANCE_YARD, BayRecipeId.DIRECTED_BEAM_PROJECTOR));
        assertFalse(FabricationBayModel.isValidSelection(BayType.CLEAN_ROOM, BayRecipeId.HEAVY_MECH_FRAME));
        assertFalse(FabricationBayModel.isValidSelection(BayType.ORDNANCE_YARD, BayRecipeId.SILICON_WAFER));
        assertFalse(FabricationBayModel.isValidSelection(BayType.CLEAN_ROOM, BayRecipeId.COLOSSAL_CHASSIS));
        assertFalse(BayRecipeId.SILICON_WAFER.outputsMacromodule);
        assertTrue(BayRecipeId.AVIONICS_GUIDANCE.outputsMacromodule);

        assertEquals("avionics-guidance-module", BayRecipeId.SUPERCONDUCTING_COIL.requiredPayloadInputId);
        assertEquals("heavy-mech-frame", BayRecipeId.COLOSSAL_CHASSIS.requiredPayloadInputId);
        assertEquals("superconducting-coil", BayRecipeId.DIRECTED_BEAM_PROJECTOR.requiredPayloadInputId);
        assertTrue(FabricationBayModel.isTier5Recipe(BayRecipeId.SUPERCONDUCTING_COIL));
        assertFalse(FabricationBayModel.isTier5Recipe(BayRecipeId.AVIONICS_GUIDANCE));
        assertFalse(FabricationBayModel.isTier5Recipe(null));
    }

    @Test
    @DisplayName("Regola a due fattori accetta ordine diretto e invertito")
    void testTwoFactorComposition() {
        assertTrue(FabricationBayModel.isTwoFactorSatisfied(
            "heavy-mech-frame", "kinetic-turret-module", "heavy-mech-frame", "kinetic-turret-module"));
        assertTrue(FabricationBayModel.isTwoFactorSatisfied(
            "heavy-mech-frame", "kinetic-turret-module", "kinetic-turret-module", "heavy-mech-frame"));
        assertFalse(FabricationBayModel.isTwoFactorSatisfied(
            "heavy-mech-frame", "kinetic-turret-module", "heavy-mech-frame", "heavy-mech-frame"));
        assertFalse(FabricationBayModel.isTwoFactorSatisfied(
            "heavy-mech-frame", "kinetic-turret-module", null, "kinetic-turret-module"));
    }

    @Test
    @DisplayName("Silo 4x4 limita lo stoccaggio ai soli buffer ridotti")
    void testSiloCapacityLimit() {
        assertTrue(FabricationBayModel.canAcceptPayloadIntoSilo(0, 12));
        assertTrue(FabricationBayModel.canAcceptPayloadIntoSilo(11, 12));
        assertFalse(FabricationBayModel.canAcceptPayloadIntoSilo(12, 12));
        assertFalse(FabricationBayModel.canAcceptPayloadIntoSilo(-1, 12));
        assertFalse(FabricationBayModel.canAcceptPayloadIntoSilo(0, 0));
    }
}
