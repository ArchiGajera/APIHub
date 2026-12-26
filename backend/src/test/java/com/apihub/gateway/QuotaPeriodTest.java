package com.apihub.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class QuotaPeriodTest {
    private void check(String start, String now, String expected) {
        assertEquals(Instant.parse(expected), QuotaPeriod.start(Instant.parse(start), Instant.parse(now)));
    }
    @Test void monthlyBoundaries() {
        check("2026-01-15T10:00:00Z", "2026-02-15T09:59:59Z", "2026-01-15T10:00:00Z");
        check("2026-01-15T10:00:00Z", "2026-02-15T10:00:00Z", "2026-02-15T10:00:00Z");
    }
    @Test void shortMonths() {
        check("2026-01-31T00:00:00Z", "2026-02-28T00:00:00Z", "2026-02-28T00:00:00Z");
        check("2026-01-31T00:00:00Z", "2026-03-30T00:00:00Z", "2026-02-28T00:00:00Z");
        check("2026-01-31T00:00:00Z", "2026-03-31T00:00:00Z", "2026-03-31T00:00:00Z");
    }
}
