package com.saadshafi.enterpriseai.sparkml.domain.port.out;

import com.saadshafi.enterpriseai.sparkml.domain.model.PipelineRequest;
import com.saadshafi.enterpriseai.sparkml.domain.model.PipelineResult;

/** Outbound port for the audit trail (log, database or event store). */
@FunctionalInterface
public interface AuditPort {

    void record(PipelineRequest request, PipelineResult result);
}
