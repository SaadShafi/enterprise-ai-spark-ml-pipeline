package com.saadshafi.enterpriseai.sparkml.domain.port.in;

import com.saadshafi.enterpriseai.sparkml.domain.model.PipelineRequest;
import com.saadshafi.enterpriseai.sparkml.domain.model.PipelineResult;

/** Inbound port (driving side): what the outside world can ask this service to do. */
public interface AnalyzePipelineUseCase {

    PipelineResult analyze(PipelineRequest request);
}
