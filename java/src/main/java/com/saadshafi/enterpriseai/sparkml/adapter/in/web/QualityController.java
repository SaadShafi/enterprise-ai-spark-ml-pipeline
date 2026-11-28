package com.saadshafi.enterpriseai.sparkml.adapter.in.web;

import com.saadshafi.enterpriseai.sparkml.domain.quality.Expectation;
import com.saadshafi.enterpriseai.sparkml.domain.quality.QualityGate;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Validates trip records with the standard expectations before they enter the silver layer. */
@RestController
@RequestMapping("/api/v1/quality")
public class QualityController {

    static final QualityGate TRIP_GATE = new QualityGate(List.of(
            new Expectation.Unique("trip_id_unique", "trip_id"),
            new Expectation.NotNull("zone_not_null", "zone"),
            new Expectation.Range("fare_range", "fare", 0, 1_000),
            new Expectation.Range("distance_range", "distance_km", 0, 200),
            new Expectation.AllowedValues("payment_type_known", "payment_type", Set.of("card", "cash"))),
            0.95);

    @PostMapping("/validate")
    public QualityGate.Report validate(@Valid @RequestBody ValidateRequest body) {
        return TRIP_GATE.evaluate(body.records());
    }

    public record ValidateRequest(@NotNull @Size(max = 10_000) List<Map<String, Object>> records) {
    }
}
