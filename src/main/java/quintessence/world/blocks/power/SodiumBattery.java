package quintessence.world.blocks.power;

import mindustry.world.blocks.power.Battery;
import mindustry.world.draw.DrawDefault;
import quintessence.world.power.GridDynamicController;

/**
 * Accumulatore chimico modulare a Ioni di Sodio (1x1, 1.5 MJ, §5.1).
 * Mantiene il supporto alla frequenza di rete durante deficit di media durata fino alla soglia di riserva.
 */
public class SodiumBattery extends Battery {

    public SodiumBattery(String name) {
        super(name);
        update = true;
        drawer = new DrawDefault();
        buildType = SodiumBatteryBuild::new;
    }

    @Override
    public void setBars() {
        super.setBars();
        addBar("quintessence-frequency", GridDynamicController::createFrequencyBar);
    }

    public class SodiumBatteryBuild extends BatteryBuild {
        @Override
        public void updateTile() {
            super.updateTile();
            if (power != null && power.graph != null) {
                GridDynamicController.ensureUpdated(power.graph);
            }
        }
    }
}
