package quintessence;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import quintessence.maps.planet.AthanorBiome;

import static org.junit.jupiter.api.Assertions.*;

class PlanetTest {

    @Test
    void testAthanorOrbitalConstants() {
        // Planets.sun in Mindustry v160 ha raggio 4.0f: un'orbita fissa <= 5.42f interseca il Sole.
        assertEquals(1.2f, Balance.ATHANOR_RADIUS, 1e-6f,
                "Raggio di Athanor deve essere 1.2f");
        assertTrue(Balance.ATHANOR_RADIUS > 0.0f, "Raggio pianeta deve essere positivo");

        assertEquals(180.0f, Balance.ATHANOR_ORBIT_TIME, 1e-6f,
                "Periodo orbitale Athanor deve essere 180.0f (§1, M1-3)");
        assertTrue(Balance.ATHANOR_ORBIT_TIME > 0.0f, "Periodo orbitale deve essere positivo");

        assertEquals(10, Balance.ATHANOR_START_SECTOR,
                "Settore di atterraggio iniziale Athanor deve essere 10 (§1, M1-3)");
        assertTrue(Balance.ATHANOR_START_SECTOR >= 0, "Indice settore deve essere non negativo");

        assertEquals(0.22f, Balance.ATHANOR_ATMOSPHERE_RAD, 1e-6f,
                "Spessore visivo atmosfera deve essere 0.22f (§1, M1-3)");
        assertTrue(Balance.ATHANOR_ATMOSPHERE_RAD > 0.0f && Balance.ATHANOR_ATMOSPHERE_RAD < 1.0f,
                "Spessore atmosfera deve essere compreso tra 0 e 1");
    }

    @ParameterizedTest(name = "Quota {0} -> Bioma {1}")
    @CsvSource({
        "-0.5, DEEP_BRINE",
        "-0.21, DEEP_BRINE",
        "-0.2, SHALLOW_BRINE",
        "-0.1, SHALLOW_BRINE",
        "-0.01, SHALLOW_BRINE",
        "0.0, SALT_FLAT",
        "0.05, SALT_FLAT",
        "0.14, SALT_FLAT",
        "0.15, ROCK",
        "0.4, ROCK",
        "0.69, ROCK",
        "0.7, CLIFF",
        "0.9, CLIFF"
    })
    void testBiomeHeightClassification(float height, AthanorBiome expectedBiome) {
        assertEquals(expectedBiome, AthanorBiome.forHeight(height),
                "Quota " + height + " deve corrispondere al bioma " + expectedBiome);
    }

    @ParameterizedTest(name = "Noise {0} -> Purezza {1}")
    @CsvSource({
        "0.0, 0",
        "0.1, 0",
        "0.24, 0",
        "0.25, 1",
        "0.5, 1",
        "0.84, 1",
        "0.85, 2",
        "0.95, 2",
        "1.0, 2"
    })
    void testPurityDistribution(float noise, int expectedPurity) {
        assertEquals(expectedPurity, AthanorBiome.purityForNoise(noise),
                "Noise " + noise + " deve restituire purezza " + expectedPurity);
    }

    @ParameterizedTest(name = "ironN={0}, copperN={1} -> wallOre={2}")
    @CsvSource({
        "0.10, 0.10, NONE",
        "0.52, 0.10, NONE",
        "0.53, 0.10, IRON",
        "0.10, 0.56, NONE",
        "0.10, 0.57, COPPER",
        "0.70, 0.70, IRON"
    })
    void testWallOreDistribution(float ironNoise, float copperNoise, AthanorBiome.WallOreType expected) {
        assertEquals(expected, AthanorBiome.wallOreForNoise(ironNoise, copperNoise));
    }

    @ParameterizedTest(name = "scrapN={0} -> isScrap={1}")
    @CsvSource({
        "0.0,  false",
        "0.68, false",
        "0.69, true",
        "0.95, true"
    })
    void testScrapOreDistribution(float scrapNoise, boolean expected) {
        assertEquals(expected, AthanorBiome.isScrapOreNoise(scrapNoise));
    }

    @ParameterizedTest(name = "ironN={0}, copperN={1}, bauxiteN={2} -> wallOre={3}")
    @CsvSource({
        "0.10, 0.10, 0.10, NONE",
        "0.10, 0.10, 0.60, NONE",
        "0.10, 0.10, 0.61, BAUXITE",
        "0.53, 0.10, 0.80, IRON",
        "0.10, 0.57, 0.80, COPPER"
    })
    void testWallOreDistributionWithBauxite(
        float ironNoise,
        float copperNoise,
        float bauxiteNoise,
        AthanorBiome.WallOreType expected
    ) {
        assertEquals(expected, AthanorBiome.wallOreForNoise(ironNoise, copperNoise, bauxiteNoise));
    }

    @Test
    void testTier3OreAndOilNoiseThresholds() {
        assertFalse(AthanorBiome.isBauxiteOreNoise(0.68f));
        assertTrue(AthanorBiome.isBauxiteOreNoise(0.69f));
        assertFalse(AthanorBiome.isLeadOreNoise(0.67f));
        assertTrue(AthanorBiome.isLeadOreNoise(0.68f));
        assertFalse(AthanorBiome.isSaltFlatOreNoise(0.74f));
        assertTrue(AthanorBiome.isSaltFlatOreNoise(0.75f));
        assertFalse(AthanorBiome.isCrudeOilPoolNoise(0.72f));
        assertTrue(AthanorBiome.isCrudeOilPoolNoise(0.73f));
        assertFalse(AthanorBiome.isOilShaleNoise(0.64f));
        assertTrue(AthanorBiome.isOilShaleNoise(0.65f));
    }

    @Test
    void testTier4TitaniumAndUraniumNoiseThresholds() {
        assertEquals(AthanorBiome.WallOreType.NONE, AthanorBiome.wallOreForNoise(0.10f, 0.10f, 0.10f, 0.64f));
        assertEquals(AthanorBiome.WallOreType.TITANIUM, AthanorBiome.wallOreForNoise(0.10f, 0.10f, 0.10f, 0.65f));
        assertFalse(AthanorBiome.isTitaniumOreNoise(0.70f));
        assertTrue(AthanorBiome.isTitaniumOreNoise(0.71f));
        assertFalse(AthanorBiome.isUraniumOreNoise(0.75f));
        assertTrue(AthanorBiome.isUraniumOreNoise(0.76f));
    }

    @Test
    void testNormalizeSignedNoiseMapsUnitRangeToAllBiomes() {
        assertEquals(-0.6f, AthanorBiome.normalizeSignedNoise(0.2f), 1e-5f);
        assertEquals(AthanorBiome.DEEP_BRINE, AthanorBiome.forHeight(AthanorBiome.normalizeSignedNoise(0.2f)));
        assertEquals(AthanorBiome.SHALLOW_BRINE, AthanorBiome.forHeight(AthanorBiome.normalizeSignedNoise(0.45f)));
        assertEquals(AthanorBiome.SALT_FLAT, AthanorBiome.forHeight(AthanorBiome.normalizeSignedNoise(0.55f)));
        assertEquals(AthanorBiome.ROCK, AthanorBiome.forHeight(AthanorBiome.normalizeSignedNoise(0.75f)));
        assertEquals(AthanorBiome.CLIFF, AthanorBiome.forHeight(AthanorBiome.normalizeSignedNoise(0.90f)));
    }

    @Test
    void testSerpuloStyleOrePatchRequiresBothMasks() {
        assertFalse(AthanorBiome.isOrePatchMatch(0.50f, 0.50f, 0.22f, 0.37f));
        assertFalse(AthanorBiome.isOrePatchMatch(0.90f, 0.50f, 0.22f, 0.37f));
        assertFalse(AthanorBiome.isOrePatchMatch(0.50f, 0.95f, 0.22f, 0.37f));
        assertTrue(AthanorBiome.isOrePatchMatch(0.80f, 0.92f, 0.22f, 0.37f));
        assertTrue(AthanorBiome.isOrePatchMatch(0.20f, 0.08f, 0.22f, 0.37f));
        assertTrue(AthanorBiome.isOrePatchMatch(0.80f, 0.08f, 0.22f, 0.37f));
    }
}
