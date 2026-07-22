package com.alex.pacientes.service;

import com.alex.commons.service.CrudService;
import com.alex.pacientes.dto.PacienteRequest;
import com.alex.pacientes.dto.PacienteResponse;

public interface PacienteService extends CrudService<PacienteRequest, PacienteResponse > {

    PacienteResponse obtenerPacientePorIdSinEstado(Long id);
}
