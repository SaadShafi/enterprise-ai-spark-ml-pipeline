package com.saadshafi.enterpriseai.sparkml.application;

import com.saadshafi.enterpriseai.sparkml.domain.model.Prediction;
import com.saadshafi.enterpriseai.sparkml.domain.model.PipelineRequest;
import com.saadshafi.enterpriseai.sparkml.domain.model.PipelineResult;
import com.saadshafi.enterpriseai.sparkml.domain.policy.RiskPolicy;
import com.saadshafi.enterpriseai.sparkml.domain.port.in.AnalyzePipelineUseCase;
import com.saadshafi.enterpriseai.sparkml.domain.port.out.AuditPort;
import com.saadshafi.enterpriseai.sparkml.domain.port.out.ModelInferencePort;
import java.util.Objects;

/**
 * Application service (use case). Framework-free: it only knows ports, which keeps it
 * testable without Spring and lets adapters be swapped (Adapter + Strategy patterns).
 */
public final class PipelineService implements AnalyzePipelineUseCase {

    private final ModelInferencePort inference;
    private final AuditPort audit;
    private final RiskPolicy policy;

    public PipelineService(ModelInferencePort inference, AuditPort audit, RiskPolicy policy) {
        this.inference = Objects.requireNonNull(inference);
        this.audit = Objects.requireNonNull(audit);
        this.policy = Objects.requireNonNull(policy);
    }

    @Override
    public PipelineResult analyze(PipelineRequest request) {
        Prediction prediction = inference.predict(request);
        PipelineResult result = new PipelineResult(
                request.subjectId(),
                prediction.score(),
                policy.classify(prediction.score()),
                prediction.reasons(),
                prediction.modelVersion());
        audit.record(request, result);
        return result;
    }
}
