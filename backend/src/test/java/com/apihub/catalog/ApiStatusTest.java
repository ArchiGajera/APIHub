package com.apihub.catalog;

import static com.apihub.catalog.ApiStatus.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ApiStatusTest {
    @Test void reviewFlow() {
        assertEquals(PENDING, DRAFT.submit());
        assertEquals(PUBLISHED, PENDING.decide(true));
        assertEquals(REJECTED, PENDING.decide(false));
        assertEquals(PENDING, PUBLISHED.changed());
    }
    @Test void forbiddenMoves() {
        assertThrows(IllegalStateException.class, () -> DRAFT.decide(true));
        assertThrows(IllegalStateException.class, SUSPENDED::submit);
        assertThrows(IllegalStateException.class, SUSPENDED::unpublish);
        assertThrows(IllegalStateException.class, SUSPENDED::changed);
    }
}
