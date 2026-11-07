package quintessence;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import quintessence.world.Purity;

import static org.junit.jupiter.api.Assertions.*;

class PurityTest {

    @Test
    void testMultiplierLevels() {
        assertEquals(0.5f, Purity.multiplier(Purity.POOR), 1e-6f, "Moltiplicatore filone povero deve essere 0.5f (§2.1)");
        assertEquals(1.0f, Purity.multiplier(Purity.NORMAL), 1e-6f, "Moltiplicatore filone normale deve essere 1.0f (§2.1)");
        assertEquals(1.5f, Purity.multiplier(Purity.RICH), 1e-6f, "Moltiplicatore filone ricco deve essere 1.5f (§2.1)");
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 3, 4, -99, 100})
    void testMultiplierInvalidLevels(int invalidLevel) {
        assertThrows(IllegalArgumentException.class, () -> Purity.multiplier(invalidLevel),
                "Livello di purezza non valido " + invalidLevel + " deve sollevare IllegalArgumentException");
    }

    @Test
    void testEffectiveYieldStandardCases() {
        // 2 POOR (0.5 * 2 = 1.0) + 1 NORMAL (1.0 * 1 = 1.0) + 1 RICH (1.5 * 1 = 1.5) = 3.5
        assertEquals(3.5f, Purity.effectiveYield(2, 1, 1), 1e-6f);

        // Limite vuoto (0 piastrelle) = 0.0
        assertEquals(0.0f, Purity.effectiveYield(0, 0, 0), 1e-6f);

        // Solo normali: 4 NORMAL = 4.0
        assertEquals(4.0f, Purity.effectiveYield(0, 4, 0), 1e-6f);

        // Cluster misto del piano: 2 NORMAL + 2 RICH = 2.0 + 3.0 = 5.0
        assertEquals(5.0f, Purity.effectiveYield(0, 2, 2), 1e-6f);
    }

    @Test
    void testEffectiveYieldNegativeCounts() {
        assertThrows(IllegalArgumentException.class, () -> Purity.effectiveYield(-1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> Purity.effectiveYield(0, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> Purity.effectiveYield(0, 0, -1));
    }
}

