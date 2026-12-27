package quintessence.world.blocks.storage;

import mindustry.gen.Building;
import mindustry.type.Item;
import mindustry.world.blocks.storage.CoreBlock;
import quintessence.world.production.Tier4ProcessModel;

/**
 * Core di Athanor: rifiuta rigorosamente gli scarti Non-Core (chemical-slag, radioactive-waste).
 */
public class AthanorCoreBlock extends CoreBlock {
    public AthanorCoreBlock(String name) {
        super(name);
        buildType = AthanorCoreBuild::new;
    }

    private static String shortItemName(Item item) {
        if (item == null || item.name == null) {
            return null;
        }
        String prefix = "quintessence-";
        return item.name.startsWith(prefix) ? item.name.substring(prefix.length()) : item.name;
    }

    public class AthanorCoreBuild extends CoreBuild {
        @Override
        public boolean acceptItem(Building source, Item item) {
            if (!Tier4ProcessModel.isCoreStorageAllowed(shortItemName(item))) {
                return false;
            }
            return super.acceptItem(source, item);
        }
    }
}
