package quintessence.world.blocks.power;

import arc.math.Mathf;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.graphics.Pal;
import mindustry.type.Item;
import mindustry.ui.Bar;
import mindustry.world.blocks.power.PowerGenerator;
import quintessence.Balance;
import quintessence.QuintessenceItems;
import quintessence.QuintessenceLiquids;
import quintessence.world.blocks.nuclear.FalloutApplier;
import quintessence.world.power.NuclearSafetyModel;

/**
 * Centrale Nucleare a Fissione (4x4, T4, ~5 MW, §5.1, §5.2, Decisione 0004).
 * Circuito chiuso Criofluid freddo -> Criofluid esausto; emette Scorie Radioattive Non-Core.
 * L'assenza di raffreddamento o la saturazione scorie provoca surriscaldamento e meltdown.
 */
public class FissionPlantBlock extends PowerGenerator {
    public float itemDuration = Balance.FISSION_PLANT_ITEM_DURATION;

    public FissionPlantBlock(String name) {
        super(name);
        size = 4;
        hasItems = true;
        hasLiquids = true;
        outputsLiquid = true;
        itemCapacity = 20;
        liquidCapacity = 80.0f;
        buildType = FissionPlantBuild::new;
    }

    @Override
    public void setBars() {
        super.setBars();
        addBar("quintessence-core-heat", (FissionPlantBuild entity) ->
            new Bar(
                () -> "Core " + Math.round(entity.coreHeat * 100f) + "%",
                () -> entity.coreHeat > 0.7f ? Pal.remove : Pal.lightOrange,
                () -> entity.coreHeat
            )
        );
    }

    public class FissionPlantBuild extends GeneratorBuild {
        public float fuelTimer = 0.0f;
        public float coreHeat = 0.0f;

        @Override
        public void updateTile() {
            super.updateTile();
            float dt = delta();
            float dtSeconds = dt / 60.0f;

            boolean wasteFull = items != null && items.get(QuintessenceItems.radioactiveWaste) >= itemCapacity;
            boolean hasCryo = liquids != null && liquids.get(QuintessenceLiquids.cryofluid) >= Balance.FISSION_PLANT_CRYO_USAGE * dt * 0.5f;

            if (fuelTimer <= 0.0f && enabled && items != null && items.get(QuintessenceItems.fissileFuelRods) > 0 && !wasteFull) {
                items.remove(QuintessenceItems.fissileFuelRods, 1);
                fuelTimer = itemDuration;
            }

            boolean active = fuelTimer > 0.0f && enabled;
            if (active) {
                fuelTimer = Math.max(0.0f, fuelTimer - dt);
                if (hasCryo && liquids != null) {
                    float consumed = Math.min(liquids.get(QuintessenceLiquids.cryofluid), Balance.FISSION_PLANT_CRYO_USAGE * dt);
                    liquids.remove(QuintessenceLiquids.cryofluid, consumed);
                    float hotSpace = liquidCapacity - liquids.get(QuintessenceLiquids.hotCryofluid);
                    if (hotSpace > 0.0f) {
                        handleLiquid(this, QuintessenceLiquids.hotCryofluid, Math.min(consumed, hotSpace));
                    }
                }
                if (fuelTimer <= 0.0f && items != null && items.get(QuintessenceItems.radioactiveWaste) < itemCapacity) {
                    items.add(QuintessenceItems.radioactiveWaste, 1);
                }
            }

            productionEfficiency = (active && hasCryo && !wasteFull) ? 1.0f : (active ? 0.25f : 0.0f);

            coreHeat = NuclearSafetyModel.stepCoreHeat(coreHeat, active, hasCryo, wasteFull, dtSeconds);
            if (NuclearSafetyModel.isMeltdownTriggered(coreHeat)) {
                FalloutApplier.applyCrater(tileX(), tileY(), Balance.FALLOUT_CRATER_RADIUS_DEFAULT);
                coreHeat = 0.0f;
                kill();
            }

            dumpOutputs();
        }

        private void dumpOutputs() {
            if (items != null && items.get(QuintessenceItems.radioactiveWaste) > 0) {
                dump(QuintessenceItems.radioactiveWaste);
            }
            if (liquids != null && liquids.get(QuintessenceLiquids.hotCryofluid) > 0.01f) {
                dumpLiquid(QuintessenceLiquids.hotCryofluid);
            }
        }

        @Override
        public boolean acceptItem(mindustry.gen.Building source, Item item) {
            return item == QuintessenceItems.fissileFuelRods && items != null && items.get(item) < itemCapacity;
        }

        @Override
        public void write(Writes write) {
            super.write(write);
            write.f(fuelTimer);
            write.f(coreHeat);
        }

        @Override
        public void read(Reads read, byte revision) {
            super.read(read, revision);
            fuelTimer = read.f();
            coreHeat = read.f();
        }
    }
}
