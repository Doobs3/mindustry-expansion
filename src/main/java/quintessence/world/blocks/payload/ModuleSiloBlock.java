package quintessence.world.blocks.payload;

import arc.struct.Seq;
import mindustry.gen.Building;
import mindustry.graphics.Pal;
import mindustry.ui.Bar;
import mindustry.world.blocks.payloads.BuildPayload;
import mindustry.world.blocks.payloads.Payload;
import mindustry.world.blocks.payloads.PayloadBlock;
import quintessence.Balance;
import quintessence.world.production.FabricationBayModel;

/**
 * Silo Modulare 4x4 a buffer ridotto per stoccaggio locale di macromoduli 2x2 (max 12, §4.3).
 */
public class ModuleSiloBlock extends PayloadBlock {
    public int maxModules = Balance.MODULE_SILO_CAPACITY;

    public ModuleSiloBlock(String name) {
        super(name);
        size = 4;
        solid = true;
        acceptsPayload = true;
        outputsPayload = true;
        acceptsUnitPayloads = false;
        buildType = ModuleSiloBuild::new;
    }

    @Override
    public void setBars() {
        super.setBars();
        addBar("quintessence-silo-fill", (ModuleSiloBuild entity) ->
            new Bar(
                () -> entity.stored.size + " / " + maxModules,
                () -> Pal.accent,
                () -> maxModules > 0 ? (float) entity.stored.size / maxModules : 0.0f
            )
        );
    }

    public class ModuleSiloBuild extends PayloadBlockBuild<Payload> {
        public Seq<Payload> stored = new Seq<>();

        @Override
        public boolean acceptPayload(Building source, Payload p) {
            return p instanceof BuildPayload bp
                && bp.block() instanceof MacromoduleBlock
                && FabricationBayModel.canAcceptPayloadIntoSilo(stored.size, maxModules);
        }

        @Override
        public void handlePayload(Building source, Payload p) {
            stored.add(p);
        }

        @Override
        public void updateTile() {
            if (payload == null && stored.size > 0) {
                payload = stored.remove(0);
            }
            if (payload != null) {
                moveOutPayload();
            }
        }
    }
}
