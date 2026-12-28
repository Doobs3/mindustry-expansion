package quintessence.world.production;

import quintessence.Balance;

/**
 * Modello puro per i processi Tier 5 (Fonderia Surge Alloy e cascata macromoduli T4 -> T5, §4.3, §7).
 */
public final class Tier5ProcessModel {
    private Tier5ProcessModel() {
    }

    public static int surgeAlloyCraftableCycles(int copper, int silicon, int lead, int titanium) {
        if (copper <= 0 || silicon <= 0 || lead <= 0 || titanium <= 0) {
            return 0;
        }
        int byCu = copper / Balance.SURGE_SMELTER_COPPER_INPUT;
        int bySi = silicon / Balance.SURGE_SMELTER_SILICON_INPUT;
        int byPb = lead / Balance.SURGE_SMELTER_LEAD_INPUT;
        int byTi = titanium / Balance.SURGE_SMELTER_TITANIUM_INPUT;
        return Math.min(Math.min(byCu, bySi), Math.min(byPb, byTi));
    }

    public static float bayPowerKw(boolean isTier5Recipe, float baseT4PowerKw, float tier5PowerKw) {
        float selected = isTier5Recipe ? tier5PowerKw : baseT4PowerKw;
        if (!Float.isFinite(selected) || selected <= 0.0f) {
            return 0.0f;
        }
        return selected;
    }

    public static boolean isTier5CascadeSatisfied(String requiredPayloadId, String storedPayloadId) {
        if (requiredPayloadId == null) {
            return true;
        }
        return requiredPayloadId.equals(storedPayloadId);
    }

    public static boolean canAcceptBayInputPayload(
        String requiredPayloadId,
        String storedPayloadId,
        String incomingPayloadId
    ) {
        if (requiredPayloadId == null || storedPayloadId != null || incomingPayloadId == null) {
            return false;
        }
        return requiredPayloadId.equals(incomingPayloadId);
    }
}
