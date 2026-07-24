package com.alex.citas.controller;

import com.alex.citas.dto.CitaRequest;
import com.alex.citas.dto.CitaResponse;
import com.alex.citas.service.CitaService;
import com.alex.commons.controller.CommonController;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/citas")
@Validated
public class CitaController extends CommonController<CitaRequest, CitaResponse, CitaService> {

    public CitaController(CitaService service) {
        super(service);
    }

    @PatchMapping("/{idCita}/estado/{idEstado}")
    public ResponseEntity<Void> actualizarEstadosCita(
            @PathVariable @Positive(message = "El idCita debe ser positivo") Long idCita,
            @PathVariable @Positive(message = "El idEstado debe ser positivo") Long idEstado) {

        getService().actualizarEstadosCita(idCita, idEstado);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/paciente/{idPaciente}/existe-con-estados")
    public ResponseEntity<Boolean> pacienteTieneCitasConEstados(
            @PathVariable("idPaciente") Long idPaciente,
            @RequestParam("estados") List<String> estados) {
        return ResponseEntity.ok(getService().pacienteTieneCitasConEstados(idPaciente, estados));
    }

    @GetMapping("/medico/{idMedico}/existe-con-estados")
    public ResponseEntity<Boolean> medicoTieneCitasConEstados(
            @PathVariable("idMedico") Long idMedico,
            @RequestParam("estados") List<String> estados) {
        return ResponseEntity.ok(getService().medicoTieneCitasConEstados(idMedico, estados));
    }
}
