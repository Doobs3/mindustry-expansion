package quintessence.world.blocks.payload;

import mindustry.game.Team;
import mindustry.world.Block;
import mindustry.world.Tile;
import mindustry.world.meta.BuildVisibility;

/**
 * Macromodulo 2x2 non piazzabile a terra: viaggia esclusivamente come {@code BuildPayload}
 * su nastri pesanti 2x2 (§4.3, Decisione 0003).
 */
public class MacromoduleBlock extends Block {
    public MacromoduleBlock(String name) {
        super(name);
        size = 2;
        solid = true;
        buildVisibility = BuildVisibility.sandboxOnly;
        health = 400;
    }

    @Override
    public boolean canPlaceOn(Tile tile, Team team, int rotation) {
        return false;
    }
}
