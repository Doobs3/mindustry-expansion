package quintessence.world.blocks.production;

import arc.math.Mathf;
import mindustry.content.Fx;
import mindustry.gen.Building;
import mindustry.type.Liquid;
import quintessence.QuintessenceLiquids;
import quintessence.world.production.Tier3ProcessModel;

/**
 * Trivella a purezza con efficienza scalata dal fluido operativo (§9.2.E).
 * Accetta Salamoia (resa 65%) oppure Acqua Purificata (resa 100%); a secco resta ferma (0%).
 */
public class FluidScaledPurityDrill extends PurityDrill {

    public FluidScaledPurityDrill(String name) {
        super(name);
        hasLiquids = true;
        buildType = FluidScaledPurityDrillBuild::new;
    }

    public class FluidScaledPurityDrillBuild extends PurityDrillBuild {
        public boolean hasBrine() {
            return liquids != null && liquids.get(QuintessenceLiquids.brine) > 0.001f;
        }

        public boolean hasPurifiedWater() {
            return liquids != null && liquids.get(QuintessenceLiquids.purifiedWater) > 0.001f;
        }

        public float fluidEfficiency() {
            return Tier3ProcessModel.computePneumaticDrillEfficiency(hasPurifiedWater(), hasBrine());
        }

        @Override
        public boolean acceptLiquid(Building source, Liquid liquid) {
            return (liquid == QuintessenceLiquids.brine || liquid == QuintessenceLiquids.purifiedWater)
                && liquids != null
                && liquids.get(liquid) < liquidCapacity;
        }

        @Override
        public void updateTile() {
            if (timer(timerDump, dumpTime / timeScale)) {
                dump(dominantItem != null && items.has(dominantItem) ? dominantItem : null);
            }

            if (dominantItem == null) {
                return;
            }

            timeDrilled += warmup * delta();

            float delay = getDrillTime(dominantItem);
            float fluidEff = fluidEfficiency();

            if (items.total() < itemCapacity && dominantItems > 0 && efficiency > 0 && fluidEff > 0f) {
                float speed = efficiency * fluidEff;
                lastDrillSpeed = (speed * dominantYield * warmup) / delay;
                warmup = Mathf.approachDelta(warmup, speed, warmupSpeed);
                progress += delta() * dominantYield * warmup * speed;
            } else {
                warmup = Mathf.approachDelta(warmup, 0f, warmupSpeed);
                lastDrillSpeed = 0f;
            }

            if (dominantItems > 0 && efficiency > 0 && fluidEff > 0f && warmup > 0f
                && (drillEffect != Fx.none || updateEffect != Fx.none)) {
                if (Mathf.chanceDelta(updateEffectChance * warmup)) {
                    updateEffect.at(x + Mathf.range(size * 2f), y + Mathf.range(size * 2f));
                }
                if (drillEffect != Fx.none && Mathf.chanceDelta(drillEffectChance * warmup)) {
                    drillEffect.at(x + Mathf.range(drillEffectRnd), y + Mathf.range(drillEffectRnd), dominantItem.color);
                }
            }

            if (progress >= delay) {
                items.add(dominantItem, 1);
                progress %= delay;
            }
        }
    }
}
