package com.alex.medicos.service;

import com.alex.commons.dto.medicos.MedicoRequest;
import com.alex.commons.dto.medicos.MedicoResponse;
import com.alex.commons.service.CrudService;

public interface MedicoService extends CrudService<MedicoRequest, MedicoResponse> {

    MedicoResponse obtenerMedicoPorIdSinEstado(Long id);

    void actualizarDisponibilidadMedico (Long idMedico, Long idDisponibilidad);
}
