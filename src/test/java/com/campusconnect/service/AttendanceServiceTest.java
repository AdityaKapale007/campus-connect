package com.campusconnect.service;

import com.campusconnect.config.AppProperties;
import com.campusconnect.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AttendanceServiceTest {

    private final AttendanceService service = new AttendanceService(
            null, null, null, null, null, null, null, new AppProperties()
    );

    @Test
    void belowTargetCalculatesExactClassesNeeded() {
        // 11 attended out of 16 = 68.75%; need x such that (11+x)/(16+x) >= 0.75 => x >= 4
        var calc = service.calculateTarget(11, 16, 75.0);
        assertTrue(calc.belowTarget());
        assertEquals(68.75, calc.currentPercentage());
        assertEquals(4, calc.classesNeeded());
        assertEquals(0, calc.classesCanMiss());
    }

    @Test
    void aboveTargetCalculatesSafeSkips() {
        // 18 attended out of 20 = 90%; can miss y such that 18/(20+y) >= 0.75 => y <= 4
        var calc = service.calculateTarget(18, 20, 75.0);
        assertFalse(calc.belowTarget());
        assertEquals(90.0, calc.currentPercentage());
        assertEquals(0, calc.classesNeeded());
        assertEquals(4, calc.classesCanMiss());
    }

    @Test
    void exactThresholdNeedsZeroAndCanMissZero() {
        var calc = service.calculateTarget(15, 20, 75.0);
        assertFalse(calc.belowTarget());
        assertEquals(0, calc.classesNeeded());
        assertEquals(0, calc.classesCanMiss());
    }

    @Test
    void rejectsInvalidAttendanceInputs() {
        assertThrows(BadRequestException.class, () -> service.calculateTarget(21, 20, 75.0));
        assertThrows(BadRequestException.class, () -> service.calculateTarget(10, 20, 100.0));
        assertThrows(BadRequestException.class, () -> service.calculateTarget(-1, 10, 75.0));
    }
}
