package com.alex.commons.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "citas")
public interface CitaClient {


    @GetMapping("/citas/paciente/{idPaciente}/existe-con-estados")
    boolean pacienteTieneCitasConEstados(
            @PathVariable("idPaciente") Long idPaciente,
            @RequestParam("estados") List<String> estados);


    @GetMapping("/citas/medico/{idMedico}/existe-con-estados")
    boolean medicoTieneCitasConEstados(
            @PathVariable("idMedico") Long idMedico,
            @RequestParam("estados") List<String> estados);
}
