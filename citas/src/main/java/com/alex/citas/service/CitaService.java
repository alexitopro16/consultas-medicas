package com.alex.citas.service;

import com.alex.citas.dto.CitaRequest;
import com.alex.citas.dto.CitaResponse;
import com.alex.commons.service.CrudService;

import java.util.List;

public interface CitaService extends CrudService<CitaRequest, CitaResponse> {

    void actualizarEstadosCita(Long idCita, Long idEstadoCita);

    boolean pacienteTieneCitasConEstados(Long idPaciente, List<String> estados);

    boolean medicoTieneCitasConEstados(Long idMedico, List<String> estados);
}
