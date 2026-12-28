package quintessence.world.blocks.power;

import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.content.Fx;
import mindustry.gen.Building;
import mindustry.graphics.Pal;
import mindustry.type.Liquid;
import mindustry.ui.Bar;
import mindustry.world.blocks.payloads.BuildPayload;
import mindustry.world.blocks.payloads.Payload;
import mindustry.world.blocks.power.PowerGenerator;
import mindustry.world.blocks.power.PowerGraph;
import quintessence.Balance;
import quintessence.QuintessenceLiquids;
import quintessence.world.QuintessenceTier5Blocks;
import quintessence.world.power.FusionReactorModel;
import quintessence.world.power.FusionReactorModel.FusionSnapshot;
import quintessence.world.power.FusionReactorModel.ReactorState;
import quintessence.world.power.GridDynamicController;

/**
 * Reattore a Fusione Magnetica (5x5, T5, ~20 MW, §5.1, §5.2, Decisione 0003).
 * Richiede innesco fisico (priming) con 2 Bobine Superconduttrici su nastro 2x2;
 * consuma Idrogeno + Criofluid freddo a circuito chiuso (output Criofluid esausto).
 * La perdita di Criofluid a reattore attivo innesca un quench termomagnetico:
 * fa scattare i sezionatori collegati e distrugge entrambe le bobine, imponendo re-priming.
 */
public class FusionReactorBlock extends PowerGenerator {
    public FusionReactorBlock(String name) {
        super(name);
        size = 5;
        hasItems = false;
        hasLiquids = true;
        outputsLiquid = true;
        acceptsPayload = true;
        liquidCapacity = 160.0f;
        buildType = FusionReactorBuild::new;
    }

    @Override
    public void setBars() {
        super.setBars();
        addBar("quintessence-fusion-coils", (FusionReactorBuild entity) ->
            new Bar(
                () -> "Coils " + entity.state.primedCoils + "/" + Balance.FUSION_PRIMING_COILS_REQUIRED,
                () -> FusionReactorModel.isPrimed(entity.state.primedCoils) ? Pal.lancerLaser : Pal.accent,
                () -> entity.state.primedCoils / (float) Balance.FUSION_PRIMING_COILS_REQUIRED
            )
        );
        addBar("quintessence-fusion-quench", (FusionReactorBuild entity) ->
            new Bar(
                () -> {
                    boolean hasCryo = entity.hasCryofluid();
                    ReactorState rs = FusionReactorModel.classifyState(entity.state, hasCryo);
                    return rs == ReactorState.QUENCHING
                        ? "QUENCH " + Math.round(entity.state.quenchHeat * 100f) + "%"
                        : rs.name();
                },
                () -> entity.state.quenchHeat > 0.35f ? Pal.remove : Pal.lightOrange,
                () -> entity.state.quenchHeat
            )
        );
    }

    public class FusionReactorBuild extends GeneratorBuild {
        public FusionSnapshot state = FusionSnapshot.initial();

        public boolean hasCryofluid() {
            return hasCryofluid(1.0f);
        }

        public boolean hasCryofluid(float dt) {
            return liquids != null && liquids.get(QuintessenceLiquids.cryofluid) >= Balance.FUSION_CRYO_USAGE * Math.max(dt, 0.01f) * 0.5f;
        }

        public boolean hasHydrogen(float dt) {
            return liquids != null && liquids.get(QuintessenceLiquids.hydrogen) >= Balance.FUSION_HYDROGEN_USAGE * Math.max(dt, 0.01f) * 0.5f;
        }

        @Override
        public boolean acceptPayload(Building source, Payload payload) {
            if (!(payload instanceof BuildPayload bp)) {
                return false;
            }
            return bp.block() == QuintessenceTier5Blocks.superconductingCoil
                && FusionReactorModel.canAcceptCoil(state.primedCoils);
        }

        @Override
        public void handlePayload(Building source, Payload payload) {
            if (payload instanceof BuildPayload bp
                && bp.block() == QuintessenceTier5Blocks.superconductingCoil
                && FusionReactorModel.canAcceptCoil(state.primedCoils)) {
                state = new FusionSnapshot(
                    state.primedCoils + 1,
                    state.plasmaActive,
                    state.quenchHeat,
                    false,
                    state.quenchCount
                );
            }
        }

        @Override
        public boolean acceptLiquid(Building source, Liquid liquid) {
            return (liquid == QuintessenceLiquids.hydrogen || liquid == QuintessenceLiquids.cryofluid)
                && liquids != null && liquids.get(liquid) < liquidCapacity;
        }

        @Override
        public void updateTile() {
            super.updateTile();
            float dt = delta();
            float dtSeconds = dt / 60.0f;

            boolean hasH2 = hasHydrogen(dt);
            boolean hasCryo = hasCryofluid(dt);

            state = FusionReactorModel.step(state, enabled, hasH2, hasCryo, dtSeconds);
            productionEfficiency = FusionReactorModel.productionEfficiency(state, enabled, hasH2, hasCryo);

            if (state.plasmaActive && liquids != null) {
                if (hasH2) {
                    liquids.remove(QuintessenceLiquids.hydrogen, Math.min(liquids.get(QuintessenceLiquids.hydrogen), Balance.FUSION_HYDROGEN_USAGE * dt));
                }
                if (hasCryo) {
                    float consumedCryo = Math.min(liquids.get(QuintessenceLiquids.cryofluid), Balance.FUSION_CRYO_USAGE * dt);
                    liquids.remove(QuintessenceLiquids.cryofluid, consumedCryo);
                    float hotSpace = liquidCapacity - liquids.get(QuintessenceLiquids.hotCryofluid);
                    if (hotSpace > 0.0f) {
                        handleLiquid(this, QuintessenceLiquids.hotCryofluid, Math.min(consumedCryo, hotSpace));
                    }
                }
            }

            if (state.quenchedThisStep) {
                onQuenchTriggered();
            }

            if (power != null && power.graph != null) {
                GridDynamicController.ensureUpdated(power.graph);
            }

            if (liquids != null && liquids.get(QuintessenceLiquids.hotCryofluid) > 0.01f) {
                dumpLiquid(QuintessenceLiquids.hotCryofluid);
            }
        }

        private void onQuenchTriggered() {
            tripConnectedBreakers();
            Fx.reactorExplosion.at(x, y);
            damage(Balance.FUSION_QUENCH_DAMAGE);
        }

        private void tripConnectedBreakers() {
            if (power == null || power.graph == null) {
                return;
            }
            PowerGraph graph = power.graph;
            // Copia gli elementi prima di far scattare i sezionatori perché trip modifica graph.all
            arc.struct.Seq<GridBreakerBlock.GridBreakerBuild> toTrip = new arc.struct.Seq<>();
            for (int i = 0; i < graph.all.size; i++) {
                Building b = graph.all.items[i];
                if (b instanceof GridBreakerBlock.GridBreakerBuild breaker && !breaker.isCircuitOpen()) {
                    toTrip.add(breaker);
                }
            }
            for (int i = 0; i < toTrip.size; i++) {
                toTrip.items[i].tripFromExternalFault();
            }
        }

        @Override
        public byte version() {
            return 1;
        }

        @Override
        public void write(Writes write) {
            super.write(write);
            write.b(state.primedCoils);
            write.bool(state.plasmaActive);
            write.f(state.quenchHeat);
            write.i(state.quenchCount);
        }

        @Override
        public void read(Reads read, byte revision) {
            super.read(read, revision);
            if (revision >= 1) {
                int coils = read.b();
                boolean active = read.bool();
                float heat = read.f();
                int quenches = read.i();
                state = new FusionSnapshot(coils, active, heat, false, quenches);
            }
        }
    }
}
