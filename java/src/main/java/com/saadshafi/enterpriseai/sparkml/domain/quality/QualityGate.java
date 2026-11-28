package com.saadshafi.enterpriseai.sparkml.domain.quality;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/** Runs expectations and decides whether a batch may be promoted to the next layer. */
public final class QualityGate {

    public record Report(int rowsIn, int rowsPassed, Map<String, Integer> failuresByRule, boolean promoted) {

        public double passRate() {
            return rowsIn == 0 ? 1.0 : (double) rowsPassed / rowsIn;
        }
    }

    private final List<Expectation> expectations;
    private final double minPassRate;

    public QualityGate(List<Expectation> expectations, double minPassRate) {
        if (minPassRate < 0 || minPassRate > 1) {
            throw new IllegalArgumentException("minPassRate must be within [0, 1]");
        }
        this.expectations = List.copyOf(expectations);
        this.minPassRate = minPassRate;
    }

    public Report evaluate(List<Map<String, Object>> rows) {
        Map<String, Integer> failures = new LinkedHashMap<>();
        TreeSet<Integer> failing = new TreeSet<>();
        for (Expectation e : expectations) {
            List<Integer> bad = e.failingRows(rows);
            failures.put(e.name(), bad.size());
            failing.addAll(bad);
        }
        int passed = rows.size() - failing.size();
        double rate = rows.isEmpty() ? 1.0 : (double) passed / rows.size();
        return new Report(rows.size(), passed, Map.copyOf(failures), rate >= minPassRate);
    }
}
