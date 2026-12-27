package quintessence.world.blocks.environment;

import mindustry.type.Item;
import mindustry.world.blocks.environment.OreBlock;
import quintessence.world.Purity;

public class PurityOreBlock extends OreBlock {
    public int purity = Purity.NORMAL;

    public PurityOreBlock(String name, Item item, int purity) {
        super(name, item);
        this.purity = purity;
        this.variants = 0;
    }

    public PurityOreBlock(String name, int purity) {
        super(name);
        this.purity = purity;
        this.variants = 0;
    }
}

