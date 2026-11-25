package quintessence.world.blocks.production;

import mindustry.gen.Building;
import mindustry.type.Liquid;
import mindustry.world.blocks.production.GenericCrafter;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatValues;
import quintessence.world.power.SteamThermalModel;

/**
 * Forno/fonderia industriale con raffreddamento opzionale a cogenerazione (§5.2, §5.3).
 * La ricetta base opera normalmente anche a secco; quando riceve {@code coolingLiquid},
 * asporta calore generando {@code cogenerationLiquid} (es. Vapore) in condotta.
 */
public class CogenerationCrafter extends GenericCrafter {
    public Liquid coolingLiquid;
    public float coolingLiquidUsage;
    public Liquid cogenerationLiquid;
    public float cogenerationOutput;
    private boolean coolingConsumerRegistered;

    public CogenerationCrafter(String name) {
        super(name);
        buildType = CogenerationCrafterBuild::new;
    }

    @Override
    public void init() {
        if (!coolingConsumerRegistered
            && coolingLiquid != null
            && cogenerationLiquid != null
            && coolingLiquidUsage > 0.0f
            && cogenerationOutput > 0.0f) {
            hasLiquids = true;
            ignoreLiquidFullness = true;
            consumeLiquid(coolingLiquid, coolingLiquidUsage).optional(true, false).update(false);
            coolingConsumerRegistered = true;
        }
        super.init();
        if (coolingConsumerRegistered) {
            outputsLiquid = true;
            hasLiquids = true;
        }
    }

    @Override
    public void setStats() {
        super.setStats();
        if (cogenerationLiquid != null && cogenerationOutput > 0.0f) {
            stats.add(Stat.output, StatValues.liquid(cogenerationLiquid, cogenerationOutput * 60.0f, true));
        }
    }

    @Override
    public void setBars() {
        super.setBars();
        if (coolingLiquid != null && cogenerationLiquid != null) {
            removeBar("liquid");
            addLiquidBar(coolingLiquid);
            addLiquidBar(cogenerationLiquid);
        }
    }

    public class CogenerationCrafterBuild extends GenericCrafterBuild {
        @Override
        public boolean acceptLiquid(Building source, Liquid liquid) {
            return coolingLiquid != null
                && liquid == coolingLiquid
                && liquids != null
                && liquids.get(liquid) < liquidCapacity;
        }

        @Override
        public void updateTile() {
            super.updateTile();
            if (cogenerationLiquid == null || coolingLiquid == null || liquids == null) {
                return;
            }
            if (efficiency > 0.0f) {
                float availableWater = liquids.get(coolingLiquid);
                float freeSteam = Math.max(0.0f, liquidCapacity - liquids.get(cogenerationLiquid));
                SteamThermalModel.CogenerationStep step = SteamThermalModel.computeCogenerationStep(
                    efficiency,
                    availableWater,
                    freeSteam,
                    coolingLiquidUsage,
                    cogenerationOutput,
                    delta()
                );
                if (step.waterConsumed > 0.0f) {
                    liquids.remove(coolingLiquid, step.waterConsumed);
                }
                if (step.steamProduced > 0.0f) {
                    handleLiquid(this, cogenerationLiquid, step.steamProduced);
                }
            }
            dumpLiquid(cogenerationLiquid);
        }
    }
}
