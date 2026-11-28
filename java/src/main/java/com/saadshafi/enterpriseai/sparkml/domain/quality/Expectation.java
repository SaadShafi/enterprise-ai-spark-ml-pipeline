package com.saadshafi.enterpriseai.sparkml.domain.quality;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** A data-quality rule evaluated against a batch of records. Returns indexes of failing rows. */
public sealed interface Expectation permits Expectation.NotNull, Expectation.Range, Expectation.Unique,
        Expectation.AllowedValues {

    String name();

    List<Integer> failingRows(List<Map<String, Object>> rows);

    record NotNull(String name, String column) implements Expectation {
        public List<Integer> failingRows(List<Map<String, Object>> rows) {
            return java.util.stream.IntStream.range(0, rows.size())
                    .filter(i -> rows.get(i).get(column) == null).boxed().toList();
        }
    }

    record Range(String name, String column, double min, double max) implements Expectation {
        public List<Integer> failingRows(List<Map<String, Object>> rows) {
            return java.util.stream.IntStream.range(0, rows.size()).filter(i -> {
                Object v = rows.get(i).get(column);
                if (!(v instanceof Number n)) {
                    return true;
                }
                double d = n.doubleValue();
                return Double.isNaN(d) || d < min || d > max;
            }).boxed().toList();
        }
    }

    record Unique(String name, String column) implements Expectation {
        public List<Integer> failingRows(List<Map<String, Object>> rows) {
            Set<Object> seen = new java.util.HashSet<>();
            List<Integer> failing = new java.util.ArrayList<>();
            for (int i = 0; i < rows.size(); i++) {
                if (!seen.add(rows.get(i).get(column))) {
                    failing.add(i);
                }
            }
            return List.copyOf(failing);
        }
    }

    record AllowedValues(String name, String column, Set<String> allowed) implements Expectation {
        public List<Integer> failingRows(List<Map<String, Object>> rows) {
            return java.util.stream.IntStream.range(0, rows.size())
                    .filter(i -> !allowed.contains(String.valueOf(rows.get(i).get(column)))).boxed().toList();
        }
    }
}
