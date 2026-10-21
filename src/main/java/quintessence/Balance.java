package quintessence;

public final class Balance {
    private Balance() {
    }

    public static final float POWER_UNIT_KW_RATIO = 60.0f;
    public static final int MIN_GAME_VERSION = 160;

    public static float kWToPower(float kW) {
        return kW / POWER_UNIT_KW_RATIO;
    }
}
