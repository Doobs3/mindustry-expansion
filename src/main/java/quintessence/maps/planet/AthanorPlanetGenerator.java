package quintessence.maps.planet;

import arc.graphics.Color;
import arc.math.geom.Vec3;
import arc.util.noise.Simplex;
import mindustry.Vars;
import mindustry.content.Blocks;
import mindustry.game.Schematics;
import mindustry.maps.planet.SerpuloPlanetGenerator;
import mindustry.world.Block;
import mindustry.world.Tile;
import mindustry.world.TileGen;
import quintessence.Balance;
import quintessence.world.Purity;
import quintessence.world.QuintessenceEnvironment;

public class AthanorPlanetGenerator extends SerpuloPlanetGenerator {

    public static Block getBlockForBiome(AthanorBiome biome) {
        return switch(biome) {
            case DEEP_BRINE -> QuintessenceEnvironment.deepBrine;
            case SHALLOW_BRINE -> QuintessenceEnvironment.shallowBrine;
            case SALT_FLAT -> QuintessenceEnvironment.saltFlat;
            case ROCK -> QuintessenceEnvironment.athanorRock;
            case CLIFF -> QuintessenceEnvironment.athanorCliff;
        };
    }

    private float sampleHeight(Vec3 position) {
        return Simplex.noise3d(seed, 4, 0.5, 1.2, position.x, position.y, position.z);
    }

    @Override
    public float getHeight(Vec3 position) {
        float h = sampleHeight(position);
        return Math.max(h, 0f) * 0.8f;
    }

    @Override
    public void getColor(Vec3 position, Color toSet) {
        float h = sampleHeight(position);
        AthanorBiome biome = AthanorBiome.forHeight(h);
        Block block = getBlockForBiome(biome);
        if(block != null && block.mapColor != null) {
            toSet.set(block.mapColor);
        } else {
            toSet.set(Color.black);
        }
    }

    @Override
    public void genTile(Vec3 position, TileGen tile) {
        float h = sampleHeight(position);
        AthanorBiome biome = AthanorBiome.forHeight(h);
        if(biome == AthanorBiome.CLIFF) {
            tile.floor = QuintessenceEnvironment.athanorRock;
            tile.block = QuintessenceEnvironment.athanorCliff;
        } else {
            tile.floor = getBlockForBiome(biome);
            tile.block = Blocks.air;
        }
    }

    @Override
    protected void generate() {
        // 1. Assegnazione biomi per tile del settore
        pass((x, y) -> {
            float h = Simplex.noise2d(seed, 4, 0.5, 1.0 / 60.0, x, y);
            AthanorBiome biome = AthanorBiome.forHeight(h);

            if(biome == AthanorBiome.CLIFF) {
                floor = QuintessenceEnvironment.athanorRock;
                block = QuintessenceEnvironment.athanorCliff;
            } else if(biome == AthanorBiome.SALT_FLAT) {
                float sandNoise = Simplex.noise2d(seed + 1, 3, 0.5, 1.0 / 25.0, x, y);
                floor = sandNoise > 0.35f ? Blocks.sand : QuintessenceEnvironment.saltFlat;
                block = Blocks.air;
            } else {
                floor = getBlockForBiome(biome);
                block = Blocks.air;
            }
        });

        median(2);

        // 2. Filoni minerari con distribuzione pesata della purezza
        pass((x, y) -> {
            if(floor != QuintessenceEnvironment.athanorRock || block != Blocks.air) return;

            // Ferro
            float ironN = Simplex.noise2d(seed + 10, 3, 0.6, 1.0 / 22.0, x, y);
            if(ironN > 0.62f) {
                float pN = (Simplex.noise2d(seed + 11, 2, 0.5, 1.0 / 50.0, x, y) + 1f) * 0.5f;
                int p = AthanorBiome.purityForNoise(pN);
                ore = (p == Purity.RICH) ? QuintessenceEnvironment.oreIronRich :
                      (p == Purity.POOR) ? QuintessenceEnvironment.oreIronPoor :
                      QuintessenceEnvironment.oreIron;
                return;
            }

            // Rame
            float copperN = Simplex.noise2d(seed + 20, 3, 0.6, 1.0 / 22.0, x, y);
            if(copperN > 0.64f) {
                float pN = (Simplex.noise2d(seed + 21, 2, 0.5, 1.0 / 50.0, x, y) + 1f) * 0.5f;
                int p = AthanorBiome.purityForNoise(pN);
                ore = (p == Purity.RICH) ? QuintessenceEnvironment.oreCopperRich :
                      (p == Purity.POOR) ? QuintessenceEnvironment.oreCopperPoor :
                      QuintessenceEnvironment.oreCopper;
                return;
            }

            // Carbone
            float coalN = Simplex.noise2d(seed + 30, 3, 0.6, 1.0 / 22.0, x, y);
            if(coalN > 0.65f) {
                float pN = (Simplex.noise2d(seed + 31, 2, 0.5, 1.0 / 50.0, x, y) + 1f) * 0.5f;
                int p = AthanorBiome.purityForNoise(pN);
                ore = (p == Purity.RICH) ? QuintessenceEnvironment.oreCoalRich :
                      (p == Purity.POOR) ? QuintessenceEnvironment.oreCoalPoor :
                      QuintessenceEnvironment.oreCoal;
            }
        });

        // 3. Posizionamento Core nel settore iniziale di atterraggio se non presente
        if(sector != null && (sector.id == Balance.ATHANOR_START_SECTOR || !sector.hasBase())) {
            int spawnX = width / 2;
            int spawnY = height / 2;

            for(int dx = -4; dx <= 4; dx++) {
                for(int dy = -4; dy <= 4; dy++) {
                    Tile t = tiles.get(spawnX + dx, spawnY + dy);
                    if(t != null) {
                        t.setFloor(QuintessenceEnvironment.athanorRock.asFloor());
                        t.setBlock(Blocks.air);
                        t.setOverlay(Blocks.air);
                    }
                }
            }

            Schematics.placeLaunchLoadout(spawnX, spawnY);
        }

        // 4. Regole Pure Factory per M1
        if(Vars.state != null && Vars.state.rules != null) {
            Vars.state.rules.waves = false;
            Vars.state.rules.hideSpawns = true;
        }
    }
}
