package quintessence.world.blocks.production;

import arc.math.Mathf;
import mindustry.Vars;
import mindustry.graphics.Pal;
import mindustry.type.LiquidStack;
import mindustry.ui.Bar;
import mindustry.world.blocks.production.GenericCrafter;
import quintessence.Balance;
import quintessence.QuintessenceLiquids;
import quintessence.world.production.OilFractionModel;

/**
 * Torre di Distillazione Frazionata (3x3, T3, §3.2).
 * Separa Petrolio Grezzo in GPL, Nafta e Bitume secondo la pesantezza del settore.
 */
public class FractionalDistillationTower extends GenericCrafter {

    public FractionalDistillationTower(String name) {
        super(name);
        rotate = true;
        dumpExtraLiquid = false;
        ignoreLiquidFullness = false;
        liquidOutputDirections = new int[]{0, 1, 3};
        buildType = FractionalDistillationTowerBuild::new;
    }

    public static float currentSectorHeaviness() {
        int sectorId = -1;
        if (Vars.state != null && Vars.state.rules != null && Vars.state.rules.sector != null) {
            sectorId = Vars.state.rules.sector.id;
        }
        return OilFractionModel.sectorHeaviness(sectorId);
    }

    @Override
    public void setBars() {
        super.setBars();
        addBar("quintessence-oil-heaviness", (FractionalDistillationTowerBuild entity) ->
            new Bar(
                () -> "Crude H: " + Math.round(entity.cachedHeaviness * 100f) + "%",
                () -> Pal.accent,
                () -> entity.cachedHeaviness
            )
        );
    }

    public class FractionalDistillationTowerBuild extends GenericCrafterBuild {
        public float cachedHeaviness = 0.5f;

        @Override
        public void updateTile() {
            cachedHeaviness = currentSectorHeaviness();
            OilFractionModel.FractionRates rates = OilFractionModel.computeFractions(
                Balance.DISTILLATION_TOTAL_OUTPUT,
                cachedHeaviness
            );

            if (efficiency > 0f && liquids != null) {
                progress += getProgressIncrease(craftTime);
                warmup = Mathf.approachDelta(warmup, warmupTarget(), warmupSpeed);

                float inc = getProgressIncrease(1f);
                handleFraction(QuintessenceLiquids.lpg, rates.lpg * inc);
                handleFraction(QuintessenceLiquids.naphtha, rates.naphtha * inc);
                handleFraction(QuintessenceLiquids.bitumen, rates.bitumen * inc);

                if (wasVisible && Mathf.chanceDelta(updateEffectChance)) {
                    updateEffect.at(x + Mathf.range(size * updateEffectSpread), y + Mathf.range(size * updateEffectSpread));
                }
            } else {
                warmup = Mathf.approachDelta(warmup, 0f, warmupSpeed);
            }

            totalProgress += warmup * arc.util.Time.delta;

            if (progress >= 1f) {
                craft();
            }

            dumpOutputs();
        }

        private void handleFraction(mindustry.type.Liquid liquid, float amount) {
            if (liquid == null || amount <= 0f) {
                return;
            }
            float space = liquidCapacity - liquids.get(liquid);
            if (space > 0f) {
                handleLiquid(this, liquid, Math.min(amount, space));
            }
        }

        @Override
        public float getProgressIncrease(float baseTime) {
            if (baseTime <= 0f) {
                return 0f;
            }
            if (outputLiquids == null || liquids == null) {
                return edelta() / baseTime;
            }
            OilFractionModel.FractionRates rates = OilFractionModel.computeFractions(
                Balance.DISTILLATION_TOTAL_OUTPUT,
                cachedHeaviness
            );
            float ed = edelta();
            if (ed <= 0f) {
                return 0f;
            }
            float scaling = 1f;
            scaling = Math.min(scaling, fractionSpaceRatio(QuintessenceLiquids.lpg, rates.lpg, ed));
            scaling = Math.min(scaling, fractionSpaceRatio(QuintessenceLiquids.naphtha, rates.naphtha, ed));
            scaling = Math.min(scaling, fractionSpaceRatio(QuintessenceLiquids.bitumen, rates.bitumen, ed));
            return (ed / baseTime) * Math.max(0f, Math.min(1f, scaling));
        }

        private float fractionSpaceRatio(mindustry.type.Liquid liquid, float rate, float ed) {
            if (liquid == null || rate <= 0f) {
                return 1f;
            }
            return (liquidCapacity - liquids.get(liquid)) / (rate * ed);
        }
    }

    public static LiquidStack[] nominalOutputs() {
        OilFractionModel.FractionRates mid = OilFractionModel.computeFractions(Balance.DISTILLATION_TOTAL_OUTPUT, 0.5f);
        return new LiquidStack[]{
            new LiquidStack(QuintessenceLiquids.lpg, mid.lpg),
            new LiquidStack(QuintessenceLiquids.naphtha, mid.naphtha),
            new LiquidStack(QuintessenceLiquids.bitumen, mid.bitumen)
        };
    }
}
