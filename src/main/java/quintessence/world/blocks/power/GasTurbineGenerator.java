package quintessence.world.blocks.power;

import mindustry.gen.Building;
import mindustry.type.Liquid;
import mindustry.world.blocks.power.ConsumeGenerator;
import quintessence.Balance;
import quintessence.QuintessenceLiquids;
import quintessence.world.power.GridDynamicController;
import quintessence.world.production.Tier3ProcessModel;

/**
 * Turbina a Gas di Picco (2x2, T3, §5.1, §5.2).
 * Brucia GPL ad avvio rapido (~1200 kW) con booster opzionale a Ozono (+25%).
 */
public class GasTurbineGenerator extends ConsumeGenerator {

    public GasTurbineGenerator(String name) {
        super(name);
        explodeOnFull = false;
        warmupSpeed = Balance.GAS_TURBINE_WARMUP_SPEED;
        baseExplosiveness = 12.0f;
        buildType = GasTurbineGeneratorBuild::new;
    }

    @Override
    public void setBars() {
        super.setBars();
        addBar("quintessence-frequency", GridDynamicController::createFrequencyBar);
    }

    public class GasTurbineGeneratorBuild extends ConsumeGeneratorBuild {
        public boolean hasLpg() {
            return liquids != null && liquids.get(QuintessenceLiquids.lpg) > 0.001f;
        }

        public boolean hasOzone() {
            return liquids != null && liquids.get(QuintessenceLiquids.ozone) > 0.001f;
        }

        @Override
        public boolean acceptLiquid(Building source, Liquid liquid) {
            return (liquid == QuintessenceLiquids.lpg || liquid == QuintessenceLiquids.ozone)
                && liquids != null
                && liquids.get(liquid) < liquidCapacity;
        }

        @Override
        public void updateTile() {
            super.updateTile();
            if (power != null && power.graph != null) {
                GridDynamicController.ensureUpdated(power.graph);
            }
        }

        @Override
        public float getPowerProduction() {
            return super.getPowerProduction()
                * Tier3ProcessModel.computeGasTurbineMultiplier(hasLpg(), hasOzone());
        }
    }
}
