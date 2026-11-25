package quintessence.world.blocks.power;

import mindustry.gen.Building;
import mindustry.type.Liquid;
import mindustry.world.blocks.power.ConsumeGenerator;
import quintessence.QuintessenceLiquids;
import quintessence.world.power.GridDynamicController;
import quintessence.world.power.SteamThermalModel;

/**
 * Centrale ad Alta Pressione (3x3, T2, §5.1, §5.2).
 * Eroga potenza continua elevata (~800 kW) bruciando combustibile con sola Acqua Purificata.
 * Rifiuta la salamoia grezza e va in stallo per corrosione se esposta a fluidi salini.
 */
public class HighPressureGenerator extends ConsumeGenerator {

    public HighPressureGenerator(String name) {
        super(name);
        buildType = HighPressureGeneratorBuild::new;
    }

    @Override
    public void setBars() {
        super.setBars();
        addBar("quintessence-frequency", GridDynamicController::createFrequencyBar);
    }

    public class HighPressureGeneratorBuild extends ConsumeGeneratorBuild {
        public boolean hasCorrosiveBrine() {
            return liquids != null && liquids.get(QuintessenceLiquids.brine) > 0.001f;
        }

        public boolean hasPurifiedWater() {
            return liquids != null && liquids.get(QuintessenceLiquids.purifiedWater) > 0.001f;
        }

        @Override
        public boolean acceptLiquid(Building source, Liquid liquid) {
            return liquid == QuintessenceLiquids.purifiedWater && super.acceptLiquid(source, liquid);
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
                * SteamThermalModel.computeHighPressureEfficiency(hasPurifiedWater(), hasCorrosiveBrine());
        }
    }
}
