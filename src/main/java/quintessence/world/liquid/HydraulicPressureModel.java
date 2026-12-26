package quintessence.world.liquid;

/**
 * Modello puro per pressione idraulica discreta a hop e sfiato serbatoi (§8).
 */
public final class HydraulicPressureModel {
    private HydraulicPressureModel() {
    }

    public static int computeNextHops(int neighborMaxHops, int maxHops, boolean isSource) {
        if (maxHops <= 0) {
            return 0;
        }
        if (isSource) {
            return maxHops;
        }
        if (neighborMaxHops <= 0) {
            return 0;
        }
        int clamped = Math.min(neighborMaxHops, maxHops);
        return Math.max(0, clamped - 1);
    }

    public static boolean canFlowForward(int hops) {
        return hops > 0;
    }

    public static float pressureFraction(int hops, int maxHops) {
        if (maxHops <= 0 || hops <= 0) {
            return 0.0f;
        }
        return Math.min(1.0f, (float) hops / (float) maxHops);
    }

    public static boolean acceptsFluid(boolean gasOnly, boolean isGas) {
        return gasOnly == isGas;
    }

    public static float computeTankOverflowVent(
        float currentAmount,
        float capacity,
        float overflowRatio,
        float maxVentPerTick,
        float delta
    ) {
        if (!Float.isFinite(currentAmount)
            || !Float.isFinite(capacity)
            || !Float.isFinite(overflowRatio)
            || !Float.isFinite(maxVentPerTick)
            || !Float.isFinite(delta)) {
            return 0.0f;
        }
        if (capacity <= 0.0f || maxVentPerTick <= 0.0f || delta <= 0.0f) {
            return 0.0f;
        }
        float clampedRatio = Math.max(0.0f, Math.min(1.0f, overflowRatio));
        float threshold = capacity * clampedRatio;
        if (currentAmount < threshold) {
            return 0.0f;
        }
        float excess = Math.max(0.0f, currentAmount - threshold);
        return Math.min(excess, maxVentPerTick * delta);
    }
}
