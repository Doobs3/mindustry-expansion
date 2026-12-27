package quintessence.world.blocks.payload;

import mindustry.world.Block;
import mindustry.world.blocks.payloads.PayloadRouter;
import quintessence.Balance;

/**
 * Smistatore pesante 2x2 per macromoduli (§4.3, §8).
 */
public class HeavyPayloadRouter extends PayloadRouter {
    public HeavyPayloadRouter(String name) {
        super(name);
        size = 2;
        payloadLimit = 2.0f;
        moveTime = Balance.HEAVY_PAYLOAD_MOVE_TIME;
        health = Balance.HEAVY_PAYLOAD_HEALTH;
        acceptsUnitPayloads = false;
    }

    @Override
    public boolean canSort(Block b) {
        return b instanceof MacromoduleBlock;
    }
}
