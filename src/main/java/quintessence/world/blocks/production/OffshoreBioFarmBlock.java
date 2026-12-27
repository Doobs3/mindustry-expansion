package quintessence.world.blocks.production;

import arc.scene.ui.layout.Table;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.game.Team;
import mindustry.gen.Building;
import mindustry.graphics.Pal;
import mindustry.type.Liquid;
import mindustry.ui.Bar;
import mindustry.world.Block;
import mindustry.world.Tile;
import mindustry.world.meta.BlockGroup;
import quintessence.Balance;
import quintessence.QuintessenceItems;
import quintessence.QuintessenceLiquids;
import quintessence.world.QuintessenceEnvironment;
import quintessence.world.production.OffshoreBioModel;
import quintessence.world.production.OffshoreBioModel.MarineSpecialization;

/**
 * Piattaforma di Bio-Coltura Marina Galleggiante (2x2, T3, §6.3, Decisione 0007).
 * Richiede acqua profonda ({@code deep-brine}), zero Acqua Purificata/Sale e solo ~20 kW.
 * Tre specializzazioni selezionabili: Fotolisi Algale (H2), Biomassa Algale, Bio-Filtrazione (reflui).
 */
public class OffshoreBioFarmBlock extends Block {
    public OffshoreBioFarmBlock(String name) {
        super(name);
        size = 2;
        update = true;
        solid = true;
        floating = true;
        configurable = true;
        hasPower = true;
        hasItems = true;
        hasLiquids = true;
        outputsLiquid = true;
        itemCapacity = 20;
        liquidCapacity = 60.0f;
        group = BlockGroup.none;
        buildType = OffshoreBioFarmBuild::new;
        config(Integer.class, (OffshoreBioFarmBuild b, Integer ord) -> {
            MarineSpecialization[] vals = MarineSpecialization.values();
            if (ord != null && ord >= 0 && ord < vals.length) {
                b.specialization = vals[ord];
            }
        });
    }

    @Override
    public boolean canPlaceOn(Tile tile, Team team, int rotation) {
        if (tile == null) {
            return false;
        }
        return tile.floor() == QuintessenceEnvironment.deepBrine || tile.floor().isDeep();
    }

    @Override
    public void setBars() {
        super.setBars();
        addBar("quintessence-marine-spec", (OffshoreBioFarmBuild entity) ->
            new Bar(
                () -> entity.specialization.name(),
                () -> Pal.heal,
                () -> 1.0f
            )
        );
    }

    public class OffshoreBioFarmBuild extends Building {
        public MarineSpecialization specialization = MarineSpecialization.ALGAL_PHOTOLYSIS;
        public float progress = 0.0f;

        @Override
        public void buildConfiguration(Table table) {
            for (MarineSpecialization spec : MarineSpecialization.values()) {
                table.button(spec.name(), () -> configure(spec.ordinal())).size(170f, 36f).row();
            }
        }

        @Override
        public boolean acceptLiquid(Building source, Liquid liquid) {
            return specialization == MarineSpecialization.BIO_FILTRATION
                && liquid == QuintessenceLiquids.acidWaste
                && liquids != null && liquids.get(liquid) < liquidCapacity;
        }

        @Override
        public void updateTile() {
            super.updateTile();
            if (efficiency <= 0.0f) {
                return;
            }
            float dt = edelta();
            switch (specialization) {
                case ALGAL_PHOTOLYSIS:
                    if (liquids != null) {
                        float space = liquidCapacity - liquids.get(QuintessenceLiquids.hydrogen);
                        if (space > 0.0f) {
                            handleLiquid(this, QuintessenceLiquids.hydrogen, Math.min(space, Balance.OFFSHORE_BIO_H2_OUTPUT * dt));
                        }
                        dumpLiquid(QuintessenceLiquids.hydrogen);
                    }
                    break;
                case ALGAL_BIOMASS:
                    progress += dt / Balance.OFFSHORE_BIO_ALGAL_CRAFT_TIME;
                    if (progress >= 1.0f) {
                        progress -= 1.0f;
                        if (items != null && items.get(QuintessenceItems.algalBiomass) < itemCapacity) {
                            items.add(QuintessenceItems.algalBiomass, 1);
                        }
                    }
                    dump(QuintessenceItems.algalBiomass);
                    break;
                case BIO_FILTRATION:
                    if (liquids != null) {
                        float avail = liquids.get(QuintessenceLiquids.acidWaste);
                        float use = Math.min(avail, Balance.OFFSHORE_BIO_ACID_WASTE_USAGE * dt);
                        float out = OffshoreBioModel.computeFilteredWaterOutput(use);
                        float space = liquidCapacity - liquids.get(QuintessenceLiquids.purifiedWater);
                        if (use > 0.0f && space > 0.0f) {
                            liquids.remove(QuintessenceLiquids.acidWaste, use);
                            handleLiquid(this, QuintessenceLiquids.purifiedWater, Math.min(space, out));
                        }
                        dumpLiquid(QuintessenceLiquids.purifiedWater);
                    }
                    break;
                default:
                    break;
            }
        }

        @Override
        public void write(Writes write) {
            super.write(write);
            write.b(specialization.ordinal());
            write.f(progress);
        }

        @Override
        public void read(Reads read, byte revision) {
            super.read(read, revision);
            int ord = read.b();
            MarineSpecialization[] vals = MarineSpecialization.values();
            if (ord >= 0 && ord < vals.length) {
                specialization = vals[ord];
            }
            progress = read.f();
        }
    }
}
