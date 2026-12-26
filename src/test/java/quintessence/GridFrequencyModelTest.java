package quintessence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import quintessence.world.power.GridFrequencyModel;

import static org.junit.jupiter.api.Assertions.*;

class GridFrequencyModelTest {

    private static float simulateSeconds(
        float initialFreq,
        float producedKw,
        float neededKw,
        float chemicalStored,
        float chemicalCapacity,
        int flywheels,
        float totalSeconds
    ) {
        float freq = initialFreq;
        int steps = Math.round(totalSeconds * 60.0f);
        float dt = 1.0f / 60.0f;
        for (int i = 0; i < steps; i++) {
            freq = GridFrequencyModel.step(
                freq, producedKw, neededKw, chemicalStored, chemicalCapacity, flywheels, dt
            );
        }
        return freq;
    }

    @Test
    @DisplayName("Equilibrio nominale mantiene frequenza a 1.0")
    void testBalancedGridStaysNominal() {
        float freq = simulateSeconds(1.0f, 150.0f, 150.0f, 0.0f, 0.0f, 0, 5.0f);
        assertEquals(1.0f, freq, 1e-4f);
    }

    @Test
    @DisplayName("Sovraccarico senza volano né batteria scende sotto 0.85 entro 2.5s")
    void testUnprotectedOverloadDropsFast() {
        float freqAfter25s = simulateSeconds(1.0f, 75.0f, 100.0f, 0.0f, 0.0f, 0, 2.5f);
        assertTrue(freqAfter25s < 0.85f, "Senza volani la frequenza deve scendere sotto 0.85 entro 2.5s, got=" + freqAfter25s);
    }

    @Test
    @DisplayName("Volano smorza i transitori tra 5 e 10 secondi (§5.1 / §5.4)")
    void testFlywheelDampsTransientBetween5And10Seconds() {
        float freqAt3s = simulateSeconds(1.0f, 75.0f, 100.0f, 0.0f, 0.0f, 1, 3.0f);
        float freqAt10s = simulateSeconds(1.0f, 75.0f, 100.0f, 0.0f, 0.0f, 1, 10.0f);

        assertTrue(freqAt3s >= 0.85f, "Con 1 volano deve reggere oltre 3s sopra 0.85, got=" + freqAt3s);
        assertTrue(freqAt10s < 0.85f, "Con deficit persistente di 25% deve scendere sotto 0.85 entro 10s, got=" + freqAt10s);
    }

    @Test
    @DisplayName("Accumulatore a Ioni di Sodio carico sostiene deficit medio sopra 0.85")
    void testSodiumBatteryHoldsMediumDeficitAboveTripThreshold() {
        float freq = simulateSeconds(1.0f, 100.0f, 150.0f, 900.0f, 1500.0f, 0, 4.0f);
        assertTrue(freq >= 0.90f && freq <= 1.0f,
            "Batteria al 60% deve sostenere la rete tra 0.90 e 1.00, got=" + freq);
    }

    @Test
    @DisplayName("Accumulatore sotto riserva critica (<= 15%) lascia calare la frequenza")
    void testDepletedSodiumBatteryDropsBelowTripThreshold() {
        float freq = simulateSeconds(1.0f, 75.0f, 100.0f, 100.0f, 1500.0f, 0, 3.0f);
        assertTrue(freq < 0.85f,
            "Sotto la riserva del 15% il sezionatore deve poter intervenire, got=" + freq);
    }

    @Test
    @DisplayName("Soglia di sgancio e isteresi di riarmo del Sezionatore (§5.4)")
    void testBreakerTripAndHysteresisReclose() {
        assertTrue(GridFrequencyModel.shouldBreakerTrip(0.84f, 0.85f));
        assertFalse(GridFrequencyModel.shouldBreakerTrip(0.85f, 0.85f));
        assertFalse(GridFrequencyModel.shouldBreakerReclose(0.90f, 0.95f));
        assertTrue(GridFrequencyModel.shouldBreakerReclose(0.95f, 0.95f));
    }

    @ParameterizedTest(name = "freq={0} -> dumpLoad={1} kW")
    @CsvSource({
        "1.00, 0.0",
        "1.02, 0.0",
        "1.085, 250.0",
        "1.15, 500.0",
        "1.25, 500.0"
    })
    @DisplayName("Dissipatore di carico proporzionale sopra 1.02")
    void testDumpLoadProportionalDemand(float freq, float expectedKw) {
        float demand = GridFrequencyModel.computeDumpLoadDemandKw(freq, 500.0f);
        assertEquals(expectedKw, demand, 1e-2f);
    }

    @Test
    @DisplayName("Rilevamento brownout sotto 80% (§5.4)")
    void testBrownoutDetection() {
        assertTrue(GridFrequencyModel.isBrownout(0.799f));
        assertFalse(GridFrequencyModel.isBrownout(0.80f));
        assertFalse(GridFrequencyModel.isBrownout(1.0f));
    }

    @Test
    @DisplayName("Rilevamento sovrafrequenza critica sopra 115% (§5.4, §9.1)")
    void testOverfrequencyDetection() {
        assertFalse(GridFrequencyModel.isOverfrequency(1.0f));
        assertFalse(GridFrequencyModel.isOverfrequency(1.15f));
        assertTrue(GridFrequencyModel.isOverfrequency(1.151f));
        assertTrue(GridFrequencyModel.isOverfrequency(1.25f));
        assertFalse(GridFrequencyModel.isOverfrequency(Float.NaN));
    }

    @ParameterizedTest(name = "freq={0} -> timeScale={1}")
    @CsvSource({
        "1.00, 1.00",
        "0.80, 1.00",
        "0.40, 0.575",
        "0.00, 0.15",
        "-0.5, 0.15"
    })
    @DisplayName("Brownout (<80%) riduce la velocità operativa delle macchine fino al minimo di sicurezza")
    void testBrownoutTimeScale(float freq, float expectedScale) {
        assertEquals(expectedScale, GridFrequencyModel.computeBrownoutTimeScale(freq), 1e-3f);
    }

    @ParameterizedTest(name = "freq={0} -> overfreqDps={1}")
    @CsvSource({
        "1.00, 0.0",
        "1.15, 0.0",
        "1.20, 2.5",
        "1.25, 5.0",
        "2.00, 5.0"
    })
    @DisplayName("Sovrafrequenza (>115%) applica danno progressivo proporzionale all'eccesso")
    void testOverfrequencyDamagePerSec(float freq, float expectedDps) {
        assertEquals(expectedDps, GridFrequencyModel.computeOverfrequencyDamagePerSec(freq), 1e-3f);
    }

    @Test
    @DisplayName("Effetti brownout e sovrafrequenza sicuri su NaN/Infinity")
    void testGridEffectNonFiniteInputs() {
        assertEquals(1.0f, GridFrequencyModel.computeBrownoutTimeScale(Float.NaN), 1e-6f);
        assertEquals(0.0f, GridFrequencyModel.computeOverfrequencyDamagePerSec(Float.NaN), 1e-6f);
        assertEquals(0.0f, GridFrequencyModel.computeOverfrequencyDamagePerSec(Float.NEGATIVE_INFINITY), 1e-6f);
    }

    @Test
    @DisplayName("Limiti temporali, input nulli e clamp frequenze")
    void testEdgeCasesAndClamping() {
        assertEquals(1.0f, GridFrequencyModel.step(1.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0, 0.0f), 1e-6f);
        float idle = GridFrequencyModel.step(0.9f, 0.0f, 0.0f, 0.0f, 0.0f, -1, 1.0f);
        assertTrue(Float.isFinite(idle) && idle >= 0.0f && idle <= 1.25f);
        float high = GridFrequencyModel.step(1.24f, 1000.0f, 10.0f, 0.0f, 0.0f, 0, 5.0f);
        assertTrue(high <= Balance.GRID_MAX_FREQUENCY);
        assertEquals(70, GridFrequencyModel.clampThresholdPercent(40));
        assertEquals(95, GridFrequencyModel.clampThresholdPercent(99));
        assertEquals(85, GridFrequencyModel.clampThresholdPercent(85));
    }
}
