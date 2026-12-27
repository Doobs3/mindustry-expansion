package quintessence.world.blocks.production;

import arc.struct.Seq;
import mindustry.game.Team;
import mindustry.gen.Building;
import mindustry.graphics.Pal;
import mindustry.ui.Bar;
import mindustry.world.Block;
import mindustry.world.Tile;
import mindustry.world.meta.BlockGroup;
import quintessence.Balance;
import quintessence.QuintessenceLiquids;
import quintessence.world.QuintessenceEnvironment;

/**
 * Piattaforma di Trivellazione Offshore (4x4, T3, Decisione 0007, §8).
 * Ancorata in acqua profonda, estrae Petrolio Grezzo ad alta resa (2.5x) in un buffer da 1500 L.
 */
public class OffshoreOilRigBlock extends Block {
    public static final Seq<OffshoreOilRigBuild> ACTIVE_RIGS = new Seq<>();

    public OffshoreOilRigBlock(String name) {
        super(name);
        size = 4;
        update = true;
        solid = true;
        floating = true;
        hasPower = true;
        hasLiquids = true;
        outputsLiquid = true;
        liquidCapacity = Balance.OFFSHORE_OIL_RIG_BUFFER;
        group = BlockGroup.liquids;
        buildType = OffshoreOilRigBuild::new;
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
        addBar("quintessence-rig-buffer", (OffshoreOilRigBuild entity) ->
            new Bar(
                () -> Math.round(entity.liquids != null ? entity.liquids.get(QuintessenceLiquids.crudeOil) : 0f)
                    + " / " + Math.round(liquidCapacity) + " L",
                () -> Pal.darkFlame,
                () -> entity.liquids != null ? entity.liquids.get(QuintessenceLiquids.crudeOil) / liquidCapacity : 0f
            )
        );
    }

    public class OffshoreOilRigBuild extends Building {
        @Override
        public void add() {
            super.add();
            if (!ACTIVE_RIGS.contains(this)) {
                ACTIVE_RIGS.add(this);
            }
        }

        @Override
        public void remove() {
            ACTIVE_RIGS.remove(this);
            super.remove();
        }

        @Override
        public void updateTile() {
            super.updateTile();
            if (efficiency > 0.0f && liquids != null) {
                float space = liquidCapacity - liquids.get(QuintessenceLiquids.crudeOil);
                if (space > 0.0f) {
                    liquids.add(QuintessenceLiquids.crudeOil, Math.min(space, Balance.OFFSHORE_OIL_RIG_OUTPUT * edelta()));
                }
                dumpLiquid(QuintessenceLiquids.crudeOil);
            }
        }
    }
}
