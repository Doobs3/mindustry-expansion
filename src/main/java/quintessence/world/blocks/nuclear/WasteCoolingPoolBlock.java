package quintessence.world.blocks.nuclear;

import arc.math.Mathf;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.graphics.Pal;
import mindustry.ui.Bar;
import mindustry.world.blocks.production.GenericCrafter;
import quintessence.Balance;
import quintessence.QuintessenceItems;
import quintessence.QuintessenceLiquids;
import quintessence.world.power.NuclearSafetyModel;

/**
 * Vasca di Raffreddamento Scorie (3x3, T4, §8, Decisione 0004).
 * Senza flusso continuo di acqua purificata bolle a secco dopo 30s creando un cratere fallout.
 */
public class WasteCoolingPoolBlock extends GenericCrafter {
    public WasteCoolingPoolBlock(String name) {
        super(name);
        size = 3;
        hasPower = true;
        hasItems = true;
        hasLiquids = true;
        itemCapacity = 30;
        liquidCapacity = 60.0f;
        ignoreLiquidFullness = true;
        buildType = WasteCoolingPoolBuild::new;
    }

    @Override
    public void setBars() {
        super.setBars();
        addBar("quintessence-pool-boil", (WasteCoolingPoolBuild entity) ->
            new Bar(
                () -> "Boil " + Math.round((entity.drySeconds / Balance.WASTE_POOL_BOIL_SECONDS) * 100f) + "%",
                () -> Pal.remove,
                () -> Mathf.clamp(entity.drySeconds / Balance.WASTE_POOL_BOIL_SECONDS)
            )
        );
    }

    public class WasteCoolingPoolBuild extends GenericCrafterBuild {
        public float drySeconds = 0.0f;

        @Override
        public void updateTile() {
            super.updateTile();
            float dtSeconds = delta() / 60.0f;
            boolean hasWaste = items != null && items.get(QuintessenceItems.radioactiveWaste) > 0;
            boolean hasWater = liquids != null && liquids.get(QuintessenceLiquids.purifiedWater) >= Balance.WASTE_POOL_WATER_USAGE * 0.5f;

            drySeconds = NuclearSafetyModel.stepPoolBoilTimer(drySeconds, hasWaste, hasWater, dtSeconds);
            if (NuclearSafetyModel.isPoolBoiloutTriggered(drySeconds)) {
                FalloutApplier.applyCrater(tileX(), tileY(), Balance.FALLOUT_CRATER_RADIUS_DEFAULT);
                drySeconds = 0.0f;
                kill();
            }
        }

        @Override
        public void write(Writes write) {
            super.write(write);
            write.f(drySeconds);
        }

        @Override
        public void read(Reads read, byte revision) {
            super.read(read, revision);
            drySeconds = read.f();
        }
    }
}
