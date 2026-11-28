package com.saadshafi.enterpriseai.sparkml.domain.model;

import java.util.List;

/** Outcome returned to callers and written to the audit trail. */
public record PipelineResult(
        String subjectId,
        double score,
        RiskLevel riskLevel,
        List<String> reasons,
        String modelVersion) {

    public PipelineResult {
        reasons = reasons == null ? List.of() : List.copyOf(reasons);
    }
}
