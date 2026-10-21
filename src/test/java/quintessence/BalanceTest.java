package quintessence;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class BalanceTest {

    @Test
    void testPowerUnitRatioConstant() {
        assertEquals(60.0f, Balance.POWER_UNIT_KW_RATIO, 1e-6f);
    }

    @ParameterizedTest(name = "{0} kW -> {1} power units")
    @CsvSource({
        "60.0, 1.0",
        "0.0, 0.0",
        "120.0, 2.0"
    })
    void testKWToPowerConversion(float kW, float expected) {
        assertEquals(expected, Balance.kWToPower(kW), 1e-6f);
    }
}
