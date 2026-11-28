package com.saadshafi.enterpriseai.sparkml.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.saadshafi.enterpriseai.sparkml.domain.model.Prediction;
import com.saadshafi.enterpriseai.sparkml.domain.model.RiskLevel;
import com.saadshafi.enterpriseai.sparkml.domain.model.PipelineRequest;
import com.saadshafi.enterpriseai.sparkml.domain.model.PipelineResult;
import com.saadshafi.enterpriseai.sparkml.domain.policy.RiskPolicy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PipelineServiceTest {

    private final List<PipelineResult> audited = new ArrayList<>();

    private PipelineService serviceReturning(double score) {
        return new PipelineService(
                request -> new Prediction(score, List.of("feature_a"), "test-1"),
                (request, result) -> audited.add(result),
                new RiskPolicy(0.5, 0.8));
    }

    @Test
    void classifiesHighScoresAsHighRiskAndAuditsTheDecision() {
        PipelineResult result = serviceReturning(0.93).analyze(new PipelineRequest("abc-123", Map.of("amount", 950.0)));

        assertThat(result.riskLevel()).isEqualTo(RiskLevel.HIGH);
        assertThat(result.modelVersion()).isEqualTo("test-1");
        assertThat(audited).containsExactly(result);
    }

    @Test
    void classifiesLowScoresAsLowRisk() {
        PipelineResult result = serviceReturning(0.1).analyze(new PipelineRequest("abc-123", Map.of()));

        assertThat(result.riskLevel()).isEqualTo(RiskLevel.LOW);
    }
}
