package quintessence.content;

import arc.graphics.Color;
import mindustry.content.Planets;
import mindustry.graphics.g3d.HexMesh;
import mindustry.type.Planet;
import quintessence.Balance;
import quintessence.maps.planet.AthanorPlanetGenerator;
import quintessence.world.QuintessenceBlocks;

public final class QuintessencePlanets {
    private QuintessencePlanets() {
    }

    public static Planet athanor;

    public static void load() {
        athanor = new Planet("athanor", Planets.sun, Balance.ATHANOR_RADIUS, 2) {{
            generator = new AthanorPlanetGenerator();
            meshLoader = () -> new HexMesh(this, 5);
            atmosphereColor = Color.valueOf("4a6b82");
            landCloudColor = Color.valueOf("8fa4b8");
            atmosphereRadIn = 0.02f;
            atmosphereRadOut = Balance.ATHANOR_ATMOSPHERE_RAD;
            startSector = Balance.ATHANOR_START_SECTOR;
            // Non sovrascrivere orbitRadius: il costruttore di Planet posiziona Athanor fuori dal Sole e dai fratelli.
            orbitTime = Balance.ATHANOR_ORBIT_TIME;
            alwaysUnlocked = true;
            accessible = true;
            defaultCore = QuintessenceBlocks.coreHearth;
            ruleSetter = r -> {
                r.waves = false;
                r.hideSpawns = true;
            };
        }};
    }
}

