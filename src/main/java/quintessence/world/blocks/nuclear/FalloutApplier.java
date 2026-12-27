package quintessence.world.blocks.nuclear;

import mindustry.Vars;
import mindustry.content.Blocks;
import mindustry.world.Tile;
import quintessence.world.QuintessenceEnvironment;
import quintessence.world.power.NuclearSafetyModel;

/**
 * Applica un cratere statico permanente di {@code athanor-irradiated-ground} (Decisione 0004).
 */
public final class FalloutApplier {
    private FalloutApplier() {
    }

    public static int applyCrater(int centerX, int centerY, int requestedRadius) {
        if (Vars.world == null || Vars.world.tiles == null || QuintessenceEnvironment.athanorIrradiatedGround == null) {
            return 0;
        }
        int radius = NuclearSafetyModel.clampFalloutRadius(requestedRadius);
        int converted = 0;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                if (!NuclearSafetyModel.isWithinCrater(dx, dy, radius)) {
                    continue;
                }
                Tile tile = Vars.world.tile(centerX + dx, centerY + dy);
                if (tile == null || tile.floor().isLiquid) {
                    continue;
                }
                tile.setFloor(QuintessenceEnvironment.athanorIrradiatedGround.asFloor());
                if (tile.block() != Blocks.air && !tile.block().isStatic() && !(tile.build instanceof mindustry.world.blocks.storage.CoreBlock.CoreBuild)) {
                    tile.remove();
                }
                converted++;
            }
        }
        return converted;
    }

    public static Tile findNearestIrradiatedTile(int centerX, int centerY, int searchRadius) {
        if (Vars.world == null || Vars.world.tiles == null || QuintessenceEnvironment.athanorIrradiatedGround == null) {
            return null;
        }
        Tile best = null;
        int bestDistSq = Integer.MAX_VALUE;
        for (int dx = -searchRadius; dx <= searchRadius; dx++) {
            for (int dy = -searchRadius; dy <= searchRadius; dy++) {
                int distSq = dx * dx + dy * dy;
                if (distSq >= bestDistSq) {
                    continue;
                }
                Tile tile = Vars.world.tile(centerX + dx, centerY + dy);
                if (tile != null && tile.floor() == QuintessenceEnvironment.athanorIrradiatedGround) {
                    best = tile;
                    bestDistSq = distSq;
                }
            }
        }
        return best;
    }
}
