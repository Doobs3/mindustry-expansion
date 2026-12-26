package quintessence.world.blocks.power;

import mindustry.world.blocks.power.ConsumeGenerator;
import quintessence.world.power.GridDynamicController;

/**
 * Generatore Termico a Nafta (3x3, T3, §5.1, §5.2).
 * Erogazione base continua (~900 kW) integrata con la rete dinamica a frequenza.
 */
public class HydrocarbonGenerator extends ConsumeGenerator {

    public HydrocarbonGenerator(String name) {
        super(name);
        explodeOnFull = false;
        buildType = HydrocarbonGeneratorBuild::new;
    }

    @Override
    public void setBars() {
        super.setBars();
        addBar("quintessence-frequency", GridDynamicController::createFrequencyBar);
    }

    public class HydrocarbonGeneratorBuild extends ConsumeGeneratorBuild {
        @Override
        public void updateTile() {
            super.updateTile();
            if (power != null && power.graph != null) {
                GridDynamicController.ensureUpdated(power.graph);
            }
        }
    }
}
