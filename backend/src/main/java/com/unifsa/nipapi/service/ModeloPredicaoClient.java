package com.unifsa.nipapi.service;

import com.unifsa.nipapi.dto.ModeloPredicaoRequest;
import com.unifsa.nipapi.dto.ModeloPredicaoResponse;

public interface ModeloPredicaoClient {

    ModeloPredicaoResponse prever(ModeloPredicaoRequest entrada);
}
