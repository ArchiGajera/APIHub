package com.apihub.gateway;

import java.time.*;
import java.time.temporal.ChronoUnit;

/** Monthly periods counted from the subscription start, in UTC. */
public final class QuotaPeriod {
    private QuotaPeriod() {}

    public static Instant start(Instant subscribedAt, Instant now) {
        var first = subscribedAt.atZone(ZoneOffset.UTC);
        var current = now.atZone(ZoneOffset.UTC);
        long months = ChronoUnit.MONTHS.between(first, current);
        // plusMonths clamps to month end, so check the next boundary too
        if (!first.plusMonths(months + 1).isAfter(current)) months++;
        return first.plusMonths(months).toInstant();
    }
}
