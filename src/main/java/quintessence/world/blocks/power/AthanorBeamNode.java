package quintessence.world.blocks.power;

import mindustry.world.blocks.power.BeamNode;
import quintessence.world.power.GridDynamicController;

/**
 * Dorsale elettrica ortogonale per la rete ibrida di Athanor (Decisione 0005).
 * Collega impianti e sottostazioni lungo le 4 direzioni cardinali senza collegarsi ai nodi radiali piccoli.
 */
public class AthanorBeamNode extends BeamNode {

    public AthanorBeamNode(String name) {
        super(name);
        buildType = AthanorBeamNodeBuild::new;
    }

    @Override
    public void setBars() {
        super.setBars();
        addBar("quintessence-frequency", GridDynamicController::createFrequencyBar);
    }

    public class AthanorBeamNodeBuild extends BeamNodeBuild {
        @Override
        public void updateTile() {
            super.updateTile();
            if (power != null && power.graph != null) {
                GridDynamicController.ensureUpdated(power.graph);
            }
        }
    }
}
