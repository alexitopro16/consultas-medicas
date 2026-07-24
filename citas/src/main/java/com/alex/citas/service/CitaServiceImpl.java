package com.alex.citas.service;

import com.alex.citas.dto.CitaRequest;
import com.alex.citas.dto.CitaResponse;
import com.alex.citas.entity.Cita;
import com.alex.citas.enums.EstadoCita;
import com.alex.commons.clients.MedicoClient;
import com.alex.commons.clients.PacienteClient;
import com.alex.commons.dto.medicos.MedicoResponse;
import com.alex.commons.dto.pacientes.PacienteResponse;
import com.alex.commons.enums.DisponibilidadMedico;
import com.alex.commons.enums.EstadoRegistro;
import com.alex.commons.exceptions.ArgumentoNoValidoException;
import com.alex.commons.exceptions.RecursoNoEncontradoException;
import com.alex.citas.mapper.CitaMapper;
import com.alex.citas.repository.CitaRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
@Transactional
@Slf4j
public class CitaServiceImpl implements CitaService {

    private final CitaRepository citaRepository;
    private final CitaMapper citaMapper;
    private final MedicoClient medicoClient;
    private final PacienteClient pacienteClient;

    @Override
    public CitaResponse registrar(CitaRequest request) {
        log.info("Iniciando registro de cita para Paciente ID: {} y Médico ID: {}", request.idPaciente(), request.idMedico());

        PacienteResponse paciente = obtenerPacienteActivo(request.idPaciente());
        MedicoResponse medico = obtenerActivo(request.idMedico());

        validarReglasDeNegocioParaCreacion(paciente, medico);

        Cita cita = citaMapper.requestAEntidad(request);
        Cita citaGuardada = citaRepository.save(cita);

        sincronizarDisponibilidadMedico(citaGuardada.getIdMedico(), citaGuardada.getEstadoCita());

        log.info("Cita registrada exitosamente con ID: {}", citaGuardada.getId());

        return citaMapper.entidadAResponse(citaGuardada, paciente, medico);
    }

    @Override
    public void actualizarEstadosCita(Long idCita, Long idEstadoCita) {
        Cita cita = obtenerCitaOException(idCita);
        EstadoCita nuevoEstado = EstadoCita.obtenerEstadoCitaPorCodigo(idEstadoCita);

        log.info("Cambiando estado de cita ID: {} de {} a {}", idCita, cita.getEstadoCita(), nuevoEstado);

        cita.actualizarEstadoCita(nuevoEstado);
        citaRepository.save(cita);

        sincronizarDisponibilidadMedico(cita.getIdMedico(), nuevoEstado);

        log.info("Estado de la cita ID: {} actualizado correctamente a {}", idCita, nuevoEstado);
    }

    @Override
    public CitaResponse actualizar(CitaRequest request, Long id) {
        Cita cita = obtenerCitaOException(id);
        log.info("Actualizando cita con id: {}", id);

        cita.validarActualizacionPermitida();

        if (!cita.getIdMedico().equals(request.idMedico())) {
            MedicoResponse medicoAnterior = obtenerMedicoSinEstado(cita.getIdMedico());
            MedicoResponse nuevoMedico = obtenerActivo(request.idMedico());

            if (nuevoMedico.idDisponibilidad() != 1L) {
                throw new ArgumentoNoValidoException("El nuevo médico asignado no está DISPONIBLE.");
            }
            sincronizarDisponibilidadMedico(medicoAnterior.id(), EstadoCita.CANCELADA);
            sincronizarDisponibilidadMedico(nuevoMedico.id(), cita.getEstadoCita());
        }

        cita.actualizar(
                request.idPaciente(),
                request.idMedico(),
                request.fechaCita(),
                request.sintomas());

        citaRepository.save(cita);

        return citaMapper.entidadAResponse(
                cita,
                obtenerPacienteSinEstado(cita.getIdPaciente()),
                obtenerMedicoSinEstado(cita.getIdMedico()));
    }

    @Override
    public void eliminar(Long id) {
        Cita cita = obtenerCitaOException(id);
        log.info("Eliminando de forma lógica la cita con id: {}", id);

        cita.validarEliminacionPermitida();

        if (cita.getEstadoCita() == EstadoCita.PENDIENTE || cita.getEstadoCita() == EstadoCita.CONFIRMADA) {
            sincronizarDisponibilidadMedico(cita.getIdMedico(), EstadoCita.CANCELADA);
        }

        cita.eliminar();
        citaRepository.save(cita);

        log.info("Cita con id {} marcada como eliminada correctamente", id);
    }

    @Override
    public boolean pacienteTieneCitasConEstados(Long idPaciente, List<String> estados) {
        log.info("Verificando si el paciente {} tiene citas en estados {}", idPaciente, estados);
        List<EstadoCita> estadosCita = estados.stream()
                .map(EstadoCita::valueOf)
                .collect(Collectors.toList());
        return citaRepository.existsByIdPacienteAndEstadoCitaInAndEstadoRegistro(idPaciente, estadosCita, EstadoRegistro.ACTIVO);
    }

    @Override
    public boolean medicoTieneCitasConEstados(Long idMedico, List<String> estados) {
        log.info("Verificando si el médico {} tiene citas en estados {}", idMedico, estados);
        List<EstadoCita> estadosCita = estados.stream()
                .map(EstadoCita::valueOf)
                .collect(Collectors.toList());
        return citaRepository.existsByIdMedicoAndEstadoCitaInAndEstadoRegistro(idMedico, estadosCita, EstadoRegistro.ACTIVO);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CitaResponse> listar() {
        log.info("Listando todas las citas activas");
        return citaRepository.findByEstadoRegistro(EstadoRegistro.ACTIVO).stream()
                .map(cita -> citaMapper.entidadAResponse(
                        cita,
                        obtenerPacienteSinEstado(cita.getIdPaciente()),
                        obtenerMedicoSinEstado(cita.getIdMedico())
                )).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CitaResponse obtenerPorId(Long id) {
        Cita cita = obtenerCitaOException(id);
        return citaMapper.entidadAResponse(
                cita,
                obtenerPacienteSinEstado(cita.getIdPaciente()),
                obtenerMedicoSinEstado(cita.getIdMedico()));
    }

    private void validarReglasDeNegocioParaCreacion(PacienteResponse paciente, MedicoResponse medico) {
        List<String> estadosBloqueantes = List.of(
                EstadoCita.PENDIENTE.name(),
                EstadoCita.CONFIRMADA.name(),
                EstadoCita.EN_CURSO.name()
        );
        if (pacienteTieneCitasConEstados(paciente.id(), estadosBloqueantes)) {
            throw new ArgumentoNoValidoException("El paciente ya cuenta con una cita activa en proceso.");
        }
        if (medico.idDisponibilidad() != 1L) {
            throw new ArgumentoNoValidoException("El médico seleccionado no se encuentra en estado DISPONIBLE.");
        }
    }

    private void sincronizarDisponibilidadMedico(Long idMedico, EstadoCita estadoCita) {
        DisponibilidadMedico nuevaDisponibilidad = estadoCita.getDisponibilidadMedicoResultante();
        log.info("Sincronizando disponibilidad del médico {} al estado {}", idMedico, nuevaDisponibilidad);
        medicoClient.actualizarDisponibilidadMedico(idMedico, nuevaDisponibilidad.getCodigo());
    }

    private Cita obtenerCitaOException(Long id) {
        return citaRepository.findByIdAndEstadoRegistro(id, EstadoRegistro.ACTIVO)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cita no encontrada con ID: " + id));
    }

    private MedicoResponse obtenerActivo(Long id) {
        return medicoClient.obtenerMedicoActivoPorId(id);
    }

    private MedicoResponse obtenerMedicoSinEstado(Long id) {
        return medicoClient.obtenerMedicoSinEstadoPorId(id);
    }

    private PacienteResponse obtenerPacienteActivo(Long id) {
        return pacienteClient.obtenerPacienteActivoPorId(id);
    }

    private PacienteResponse obtenerPacienteSinEstado(Long id) {
        return pacienteClient.obtenerPacienteSinEstadoPorId(id);
    }
}
