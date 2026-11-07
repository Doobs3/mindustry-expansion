package quintessence.world;

import quintessence.Balance;

public final class Purity {
    private Purity() {
    }

    public static final int POOR = 0;
    public static final int NORMAL = 1;
    public static final int RICH = 2;

    public static float multiplier(int level) {
        return switch (level) {
            case POOR -> Balance.PURITY_POOR_MULTIPLIER;
            case NORMAL -> Balance.PURITY_NORMAL_MULTIPLIER;
            case RICH -> Balance.PURITY_RICH_MULTIPLIER;
            default -> throw new IllegalArgumentException("Invalid purity level: " + level);
        };
    }

    public static float effectiveYield(int poorCount, int normalCount, int richCount) {
        if (poorCount < 0 || normalCount < 0 || richCount < 0) {
            throw new IllegalArgumentException("Purity counts cannot be negative");
        }
        return poorCount * Balance.PURITY_POOR_MULTIPLIER
                + normalCount * Balance.PURITY_NORMAL_MULTIPLIER
                + richCount * Balance.PURITY_RICH_MULTIPLIER;
    }
}
