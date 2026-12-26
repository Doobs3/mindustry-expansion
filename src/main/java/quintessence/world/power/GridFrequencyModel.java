package quintessence.world.power;

import quintessence.Balance;

/**
 * Modello matematico puro della stabilità di frequenza su rete elettrica dinamica (§5.4, M2-3).
 * Privo di dipendenze statiche da Arc/Mindustry per consentire test unitari deterministici.
 */
public final class GridFrequencyModel {
    private static final float MIN_REFERENCE_LOAD_KW = 60.0f;

    private GridFrequencyModel() {
    }

    public static float step(
        float currentFrequency,
        float producedKw,
        float neededKw,
        float chemicalBatteryStored,
        float chemicalBatteryCapacity,
        int activeFlywheels,
        float dtSeconds
    ) {
        float freq = clamp(currentFrequency, Balance.GRID_MIN_FREQUENCY, Balance.GRID_MAX_FREQUENCY);
        if (!Float.isFinite(dtSeconds) || dtSeconds <= 0.0f) {
            return freq;
        }

        float safeProduced = Math.max(0.0f, Float.isFinite(producedKw) ? producedKw : 0.0f);
        float safeNeeded = Math.max(0.0f, Float.isFinite(neededKw) ? neededKw : 0.0f);
        int flywheels = Math.max(0, activeFlywheels);
        float inertia = Balance.GRID_BASE_INERTIA_SECONDS + flywheels * Balance.FLYWHEEL_INERTIA_SECONDS;
        float referenceLoad = Math.max(Math.max(safeProduced, safeNeeded), MIN_REFERENCE_LOAD_KW);

        float targetFrequency;
        float timeConstant;

        if (safeProduced < safeNeeded - 1e-4f) {
            float batteryRatio = (chemicalBatteryCapacity > 1e-3f && chemicalBatteryStored > 0.0f)
                ? clamp(chemicalBatteryStored / chemicalBatteryCapacity, 0.0f, 1.0f)
                : 0.0f;

            if (batteryRatio > Balance.SODIUM_BATTERY_RESERVE_THRESHOLD) {
                float usableSpan = 1.0f - Balance.SODIUM_BATTERY_RESERVE_THRESHOLD;
                float normalizedReserve = (batteryRatio - Balance.SODIUM_BATTERY_RESERVE_THRESHOLD) / usableSpan;
                targetFrequency = 0.90f + 0.10f * normalizedReserve;
                timeConstant = Math.max(inertia * 0.5f, 0.5f);
            } else {
                float deficitSeverity = clamp((safeNeeded - safeProduced) / Math.max(safeNeeded, MIN_REFERENCE_LOAD_KW), 0.0f, 1.0f);
                targetFrequency = Math.max(Balance.GRID_MIN_FREQUENCY, Balance.GRID_NOMINAL_FREQUENCY - deficitSeverity * 1.1f);
                timeConstant = inertia;
            }
        } else {
            float surplusRatio = (safeProduced - safeNeeded) / referenceLoad;
            targetFrequency = Math.min(Balance.GRID_MAX_FREQUENCY, Balance.GRID_NOMINAL_FREQUENCY + surplusRatio * 0.20f);
            // Recupero rapido quando la generazione supera il carico (black-start), risposta fluida in sovrafrequenza
            timeConstant = freq < Balance.GRID_NOMINAL_FREQUENCY
                ? Math.min(inertia, 3.0f)
                : Math.max(inertia * 0.6f, 0.8f);
        }

        float alpha = Math.min(1.0f, dtSeconds / Math.max(timeConstant, 0.1f));
        float next = freq + (targetFrequency - freq) * alpha;
        return clamp(next, Balance.GRID_MIN_FREQUENCY, Balance.GRID_MAX_FREQUENCY);
    }

    public static float computeDumpLoadDemandKw(float frequency, float maxDumpKw) {
        if (!Float.isFinite(frequency) || maxDumpKw <= 0.0f || frequency <= Balance.DUMP_LOAD_START_FREQUENCY) {
            return 0.0f;
        }
        float span = Balance.DUMP_LOAD_FULL_FREQUENCY - Balance.DUMP_LOAD_START_FREQUENCY;
        if (span <= 1e-5f) {
            return maxDumpKw;
        }
        float factor = clamp((frequency - Balance.DUMP_LOAD_START_FREQUENCY) / span, 0.0f, 1.0f);
        return factor * maxDumpKw;
    }

    public static boolean shouldBreakerTrip(float frequency, float tripThreshold) {
        return frequency < tripThreshold;
    }

    public static boolean shouldBreakerReclose(float frequency, float recloseThreshold) {
        return frequency >= recloseThreshold;
    }

    public static boolean isBrownout(float frequency) {
        return frequency < Balance.GRID_BROWNOUT_FREQUENCY;
    }

    public static boolean isOverfrequency(float frequency) {
        return Float.isFinite(frequency) && frequency > Balance.DUMP_LOAD_FULL_FREQUENCY;
    }

    public static float computeBrownoutTimeScale(float frequency) {
        if (!Float.isFinite(frequency) || frequency >= Balance.GRID_BROWNOUT_FREQUENCY) {
            return 1.0f;
        }
        float ratio = clamp(frequency, 0.0f, Balance.GRID_BROWNOUT_FREQUENCY) / Balance.GRID_BROWNOUT_FREQUENCY;
        return Balance.GRID_BROWNOUT_MIN_TIME_SCALE + (1.0f - Balance.GRID_BROWNOUT_MIN_TIME_SCALE) * ratio;
    }

    public static float computeOverfrequencyDamagePerSec(float frequency) {
        if (!Float.isFinite(frequency) || frequency <= Balance.DUMP_LOAD_FULL_FREQUENCY) {
            return 0.0f;
        }
        float span = Balance.GRID_MAX_FREQUENCY - Balance.DUMP_LOAD_FULL_FREQUENCY;
        if (span <= 1e-5f) {
            return Balance.GRID_OVERFREQ_MAX_DPS;
        }
        float ratio = clamp((frequency - Balance.DUMP_LOAD_FULL_FREQUENCY) / span, 0.0f, 1.0f);
        return ratio * Balance.GRID_OVERFREQ_MAX_DPS;
    }

    public static int clampThresholdPercent(int percent) {
        return Math.max(70, Math.min(95, percent));
    }

    private static float clamp(float value, float min, float max) {
        if (!Float.isFinite(value)) {
            return min;
        }
        return Math.max(min, Math.min(max, value));
    }
}
