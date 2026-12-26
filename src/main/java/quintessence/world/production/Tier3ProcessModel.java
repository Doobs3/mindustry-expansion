package quintessence.world.production;

import quintessence.Balance;

/**
 * Modello puro per efficienza condizionata da fluidi su macchine Tier 3 (§5.1, §9.2.E).
 */
public final class Tier3ProcessModel {
    private Tier3ProcessModel() {
    }

    public static float computePneumaticDrillEfficiency(boolean hasPurifiedWater, boolean hasBrine) {
        if (hasBrine) {
            return Balance.PNEUMATIC_DRILL_BRINE_EFFICIENCY;
        }
        if (hasPurifiedWater) {
            return Balance.PNEUMATIC_DRILL_PURIFIED_EFFICIENCY;
        }
        return 0.0f;
    }

    public static float computeGasTurbineMultiplier(boolean hasLpg, boolean hasOzone) {
        if (!hasLpg) {
            return 0.0f;
        }
        return hasOzone ? Balance.GAS_TURBINE_OZONE_BOOST : 1.0f;
    }
}
