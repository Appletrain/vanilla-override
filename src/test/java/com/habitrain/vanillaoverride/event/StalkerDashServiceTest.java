package com.habitrain.vanillaoverride.event;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StalkerDashServiceTest {
    @Test void fullPhasePsychoModeMatrixUsesProductionPredicate() {
        for (int phase = 1; phase <= 3; phase++) {
            for (boolean psycho : new boolean[]{false, true}) {
                for (boolean mode : new boolean[]{false, true}) {
                    assertEquals(psycho || (phase == 3 && mode), StalkerDashService.eligible(phase, psycho, mode),
                            "phase=" + phase + ", psycho=" + psycho + ", mode=" + mode);
                }
            }
        }
        assertEquals(40, StalkerDashService.cooldown(false));
        assertEquals(35, StalkerDashService.cooldown(true));
    }
}
