package quintessence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import quintessence.world.power.FusionReactorModel;
import quintessence.world.power.FusionReactorModel.FusionSnapshot;
import quintessence.world.power.FusionReactorModel.ReactorState;

import static org.junit.jupiter.api.Assertions.*;

class FusionReactorModelTest {

    @Test
    @DisplayName("Innesco (priming) richiede esattamente 2 bobine superconduttrici 2x2")
    void testPrimingThresholds() {
        assertFalse(FusionReactorModel.isPrimed(-1));
        assertFalse(FusionReactorModel.isPrimed(0));
        assertFalse(FusionReactorModel.isPrimed(1));
        assertTrue(FusionReactorModel.isPrimed(2));
        assertTrue(FusionReactorModel.isPrimed(3));

        assertTrue(FusionReactorModel.canAcceptCoil(0));
        assertTrue(FusionReactorModel.canAcceptCoil(1));
        assertFalse(FusionReactorModel.canAcceptCoil(2));
        assertFalse(FusionReactorModel.canAcceptCoil(-1));
    }

    @Test
    @DisplayName("Reattore non innescato resta UNPRIMED anche con idrogeno e criofluid")
    void testUnprimedDoesNotIgnite() {
        FusionSnapshot s = FusionReactorModel.step(FusionSnapshot.initial(), true, true, true, 5.0f);
        assertEquals(0, s.primedCoils);
        assertFalse(s.plasmaActive);
        assertFalse(s.quenchedThisStep);
        assertEquals(0.0f, s.quenchHeat, 1e-6f);
        assertEquals(ReactorState.UNPRIMED, FusionReactorModel.classifyState(s, true));
        assertEquals(0.0f, FusionReactorModel.productionEfficiency(s, true, true, true), 1e-6f);
    }

    @Test
    @DisplayName("Reattore innescato a freddo senza criofluid resta PRIMED_IDLE senza subire quench")
    void testColdStandbyWithoutCryoDoesNotQuench() {
        FusionSnapshot primed = new FusionSnapshot(2, false, 0.0f, false, 0);
        FusionSnapshot after = FusionReactorModel.step(primed, true, true, false, 10.0f);
        assertEquals(2, after.primedCoils);
        assertFalse(after.plasmaActive);
        assertFalse(after.quenchedThisStep);
        assertEquals(0, after.quenchCount);
        assertEquals(ReactorState.PRIMED_IDLE, FusionReactorModel.classifyState(after, false));
        assertEquals(0.0f, FusionReactorModel.productionEfficiency(after, true, true, false), 1e-6f);
    }

    @Test
    @DisplayName("Ciclo nominale attivo genera piena efficienza e mantiene calore quench a 0")
    void testActiveNominalOperation() {
        FusionSnapshot primed = new FusionSnapshot(2, false, 0.0f, false, 0);
        FusionSnapshot active = FusionReactorModel.step(primed, true, true, true, 1.0f);
        assertEquals(2, active.primedCoils);
        assertTrue(active.plasmaActive);
        assertFalse(active.quenchedThisStep);
        assertEquals(0.0f, active.quenchHeat, 1e-6f);
        assertEquals(ReactorState.ACTIVE, FusionReactorModel.classifyState(active, true));
        assertEquals(1.0f, FusionReactorModel.productionEfficiency(active, true, true, true), 1e-6f);
    }

    @Test
    @DisplayName("Esaurimento idrogeno con criofluid presente spegne il plasma senza distruggere le bobine")
    void testHydrogenLossIsCleanFlameout() {
        FusionSnapshot active = new FusionSnapshot(2, true, 0.2f, false, 0);
        FusionSnapshot after = FusionReactorModel.step(active, true, false, true, 1.0f);
        assertEquals(2, after.primedCoils);
        assertFalse(after.plasmaActive);
        assertFalse(after.quenchedThisStep);
        assertEquals(0.0f, after.quenchHeat, 1e-6f);
        assertEquals(0, after.quenchCount);
        assertEquals(ReactorState.PRIMED_IDLE, FusionReactorModel.classifyState(after, true));
    }

    @Test
    @DisplayName("Interruzione criofluid a plasma attivo causa quench, distrugge bobine e richiede re-priming")
    void testCryoLossTriggersQuenchAndDestroysCoils() {
        FusionSnapshot active = new FusionSnapshot(2, true, 0.0f, false, 0);
        FusionSnapshot warming = FusionReactorModel.step(active, true, true, false, 1.5f);
        assertEquals(2, warming.primedCoils);
        assertTrue(warming.quenchHeat > 0.4f && warming.quenchHeat < 0.6f);
        assertFalse(warming.quenchedThisStep);
        assertEquals(ReactorState.QUENCHING, FusionReactorModel.classifyState(warming, false));
        assertEquals(0.0f, FusionReactorModel.productionEfficiency(warming, true, true, false), 1e-6f);

        FusionSnapshot quenched = FusionReactorModel.step(warming, true, true, false, 2.0f);
        assertEquals(0, quenched.primedCoils);
        assertFalse(quenched.plasmaActive);
        assertEquals(0.0f, quenched.quenchHeat, 1e-6f);
        assertTrue(quenched.quenchedThisStep);
        assertEquals(1, quenched.quenchCount);
        assertEquals(ReactorState.UNPRIMED, FusionReactorModel.classifyState(quenched, false));

        // Passo successivo: flag quenchedThisStep si resetta
        FusionSnapshot postQuench = FusionReactorModel.step(quenched, true, true, true, 1.0f);
        assertFalse(postQuench.quenchedThisStep);
        assertEquals(1, postQuench.quenchCount);
        assertEquals(0, postQuench.primedCoils);
    }

    @Test
    @DisplayName("Ripristino criofluid prima del limite salva le bobine e raffredda il reattore")
    void testCryoRecoveryBeforeQuenchSavesCoils() {
        FusionSnapshot active = new FusionSnapshot(2, true, 0.0f, false, 0);
        FusionSnapshot warming = FusionReactorModel.step(active, true, true, false, 1.5f);
        FusionSnapshot recovered = FusionReactorModel.step(warming, true, true, true, 3.0f);
        assertEquals(2, recovered.primedCoils);
        assertTrue(recovered.plasmaActive);
        assertEquals(0.0f, recovered.quenchHeat, 1e-6f);
        assertFalse(recovered.quenchedThisStep);
        assertEquals(0, recovered.quenchCount);
    }

    @Test
    @DisplayName("Input null, dt negativo o NaN gestiti senza eccezioni né corruzione stato")
    void testInvalidInputsSanitized() {
        FusionSnapshot safe = FusionReactorModel.step(null, true, true, true, Float.NaN);
        assertNotNull(safe);
        assertEquals(0, safe.primedCoils);
        assertEquals(0.0f, safe.quenchHeat, 1e-6f);

        FusionSnapshot primed = new FusionSnapshot(2, true, 0.4f, false, 0);
        FusionSnapshot negDt = FusionReactorModel.step(primed, true, true, false, -5.0f);
        assertEquals(0.4f, negDt.quenchHeat, 1e-6f);
        assertFalse(negDt.quenchedThisStep);

        FusionSnapshot nanHeat = new FusionSnapshot(2, true, Float.NaN, false, 0);
        FusionSnapshot fixed = FusionReactorModel.step(nanHeat, true, true, true, 1.0f);
        assertEquals(0.0f, fixed.quenchHeat, 1e-6f);
    }
}
