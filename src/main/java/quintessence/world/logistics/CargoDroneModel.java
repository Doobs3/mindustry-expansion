package quintessence.world.logistics;

import quintessence.Balance;

/**
 * Modello puro per la rete logistica Droni Cargo T4 (§4.4).
 * Trasporta esclusivamente lotti di risorse 1x1 (40-60 item) con vincolo Dock 1:1 e doppia modalità.
 */
public final class CargoDroneModel {
    private CargoDroneModel() {
    }

    public enum PowerMode {
        ELECTRIC,
        CHEMICAL
    }

    public enum DroneState {
        IDLE_AT_DOCK,
        TO_LOAD,
        LOADING,
        TO_UNLOAD,
        UNLOADING,
        TO_DOCK,
        CHARGING
    }

    public static boolean isBatchReady(int availableItems, int targetBatchSize) {
        int clampedTarget = clampBatchSize(targetBatchSize);
        return availableItems >= clampedTarget;
    }

    public static int clampBatchSize(int requested) {
        if (requested < Balance.CARGO_DRONE_MIN_BATCH) {
            return Balance.CARGO_DRONE_MIN_BATCH;
        }
        if (requested > Balance.CARGO_DRONE_MAX_BATCH) {
            return Balance.CARGO_DRONE_MAX_BATCH;
        }
        return requested;
    }

    public static boolean isCargoAllowed(boolean isMacromodule2x2) {
        return !isMacromodule2x2;
    }

    public static float dockPowerKw(PowerMode mode) {
        return mode == PowerMode.CHEMICAL ? Balance.CARGO_DOCK_CHEMICAL_KW : Balance.CARGO_DOCK_ELECTRIC_KW;
    }

    public static float turnaroundSeconds(PowerMode mode) {
        return mode == PowerMode.CHEMICAL
            ? Balance.CARGO_DOCK_CHEMICAL_TURNAROUND
            : Balance.CARGO_DOCK_ELECTRIC_TURNAROUND;
    }

    public static float flightSpeedMultiplier(PowerMode mode) {
        return mode == PowerMode.CHEMICAL ? Balance.CARGO_DRONE_CHEMICAL_SPEED_MULT : 1.0f;
    }

    public static boolean canDispatch(
        DroneState state,
        boolean hasDrone,
        boolean loadHasBatch,
        boolean loadReserved,
        boolean unloadHasSpace,
        boolean unloadReserved,
        String loadFilter,
        String unloadFilter,
        boolean loadFilterIsMacromodule
    ) {
        if (state != DroneState.IDLE_AT_DOCK || !hasDrone) {
            return false;
        }
        if (loadFilter == null || unloadFilter == null || !loadFilter.equals(unloadFilter)) {
            return false;
        }
        if (!isCargoAllowed(loadFilterIsMacromodule)) {
            return false;
        }
        return loadHasBatch && !loadReserved && unloadHasSpace && !unloadReserved;
    }

    public static DroneState nextState(DroneState current, boolean arrived, float chargeTimerSeconds) {
        if (current == null) {
            return DroneState.IDLE_AT_DOCK;
        }
        switch (current) {
            case TO_LOAD:
                return arrived ? DroneState.LOADING : DroneState.TO_LOAD;
            case LOADING:
                return DroneState.TO_UNLOAD;
            case TO_UNLOAD:
                return arrived ? DroneState.UNLOADING : DroneState.TO_UNLOAD;
            case UNLOADING:
                return DroneState.TO_DOCK;
            case TO_DOCK:
                return arrived ? DroneState.CHARGING : DroneState.TO_DOCK;
            case CHARGING:
                return chargeTimerSeconds <= 0.0f ? DroneState.IDLE_AT_DOCK : DroneState.CHARGING;
            case IDLE_AT_DOCK:
            default:
                return DroneState.IDLE_AT_DOCK;
        }
    }
}
