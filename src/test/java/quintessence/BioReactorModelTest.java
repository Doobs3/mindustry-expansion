package quintessence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import quintessence.world.production.BioReactorModel;
import quintessence.world.production.BioReactorModel.BioSpecialization;
import quintessence.world.production.BioReactorModel.CultureSnapshot;
import quintessence.world.production.BioReactorModel.CultureState;

import static org.junit.jupiter.api.Assertions.*;

class BioReactorModelTest {

    @ParameterizedTest(name = "clusterSize={0} -> bonus multiplier {1}")
    @CsvSource({
        "0, 1.00",
        "1, 1.00",
        "2, 1.05",
        "3, 1.10",
        "6, 1.25",
        "9, 1.25"
    })
    @DisplayName("Bonus efficienza cluster bio-celle (+5% per cella aggiuntiva, cap +25% a 6 celle)")
    void testClusterEfficiencyMultiplier(int clusterSize, float expected) {
        assertEquals(expected, BioReactorModel.clusterEfficiencyMultiplier(clusterSize), 1e-5f);
    }

    @Test
    @DisplayName("Regole di fusione ed ereditarietà specializzazione bio-celle (§6.1)")
    void testMergeAndSpecializationResolution() {
        assertFalse(BioReactorModel.canMerge(BioSpecialization.NONE, BioSpecialization.NONE));
        assertFalse(BioReactorModel.canMerge(BioSpecialization.BIOPLASTIC, BioSpecialization.BIOGAS));
        assertTrue(BioReactorModel.canMerge(BioSpecialization.BIOPLASTIC, BioSpecialization.BIOPLASTIC));

        assertEquals(
            BioSpecialization.BIOPLASTIC,
            BioReactorModel.resolveSpecializationOnPlace(BioSpecialization.NONE, BioSpecialization.NONE, BioSpecialization.BIOPLASTIC)
        );
        assertEquals(
            BioSpecialization.NONE,
            BioReactorModel.resolveSpecializationOnPlace(BioSpecialization.NONE, BioSpecialization.BIOPLASTIC, BioSpecialization.BIOGAS)
        );
        assertEquals(
            BioSpecialization.BIOGAS,
            BioReactorModel.resolveSpecializationOnPlace(BioSpecialization.BIOGAS, BioSpecialization.BIOPLASTIC)
        );
    }

    @Test
    @DisplayName("Macchina a stati coltura viva: nominale, stasi 10%, deperimento 30s e riavvio a shock 2x per 5s")
    void testCultureStateMachine() {
        CultureSnapshot init = CultureSnapshot.initial();

        CultureSnapshot nominal = BioReactorModel.stepCulture(init, true, false, 1.0f);
        assertEquals(CultureState.NOMINAL, nominal.state);
        assertEquals(1.0f, nominal.yieldFactor, 1e-5f);
        assertEquals(1.0f, nominal.nutrientFactor, 1e-5f);
        assertEquals(1.0f, nominal.powerMultiplier, 1e-5f);

        CultureSnapshot stasis = BioReactorModel.stepCulture(nominal, true, true, 1.0f);
        assertEquals(CultureState.STASIS, stasis.state);
        assertEquals(0.0f, stasis.yieldFactor, 1e-5f);
        assertEquals(0.10f, stasis.nutrientFactor, 1e-5f);

        CultureSnapshot drying = BioReactorModel.stepCulture(nominal, false, false, 15.0f);
        assertEquals(CultureState.DRYING, drying.state);
        assertEquals(15.0f, drying.drySeconds, 1e-5f);

        CultureSnapshot dormant = BioReactorModel.stepCulture(drying, false, false, 15.0f);
        assertEquals(CultureState.DORMANT, dormant.state);
        assertEquals(0.0f, dormant.yieldFactor, 1e-5f);

        CultureSnapshot shock = BioReactorModel.stepCulture(dormant, true, false, 2.0f);
        assertEquals(CultureState.SHOCK_RESTART, shock.state);
        assertEquals(2.0f, shock.powerMultiplier, 1e-5f);
        assertEquals(3.0f, shock.shockSeconds, 1e-5f);

        CultureSnapshot recovered = BioReactorModel.stepCulture(shock, true, false, 3.0f);
        assertEquals(CultureState.NOMINAL, recovered.state);
        assertEquals(1.0f, recovered.powerMultiplier, 1e-5f);
        assertEquals(1.0f, recovered.yieldFactor, 1e-5f);
    }
}
