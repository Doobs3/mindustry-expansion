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
        assertEquals(0.1f, Balance.COAL_GEN_WATER_USAGE, 1e-6f);
        assertEquals(0.0f, Balance.COAL_GEN_DRY_EFFICIENCY, 1e-6f);
        assertEquals(0.55f, Balance.COAL_GEN_BRINE_EFFICIENCY, 1e-6f);
        assertEquals(1.0f, Balance.COAL_GEN_PURIFIED_EFFICIENCY, 1e-6f);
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

    @ParameterizedTest(name = "purifiedWater={0}, brine={1}: potenza attesa {2} kW")
    @CsvSource({
        "false, false, 0.0",
        "false, true,  82.5",
        "true,  false, 150.0",
        "true,  true,  82.5"
    })
    @DisplayName("Calcolo resa FlexibleThermalGenerator (0% a secco / 55% salamoia / 100% acqua purificata)")
    void testFlexibleThermalGeneratorOutput(boolean hasPurifiedWater, boolean hasBrine, float expectedKw) {
        float nominalPower = Balance.kWToPower(Balance.COAL_GENERATOR_KW);
        float actualPower = nominalPower
            * quintessence.world.power.SteamThermalModel.computeCoalGeneratorEfficiency(hasPurifiedWater, hasBrine);

        assertEquals(Balance.kWToPower(expectedKw), actualPower, 1e-5f);
    }

    @Test
    @DisplayName("Verifica parametri e resa del Dissalatore T2 (§3.1)")
    void testDesalinatorBalance() {
        assertEquals(90.0f, Balance.DESALINATOR_POWER_KW, 1e-6f, "Consumo elettrico dissalatore 90 kW");
        assertEquals(80.0f, Balance.DESALINATOR_CRAFT_TIME, 1e-6f, "Tempo ciclo dissalatore 80 tick");
        assertEquals(0.2f, Balance.DESALINATOR_BRINE_USAGE, 1e-6f, "Consumo salamoia per tick");
        assertEquals(0.15f, Balance.DESALINATOR_PURIFIED_WATER_OUTPUT, 1e-6f, "Output acqua purificata per tick");

        float recoveryRatio = Balance.DESALINATOR_PURIFIED_WATER_OUTPUT / Balance.DESALINATOR_BRINE_USAGE;
        assertEquals(0.75f, recoveryRatio, 1e-6f, "Rapporto di recupero idrico deve essere esattamente del 75%");
    }

    @Test
    @DisplayName("Verifica parametri Fornace ad Arco Silicio T2 (§4.1)")
    void testSiliconArcFurnaceBalance() {
        assertEquals(120.0f, Balance.SILICON_ARC_FURNACE_POWER_KW, 1e-6f, "Consumo elettrico fornace ad arco 120 kW");
        assertEquals(40.0f, Balance.SILICON_ARC_FURNACE_CRAFT_TIME, 1e-6f, "Tempo ciclo fornace ad arco 40 tick");
        assertTrue(Balance.SILICON_ARC_FURNACE_POWER_KW > Balance.DESALINATOR_POWER_KW,
            "La fornace ad arco assorbe più potenza del dissalatore");
    }

    @Test
    @DisplayName("Verifica parametri metallurgia Tier 2 (§4.2, M2-2)")
    void testTier2MetallurgyBalance() {
        assertEquals(100.0f, Balance.STEEL_SMELTER_POWER_KW, 1e-6f);
        assertEquals(60.0f, Balance.STEEL_SMELTER_CRAFT_TIME, 1e-6f);
        assertEquals(45.0f, Balance.GRAPHITE_PRESS_POWER_KW, 1e-6f);
        assertEquals(90.0f, Balance.GRAPHITE_PRESS_CRAFT_TIME, 1e-6f);
        assertEquals(60.0f, Balance.GLASS_KILN_POWER_KW, 1e-6f);
        assertEquals(45.0f, Balance.GLASS_KILN_CRAFT_TIME, 1e-6f);
    }

    @Test
    @DisplayName("Verifica parametri logistica corazzata Tier 2 (Decisione 0005, M2-2)")
    void testTier2ArmoredLogisticsBalance() {
        assertEquals(0.06f, Balance.STEEL_CONVEYOR_SPEED, 1e-6f);
        assertEquals(8.4f, Balance.STEEL_CONVEYOR_DISPLAYED_SPEED, 1e-6f);
        assertEquals(180, Balance.STEEL_CONVEYOR_HEALTH);

        assertEquals(20.0f, Balance.STEEL_CONDUIT_CAPACITY, 1e-6f);
        assertEquals(1.05f, Balance.STEEL_CONDUIT_PRESSURE, 1e-6f);
        assertEquals(200, Balance.STEEL_CONDUIT_HEALTH);
    }

    @Test
    @DisplayName("Verifica parametri rete dinamica e stabilità Tier 2 (§5.1, §5.4, M2-3)")
    void testTier2DynamicGridBalance() {
        assertEquals(1.0f, Balance.GRID_NOMINAL_FREQUENCY, 1e-6f);
        assertEquals(0.80f, Balance.GRID_BROWNOUT_FREQUENCY, 1e-6f);
        assertEquals(1.5f, Balance.GRID_BASE_INERTIA_SECONDS, 1e-6f);

        assertEquals(1500.0f, Balance.SODIUM_BATTERY_CAPACITY, 1e-6f);
        assertEquals(0.15f, Balance.SODIUM_BATTERY_RESERVE_THRESHOLD, 1e-6f);

        assertEquals(8.0f, Balance.FLYWHEEL_INERTIA_SECONDS, 1e-6f);
        assertEquals(300.0f, Balance.FLYWHEEL_KINETIC_CAPACITY, 1e-6f);
        assertTrue(Balance.SODIUM_BATTERY_CAPACITY > Balance.FLYWHEEL_KINETIC_CAPACITY,
            "L'accumulatore chimico al sodio deve avere capacità nettamente superiore al volano");

        assertEquals(85, Balance.BREAKER_DEFAULT_TRIP_PERCENT);
        assertEquals(0.95f, Balance.BREAKER_RECLOSE_FREQUENCY, 1e-6f);
        assertEquals(500.0f, Balance.DUMP_LOAD_MAX_KW, 1e-6f);
    }

    @Test
    @DisplayName("Verifica parametri Alta Pressione, Cogenerazione, Condensatore e Beam Node M2-4 (§5.1-§5.3, Dec. 0005)")
    void testTier2Phase4ThermalAndBeamBalance() {
        assertEquals(800.0f, Balance.HIGH_PRESSURE_PLANT_KW, 1e-6f);
        assertEquals(45.0f, Balance.HIGH_PRESSURE_PLANT_ITEM_DURATION, 1e-6f);
        assertEquals(0.25f, Balance.HIGH_PRESSURE_PLANT_WATER_USAGE, 1e-6f);
        assertEquals(480, Balance.HIGH_PRESSURE_PLANT_HEALTH);
        assertTrue(Balance.HIGH_PRESSURE_PLANT_KW > Balance.COAL_GENERATOR_KW,
            "La centrale ad alta pressione T2 deve erogare molto più del generatore termico T1");

        assertEquals(240.0f, Balance.STEAM_TURBINE_KW, 1e-6f);
        assertEquals(0.25f, Balance.STEAM_TURBINE_STEAM_USAGE, 1e-6f);
        assertEquals(0.25f, Balance.STEAM_TURBINE_EXHAUST_OUTPUT, 1e-6f);
        assertTrue(Balance.STEAM_TURBINE_KW >= 200.0f && Balance.STEAM_TURBINE_KW <= 350.0f,
            "Potenza turbina cogenerativa deve rientrare nel range 200-350 kW (§5.1)");

        assertEquals(30.0f, Balance.COOLING_TOWER_POWER_KW, 1e-6f);
        assertEquals(0.25f, Balance.COOLING_TOWER_EXHAUST_USAGE, 1e-6f);
        assertEquals(0.175f, Balance.COOLING_TOWER_WATER_OUTPUT, 1e-6f);
        assertEquals(0.70f, Balance.COOLING_TOWER_RECOVERY_RATIO, 1e-6f);
        assertEquals(Balance.COOLING_TOWER_RECOVERY_RATIO,
            Balance.COOLING_TOWER_WATER_OUTPUT / Balance.COOLING_TOWER_EXHAUST_USAGE, 1e-6f);

        assertEquals(12, Balance.STEEL_BEAM_NODE_RANGE);
        assertEquals(24, Balance.STEEL_BEAM_TOWER_RANGE);
        assertTrue(Balance.STEEL_BEAM_TOWER_RANGE > Balance.STEEL_BEAM_NODE_RANGE);
        assertTrue(Balance.STEEL_BEAM_TOWER_RANGE <= 30,
            "Il raggio di BeamNode deve rispettare il limite maxRange=30 di Mindustry");
    }

    @Test
    @DisplayName("Verifica parametri Tier 3 (M3: estrazione, petrolio, pressione, elettrochimica, bio-celle)")
    void testTier3Balance() {
        assertEquals(60.0f, Balance.PNEUMATIC_DRILL_POWER_KW, 1e-6f);
        assertEquals(0.65f, Balance.PNEUMATIC_DRILL_BRINE_EFFICIENCY, 1e-6f);
        assertEquals(120.0f, Balance.LARGE_PLASMA_BORE_POWER_KW, 1e-6f);
        assertEquals(180.0f, Balance.OIL_EXTRACTOR_POWER_KW, 1e-6f);
        assertEquals(250.0f, Balance.HARDENED_STEEL_FURNACE_POWER_KW, 1e-6f);
        assertEquals(600.0f, Balance.BAUXITE_ELECTROLYZER_POWER_KW, 1e-6f);
        assertEquals(6000.0f, Balance.LEAD_BATTERY_CAPACITY, 1e-6f);
        assertTrue(Balance.LEAD_BATTERY_CAPACITY > Balance.SODIUM_BATTERY_CAPACITY);

        assertEquals(180.0f, Balance.DISTILLATION_TOWER_POWER_KW, 1e-6f);
        assertEquals(1200.0f, Balance.GAS_TURBINE_KW, 1e-6f);
        assertEquals(900.0f, Balance.NAPHTHA_GENERATOR_KW, 1e-6f);
        assertEquals(48, Balance.PRESSURIZED_CONDUIT_MAX_HOPS);
        assertEquals(1500.0f, Balance.VENTED_TANK_CAPACITY, 1e-6f);

        assertEquals(450.0f, Balance.ELECTROLYZER_POWER_KW, 1e-6f);
        assertEquals(350.0f, Balance.CHLOR_ALKALI_POWER_KW, 1e-6f);

        assertEquals(80.0f, Balance.NUTRIENT_MIXER_POWER_KW, 1e-6f);
        assertEquals(160.0f, Balance.BIOPLASTIC_CELL_POWER_KW, 1e-6f);
        assertEquals(140.0f, Balance.BIOGAS_CELL_POWER_KW, 1e-6f);
        assertEquals(0.25f, Balance.BIO_CLUSTER_MAX_BONUS, 1e-6f);
        assertEquals(30.0f, Balance.BIO_DRY_COLLAPSE_SECONDS, 1e-6f);
        assertEquals(5.0f, Balance.BIO_SHOCK_RESTART_SECONDS, 1e-6f);
    }
}

