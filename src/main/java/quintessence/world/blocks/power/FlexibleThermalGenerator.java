package quintessence.world.blocks.power;

import mindustry.gen.Building;
import mindustry.type.Liquid;
import mindustry.world.blocks.power.ConsumeGenerator;
import quintessence.Balance;
import quintessence.QuintessenceLiquids;
import quintessence.world.power.GridDynamicController;
import quintessence.world.power.SteamThermalModel;

/**
 * Generatore termico a carbone con acqua obbligatoria e flessibilità idrica (§5.1, §5.2, §9.1).
 * Brucia combustibile solido ed eroga energia elettrica solo se alimentato con un liquido ammesso:
 * - a secco: 0% (non eroga energia e non brucia combustibile)
 * - salamoia grezza: 55% (penalità termica per incrostazioni saline)
 * - acqua purificata: 100% (resa nominale)
 */
public class FlexibleThermalGenerator extends ConsumeGenerator {
    public float brineEfficiency = Balance.COAL_GEN_BRINE_EFFICIENCY;

    public FlexibleThermalGenerator(String name) {
        super(name);
        buildType = FlexibleThermalGeneratorBuild::new;
    }

    @Override
    public void setBars() {
        super.setBars();
        addBar("quintessence-frequency", GridDynamicController::createFrequencyBar);
    }

    public class FlexibleThermalGeneratorBuild extends ConsumeGeneratorBuild {
        public boolean usingBrine() {
            return liquids != null && liquids.get(QuintessenceLiquids.brine) > 0.001f;
        }

        public boolean usingPurifiedWater() {
            return liquids != null && liquids.get(QuintessenceLiquids.purifiedWater) > 0.001f;
        }

        public float getFluidEfficiencyMultiplier() {
            return SteamThermalModel.computeCoalGeneratorEfficiency(usingPurifiedWater(), usingBrine());
        }

        @Override
        public boolean acceptLiquid(Building source, Liquid liquid) {
            return (liquid == QuintessenceLiquids.brine || liquid == QuintessenceLiquids.purifiedWater)
                && super.acceptLiquid(source, liquid);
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
            return super.getPowerProduction() * getFluidEfficiencyMultiplier();
        }
    }
}

