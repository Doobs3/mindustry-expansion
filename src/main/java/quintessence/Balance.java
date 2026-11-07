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

    public static float kWToPower(float kW) {
        return kW / POWER_UNIT_KW_RATIO;
    }
}
