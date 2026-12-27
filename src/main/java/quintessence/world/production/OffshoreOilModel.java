package quintessence.world.production;

import quintessence.Balance;

/**
 * Modello puro per logistica petrolifera offshore a spola: Rig -> Chiatta Cisterna -> Terminale (Dec. 0007, §8).
 */
public final class OffshoreOilModel {
    private OffshoreOilModel() {
    }

    public enum BargeState {
        DOCKED_AT_TERMINAL,
        TO_RIG,
        LOADING,
        TO_TERMINAL,
        UNLOADING
    }

    public static final class BargeSnapshot {
        public final BargeState state;
        public final float cargo;
        public final float capacity;

        public BargeSnapshot(BargeState state, float cargo, float capacity) {
            this.state = state;
            this.cargo = cargo;
            this.capacity = capacity;
        }

        public static BargeSnapshot initial() {
            return new BargeSnapshot(BargeState.DOCKED_AT_TERMINAL, 0.0f, Balance.TANKER_BARGE_CAPACITY);
        }
    }

    public static final class TransferResult {
        public final float transferred;
        public final float remainingSource;
        public final float newTarget;

        public TransferResult(float transferred, float remainingSource, float newTarget) {
            this.transferred = transferred;
            this.remainingSource = remainingSource;
            this.newTarget = newTarget;
        }
    }

    public static TransferResult transferFluid(
        float sourceAmount,
        float targetAmount,
        float targetCapacity,
        float maxTransfer
    ) {
        if (!Float.isFinite(sourceAmount) || !Float.isFinite(targetAmount)
            || !Float.isFinite(targetCapacity) || !Float.isFinite(maxTransfer)) {
            return new TransferResult(0.0f, Math.max(0.0f, sourceAmount), Math.max(0.0f, targetAmount));
        }
        float src = Math.max(0.0f, sourceAmount);
        float tgt = Math.max(0.0f, targetAmount);
        float space = Math.max(0.0f, targetCapacity - tgt);
        float amount = Math.max(0.0f, Math.min(maxTransfer, Math.min(src, space)));
        return new TransferResult(amount, src - amount, tgt + amount);
    }

    public static float computeOffshoreYieldRate(float onshoreRate) {
        if (!Float.isFinite(onshoreRate) || onshoreRate <= 0.0f) {
            return 0.0f;
        }
        return onshoreRate * Balance.OFFSHORE_OIL_YIELD_MULTIPLIER;
    }

    public static BargeState nextState(
        BargeState current,
        boolean hasRigTarget,
        boolean arrived,
        float cargo,
        float capacity,
        float sourceAvailable,
        float terminalSpace
    ) {
        if (current == null) {
            return BargeState.DOCKED_AT_TERMINAL;
        }
        switch (current) {
            case DOCKED_AT_TERMINAL:
                return (hasRigTarget && sourceAvailable > 0.0f && cargo < capacity)
                    ? BargeState.TO_RIG
                    : BargeState.DOCKED_AT_TERMINAL;
            case TO_RIG:
                if (!hasRigTarget) {
                    return BargeState.TO_TERMINAL;
                }
                return arrived ? BargeState.LOADING : BargeState.TO_RIG;
            case LOADING:
                if (!hasRigTarget || cargo >= capacity - 0.01f || (sourceAvailable <= 0.01f && cargo > 0.0f)) {
                    return cargo > 0.0f ? BargeState.TO_TERMINAL : BargeState.DOCKED_AT_TERMINAL;
                }
                return BargeState.LOADING;
            case TO_TERMINAL:
                return arrived ? BargeState.UNLOADING : BargeState.TO_TERMINAL;
            case UNLOADING:
                if (cargo <= 0.01f) {
                    return BargeState.DOCKED_AT_TERMINAL;
                }
                return terminalSpace <= 0.01f ? BargeState.UNLOADING : BargeState.UNLOADING;
            default:
                return BargeState.DOCKED_AT_TERMINAL;
        }
    }
}
