package quintessence.world.power;

import quintessence.Balance;

/**
 * Modello puro per il Reattore a Fusione Magnetica T5 (5x5, ~20 MW, §5.1, §5.2, Decisione 0003).
 * Gestisce innesco a bobine 2x2 (priming), spegnimento pulito per mancanza di idrogeno
 * e quench termomagnetico con distruzione bobine se cessa il Criofluid a reattore caldo.
 */
public final class FusionReactorModel {
    private FusionReactorModel() {
    }

    public enum ReactorState {
        UNPRIMED,
        PRIMED_IDLE,
        ACTIVE,
        QUENCHING
    }

    public static final class FusionSnapshot {
        public final int primedCoils;
        public final boolean plasmaActive;
        public final float quenchHeat;
        public final boolean quenchedThisStep;
        public final int quenchCount;

        public FusionSnapshot(
            int primedCoils,
            boolean plasmaActive,
            float quenchHeat,
            boolean quenchedThisStep,
            int quenchCount
        ) {
            this.primedCoils = primedCoils;
            this.plasmaActive = plasmaActive;
            this.quenchHeat = quenchHeat;
            this.quenchedThisStep = quenchedThisStep;
            this.quenchCount = quenchCount;
        }

        public static FusionSnapshot initial() {
            return new FusionSnapshot(0, false, 0.0f, false, 0);
        }
    }

    public static boolean isPrimed(int primedCoils) {
        return primedCoils >= Balance.FUSION_PRIMING_COILS_REQUIRED;
    }

    public static boolean canAcceptCoil(int primedCoils) {
        return primedCoils >= 0 && primedCoils < Balance.FUSION_PRIMING_COILS_REQUIRED;
    }

    private static float clampHeat(float value) {
        if (!Float.isFinite(value)) {
            return 0.0f;
        }
        return Math.max(0.0f, Math.min(1.0f, value));
    }

    public static FusionSnapshot step(
        FusionSnapshot current,
        boolean enabled,
        boolean hasHydrogen,
        boolean hasCryofluid,
        float dtSeconds
    ) {
        FusionSnapshot base = current != null ? current : FusionSnapshot.initial();
        int coils = Math.max(0, Math.min(Balance.FUSION_PRIMING_COILS_REQUIRED, base.primedCoils));
        boolean plasma = base.plasmaActive;
        float heat = clampHeat(base.quenchHeat);
        int quenches = Math.max(0, base.quenchCount);
        float dt = Float.isFinite(dtSeconds) && dtSeconds > 0.0f ? dtSeconds : 0.0f;

        if (!isPrimed(coils) || !enabled) {
            heat = Math.max(0.0f, heat - Balance.FUSION_COOL_RATE_PER_SECOND * dt);
            return new FusionSnapshot(coils, false, heat, false, quenches);
        }

        if (hasCryofluid) {
            heat = Math.max(0.0f, heat - Balance.FUSION_COOL_RATE_PER_SECOND * dt);
            plasma = hasHydrogen;
            return new FusionSnapshot(coils, plasma, heat, false, quenches);
        }

        // Criofluid assente: a freddo resta in attesa senza subire quench; a caldo rischia il quench.
        if (!plasma && heat <= 0.0f) {
            return new FusionSnapshot(coils, false, 0.0f, false, quenches);
        }

        heat = Math.min(1.0f, heat + Balance.FUSION_QUENCH_HEAT_RISE_PER_SECOND * dt);
        if (heat >= 1.0f) {
            return new FusionSnapshot(0, false, 0.0f, true, quenches + 1);
        }
        return new FusionSnapshot(coils, true, heat, false, quenches);
    }

    public static float productionEfficiency(
        FusionSnapshot snapshot,
        boolean enabled,
        boolean hasHydrogen,
        boolean hasCryofluid
    ) {
        if (snapshot == null || !enabled || !hasHydrogen || !hasCryofluid) {
            return 0.0f;
        }
        if (!isPrimed(snapshot.primedCoils) || !snapshot.plasmaActive) {
            return 0.0f;
        }
        return clampHeat(snapshot.quenchHeat) < 1.0f ? 1.0f : 0.0f;
    }

    public static ReactorState classifyState(FusionSnapshot snapshot, boolean hasCryofluid) {
        if (snapshot == null || !isPrimed(snapshot.primedCoils)) {
            return ReactorState.UNPRIMED;
        }
        if (snapshot.plasmaActive && !hasCryofluid) {
            return ReactorState.QUENCHING;
        }
        if (snapshot.plasmaActive) {
            return ReactorState.ACTIVE;
        }
        return ReactorState.PRIMED_IDLE;
    }
}
