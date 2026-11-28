package com.saadshafi.enterpriseai.sparkml.domain.quality;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class QualityGateTest {

    private static Map<String, Object> trip(String id, String zone, double fare, String payment) {
        Map<String, Object> m = new HashMap<>();
        m.put("trip_id", id);
        m.put("zone", zone);
        m.put("fare", fare);
        m.put("payment_type", payment);
        return m;
    }

    private final QualityGate gate = new QualityGate(List.of(
            new Expectation.Unique("id_unique", "trip_id"),
            new Expectation.NotNull("zone_not_null", "zone"),
            new Expectation.Range("fare_range", "fare", 0, 1000),
            new Expectation.AllowedValues("payment_known", "payment_type", Set.of("card", "cash"))), 0.9);

    @Test
    void countsFailuresPerRuleAndBlocksDirtyBatches() {
        var rows = List.of(
                trip("a", "Queens", 10, "card"),
                trip("a", "Queens", 10, "card"),
                trip("b", null, 10, "cash"),
                trip("c", "Bronx", -5, "card"),
                trip("d", "Bronx", 5, "crypto"));
        var report = gate.evaluate(rows);
        assertThat(report.failuresByRule()).containsEntry("id_unique", 1).containsEntry("zone_not_null", 1)
                .containsEntry("fare_range", 1).containsEntry("payment_known", 1);
        assertThat(report.rowsPassed()).isEqualTo(1);
        assertThat(report.promoted()).isFalse();
    }

    @Test
    void cleanBatchIsPromoted() {
        var report = gate.evaluate(List.of(trip("x", "Queens", 12, "cash")));
        assertThat(report.promoted()).isTrue();
        assertThat(report.passRate()).isEqualTo(1.0);
    }
}
