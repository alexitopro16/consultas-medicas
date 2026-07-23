package com.alex.pacientes.service;

import com.alex.commons.clients.CitaClient;
import com.alex.commons.enums.EstadoRegistro;
import com.alex.commons.exceptions.ArgumentoNoValidoException;
import com.alex.commons.exceptions.EntidadRelacionadaException;
import com.alex.commons.exceptions.RecursoNoEncontradoException;
import com.alex.pacientes.dto.PacienteRequest;
import com.alex.pacientes.dto.PacienteResponse;
import com.alex.pacientes.entity.Paciente;
import com.alex.pacientes.mappers.PacienteMapper;
import com.alex.pacientes.repository.PacienteRepository;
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
public class PacienteServiceImpl implements PacienteService {

    private final PacienteRepository pacienteRepository;
    private final PacienteMapper pacienteMapper;
    private final CitaClient citaClient;

    @Override
    public PacienteResponse registrar(PacienteRequest request) {
        log.info("Iniciando registro para el paciente con email: {}", request.email());
        validarDatosUnicos(request);

        Paciente paciente = pacienteMapper.requestAEntidad(request);

        paciente.asignarImc();
        paciente.asignarNumExpediente();

        Paciente pacienteGuardado = pacienteRepository.save(paciente);
        log.info("Paciente registrado con éxito con ID: {}", pacienteGuardado.getId());
        return pacienteMapper.entidadAResponse(pacienteGuardado);
    }

    @Override
    public PacienteResponse actualizar(PacienteRequest request, Long id) {
        log.info("Iniciando actualización para el paciente con ID: {}", id);
        validarOperacionSobrePaciente(id);
        validarCambiosUnicos(request, id);
        Paciente paciente = obtenerPacienteActivoOExcepcion(id);
        paciente.actualizar(
                request.nombre(),
                request.apellidoPaterno(),
                request.apellidoMaterno(),
                request.edad(),
                request.peso(),
                request.estatura(),
                request.email(),
                request.telefono(),
                request.direccion()
        );
        log.info("Paciente con ID: {} actualizado con éxito.", id);
        return pacienteMapper.entidadAResponse(paciente);
    }

    @Override
    public void eliminar(Long id) {
        log.info("Iniciando eliminación lógica para el paciente con ID: {}", id);
        validarOperacionSobrePaciente(id);
        Paciente paciente = obtenerPacienteActivoOExcepcion(id);
        paciente.eliminar();
        log.info("Paciente con ID: {} marcado como ELIMINADO.", id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PacienteResponse> listar() {
        log.info("Listando todos los pacientes activos");
        return pacienteRepository.findByEstadoRegistro(EstadoRegistro.ACTIVO)
                .stream()
                .map(pacienteMapper::entidadAResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public PacienteResponse obtenerPorId(Long id) {
        log.info("Obteniendo paciente activo con ID: {}", id);
        Paciente paciente = obtenerPacienteActivoOExcepcion(id);
        return pacienteMapper.entidadAResponse(paciente);
    }

    @Override
    @Transactional(readOnly = true)
    public PacienteResponse obtenerPacientePorIdSinEstado(Long id) {
        log.info("Obteniendo paciente (cualquier estado) con ID: {}", id);
        Paciente paciente = pacienteRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró el paciente con ID: " + id));
        return pacienteMapper.entidadAResponse(paciente);
    }

    private Paciente obtenerPacienteActivoOExcepcion(Long id) {
        return pacienteRepository.findByIdAndEstadoRegistro(id, EstadoRegistro.ACTIVO)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró un paciente activo con ID: " + id));
    }

    private void validarDatosUnicos(PacienteRequest request) {
        if (pacienteRepository.existsByEmailIgnoreCaseAndEstadoRegistro(request.email(), EstadoRegistro.ACTIVO)) {
            throw new ArgumentoNoValidoException("El email " + request.email() + " ya está en uso por otro paciente activo.");
        }
        if (pacienteRepository.existsByTelefonoAndEstadoRegistro(request.telefono(), EstadoRegistro.ACTIVO)) {
            throw new ArgumentoNoValidoException("El teléfono " + request.telefono() + " ya está en uso por otro paciente activo.");
        }
    }

    private void validarCambiosUnicos(PacienteRequest request, Long id) {
        if (pacienteRepository.existsByEmailIgnoreCaseAndIdNotAndEstadoRegistro(request.email(), id, EstadoRegistro.ACTIVO)) {
            throw new ArgumentoNoValidoException("El email " + request.email() + " ya está en uso por otro paciente activo.");
        }
        if (pacienteRepository.existsByTelefonoAndIdNotAndEstadoRegistro(request.telefono(), id, EstadoRegistro.ACTIVO)) {
            throw new ArgumentoNoValidoException("El teléfono " + request.telefono() + " ya está en uso por otro paciente activo.");
        }
    }

    private void validarOperacionSobrePaciente(Long idPaciente) {
        log.info("Validando si el paciente con ID: {} tiene citas que impiden la operación...", idPaciente);
        List<String> estadosBloqueantes = List.of("CONFIRMADA", "EN_CURSO");
        boolean tieneCitasActivas = false;
        try {
            tieneCitasActivas = citaClient.pacienteTieneCitasConEstados(idPaciente, estadosBloqueantes);
        } catch (Exception e) {
            log.error("No se pudo contactar al servicio de Citas. Asumiendo que la operación no es segura.", e);
            throw new EntidadRelacionadaException("No se pudo verificar el estado de las citas del paciente. Operación cancelada por seguridad.");
        }

        if (tieneCitasActivas) {
            throw new EntidadRelacionadaException("El paciente con ID " + idPaciente + " no puede ser modificado o eliminado porque tiene citas confirmadas o en curso.");
        }
        log.info("Validación de citas superada para el paciente con ID: {}", idPaciente);
    }
}
