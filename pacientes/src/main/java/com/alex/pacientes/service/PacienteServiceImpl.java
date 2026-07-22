package com.alex.pacientes.service;

import com.alex.pacientes.dto.PacienteRequest;
import com.alex.pacientes.dto.PacienteResponse;
import com.alex.pacientes.mappers.PacienteMapper;
import com.alex.pacientes.repository.PacienteRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;


@Service
@AllArgsConstructor
@Transactional
@Slf4j
public class PacienteServiceImpl implements PacienteService {

    private final PacienteRepository pacienteRepository;

    private final PacienteMapper pacienteMapper;




    @Override
    public PacienteResponse obtenerPacientePorIdSinEstado(Long id) {
        return null;
    }

    @Override
    public List<PacienteResponse> listar() {
        return List.of();
    }

    @Override
    public PacienteResponse obtenerPorId(Long id) {
        return null;
    }

    @Override
    public PacienteResponse registrar(PacienteRequest request) {
        return null;
    }

    @Override
    public PacienteResponse actualizar(PacienteRequest request, Long id) {
        return null;
    }

    @Override
    public void eliminar(Long id) {

    }
}
