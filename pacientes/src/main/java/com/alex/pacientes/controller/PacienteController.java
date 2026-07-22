package com.alex.pacientes.controller;

import com.alex.commons.controller.CommonController;
import com.alex.pacientes.dto.PacienteRequest;
import com.alex.pacientes.dto.PacienteResponse;
import com.alex.pacientes.service.PacienteService;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/v1/pacientes")
public class PacienteController extends CommonController<PacienteRequest, PacienteResponse, PacienteService> {

    public PacienteController(PacienteService service) {
        super(service);
    }

    @GetMapping("/id-paciente/{id}")
    public ResponseEntity<PacienteResponse> obtenerPacientePorIdSinEstado(
            @PathVariable @Positive(message = "El Id debe ser positivo") Long id) {
        return ResponseEntity.ok(service.obtenerPacientePorIdSinEstado(id));
    }
}
