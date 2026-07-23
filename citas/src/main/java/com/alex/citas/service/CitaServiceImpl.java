package com.alex.citas.service;

import com.alex.citas.dto.CitaRequest;
import com.alex.citas.dto.CitaResponse;
import com.alex.citas.entity.Cita;
import com.alex.citas.enums.EstadoCita;
import com.alex.citas.mapper.CitaMapper;
import com.alex.citas.repository.CitaRepository;
import com.alex.commons.clients.MedicoClient;
import com.alex.commons.clients.PacienteClient;
import com.alex.commons.dto.medicos.MedicoResponse;
import com.alex.commons.dto.pacientes.PacienteResponse;
import com.alex.commons.enums.EstadoRegistro;
import com.alex.commons.exceptions.ArgumentoNoValidoException;
import com.alex.commons.exceptions.RecursoNoEncontradoException;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@AllArgsConstructor
@Transactional
@Slf4j
public class CitaServiceImpl implements CitaService {

    private final CitaRepository citaRepository;
    private final CitaMapper citaMapper;
    private final MedicoClient medicoClient;
    private final PacienteClient pacienteClient;

    private static final Long DISPONIBILIDAD_DISPONIBLE = 1L;
    private static final Long DISPONIBILIDAD_EN_CONSULTA = 2L;
    private static final Long DISPONIBILIDAD_NO_DISPONIBLE = 5L;

    @Override
    public CitaResponse registrar(CitaRequest request) {
        log.info("Iniciando registro de cita para Paciente ID: {} y Médico ID: {}", request.idPaciente(), request.idMedico());

        PacienteResponse paciente = obtenerPacienteActivo(request.idPaciente());

        boolean pacienteTieneCitaActiva = citaRepository.existsByIdPacienteAndEstadoCitaInAndEstadoRegistro(
                request.idPaciente(),
                List.of(EstadoCita.PENDIENTE, EstadoCita.CONFIRMADA, EstadoCita.EN_CURSO),
                EstadoRegistro.ACTIVO
        );
        if (pacienteTieneCitaActiva) {
            throw new ArgumentoNoValidoException("El paciente ya cuenta con una cita activa en proceso.");
        }

        MedicoResponse medico = obtenerActivo(request.idMedico());
        if (!DISPONIBILIDAD_DISPONIBLE.equals(medico.idDisponibilidad())) {
            throw new ArgumentoNoValidoException("El médico seleccionado no se encuentra en estado DISPONIBLE.");
        }

        Cita cita = citaMapper.requestAEntidad(request);
        Cita citaGuardada = citaRepository.save(cita);

        medicoClient.actualizarDisponibilidadMedico(medico.id(), DISPONIBILIDAD_NO_DISPONIBLE);

        log.info("Cita registrada exitosamente con ID: {}", citaGuardada.getId());

        return citaMapper.entidadAResponse(citaGuardada, paciente, medico);
    }

    @Override
    public void actualizarEstadosCita(Long idCita, Long idEstadoCita) {
        Cita cita = obtenerCitaOException(idCita);
        EstadoCita nuevoEstado = EstadoCita.obtenerEstadoCitaPorCodigo(idEstadoCita);
        EstadoCita estadoActual = cita.getEstadoCita();

        log.info("Cambiando estado de cita ID: {} de {} a {}", idCita, estadoActual, nuevoEstado);

        validarTransicionEstado(estadoActual, nuevoEstado);

        cita.actualizarEstadoCita(nuevoEstado);

        sincronizarDisponibilidadMedico(cita.getIdMedico(), nuevoEstado);

        log.info("Estado de la cita ID: {} actualizado correctamente a {}", idCita, nuevoEstado);
    }

    @Override
    public CitaResponse actualizar(CitaRequest request, Long id) {
        Cita cita = obtenerCitaOException(id);

        log.info("Actualizando cita con id: {}", id);

        if (cita.getEstadoCita() != EstadoCita.PENDIENTE && cita.getEstadoCita() != EstadoCita.CONFIRMADA) {
            throw new ArgumentoNoValidoException("Solo se pueden actualizar citas en estado PENDIENTE o CONFIRMADA.");
        }

        if (!cita.getIdMedico().equals(request.idMedico())) {
            MedicoResponse nuevoMedico = obtenerActivo(request.idMedico());
            if (!DISPONIBILIDAD_DISPONIBLE.equals(nuevoMedico.idDisponibilidad())) {
                throw new ArgumentoNoValidoException("El nuevo médico asignado no está DISPONIBLE.");
            }

            medicoClient.actualizarDisponibilidadMedico(cita.getIdMedico(), DISPONIBILIDAD_DISPONIBLE);
            medicoClient.actualizarDisponibilidadMedico(nuevoMedico.id(), DISPONIBILIDAD_NO_DISPONIBLE);
        }

        cita.actualizar(
                request.idPaciente(),
                request.idMedico(),
                request.fechaCita(),
                request.sintomas());

        return citaMapper.entidadAResponse(
                cita,
                obtenerPacienteSinEstado(cita.getIdPaciente()),
                obtenerMedicoSinEstado(cita.getIdMedico()));
    }

    @Override
    public void eliminar(Long id) {
        Cita cita = obtenerCitaOException(id);

        log.info("Eliminando de forma lógica la cita con id: {}", id);

        if (cita.getEstadoCita() == EstadoCita.CONFIRMADA || cita.getEstadoCita() == EstadoCita.EN_CURSO) {
            throw new ArgumentoNoValidoException("No se puede eliminar una cita en estado CONFIRMADA o EN_CURSO.");
        }

        if (cita.getEstadoCita() == EstadoCita.PENDIENTE) {
            medicoClient.actualizarDisponibilidadMedico(cita.getIdMedico(), DISPONIBILIDAD_DISPONIBLE);
        }

        cita.eliminar();

        log.info("Cita con id {} marcada como eliminada correctamente", id);
    }

    @Override
    public boolean pacienteTieneCitasConEstados(Long idPaciente, List<String> estados) {
        log.info("Verificando si el paciente {} tiene citas en estados {}", idPaciente, estados);
        List<EstadoCita> estadosCita = estados.stream()
                .map(EstadoCita::valueOf)
                .toList();
        return citaRepository.existsByIdPacienteAndEstadoCitaInAndEstadoRegistro(idPaciente, estadosCita, EstadoRegistro.ACTIVO);
    }

    @Override
    public boolean medicoTieneCitasConEstados(Long idMedico, List<String> estados) {
        log.info("Verificando si el médico {} tiene citas en estados {}", idMedico, estados);
        List<EstadoCita> estadosCita = estados.stream()
                .map(EstadoCita::valueOf)
                .toList();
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


    private void validarTransicionEstado(EstadoCita actual, EstadoCita nuevo) {
        boolean esValida = switch (actual) {
            case PENDIENTE -> nuevo == EstadoCita.CONFIRMADA || nuevo == EstadoCita.CANCELADA;
            case CONFIRMADA -> nuevo == EstadoCita.EN_CURSO || nuevo == EstadoCita.CANCELADA;
            case EN_CURSO -> nuevo == EstadoCita.FINALIZADA || nuevo == EstadoCita.CANCELADA;
            case FINALIZADA, CANCELADA -> false;
        };

        if (!esValida) {
            throw new ArgumentoNoValidoException("Transición de estado no permitida desde " + actual + " hacia " + nuevo);
        }
    }

    private void sincronizarDisponibilidadMedico(Long idMedico, EstadoCita nuevoEstadoCita) {
        Long nuevaDisponibilidad = switch (nuevoEstadoCita) {
            case PENDIENTE, CONFIRMADA -> DISPONIBILIDAD_NO_DISPONIBLE;
            case EN_CURSO -> DISPONIBILIDAD_EN_CONSULTA;
            case FINALIZADA, CANCELADA -> DISPONIBILIDAD_DISPONIBLE;
        };

        medicoClient.actualizarDisponibilidadMedico(idMedico, nuevaDisponibilidad);
    }

    private Cita obtenerCitaOException(Long id) {
        return citaRepository.findByIdAndEstadoRegistro(id, EstadoRegistro.ACTIVO)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cita no encontrada con ID: " + id));
    }

    private MedicoResponse obtenerActivo(Long id) {
        log.info("Buscando médico activo con id {} en el servicio remoto...", id);
        return medicoClient.obtenerMedicoActivoPorId(id);
    }

    private MedicoResponse obtenerMedicoSinEstado(Long id) {
        log.info("Buscando médico sin estado con id {} en el servicio remoto...", id);
        return medicoClient.obtenerMedicoSinEstadoPorId(id);
    }

    private PacienteResponse obtenerPacienteActivo(Long id) {
        log.info("Buscando paciente activo con id {} en el servicio remoto...", id);
        return pacienteClient.obtenerPacienteActivoPorId(id);
    }

    private PacienteResponse obtenerPacienteSinEstado(Long id) {
        log.info("Buscando paciente sin estado con id {} en el servicio remoto...", id);
        return pacienteClient.obtenerPacienteSinEstadoPorId(id);
    }
}