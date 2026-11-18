package quintessence.world.blocks.power;

import arc.Core;
import mindustry.graphics.Pal;
import mindustry.ui.Bar;
import mindustry.world.blocks.power.PowerBlock;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatUnit;
import quintessence.Balance;
import quintessence.world.power.GridDynamicController;
import quintessence.world.power.GridFrequencyModel;

/**
 * Dissipatore di Carico (Dump Load 2x2, §5.1, §5.4).
 * Assorbe dinamicamente la potenza in eccesso quando la frequenza supera il 102%, stabilizzando la sovra-generazione.
 */
public class DumpLoadBlock extends PowerBlock {
    public float maxDumpKw = Balance.DUMP_LOAD_MAX_KW;

    public DumpLoadBlock(String name) {
        super(name);
        update = true;
        solid = true;
        hasPower = true;
        consumesPower = true;
        consumePowerDynamic((DumpLoadBuild build) -> build.currentDemandPower());
        buildType = DumpLoadBuild::new;
    }

    @Override
    public void setStats() {
        super.setStats();
        stats.add(Stat.powerUse, maxDumpKw, StatUnit.powerSecond);
    }

    @Override
    public void setBars() {
        super.setBars();
        addBar("quintessence-frequency", GridDynamicController::createFrequencyBar);
        addBar("quintessence-dump-load", (DumpLoadBuild build) -> new Bar(
            () -> Math.round(build.activeKw) + " kW",
            () -> Pal.lightOrange,
            () -> maxDumpKw > 0.0f ? Math.min(1.0f, build.activeKw / maxDumpKw) : 0.0f
        ));
    }

    public class DumpLoadBuild extends mindustry.gen.Building {
        public float activeKw = 0.0f;

        public float currentDemandPower() {
            return Balance.kWToPower(activeKw);
        }

        @Override
        public void updateTile() {
            super.updateTile();
            if (power == null || power.graph == null) {
                activeKw = 0.0f;
                return;
            }
            GridDynamicController.ensureUpdated(power.graph);
            float freq = GridDynamicController.getFrequency(power.graph);
            activeKw = GridFrequencyModel.computeDumpLoadDemandKw(freq, maxDumpKw);
        }
    }
}
