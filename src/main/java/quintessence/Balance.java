package quintessence;

public final class Balance {
    private Balance() {
    }

    public static final float POWER_UNIT_KW_RATIO = 60.0f;
    public static final int MIN_GAME_VERSION = 160;

    // Costanti Tier 1
    public static final int IRON_ORE_HARDNESS = 1;
    public static final int COPPER_ORE_HARDNESS = 1;
    public static final float IRON_COST = 1.0f;
    public static final float BRINE_VISCOSITY = 0.55f;
    public static final float BRINE_TEMPERATURE = 0.5f;

    // Costanti Tier 2 (§3.1, §4.1, M2-1)
    public static final float MINERAL_SALT_COST = 0.8f;
    public static final int MINERAL_SALT_HARDNESS = 1;
    public static final float PURIFIED_WATER_VISCOSITY = 0.5f;
    public static final float PURIFIED_WATER_TEMPERATURE = 0.5f;
    public static final float PURIFIED_WATER_HEAT_CAPACITY = 0.5f;

    public static final float DESALINATOR_POWER_KW = 90.0f;
    public static final float DESALINATOR_CRAFT_TIME = 80.0f;
    public static final float DESALINATOR_BRINE_USAGE = 0.2f;
    public static final float DESALINATOR_PURIFIED_WATER_OUTPUT = 0.15f;

    public static final float SILICON_ARC_FURNACE_POWER_KW = 120.0f;
    public static final float SILICON_ARC_FURNACE_CRAFT_TIME = 40.0f;

    public static final int TECH_COST_DESALINATOR_IRON = 80;
    public static final int TECH_COST_DESALINATOR_COPPER = 60;
    public static final int TECH_COST_SILICON_FURNACE_IRON = 90;
    public static final int TECH_COST_SILICON_FURNACE_COPPER = 70;

    // Costanti Tier 2 (§4.2, M2-2)
    public static final float STEEL_COST = 1.2f;

    public static final float STEEL_SMELTER_POWER_KW = 100.0f;
    public static final float STEEL_SMELTER_CRAFT_TIME = 60.0f;
    public static final float GRAPHITE_PRESS_POWER_KW = 45.0f;
    public static final float GRAPHITE_PRESS_CRAFT_TIME = 90.0f;
    public static final float GLASS_KILN_POWER_KW = 60.0f;
    public static final float GLASS_KILN_CRAFT_TIME = 45.0f;

    public static final float STEEL_CONVEYOR_SPEED = 0.06f;
    public static final float STEEL_CONVEYOR_DISPLAYED_SPEED = 8.4f;
    public static final int STEEL_CONVEYOR_HEALTH = 180;

    public static final float STEEL_CONDUIT_CAPACITY = 20.0f;
    public static final float STEEL_CONDUIT_PRESSURE = 1.05f;
    public static final int STEEL_CONDUIT_HEALTH = 200;

    public static final int TECH_COST_STEEL_SMELTER_IRON = 100;
    public static final int TECH_COST_STEEL_SMELTER_SILICON = 40;
    public static final int TECH_COST_GRAPHITE_PRESS_IRON = 80;
    public static final int TECH_COST_GRAPHITE_PRESS_COPPER = 50;
    public static final int TECH_COST_GLASS_KILN_IRON = 90;
    public static final int TECH_COST_GLASS_KILN_SALT = 40;
    public static final int TECH_COST_STEEL_CONVEYOR_STEEL = 30;
    public static final int TECH_COST_STEEL_CONVEYOR_METAGLASS = 20;
    public static final int TECH_COST_STEEL_CONDUIT_STEEL = 30;
    public static final int TECH_COST_STEEL_CONDUIT_METAGLASS = 30;

    // Costanti Tier 2 (§5.1, §5.4, M2-3: Rete Dinamica e Stabilità)
    public static final float GRID_NOMINAL_FREQUENCY = 1.0f;
    public static final float GRID_MIN_FREQUENCY = 0.0f;
    public static final float GRID_MAX_FREQUENCY = 1.25f;
    public static final float GRID_BROWNOUT_FREQUENCY = 0.80f;
    public static final float GRID_BROWNOUT_MIN_TIME_SCALE = 0.15f;
    public static final float GRID_OVERFREQ_MAX_DPS = 5.0f;
    public static final float GRID_BASE_INERTIA_SECONDS = 1.5f;

    public static final float SODIUM_BATTERY_CAPACITY = 1500.0f;
    public static final int SODIUM_BATTERY_HEALTH = 120;
    public static final float SODIUM_BATTERY_RESERVE_THRESHOLD = 0.15f;

    public static final float FLYWHEEL_INERTIA_SECONDS = 8.0f;
    public static final float FLYWHEEL_KINETIC_CAPACITY = 300.0f;
    public static final int FLYWHEEL_HEALTH = 260;

    public static final int BREAKER_DEFAULT_TRIP_PERCENT = 85;
    public static final float BREAKER_RECLOSE_FREQUENCY = 0.95f;
    public static final float BREAKER_RECLOSE_DELAY_SECONDS = 3.0f;
    public static final int BREAKER_HEALTH = 140;

    public static final float DUMP_LOAD_MAX_KW = 500.0f;
    public static final float DUMP_LOAD_START_FREQUENCY = 1.02f;
    public static final float DUMP_LOAD_FULL_FREQUENCY = 1.15f;
    public static final int DUMP_LOAD_HEALTH = 240;

    public static final int TECH_COST_SODIUM_BATTERY_IRON = 70;
    public static final int TECH_COST_SODIUM_BATTERY_SALT = 50;
    public static final int TECH_COST_FLYWHEEL_STEEL = 50;
    public static final int TECH_COST_FLYWHEEL_SILICON = 30;
    public static final int TECH_COST_BREAKER_STEEL = 40;
    public static final int TECH_COST_BREAKER_SILICON = 35;
    public static final int TECH_COST_DUMP_LOAD_STEEL = 45;
    public static final int TECH_COST_DUMP_LOAD_GRAPHITE = 40;

    // Costanti Tier 2 (§5.1, §5.2, §5.3, Decisione 0005, M2-4)
    public static final float STEAM_TEMPERATURE = 0.85f;
    public static final float STEAM_HEAT_CAPACITY = 0.60f;
    public static final float EXHAUST_STEAM_TEMPERATURE = 0.65f;
    public static final float EXHAUST_STEAM_HEAT_CAPACITY = 0.40f;

    public static final float HIGH_PRESSURE_PLANT_KW = 800.0f;
    public static final float HIGH_PRESSURE_PLANT_ITEM_DURATION = 45.0f;
    public static final float HIGH_PRESSURE_PLANT_WATER_USAGE = 0.25f;
    public static final int HIGH_PRESSURE_PLANT_HEALTH = 480;

    public static final float SILICON_FURNACE_COOLING_WATER = 0.025f;
    public static final float SILICON_FURNACE_STEAM_OUTPUT = 0.025f;
    public static final float STEEL_SMELTER_COOLING_WATER = 0.020f;
    public static final float STEEL_SMELTER_STEAM_OUTPUT = 0.020f;

    public static final float STEAM_TURBINE_KW = 240.0f;
    public static final float STEAM_TURBINE_STEAM_USAGE = 0.25f;
    public static final float STEAM_TURBINE_EXHAUST_OUTPUT = 0.25f;
    public static final int STEAM_TURBINE_HEALTH = 300;

    public static final float COOLING_TOWER_POWER_KW = 30.0f;
    public static final float COOLING_TOWER_CRAFT_TIME = 60.0f;
    public static final float COOLING_TOWER_EXHAUST_USAGE = 0.25f;
    public static final float COOLING_TOWER_WATER_OUTPUT = 0.175f;
    public static final float COOLING_TOWER_RECOVERY_RATIO = 0.70f;
    public static final int COOLING_TOWER_HEALTH = 280;

    public static final int STEEL_BEAM_NODE_RANGE = 12;
    public static final int STEEL_BEAM_NODE_HEALTH = 110;
    public static final int STEEL_BEAM_TOWER_RANGE = 24;
    public static final int STEEL_BEAM_TOWER_HEALTH = 360;

    public static final int TECH_COST_HIGH_PRESSURE_PLANT_STEEL = 90;
    public static final int TECH_COST_HIGH_PRESSURE_PLANT_METAGLASS = 60;
    public static final int TECH_COST_HIGH_PRESSURE_PLANT_SILICON = 50;
    public static final int TECH_COST_STEAM_TURBINE_STEEL = 60;
    public static final int TECH_COST_STEAM_TURBINE_COPPER = 70;
    public static final int TECH_COST_COOLING_TOWER_STEEL = 50;
    public static final int TECH_COST_COOLING_TOWER_METAGLASS = 50;
    public static final int TECH_COST_STEEL_BEAM_NODE_STEEL = 35;
    public static final int TECH_COST_STEEL_BEAM_NODE_SILICON = 25;
    public static final int TECH_COST_STEEL_BEAM_TOWER_STEEL = 80;
    public static final int TECH_COST_STEEL_BEAM_TOWER_GRAPHITE = 50;

    // Costanti Tier 3 (M3: Petrolio, Bauxite, Cloro-Soda, Bio-Reattore)
    public static final int BAUXITE_HARDNESS = 3;
    public static final float HARDENED_STEEL_COST = 1.6f;
    public static final float ALUMINIUM_COST = 1.4f;
    public static final float BIOPLASTIC_COST = 1.5f;

    public static final float BIO_NUTRIENTS_VISCOSITY = 0.55f;
    public static final float CRUDE_OIL_VISCOSITY = 0.75f;
    public static final float CRUDE_OIL_FLAMMABILITY = 1.2f;
    public static final float CRUDE_OIL_EXPLOSIVENESS = 0.6f;
    public static final float CRUDE_OIL_SPEED_MULT = 0.65f;
    public static final float OIL_SHALE_ATTRIBUTE = 0.85f;
    public static final float LPG_FLAMMABILITY = 1.6f;
    public static final float LPG_EXPLOSIVENESS = 1.4f;
    public static final float NAPHTHA_VISCOSITY = 0.55f;
    public static final float NAPHTHA_FLAMMABILITY = 1.1f;
    public static final float NAPHTHA_EXPLOSIVENESS = 0.45f;
    public static final float BITUMEN_VISCOSITY = 0.90f;
    public static final float BITUMEN_FLAMMABILITY = 0.7f;
    public static final float BITUMEN_EXPLOSIVENESS = 0.1f;
    public static final float HYDROGEN_FLAMMABILITY = 1.8f;
    public static final float HYDROGEN_EXPLOSIVENESS = 1.6f;
    public static final float OZONE_FLAMMABILITY = 0.6f;
    public static final float OZONE_EXPLOSIVENESS = 0.9f;
    public static final float CHLORINE_EXPLOSIVENESS = 0.1f;
    public static final float CAUSTIC_SODA_VISCOSITY = 0.60f;

    // Estrazione e Metallurgia T3 (M3-1)
    public static final float PNEUMATIC_DRILL_POWER_KW = 60.0f;
    public static final float PNEUMATIC_DRILL_TIME = 240.0f;
    public static final float PNEUMATIC_DRILL_WATER_USAGE = 0.08f;
    public static final float PNEUMATIC_DRILL_BRINE_EFFICIENCY = 0.65f;
    public static final float PNEUMATIC_DRILL_PURIFIED_EFFICIENCY = 1.0f;
    public static final int PNEUMATIC_DRILL_HEALTH = 260;

    public static final float LARGE_PLASMA_BORE_POWER_KW = 120.0f;
    public static final float LARGE_PLASMA_BORE_TIME = 160.0f;
    public static final int LARGE_PLASMA_BORE_RANGE = 6;
    public static final float LARGE_PLASMA_BORE_WATER_USAGE = 0.10f;
    public static final float LARGE_PLASMA_BORE_HYDROGEN_USAGE = 0.05f;
    public static final int LARGE_PLASMA_BORE_HEALTH = 300;

    public static final float ROTARY_PUMP_POWER_KW = 30.0f;
    public static final float ROTARY_PUMP_AMOUNT = 0.25f;
    public static final int ROTARY_PUMP_HEALTH = 220;

    public static final float OIL_EXTRACTOR_POWER_KW = 180.0f;
    public static final float OIL_EXTRACTOR_STEAM_USAGE = 0.15f;
    public static final float OIL_EXTRACTOR_AMOUNT = 0.25f;
    public static final int OIL_EXTRACTOR_HEALTH = 380;

    public static final float HARDENED_STEEL_FURNACE_POWER_KW = 250.0f;
    public static final float HARDENED_STEEL_FURNACE_CRAFT_TIME = 75.0f;
    public static final int HARDENED_STEEL_FURNACE_HEALTH = 420;

    public static final float BAUXITE_ELECTROLYZER_POWER_KW = 600.0f;
    public static final float BAUXITE_ELECTROLYZER_CRAFT_TIME = 60.0f;
    public static final int BAUXITE_ELECTROLYZER_HEALTH = 440;

    public static final float LEAD_BATTERY_CAPACITY = 6000.0f;
    public static final int LEAD_BATTERY_HEALTH = 320;

    // Petrolio, Energia e Pressione T3 (M3-2)
    public static final float DISTILLATION_TOWER_POWER_KW = 180.0f;
    public static final float DISTILLATION_TOWER_CRAFT_TIME = 60.0f;
    public static final float DISTILLATION_CRUDE_USAGE = 0.30f;
    public static final float DISTILLATION_TOTAL_OUTPUT = 0.30f;
    public static final int DISTILLATION_TOWER_HEALTH = 460;

    public static final float OIL_LIGHT_LPG_SHARE = 0.45f;
    public static final float OIL_HEAVY_LPG_SHARE = 0.15f;
    public static final float OIL_NAPHTHA_SHARE = 0.40f;
    public static final float OIL_LIGHT_BITUMEN_SHARE = 0.15f;
    public static final float OIL_HEAVY_BITUMEN_SHARE = 0.45f;

    public static final float GAS_TURBINE_KW = 1200.0f;
    public static final float GAS_TURBINE_LPG_USAGE = 0.20f;
    public static final float GAS_TURBINE_OZONE_USAGE = 0.08f;
    public static final float GAS_TURBINE_OZONE_BOOST = 1.25f;
    public static final float GAS_TURBINE_WARMUP_SPEED = 0.08f;
    public static final int GAS_TURBINE_HEALTH = 320;

    public static final float NAPHTHA_GENERATOR_KW = 900.0f;
    public static final float NAPHTHA_GENERATOR_USAGE = 0.25f;
    public static final int NAPHTHA_GENERATOR_HEALTH = 440;

    public static final float PRESSURIZED_CONDUIT_CAPACITY = 32.0f;
    public static final float PRESSURIZED_CONDUIT_PRESSURE = 1.25f;
    public static final int PRESSURIZED_CONDUIT_MAX_HOPS = 48;
    public static final int PRESSURIZED_CONDUIT_HEALTH = 300;

    public static final float HYDRAULIC_BOOSTER_POWER_KW = 40.0f;
    public static final int HYDRAULIC_BOOSTER_RESET_HOPS = 48;
    public static final int HYDRAULIC_BOOSTER_HEALTH = 180;

    public static final float GAS_COMPRESSOR_POWER_KW = 110.0f;
    public static final int GAS_COMPRESSOR_RESET_HOPS = 48;
    public static final int GAS_COMPRESSOR_HEALTH = 280;

    public static final float FLARE_VENT_RATE = 0.60f;
    public static final int FLARE_VENT_HEALTH = 140;

    public static final float VENTED_TANK_CAPACITY = 1500.0f;
    public static final float VENTED_TANK_OVERFLOW_RATIO = 0.995f;
    public static final float VENTED_TANK_VENT_RATE = 1.0f;
    public static final int VENTED_TANK_HEALTH = 420;

    // Elettrolisi e Cloro-Soda T3 (M3-3)
    public static final float ELECTROLYZER_POWER_KW = 450.0f;
    public static final float ELECTROLYZER_CRAFT_TIME = 60.0f;
    public static final float ELECTROLYZER_WATER_USAGE = 0.25f;
    public static final float ELECTROLYZER_H2_OUTPUT = 0.20f;
    public static final float ELECTROLYZER_O3_OUTPUT = 0.10f;
    public static final int ELECTROLYZER_HEALTH = 420;

    public static final float CHLOR_ALKALI_POWER_KW = 350.0f;
    public static final float CHLOR_ALKALI_CRAFT_TIME = 60.0f;
    public static final float CHLOR_ALKALI_WATER_USAGE = 0.20f;
    public static final float CHLOR_ALKALI_CL2_OUTPUT = 0.15f;
    public static final float CHLOR_ALKALI_NAOH_OUTPUT = 0.15f;
    public static final int CHLOR_ALKALI_HEALTH = 420;

    // Biomeccanica T2/T3 (M3-4)
    public static final float NUTRIENT_MIXER_POWER_KW = 80.0f;
    public static final float NUTRIENT_MIXER_CRAFT_TIME = 60.0f;
    public static final float NUTRIENT_MIXER_WATER_USAGE = 0.15f;
    public static final float NUTRIENT_MIXER_OUTPUT = 0.15f;
    public static final int NUTRIENT_MIXER_HEALTH = 260;

    public static final float BIOPLASTIC_CELL_POWER_KW = 160.0f;
    public static final float BIOPLASTIC_CELL_CRAFT_TIME = 60.0f;
    public static final float BIOPLASTIC_CELL_NUTRIENTS_USAGE = 0.10f;
    public static final float BIOPLASTIC_CELL_NAPHTHA_USAGE = 0.15f;
    public static final int BIOPLASTIC_CELL_HEALTH = 280;

    public static final float BIOGAS_CELL_POWER_KW = 140.0f;
    public static final float BIOGAS_CELL_CRAFT_TIME = 60.0f;
    public static final float BIOGAS_CELL_NUTRIENTS_USAGE = 0.10f;
    public static final float BIOGAS_CELL_BITUMEN_USAGE = 0.20f;
    public static final float BIOGAS_CELL_LPG_OUTPUT = 0.15f;
    public static final float BIOGAS_CELL_BRINE_OUTPUT = 0.10f;
    public static final int BIOGAS_CELL_HEALTH = 280;

    public static final float BIO_CLUSTER_BONUS_PER_CELL = 0.05f;
    public static final float BIO_CLUSTER_MAX_BONUS = 0.25f;
    public static final float BIO_STASIS_NUTRIENT_FACTOR = 0.10f;
    public static final float BIO_DRY_COLLAPSE_SECONDS = 30.0f;
    public static final float BIO_SHOCK_RESTART_SECONDS = 5.0f;
    public static final float BIO_SHOCK_POWER_MULTIPLIER = 2.0f;

    // Costi di Ricerca Tech Tree T2/T3 (M3)
    public static final int TECH_COST_NUTRIENT_MIXER_IRON = 80;
    public static final int TECH_COST_NUTRIENT_MIXER_SALT = 40;
    public static final int TECH_COST_NUTRIENT_MIXER_COPPER = 50;
    public static final int TECH_COST_PNEUMATIC_DRILL_STEEL = 60;
    public static final int TECH_COST_PNEUMATIC_DRILL_COPPER = 50;
    public static final int TECH_COST_LARGE_PLASMA_BORE_HARDENED = 40;
    public static final int TECH_COST_LARGE_PLASMA_BORE_ALUMINIUM = 30;
    public static final int TECH_COST_LARGE_PLASMA_BORE_SILICON = 40;
    public static final int TECH_COST_ROTARY_PUMP_STEEL = 50;
    public static final int TECH_COST_ROTARY_PUMP_METAGLASS = 40;
    public static final int TECH_COST_OIL_EXTRACTOR_HARDENED = 60;
    public static final int TECH_COST_OIL_EXTRACTOR_STEEL = 60;
    public static final int TECH_COST_OIL_EXTRACTOR_SILICON = 40;
    public static final int TECH_COST_HARDENED_FURNACE_STEEL = 100;
    public static final int TECH_COST_HARDENED_FURNACE_GRAPHITE = 80;
    public static final int TECH_COST_HARDENED_FURNACE_SILICON = 50;
    public static final int TECH_COST_BAUXITE_ELECTROLYZER_HARDENED = 60;
    public static final int TECH_COST_BAUXITE_ELECTROLYZER_COPPER = 100;
    public static final int TECH_COST_BAUXITE_ELECTROLYZER_SILICON = 60;
    public static final int TECH_COST_LEAD_BATTERY_LEAD = 80;
    public static final int TECH_COST_LEAD_BATTERY_STEEL = 60;
    public static final int TECH_COST_LEAD_BATTERY_SALT = 50;
    public static final int TECH_COST_DISTILLATION_HARDENED = 70;
    public static final int TECH_COST_DISTILLATION_METAGLASS = 60;
    public static final int TECH_COST_DISTILLATION_STEEL = 80;
    public static final int TECH_COST_GAS_TURBINE_ALUMINIUM = 60;
    public static final int TECH_COST_GAS_TURBINE_HARDENED = 50;
    public static final int TECH_COST_GAS_TURBINE_SILICON = 50;
    public static final int TECH_COST_NAPHTHA_GEN_HARDENED = 80;
    public static final int TECH_COST_NAPHTHA_GEN_STEEL = 80;
    public static final int TECH_COST_NAPHTHA_GEN_METAGLASS = 50;
    public static final int TECH_COST_PRESSURIZED_CONDUIT_HARDENED = 30;
    public static final int TECH_COST_PRESSURIZED_CONDUIT_METAGLASS = 30;
    public static final int TECH_COST_HYDRAULIC_BOOSTER_STEEL = 40;
    public static final int TECH_COST_HYDRAULIC_BOOSTER_ALUMINIUM = 25;
    public static final int TECH_COST_HYDRAULIC_BOOSTER_METAGLASS = 25;
    public static final int TECH_COST_GAS_COMPRESSOR_HARDENED = 50;
    public static final int TECH_COST_GAS_COMPRESSOR_ALUMINIUM = 40;
    public static final int TECH_COST_GAS_COMPRESSOR_SILICON = 40;
    public static final int TECH_COST_FLARE_VENT_STEEL = 30;
    public static final int TECH_COST_FLARE_VENT_IRON = 40;
    public static final int TECH_COST_VENTED_TANK_HARDENED = 40;
    public static final int TECH_COST_VENTED_TANK_METAGLASS = 60;
    public static final int TECH_COST_ELECTROLYZER_ALUMINIUM = 70;
    public static final int TECH_COST_ELECTROLYZER_HARDENED = 50;
    public static final int TECH_COST_ELECTROLYZER_SILICON = 60;
    public static final int TECH_COST_CHLOR_ALKALI_STEEL = 80;
    public static final int TECH_COST_CHLOR_ALKALI_GRAPHITE = 60;
    public static final int TECH_COST_CHLOR_ALKALI_LEAD = 40;
    public static final int TECH_COST_BIOPLASTIC_CELL_HARDENED = 50;
    public static final int TECH_COST_BIOPLASTIC_CELL_METAGLASS = 50;
    public static final int TECH_COST_BIOPLASTIC_CELL_STEEL = 40;
    public static final int TECH_COST_BIOGAS_CELL_HARDENED = 50;
    public static final int TECH_COST_BIOGAS_CELL_METAGLASS = 40;
    public static final int TECH_COST_BIOGAS_CELL_STEEL = 40;

    // Purezza e Resa Giacimenti (§2.1)
    public static final float PURITY_POOR_MULTIPLIER = 0.5f;
    public static final float PURITY_NORMAL_MULTIPLIER = 1.0f;
    public static final float PURITY_RICH_MULTIPLIER = 1.5f;

    // Proprietà ambientali Athanor
    public static final float BRINE_SHALLOW_SPEED_MULT = 0.8f;
    public static final float BRINE_DEEP_DROWN_TIME = 120.0f;

    // Parametri Energetici ed Estrazione Tier 1 (§5.1, §9.2.E)
    public static final float SOLAR_PANEL_KW = 20.0f;
    public static final float COAL_GENERATOR_KW = 150.0f;
    public static final float COAL_GEN_WATER_USAGE = 0.1f;
    public static final float COAL_GEN_DRY_EFFICIENCY = 0.0f;
    public static final float COAL_GEN_BRINE_EFFICIENCY = 0.55f;
    public static final float COAL_GEN_PURIFIED_EFFICIENCY = 1.0f;
    public static final float DRILL_POWER_KW = 15.0f;
    public static final float PLASMA_BORE_POWER_KW = 35.0f;
    public static final float SMELTER_SMOKE_TIME = 60.0f;

    // Costi di Ricerca Albero Tecnologico Tier 1 (§4, M1-5)
    public static final int TECH_COST_CONVEYOR_IRON = 20;
    public static final int TECH_COST_DRILL_IRON = 50;
    public static final int TECH_COST_SMELTER_IRON = 80;
    public static final int TECH_COST_POWER_NODE_COPPER = 30;
    public static final int TECH_COST_COAL_GEN_IRON = 100;

    // Parametri Pianeta Athanor (§1, M1-3)
    public static final float ATHANOR_RADIUS = 1.2f;
    public static final float ATHANOR_ORBIT_TIME = 180.0f;
    public static final int ATHANOR_START_SECTOR = 10;
    public static final float ATHANOR_ATMOSPHERE_RAD = 0.22f;

    // Soglie di quota per biomi Athanor (§3.2, M1-3)
    public static final float BIOME_DEEP_BRINE_MAX = -0.2f;
    public static final float BIOME_SHALLOW_BRINE_MAX = 0.0f;
    public static final float BIOME_SALT_FLAT_MAX = 0.15f;
    public static final float BIOME_ROCK_MAX = 0.7f;

    // Soglie di generazione filoni minerari Athanor (M1-3, M3-1, §9.1)
    public static final float ATHANOR_ORE_IRON_THRESHOLD = 0.62f;
    public static final float ATHANOR_ORE_COPPER_THRESHOLD = 0.64f;
    public static final float ATHANOR_ORE_COAL_THRESHOLD = 0.65f;
    public static final float ATHANOR_ORE_SCRAP_THRESHOLD = 0.68f;
    public static final float ATHANOR_WALL_ORE_IRON_THRESHOLD = 0.52f;
    public static final float ATHANOR_WALL_ORE_COPPER_THRESHOLD = 0.56f;
    public static final float ATHANOR_ORE_BAUXITE_THRESHOLD = 0.68f;
    public static final float ATHANOR_ORE_LEAD_THRESHOLD = 0.67f;
    public static final float ATHANOR_WALL_ORE_BAUXITE_THRESHOLD = 0.60f;
    public static final float ATHANOR_SALT_FLAT_ORE_THRESHOLD = 0.74f;
    public static final float ATHANOR_CRUDE_OIL_POOL_THRESHOLD = 0.72f;
    public static final float ATHANOR_OIL_SHALE_THRESHOLD = 0.64f;
    public static final float ATHANOR_ORE_TITANIUM_THRESHOLD = 0.70f;
    public static final float ATHANOR_WALL_ORE_TITANIUM_THRESHOLD = 0.64f;
    public static final float ATHANOR_ORE_URANIUM_THRESHOLD = 0.75f;

    // --- Costanti Tier 3 Offshore & Tier 4 (Milestone M4) ---
    public static final float ALGAL_BIOMASS_COST = 0.9f;
    public static final int TITANIUM_ORE_HARDNESS = 4;
    public static final int URANIUM_ORE_HARDNESS = 5;
    public static final float URANIUM_ORE_RADIOACTIVITY = 0.8f;
    public static final float TITANIUM_COST = 1.8f;
    public static final float CARBIDE_COST = 2.2f;
    public static final float SILICON_WAFER_COST = 2.0f;
    public static final float FISSILE_FUEL_RODS_COST = 2.5f;
    public static final float FISSILE_FUEL_RODS_RADIOACTIVITY = 1.2f;
    public static final float RADIOACTIVE_WASTE_COST = 0.5f;
    public static final float RADIOACTIVE_WASTE_RADIOACTIVITY = 1.8f;
    public static final float DEPLETED_URANIUM_COST = 2.1f;
    public static final float DEPLETED_URANIUM_RADIOACTIVITY = 0.4f;
    public static final float CHEMICAL_SLAG_COST = 0.3f;

    public static final float ACID_VISCOSITY = 0.55f;
    public static final float ACID_TEMPERATURE = 0.65f;
    public static final float ACID_WASTE_VISCOSITY = 0.65f;
    public static final float ACID_WASTE_TEMPERATURE = 0.60f;
    public static final float CRYOFLUID_VISCOSITY = 0.45f;
    public static final float CRYOFLUID_TEMPERATURE = 0.25f;
    public static final float CRYOFLUID_HEAT_CAPACITY = 0.90f;
    public static final float HOT_CRYOFLUID_VISCOSITY = 0.50f;
    public static final float HOT_CRYOFLUID_TEMPERATURE = 0.85f;
    public static final float HOT_CRYOFLUID_HEAT_CAPACITY = 0.85f;

    // Offshore Bio-Farm (2x2, T3, §6.3)
    public static final float OFFSHORE_BIO_POWER_KW = 20.0f;
    public static final float OFFSHORE_BIO_H2_OUTPUT = 0.12f;
    public static final float OFFSHORE_BIO_ALGAL_CRAFT_TIME = 180.0f;
    public static final float OFFSHORE_BIO_ACID_WASTE_USAGE = 0.20f;
    public static final float OFFSHORE_BIO_CLEAN_WATER_OUTPUT = 0.16f;
    public static final int OFFSHORE_BIO_HEALTH = 260;

    // Offshore Oil Logistics (Decisione 0007, §8)
    public static final float OFFSHORE_OIL_RIG_POWER_KW = 160.0f;
    public static final float OFFSHORE_OIL_RIG_OUTPUT = 0.625f;
    public static final float OFFSHORE_OIL_RIG_BUFFER = 1500.0f;
    public static final float OFFSHORE_OIL_YIELD_MULTIPLIER = 2.5f;
    public static final int OFFSHORE_OIL_RIG_HEALTH = 620;

    public static final float TANKER_BARGE_CAPACITY = 800.0f;
    public static final float TANKER_BARGE_TRANSFER_RATE = 2.0f;
    public static final float TANKER_BARGE_SPEED = 1.4f;
    public static final float TANKER_BARGE_HEALTH = 600.0f;

    public static final float COASTAL_TERMINAL_POWER_KW = 40.0f;
    public static final float COASTAL_TERMINAL_BUFFER = 1200.0f;
    public static final int COASTAL_TERMINAL_HEALTH = 480;

    // Chimica, Metallurgia, Criogenia e Bio-Filtro T4
    public static final float ACID_SYNTHESIS_POWER_KW = 300.0f;
    public static final float ACID_SYNTHESIS_CRAFT_TIME = 60.0f;
    public static final float ACID_SYNTHESIS_CL2_USAGE = 0.15f;
    public static final float ACID_SYNTHESIS_H2_USAGE = 0.15f;
    public static final float ACID_SYNTHESIS_OUTPUT = 0.20f;
    public static final int ACID_SYNTHESIS_HEALTH = 440;

    public static final float CRACKING_UNIT_POWER_KW = 400.0f;
    public static final float CRACKING_UNIT_CRAFT_TIME = 60.0f;
    public static final float CRACKING_BITUMEN_USAGE = 0.20f;
    public static final float CRACKING_NAPHTHA_OUTPUT = 0.12f;
    public static final float CRACKING_LPG_OUTPUT = 0.08f;
    public static final int CRACKING_UNIT_HEALTH = 480;

    public static final float BAUXITE_LEACH_POWER_KW = 220.0f;
    public static final float BAUXITE_LEACH_CRAFT_TIME = 90.0f;
    public static final int BAUXITE_LEACH_INPUT_AMOUNT = 2;
    public static final int BAUXITE_LEACH_OUTPUT_ALUMINIUM = 5;
    public static final float BAUXITE_LEACH_YIELD_RATIO = 2.5f;
    public static final float BAUXITE_LEACH_ACID_USAGE = 0.15f;
    public static final float BAUXITE_LEACH_ACID_WASTE_OUTPUT = 0.12f;
    public static final int BAUXITE_LEACH_HEALTH = 460;

    public static final float SLAG_NEUTRALIZER_POWER_KW = 120.0f;
    public static final float SLAG_NEUTRALIZER_CRAFT_TIME = 60.0f;
    public static final float SLAG_NEUTRALIZER_SODA_USAGE = 0.15f;
    public static final int SLAG_NEUTRALIZER_HEALTH = 360;

    public static final float SLAG_BIO_FILTER_POWER_KW = 120.0f;
    public static final float SLAG_BIO_FILTER_CRAFT_TIME = 90.0f;
    public static final int SLAG_BIO_FILTER_HEALTH = 360;

    public static final float BIO_FILTER_CELL_POWER_KW = 180.0f;
    public static final float BIO_FILTER_CELL_CRAFT_TIME = 60.0f;
    public static final float BIO_FILTER_CELL_NUTRIENTS_USAGE = 0.05f;
    public static final float BIO_FILTER_CELL_WASTE_USAGE = 0.25f;
    public static final float BIO_FILTER_CELL_WATER_OUTPUT = 0.20f;
    public static final float BIO_FILTER_RECOVERY_RATIO = 0.80f;
    public static final int BIO_FILTER_CELL_HEALTH = 320;

    public static final float TITANIUM_PURIFIER_POWER_KW = 600.0f;
    public static final float TITANIUM_PURIFIER_CRAFT_TIME = 75.0f;
    public static final float TITANIUM_PURIFIER_ACID_USAGE = 0.15f;
    public static final float TITANIUM_PURIFIER_H2_USAGE = 0.12f;
    public static final float TITANIUM_PURIFIER_WASTE_OUTPUT = 0.12f;
    public static final int TITANIUM_PURIFIER_HEALTH = 520;

    public static final float CARBIDE_SINTERING_POWER_KW = 800.0f;
    public static final float CARBIDE_SINTERING_CRAFT_TIME = 90.0f;
    public static final int CARBIDE_SINTERING_HEALTH = 560;

    public static final float CRYO_MIXER_POWER_KW = 250.0f;
    public static final float CRYO_MIXER_CRAFT_TIME = 60.0f;
    public static final float CRYO_MIXER_WATER_USAGE = 0.25f;
    public static final float CRYO_MIXER_OUTPUT = 0.25f;
    public static final int CRYO_MIXER_HEALTH = 340;

    public static final float CRYO_CHILLER_POWER_KW = 200.0f;
    public static final float CRYO_CHILLER_CRAFT_TIME = 45.0f;
    public static final float CRYO_CHILLER_HOT_USAGE = 0.30f;
    public static final float CRYO_CHILLER_COLD_OUTPUT = 0.30f;
    public static final float CRYO_CHILLER_RECOVERY_RATIO = 1.0f;
    public static final int CRYO_CHILLER_HEALTH = 320;

    // Trivelle Pesanti T4 (§9.2.E)
    public static final float IMPACT_DRILL_POWER_KW = 240.0f;
    public static final float IMPACT_DRILL_TIME = 180.0f;
    public static final float IMPACT_DRILL_WATER_USAGE = 0.15f;
    public static final int IMPACT_DRILL_HEALTH = 480;

    public static final float BLAST_DRILL_POWER_KW = 600.0f;
    public static final float BLAST_DRILL_TIME = 130.0f;
    public static final float BLAST_DRILL_CRYO_USAGE = 0.15f;
    public static final int BLAST_DRILL_HEALTH = 760;

    // Nucleare, Fallout & Hazmat T4 (§5.1, §5.2, §8, Decisione 0004)
    public static final float URANIUM_CENTRIFUGE_POWER_KW = 1200.0f;
    public static final float URANIUM_CENTRIFUGE_CRAFT_TIME = 120.0f;
    public static final float URANIUM_CENTRIFUGE_ACID_USAGE = 0.20f;
    public static final int URANIUM_CENTRIFUGE_HEALTH = 580;

    public static final float FISSION_PLANT_KW = 5000.0f;
    public static final float FISSION_PLANT_ITEM_DURATION = 180.0f;
    public static final float FISSION_PLANT_CRYO_USAGE = 0.30f;
    public static final float FISSION_PLANT_HOT_CRYO_OUTPUT = 0.30f;
    public static final float FISSION_HEAT_RISE_PER_SECOND = 0.05f;
    public static final float FISSION_COOL_RATE_PER_SECOND = 0.08f;
    public static final int FISSION_PLANT_HEALTH = 1100;

    public static final float WASTE_POOL_POWER_KW = 100.0f;
    public static final float WASTE_POOL_WATER_USAGE = 0.20f;
    public static final float WASTE_POOL_CRAFT_TIME = 120.0f;
    public static final float WASTE_POOL_BOIL_SECONDS = 30.0f;
    public static final int WASTE_POOL_HEALTH = 620;

    public static final float WASTE_REPROCESSOR_POWER_KW = 700.0f;
    public static final float WASTE_REPROCESSOR_CRAFT_TIME = 120.0f;
    public static final float WASTE_REPROCESSOR_ACID_USAGE = 0.18f;
    public static final int WASTE_REPROCESSOR_HEALTH = 580;

    public static final int FALLOUT_CRATER_RADIUS_MIN = 12;
    public static final int FALLOUT_CRATER_RADIUS_MAX = 16;
    public static final int FALLOUT_CRATER_RADIUS_DEFAULT = 14;
    public static final float IRRADIATED_GROUND_DAMAGE_PER_TICK = 0.20f;
    public static final float IRRADIATED_GROUND_SPEED_MULT = 0.60f;

    public static final float HAZMAT_BAY_POWER_KW = 200.0f;
    public static final int HAZMAT_BAY_HEALTH = 320;
    public static final float HAZMAT_WATER_DECONTAM_RATE = 0.10f;
    public static final float HAZMAT_SODA_DECONTAM_MULTIPLIER = 3.5f;
    public static final float HAZMAT_FLUID_PER_TILE = 8.0f;
    public static final float HAZMAT_UNIT_SPEED = 1.6f;
    public static final float HAZMAT_UNIT_HEALTH = 450.0f;

    // Logistica Pesante 2x2 e Baie 4x4 (§4.3)
    public static final float HEAVY_PAYLOAD_MOVE_TIME = 40.0f;
    public static final int HEAVY_PAYLOAD_HEALTH = 380;
    public static final int MODULE_SILO_CAPACITY = 12;
    public static final int MODULE_SILO_HEALTH = 950;

    public static final float MECH_WORKSHOP_POWER_KW = 1200.0f;
    public static final float CLEAN_ROOM_POWER_KW = 1400.0f;
    public static final float ORDNANCE_YARD_POWER_KW = 1500.0f;
    public static final float UNIT_ASSEMBLER_T4_POWER_KW = 1500.0f;
    public static final float CARGO_DRONE_FACTORY_POWER_KW = 1500.0f;
    public static final float BAY_T4_CRAFT_TIME = 240.0f;
    public static final float SILICON_WAFER_CRAFT_TIME = 90.0f;
    public static final float SILICON_WAFER_ACID_USAGE = 0.15f;
    public static final float SILICON_WAFER_WASTE_OUTPUT = 0.10f;
    public static final float BAY_T4_FLUID_USAGE = 0.20f;
    public static final int BAY_T4_HEALTH = 980;
    public static final float BALLISTIC_TANK_T4_HEALTH = 2600.0f;
    public static final float BALLISTIC_TANK_T4_SPEED = 0.65f;

    // Rete Droni Cargo T4 (§4.4)
    public static final int CARGO_DRONE_MIN_BATCH = 40;
    public static final int CARGO_DRONE_DEFAULT_BATCH = 50;
    public static final int CARGO_DRONE_MAX_BATCH = 60;
    public static final float CARGO_DRONE_HEALTH = 520.0f;
    public static final float CARGO_DRONE_BASE_SPEED = 2.6f;
    public static final float CARGO_DRONE_CHEMICAL_SPEED_MULT = 1.40f;
    public static final float CARGO_DOCK_ELECTRIC_KW = 400.0f;
    public static final float CARGO_DOCK_ELECTRIC_TURNAROUND = 7.0f;
    public static final float CARGO_DOCK_CHEMICAL_KW = 80.0f;
    public static final float CARGO_DOCK_CHEMICAL_FUEL_USAGE = 0.15f;
    public static final float CARGO_DOCK_CHEMICAL_TURNAROUND = 2.5f;
    public static final float CARGO_HANGAR_POWER_KW = 120.0f;
    public static final int CARGO_HANGAR_MAX_STORED = 8;
    public static final float CARGO_STATION_POWER_KW = 40.0f;
    public static final int CARGO_HANGAR_HEALTH = 850;
    public static final int CARGO_DOCK_HEALTH = 360;
    public static final int CARGO_STATION_HEALTH = 340;

    // Costi di Ricerca Tech Tree Offshore T3 & Tier 4 (M4)
    public static final int TECH_COST_T4_BASE = 80;
    public static final int TECH_COST_T4_ADVANCED = 140;
    public static final int TECH_COST_T4_NUCLEAR = 200;
    public static final int TECH_COST_T4_BAY = 160;
    public static final int TECH_COST_T4_LOGISTICS = 60;

    // --- Costanti Tier 5 Endgame (Milestone M5) ---
    public static final float SURGE_ALLOY_COST = 3.0f;
    public static final float SURGE_ALLOY_CHARGE = 0.75f;

    public static final float SURGE_SMELTER_POWER_KW = 3500.0f;
    public static final float SURGE_SMELTER_CRAFT_TIME = 120.0f;
    public static final int SURGE_SMELTER_HEALTH = 760;
    public static final int SURGE_SMELTER_COPPER_INPUT = 3;
    public static final int SURGE_SMELTER_SILICON_INPUT = 3;
    public static final int SURGE_SMELTER_LEAD_INPUT = 4;
    public static final int SURGE_SMELTER_TITANIUM_INPUT = 2;

    // Baie 4x4 in modalità T5 (§5.1: ~3-4 MW)
    public static final float MECH_WORKSHOP_T5_POWER_KW = 3200.0f;
    public static final float CLEAN_ROOM_T5_POWER_KW = 3600.0f;
    public static final float ORDNANCE_YARD_T5_POWER_KW = 4000.0f;
    public static final float BAY_T5_CRAFT_TIME = 300.0f;
    public static final float BAY_T5_FLUID_USAGE = 0.25f;

    // Reattore a Fusione Magnetica (5x5, T5, §5.1, §5.2, Decisione 0003)
    public static final float FUSION_REACTOR_KW = 20000.0f;
    public static final int FUSION_REACTOR_HEALTH = 2400;
    public static final int FUSION_PRIMING_COILS_REQUIRED = 2;
    public static final float FUSION_HYDROGEN_USAGE = 0.40f;
    public static final float FUSION_CRYO_USAGE = 0.60f;
    public static final float FUSION_HOT_CRYO_OUTPUT = 0.60f;
    public static final float FUSION_QUENCH_SECONDS = 3.0f;
    public static final float FUSION_QUENCH_HEAT_RISE_PER_SECOND = 1.0f / FUSION_QUENCH_SECONDS;
    public static final float FUSION_COOL_RATE_PER_SECOND = 0.20f;
    public static final float FUSION_QUENCH_DAMAGE = 350.0f;

    // Assemblatore Unità T5 (5x5) e Colosso Plasma T5
    public static final float UNIT_ASSEMBLER_T5_POWER_KW = 5000.0f;
    public static final float UNIT_ASSEMBLER_T5_CRAFT_TIME = 360.0f;
    public static final int UNIT_ASSEMBLER_T5_HEALTH = 1600;
    public static final float PLASMA_COLOSSUS_T5_HEALTH = 14000.0f;
    public static final float PLASMA_COLOSSUS_T5_ARMOR = 22.0f;
    public static final float PLASMA_COLOSSUS_T5_SPEED = 0.45f;

    // Costi di Ricerca Tech Tree Tier 5 (M5)
    public static final int TECH_COST_T5_BASE = 220;
    public static final int TECH_COST_T5_ADVANCED = 300;
    public static final int TECH_COST_T5_FUSION = 400;
    public static final int TECH_COST_T5_ASSEMBLER = 350;

    public static float kWToPower(float kW) {
        return kW / POWER_UNIT_KW_RATIO;
    }
}
