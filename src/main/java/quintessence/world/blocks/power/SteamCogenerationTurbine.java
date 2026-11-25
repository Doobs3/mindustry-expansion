package quintessence.world.blocks.power;

import mindustry.world.blocks.power.ConsumeGenerator;
import quintessence.QuintessenceLiquids;
import quintessence.world.power.GridDynamicController;

/**
 * Turbina Cogenerativa a Vapore (2x2, T2, §5.1, §5.2, §5.3).
 * Converte il vapore di processo generato dai forni industriali in potenza elettrica di recupero
 * ed espelle vapore esausto verso torri di raffreddamento/condensatori.
 */
public class SteamCogenerationTurbine extends ConsumeGenerator {

    public SteamCogenerationTurbine(String name) {
        super(name);
        explodeOnFull = false;
        buildType = SteamCogenerationTurbineBuild::new;
    }

    @Override
    public void setBars() {
        super.setBars();
        addBar("quintessence-frequency", GridDynamicController::createFrequencyBar);
        addLiquidBar(QuintessenceLiquids.steam);
    }

    public class SteamCogenerationTurbineBuild extends ConsumeGeneratorBuild {
        @Override
        public void updateTile() {
            super.updateTile();
            if (power != null && power.graph != null) {
                GridDynamicController.ensureUpdated(power.graph);
            }
        }
    }
}
