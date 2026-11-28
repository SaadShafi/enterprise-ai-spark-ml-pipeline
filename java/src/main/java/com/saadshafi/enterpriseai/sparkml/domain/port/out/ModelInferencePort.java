package com.saadshafi.enterpriseai.sparkml.domain.port.out;

import com.saadshafi.enterpriseai.sparkml.domain.model.Prediction;
import com.saadshafi.enterpriseai.sparkml.domain.model.PipelineRequest;

/** Outbound port (driven side): any model runtime (Python service, ONNX, DJL) can implement it. */
@FunctionalInterface
public interface ModelInferencePort {

    Prediction predict(PipelineRequest request);
}
