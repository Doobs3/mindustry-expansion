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
