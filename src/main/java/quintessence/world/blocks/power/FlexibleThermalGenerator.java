package quintessence.world.blocks.power;

import mindustry.type.Liquid;
import mindustry.world.blocks.power.ConsumeGenerator;
import quintessence.Balance;
import quintessence.QuintessenceLiquids;

/**
 * Generatore termico a carbone con flessibilità idrica (§5.1, §5.2).
 * Brucia combustibile solido ed eroga energia elettrica.
 * Se alimentato con salamoia grezza, applica la penalità termica per incrostazioni saline (55% resa).
 * Se opera a secco o con acqua pura, mantiene la resa nominale del 100%.
 */
public class FlexibleThermalGenerator extends ConsumeGenerator {
    public float brineEfficiency = Balance.COAL_GEN_BRINE_EFFICIENCY;

    public FlexibleThermalGenerator(String name) {
        super(name);
        buildType = FlexibleThermalGeneratorBuild::new;
    }

    public class FlexibleThermalGeneratorBuild extends ConsumeGeneratorBuild {
        public boolean usingBrine() {
            return liquids != null && liquids.current() == QuintessenceLiquids.brine && liquids.currentAmount() > 0.001f;
        }

        public float getFluidEfficiencyMultiplier() {
            if (usingBrine()) {
                return brineEfficiency;
            }
            return 1.0f;
        }

        @Override
        public float getPowerProduction() {
            return super.getPowerProduction() * getFluidEfficiencyMultiplier();
        }
    }
}

