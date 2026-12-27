package quintessence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import quintessence.world.production.BioReactorModel.BioSpecialization;
import quintessence.world.production.OffshoreBioModel;
import quintessence.world.production.OffshoreBioModel.MarineSpecialization;

import static org.junit.jupiter.api.Assertions.*;

class OffshoreBioModelTest {

    @Test
    @DisplayName("Esclude lavorazioni pesanti a idrocarburi in mare (§6.3)")
    void testHydrocarbonsExcludedOffshore() {
        assertFalse(OffshoreBioModel.isAllowedOffshore(BioSpecialization.BIOPLASTIC));
        assertFalse(OffshoreBioModel.isAllowedOffshore(BioSpecialization.BIOGAS));
        assertFalse(OffshoreBioModel.isAllowedOffshore(BioSpecialization.NONE));
        assertTrue(OffshoreBioModel.isAllowedOffshore(BioSpecialization.BIOFILTER));
    }

    @Test
    @DisplayName("Biomassa algale sostituisce carbone solo nei processi consentiti (§4, §6.3)")
    void testAlgalBiomassSubstitutionRules() {
        assertTrue(OffshoreBioModel.canUseAlgalBiomassAsCoalSubstitute("thermal-generator"));
        assertTrue(OffshoreBioModel.canUseAlgalBiomassAsCoalSubstitute("nutrient-mixer"));
        assertTrue(OffshoreBioModel.canUseAlgalBiomassAsCoalSubstitute("bio-cell"));
        assertFalse(OffshoreBioModel.canUseAlgalBiomassAsCoalSubstitute("graphite-press"));
        assertFalse(OffshoreBioModel.canUseAlgalBiomassAsCoalSubstitute("steel-smelter"));
        assertFalse(OffshoreBioModel.canUseAlgalBiomassAsCoalSubstitute("silicon-arc-furnace"));
        assertFalse(OffshoreBioModel.canUseAlgalBiomassAsCoalSubstitute(null));
    }

    @Test
    @DisplayName("Bio-filtrazione marina recupera l'80% di acqua purificata e gestisce input non validi")
    void testMarineBioFiltrationRecovery() {
        assertEquals(0.16f, OffshoreBioModel.computeFilteredWaterOutput(0.20f), 1e-6f);
        assertEquals(0.0f, OffshoreBioModel.computeFilteredWaterOutput(0.0f), 1e-6f);
        assertEquals(0.0f, OffshoreBioModel.computeFilteredWaterOutput(-1.0f), 1e-6f);
        assertEquals(0.0f, OffshoreBioModel.computeFilteredWaterOutput(Float.NaN), 1e-6f);
        assertEquals(20.0f, OffshoreBioModel.marinePowerKw(MarineSpecialization.ALGAL_PHOTOLYSIS), 1e-6f);
        assertEquals(0.0f, OffshoreBioModel.marinePowerKw(null), 1e-6f);
    }
}
