package quintessence.world.blocks.payload;

import mindustry.world.blocks.payloads.PayloadConveyor;
import quintessence.Balance;

/**
 * Nastro trasportatore pesante 2x2 per macromoduli (nessun ponte/incrocio sovrapposto, §4.3, §8).
 */
public class HeavyPayloadConveyor extends PayloadConveyor {
    public HeavyPayloadConveyor(String name) {
        super(name);
        size = 2;
        payloadLimit = 2.0f;
        moveTime = Balance.HEAVY_PAYLOAD_MOVE_TIME;
        health = Balance.HEAVY_PAYLOAD_HEALTH;
        acceptsUnitPayloads = false;
    }
}
