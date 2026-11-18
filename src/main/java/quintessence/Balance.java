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
    public static final float COAL_GEN_BRINE_EFFICIENCY = 0.55f;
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
    public static final float ATHANOR_ORBIT_RADIUS = 4.2f;
    public static final float ATHANOR_ORBIT_TIME = 180.0f;
    public static final int ATHANOR_START_SECTOR = 10;
    public static final float ATHANOR_ATMOSPHERE_RAD = 0.22f;

    // Soglie di quota per biomi Athanor (§3.2, M1-3)
    public static final float BIOME_DEEP_BRINE_MAX = -0.2f;
    public static final float BIOME_SHALLOW_BRINE_MAX = 0.0f;
    public static final float BIOME_SALT_FLAT_MAX = 0.15f;
    public static final float BIOME_ROCK_MAX = 0.7f;

    public static float kWToPower(float kW) {
        return kW / POWER_UNIT_KW_RATIO;
    }
}
