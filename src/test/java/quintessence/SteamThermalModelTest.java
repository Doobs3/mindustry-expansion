package quintessence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import quintessence.world.power.SteamThermalModel;

import static org.junit.jupiter.api.Assertions.*;

class SteamThermalModelTest {

    @ParameterizedTest(name = "hasPurifiedWater={0}, hasBrine={1} -> efficiency={2}")
    @CsvSource({
        "true,  false, 1.0",
        "false, true,  0.0",
        "true,  true,  0.0",
        "false, false, 0.0"
    })
    @DisplayName("Centrale ad Alta Pressione: accetta sola acqua purificata e stalla con salamoia (§5.1, §5.2)")
    void testHighPressurePlantFluidTolerance(boolean hasPurifiedWater, boolean hasBrine, float expectedEfficiency) {
        assertEquals(expectedEfficiency, SteamThermalModel.computeHighPressureEfficiency(hasPurifiedWater, hasBrine), 1e-6f);
    }

    @ParameterizedTest(name = "hasPurifiedWater={0}, hasBrine={1} -> coalEfficiency={2}")
    @CsvSource({
        "false, false, 0.0",
        "false, true,  0.55",
        "true,  false, 1.0",
        "true,  true,  0.55"
    })
    @DisplayName("Generatore a Carbone T1: 0% a secco, 55% salamoia, 100% acqua purificata (§5.1, §9.1)")
    void testCoalGeneratorFluidEfficiency(boolean hasPurifiedWater, boolean hasBrine, float expectedEfficiency) {
        assertEquals(expectedEfficiency, SteamThermalModel.computeCoalGeneratorEfficiency(hasPurifiedWater, hasBrine), 1e-6f);
    }

    @Test
    @DisplayName("Cogenerazione forni: consumo acqua e uscita vapore nominali proporzionali a efficiency * deltaTicks")
    void testCogenerationNominalStep() {
        SteamThermalModel.CogenerationStep step = SteamThermalModel.computeCogenerationStep(
            1.0f,
            10.0f,
            10.0f,
            Balance.SILICON_FURNACE_COOLING_WATER,
            Balance.SILICON_FURNACE_STEAM_OUTPUT,
            2.0f
        );
        assertEquals(0.05f, step.waterConsumed, 1e-6f);
        assertEquals(0.05f, step.steamProduced, 1e-6f);
    }

    @Test
    @DisplayName("Cogenerazione limitata da acqua parziale o backpressure vapore conserva massa e non blocca")
    void testCogenerationWaterAndBackpressureLimits() {
        SteamThermalModel.CogenerationStep limitedWater = SteamThermalModel.computeCogenerationStep(
            1.0f,
            0.0125f,
            10.0f,
            0.025f,
            0.025f,
            1.0f
        );
        assertEquals(0.0125f, limitedWater.waterConsumed, 1e-6f);
        assertEquals(0.0125f, limitedWater.steamProduced, 1e-6f);

        SteamThermalModel.CogenerationStep limitedSteamSpace = SteamThermalModel.computeCogenerationStep(
            1.0f,
            10.0f,
            0.010f,
            0.025f,
            0.025f,
            1.0f
        );
        assertEquals(0.010f, limitedSteamSpace.waterConsumed, 1e-6f);
        assertEquals(0.010f, limitedSteamSpace.steamProduced, 1e-6f);

        SteamThermalModel.CogenerationStep fullBackpressure = SteamThermalModel.computeCogenerationStep(
            1.0f,
            10.0f,
            0.0f,
            0.025f,
            0.025f,
            1.0f
        );
        assertEquals(0.0f, fullBackpressure.waterConsumed, 1e-6f);
        assertEquals(0.0f, fullBackpressure.steamProduced, 1e-6f);
    }

    @Test
    @DisplayName("Cogenerazione con input invalidi o nulli restituisce zero senza NaN")
    void testCogenerationInvalidAndZeroInputs() {
        SteamThermalModel.CogenerationStep zeroEff = SteamThermalModel.computeCogenerationStep(0.0f, 10.0f, 10.0f, 0.025f, 0.025f, 1.0f);
        assertEquals(0.0f, zeroEff.waterConsumed, 1e-6f);
        assertEquals(0.0f, zeroEff.steamProduced, 1e-6f);

        SteamThermalModel.CogenerationStep zeroDt = SteamThermalModel.computeCogenerationStep(1.0f, 10.0f, 10.0f, 0.025f, 0.025f, 0.0f);
        assertEquals(0.0f, zeroDt.waterConsumed, 1e-6f);
        assertEquals(0.0f, zeroDt.steamProduced, 1e-6f);

        SteamThermalModel.CogenerationStep nanInput = SteamThermalModel.computeCogenerationStep(Float.NaN, 10.0f, 10.0f, 0.025f, 0.025f, Float.POSITIVE_INFINITY);
        assertEquals(0.0f, nanInput.waterConsumed, 1e-6f);
        assertEquals(0.0f, nanInput.steamProduced, 1e-6f);
    }

    @Test
    @DisplayName("Recupero cogenerativo forni T2 compreso nel range di specifica 15%-25% (§5.2)")
    void testCogenerationRecoveryRatioWithinSpecRange() {
        float siliconRecovery = SteamThermalModel.computeCogenerationRecoveryRatio(
            Balance.SILICON_ARC_FURNACE_POWER_KW,
            Balance.SILICON_FURNACE_STEAM_OUTPUT,
            Balance.STEAM_TURBINE_KW,
            Balance.STEAM_TURBINE_STEAM_USAGE
        );
        float steelRecovery = SteamThermalModel.computeCogenerationRecoveryRatio(
            Balance.STEEL_SMELTER_POWER_KW,
            Balance.STEEL_SMELTER_STEAM_OUTPUT,
            Balance.STEAM_TURBINE_KW,
            Balance.STEAM_TURBINE_STEAM_USAGE
        );

        assertEquals(0.20f, siliconRecovery, 1e-5f);
        assertEquals(0.192f, steelRecovery, 1e-5f);
        assertTrue(siliconRecovery >= 0.15f && siliconRecovery <= 0.25f);
        assertTrue(steelRecovery >= 0.15f && steelRecovery <= 0.25f);
        assertEquals(0.0f, SteamThermalModel.computeCogenerationRecoveryRatio(0.0f, 0.025f, 240.0f, 0.25f), 1e-6f);
    }

    @ParameterizedTest(name = "steamRate={0} -> outputKw={1}")
    @CsvSource({
        "0.0,   0.0",
        "0.125, 120.0",
        "0.25,  240.0",
        "0.50,  240.0"
    })
    @DisplayName("Output turbina cogenerativa lineare fino a portata nominale e saturo a 240 kW")
    void testTurbineOutputKw(float steamAvailableRate, float expectedKw) {
        assertEquals(
            expectedKw,
            SteamThermalModel.computeTurbineOutputKw(steamAvailableRate, Balance.STEAM_TURBINE_STEAM_USAGE, Balance.STEAM_TURBINE_KW),
            1e-4f
        );
    }

    @Test
    @DisplayName("Condensatore recupera esattamente il 70% di acqua purificata e gestisce limiti/NaN (§5.1, §5.3)")
    void testCondenserWaterOutput() {
        float recovered = SteamThermalModel.computeCondenserWaterOutput(
            Balance.COOLING_TOWER_EXHAUST_USAGE,
            Balance.COOLING_TOWER_RECOVERY_RATIO
        );
        assertEquals(0.175f, recovered, 1e-6f);
        assertEquals(0.25f, SteamThermalModel.computeCondenserWaterOutput(0.25f, 1.5f), 1e-6f);
        assertEquals(0.0f, SteamThermalModel.computeCondenserWaterOutput(-0.1f, 0.7f), 1e-6f);
        assertEquals(0.0f, SteamThermalModel.computeCondenserWaterOutput(Float.NaN, 0.7f), 1e-6f);
    }
}
