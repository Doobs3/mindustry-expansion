package quintessence.world.blocks.liquid;

import arc.math.Mathf;
import mindustry.gen.Building;
import mindustry.graphics.Pal;
import mindustry.type.Liquid;
import mindustry.ui.Bar;
import mindustry.world.blocks.liquid.ArmoredConduit;
import quintessence.Balance;
import quintessence.world.liquid.HydraulicPressureModel;

/**
 * Condotta pressurizzata pesante (1x1, T3, §8) con propagazione discreta della pressione a hop.
 */
public class PressurizedConduit extends ArmoredConduit {
    public int maxHops = Balance.PRESSURIZED_CONDUIT_MAX_HOPS;

    public PressurizedConduit(String name) {
        super(name);
        leaks = false;
        buildType = PressurizedConduitBuild::new;
    }

    @Override
    public void setBars() {
        super.setBars();
        addBar("quintessence-pressure", (PressurizedConduitBuild entity) ->
            new Bar(
                () -> "P: " + Math.round(HydraulicPressureModel.pressureFraction(entity.pressureHops, maxHops) * 100f) + "%",
                () -> Pal.accent,
                () -> HydraulicPressureModel.pressureFraction(entity.pressureHops, maxHops)
            )
        );
    }

    public class PressurizedConduitBuild extends ArmoredConduitBuild {
        public int pressureHops = 0;

        @Override
        public void handleLiquid(Building source, Liquid liquid, float amount) {
            super.handleLiquid(source, liquid, amount);
            if (source instanceof PressurizedConduitBuild other) {
                int propagated = HydraulicPressureModel.computeNextHops(other.pressureHops, maxHops, false);
                if (propagated > pressureHops) {
                    pressureHops = propagated;
                }
            } else {
                pressureHops = HydraulicPressureModel.computeNextHops(0, maxHops, true);
            }
        }

        @Override
        public void updateTile() {
            smoothLiquid = Mathf.lerpDelta(smoothLiquid, liquids.currentAmount() / liquidCapacity, 0.05f);

            if (liquids.currentAmount() <= 0.001f) {
                pressureHops = 0;
                sleep();
                return;
            }

            if (HydraulicPressureModel.canFlowForward(pressureHops) && timer(timerFlow, 1)) {
                moveLiquidForward(leaks, liquids.current());
                noSleep();
            } else {
                sleep();
            }
        }
    }
}
