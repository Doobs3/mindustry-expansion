package quintessence.world.production;

import quintessence.Balance;

/**
 * Modello puro per i bilanci di resa dei processi chimici e criogenici T4 (§3, §4.2, §5.3).
 */
public final class Tier4ProcessModel {
    private Tier4ProcessModel() {
    }

    public static float bauxiteWetVsDryMultiplier() {
        return (float) Balance.BAUXITE_LEACH_OUTPUT_ALUMINIUM / (float) Balance.BAUXITE_LEACH_INPUT_AMOUNT;
    }

    public static float bioFilterWaterRecovered(float acidWasteAmount) {
        if (!Float.isFinite(acidWasteAmount) || acidWasteAmount <= 0.0f) {
            return 0.0f;
        }
        return acidWasteAmount * Balance.BIO_FILTER_RECOVERY_RATIO;
    }

    public static float cryoChillerOutput(float hotCryoAmount) {
        if (!Float.isFinite(hotCryoAmount) || hotCryoAmount <= 0.0f) {
            return 0.0f;
        }
        return hotCryoAmount * Balance.CRYO_CHILLER_RECOVERY_RATIO;
    }

    public static boolean isCoreStorageAllowed(String itemShortName) {
        if (itemShortName == null) {
            return false;
        }
        return !"chemical-slag".equals(itemShortName) && !"radioactive-waste".equals(itemShortName);
    }
}
