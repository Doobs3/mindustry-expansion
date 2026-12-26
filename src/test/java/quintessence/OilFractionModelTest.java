package quintessence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import quintessence.world.production.OilFractionModel;

import static org.junit.jupiter.api.Assertions.*;

class OilFractionModelTest {

    @ParameterizedTest(name = "total={0}, heaviness={1} -> lpg={2}, naphtha={3}, bitumen={4}")
    @CsvSource({
        "0.30, 0.0,  0.135, 0.120, 0.045",
        "0.30, 0.5,  0.090, 0.120, 0.090",
        "0.30, 1.0,  0.045, 0.120, 0.135",
        "0.30, -0.5, 0.135, 0.120, 0.045",
        "0.30, 1.8,  0.045, 0.120, 0.135"
    })
    @DisplayName("Conservazione di massa e split lineare delle frazioni di grezzo (§3.2)")
    void testComputeFractions(float total, float heaviness, float expLpg, float expNaphtha, float expBitumen) {
        OilFractionModel.FractionRates rates = OilFractionModel.computeFractions(total, heaviness);
        assertEquals(expLpg, rates.lpg, 1e-5f);
        assertEquals(expNaphtha, rates.naphtha, 1e-5f);
        assertEquals(expBitumen, rates.bitumen, 1e-5f);
        assertEquals(total, rates.lpg + rates.naphtha + rates.bitumen, 1e-5f);
    }

    @Test
    @DisplayName("Input invalidi o NaN nella distillazione restituiscono portate sicure")
    void testInvalidInputs() {
        OilFractionModel.FractionRates zero = OilFractionModel.computeFractions(0.0f, 0.5f);
        assertEquals(0.0f, zero.lpg, 1e-6f);
        assertEquals(0.0f, zero.naphtha, 1e-6f);
        assertEquals(0.0f, zero.bitumen, 1e-6f);

        OilFractionModel.FractionRates neg = OilFractionModel.computeFractions(-1.0f, 0.2f);
        assertEquals(0.0f, neg.lpg, 1e-6f);

        OilFractionModel.FractionRates nanTotal = OilFractionModel.computeFractions(Float.NaN, 0.2f);
        assertEquals(0.0f, nanTotal.naphtha, 1e-6f);

        OilFractionModel.FractionRates nanHeav = OilFractionModel.computeFractions(0.30f, Float.NaN);
        assertEquals(0.090f, nanHeav.lpg, 1e-5f);
        assertEquals(0.120f, nanHeav.naphtha, 1e-5f);
        assertEquals(0.090f, nanHeav.bitumen, 1e-5f);
    }

    @Test
    @DisplayName("Pesantezza per settore deterministica in [0, 1] e default 0.5 per sectorId negativo")
    void testSectorHeaviness() {
        assertEquals(0.5f, OilFractionModel.sectorHeaviness(-1), 1e-6f);
        float first = OilFractionModel.sectorHeaviness(10);
        float again = OilFractionModel.sectorHeaviness(10);
        assertEquals(first, again, 1e-6f);
        for (int s = 0; s < 50; s++) {
            float h = OilFractionModel.sectorHeaviness(s);
            assertTrue(h >= 0.0f && h <= 1.0f, "Pesantezza fuori range per settore " + s + ": " + h);
        }
    }
}
