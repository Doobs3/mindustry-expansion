package quintessence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class BlocksBalanceTest {

    @Test
    @DisplayName("Verifica costanti energetiche Tier 1")
    void testPowerConstantsTier1() {
        assertEquals(20.0f, Balance.SOLAR_PANEL_KW, 1e-6f);
        assertEquals(150.0f, Balance.COAL_GENERATOR_KW, 1e-6f);
        assertEquals(0.55f, Balance.COAL_GEN_BRINE_EFFICIENCY, 1e-6f);
        assertTrue(Balance.COAL_GENERATOR_KW > Balance.SOLAR_PANEL_KW,
            "Il generatore termico a carbone deve erogare più potenza del pannello solare");
    }

    @Test
    @DisplayName("Verifica consumi elettrici estrazione Tier 1")
    void testExtractionPowerConsumption() {
        assertEquals(15.0f, Balance.DRILL_POWER_KW, 1e-6f);
        assertEquals(35.0f, Balance.PLASMA_BORE_POWER_KW, 1e-6f);
        assertTrue(Balance.PLASMA_BORE_POWER_KW > Balance.DRILL_POWER_KW,
            "Il perforatore a fascio plasma da parete consuma più energia della trivella meccanica");
    }

    @Test
    @DisplayName("Verifica tempi di ciclo fonderia Tier 1")
    void testSmelterCycleTimes() {
        assertEquals(60.0f, Balance.SMELTER_SMOKE_TIME, 1e-6f);
    }

    @ParameterizedTest(name = "Con salamoia={0}: potenza attesa {1} kW")
    @CsvSource({
        "false, 150.0",
        "true,  82.5"
    })
    @DisplayName("Calcolo resa FlexibleThermalGenerator (con e senza salamoia)")
    void testFlexibleThermalGeneratorOutput(boolean usingBrine, float expectedKw) {
        float nominalPower = Balance.kWToPower(Balance.COAL_GENERATOR_KW);
        float actualPower = usingBrine
            ? nominalPower * Balance.COAL_GEN_BRINE_EFFICIENCY
            : nominalPower;

        assertEquals(Balance.kWToPower(expectedKw), actualPower, 1e-5f);
    }
}

