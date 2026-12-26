package quintessence.world.blocks.production;

import arc.math.Mathf;
import arc.struct.ObjectSet;
import arc.struct.Seq;
import arc.util.Time;
import mindustry.gen.Building;
import mindustry.graphics.Pal;
import mindustry.type.Liquid;
import mindustry.ui.Bar;
import mindustry.world.blocks.production.GenericCrafter;
import quintessence.Balance;
import quintessence.QuintessenceLiquids;
import quintessence.world.production.BioReactorModel;
import quintessence.world.production.BioReactorModel.BioSpecialization;
import quintessence.world.production.BioReactorModel.CultureSnapshot;

/**
 * Cella modulare biologica aggregabile (2x2, T3, §6.1, §6.2).
 * Celle adiacenti della stessa specializzazione condividono buffer di nutrienti e bonus di resa
 * (+5% per cella aggiuntiva, cap +25% a 6 celle) e seguono la macchina a stati della coltura viva.
 */
public class BioReactorCellBlock extends GenericCrafter {
    public BioSpecialization specialization = BioSpecialization.NONE;
    public float nutrientUsage = Balance.BIOPLASTIC_CELL_NUTRIENTS_USAGE;
    public float basePowerKw = Balance.BIOPLASTIC_CELL_POWER_KW;
    private boolean powerRegistered;

    public BioReactorCellBlock(String name) {
        super(name);
        size = 2;
        hasPower = true;
        hasLiquids = true;
        ignoreLiquidFullness = true;
        buildType = BioReactorCellBuild::new;
    }

    @Override
    public void init() {
        if (!powerRegistered) {
            float displayed = Balance.kWToPower(basePowerKw);
            consumePowerDynamic(displayed, (BioReactorCellBuild b) -> b.currentPowerUsage());
            powerRegistered = true;
        }
        super.init();
    }

    @Override
    public void setBars() {
        super.setBars();
        addBar("quintessence-bio-cluster", (BioReactorCellBuild entity) ->
            new Bar(
                () -> "Cluster x" + entity.clusterSize + " (" + entity.culture.state.name() + ")",
                () -> Pal.heal,
                () -> BioReactorModel.clusterEfficiencyMultiplier(entity.clusterSize) / (1.0f + Balance.BIO_CLUSTER_MAX_BONUS)
            )
        );
    }

    public class BioReactorCellBuild extends GenericCrafterBuild {
        public CultureSnapshot culture = CultureSnapshot.initial();
        public int clusterSize = 1;

        public float currentPowerUsage() {
            return Balance.kWToPower(basePowerKw) * culture.powerMultiplier;
        }

        public BioSpecialization getSpecialization() {
            return specialization;
        }

        @Override
        public void onProximityUpdate() {
            super.onProximityUpdate();
            recomputeCluster();
        }

        @Override
        public void onRemoved() {
            Seq<Building> neighbors = new Seq<>(proximity);
            super.onRemoved();
            for (int i = 0; i < neighbors.size; i++) {
                Building n = neighbors.get(i);
                if (n instanceof BioReactorCellBuild other && n.isAdded()) {
                    other.recomputeCluster();
                }
            }
        }

        public void recomputeCluster() {
            ObjectSet<BioReactorCellBuild> visited = new ObjectSet<>();
            Seq<BioReactorCellBuild> queue = new Seq<>();
            visited.add(this);
            queue.add(this);

            while (queue.size > 0) {
                BioReactorCellBuild current = queue.pop();
                for (int i = 0; i < current.proximity.size; i++) {
                    Building adj = current.proximity.get(i);
                    if (adj instanceof BioReactorCellBuild other
                        && !visited.contains(other)
                        && BioReactorModel.canMerge(getSpecialization(), other.getSpecialization())) {
                        visited.add(other);
                        queue.add(other);
                    }
                }
            }

            int total = visited.size;
            for (BioReactorCellBuild member : visited) {
                member.clusterSize = total;
            }
        }

        private void equalizeNutrients() {
            if (liquids == null) {
                return;
            }
            float mine = liquids.get(QuintessenceLiquids.bioNutrients);
            for (int i = 0; i < proximity.size; i++) {
                Building adj = proximity.get(i);
                if (adj instanceof BioReactorCellBuild other
                    && other.liquids != null
                    && BioReactorModel.canMerge(getSpecialization(), other.getSpecialization())) {
                    float theirs = other.liquids.get(QuintessenceLiquids.bioNutrients);
                    if (mine > theirs + 0.05f) {
                        float transfer = (mine - theirs) * 0.25f;
                        liquids.remove(QuintessenceLiquids.bioNutrients, transfer);
                        other.liquids.add(QuintessenceLiquids.bioNutrients, transfer);
                        mine -= transfer;
                    }
                }
            }
        }

        @Override
        public boolean shouldConsume() {
            return enabled
                && (culture.state == BioReactorModel.CultureState.NOMINAL
                    || culture.state == BioReactorModel.CultureState.SHOCK_RESTART);
        }

        private boolean isOutputFull() {
            if (outputItems != null && items != null) {
                for (int i = 0; i < outputItems.length; i++) {
                    if (items.get(outputItems[i].item) >= itemCapacity) {
                        return true;
                    }
                }
            }
            if (outputLiquids != null && liquids != null && outputLiquids.length > 0) {
                boolean allFull = true;
                for (int i = 0; i < outputLiquids.length; i++) {
                    if (liquids.get(outputLiquids[i].liquid) >= liquidCapacity - 0.01f) {
                        if (!dumpExtraLiquid) {
                            return true;
                        }
                    } else {
                        allFull = false;
                    }
                }
                if (allFull) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean acceptLiquid(Building source, Liquid liquid) {
            if (liquid == QuintessenceLiquids.bioNutrients && liquids != null) {
                return liquids.get(liquid) < liquidCapacity;
            }
            return super.acceptLiquid(source, liquid);
        }

        @Override
        public void updateTile() {
            equalizeNutrients();

            float dt = delta();
            float dtSeconds = dt / 60.0f;
            boolean hasNutrients = liquids != null
                && liquids.get(QuintessenceLiquids.bioNutrients) >= nutrientUsage * dt * 0.1f;

            culture = BioReactorModel.stepCulture(culture, hasNutrients, isOutputFull(), dtSeconds);

            if (hasNutrients && culture.nutrientFactor > 0.0f && liquids != null) {
                float consumeAmt = nutrientUsage * culture.nutrientFactor * dt;
                liquids.remove(QuintessenceLiquids.bioNutrients,
                    Math.min(liquids.get(QuintessenceLiquids.bioNutrients), consumeAmt));
            }

            float clusterBonus = BioReactorModel.clusterEfficiencyMultiplier(clusterSize);
            float effectiveYield = culture.yieldFactor * clusterBonus;

            if (efficiency > 0f && effectiveYield > 0f) {
                progress += getProgressIncrease(craftTime) * effectiveYield;
                warmup = Mathf.approachDelta(warmup, warmupTarget(), warmupSpeed);

                if (outputLiquids != null && liquids != null) {
                    float inc = getProgressIncrease(1f) * effectiveYield;
                    for (int i = 0; i < outputLiquids.length; i++) {
                        float amt = Math.min(
                            outputLiquids[i].amount * inc,
                            liquidCapacity - liquids.get(outputLiquids[i].liquid)
                        );
                        if (amt > 0f) {
                            handleLiquid(this, outputLiquids[i].liquid, amt);
                        }
                    }
                }
            } else {
                warmup = Mathf.approachDelta(warmup, 0f, warmupSpeed);
            }

            totalProgress += warmup * Time.delta;

            if (progress >= 1f) {
                craft();
            }

            dumpOutputs();
        }
    }
}
