package quintessence.world.blocks.power;

import mindustry.world.blocks.power.Battery;
import mindustry.world.draw.DrawDefault;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatUnit;
import quintessence.Balance;
import quintessence.world.power.GridDynamicController;

/**
 * Volano d'Inerzia Cinetico (2x2, §5.1, §5.4).
 * Aumenta la costante di tempo inerziale del grafo elettrico (5–10 s) per assorbire i transitori di carico.
 */
public class FlywheelBlock extends Battery {
    public float inertiaSeconds = Balance.FLYWHEEL_INERTIA_SECONDS;

    public FlywheelBlock(String name) {
        super(name);
        update = true;
        drawer = new DrawDefault();
        buildType = FlywheelBuild::new;
    }

    @Override
    public void setStats() {
        super.setStats();
        stats.add(Stat.frequency, inertiaSeconds, StatUnit.seconds);
    }

    @Override
    public void setBars() {
        super.setBars();
        addBar("quintessence-frequency", GridDynamicController::createFrequencyBar);
    }

    public class FlywheelBuild extends BatteryBuild {
        @Override
        public void updateTile() {
            super.updateTile();
            if (power != null && power.graph != null) {
                GridDynamicController.ensureUpdated(power.graph);
            }
        }
    }
}
