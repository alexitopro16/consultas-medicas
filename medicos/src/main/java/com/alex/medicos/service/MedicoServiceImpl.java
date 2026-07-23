package com.alex.medicos.service;

import com.alex.commons.clients.CitaClient;
import com.alex.commons.dto.medicos.MedicoRequest;
import com.alex.commons.dto.medicos.MedicoResponse;
import com.alex.commons.enums.DisponibilidadMedico;
import com.alex.commons.enums.EspecialidadMedico;
import com.alex.commons.enums.EstadoRegistro;
import com.alex.commons.exceptions.ArgumentoNoValidoException;
import com.alex.commons.exceptions.EntidadRelacionadaException;
import com.alex.commons.exceptions.RecursoNoEncontradoException;
import com.alex.medicos.entity.Medico;
import com.alex.medicos.mapper.MedicoMapper;
import com.alex.medicos.repository.MedicoRepository;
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
public class MedicoServiceImpl implements MedicoService {

    private final MedicoRepository medicoRepository;
    private final MedicoMapper medicoMapper;
    private final CitaClient citaClient;

    @Override
    public MedicoResponse registrar(MedicoRequest request) {
        log.info("Iniciando registro para el médico con email: {}", request.email());
        validarDatosUnicos(request);
        Medico medico = medicoMapper.requestAEntidad(request);
        medico.actualizarEspecialidad(EspecialidadMedico.obtenerEspecialidadPorCodigo(request.idEspecialidad()));
        medicoRepository.save(medico);
        log.info("Médico registrado con éxito con ID: {}", medico.getId());
        return medicoMapper.entidadAResponse(medico);
    }

    @Override
    public MedicoResponse actualizar(MedicoRequest request, Long id) {
        log.info("Iniciando actualización para el médico con ID: {}", id);
        validarOperacionSobreMedico(id);
        validarCambiosUnicos(request, id);
        Medico medico = obtenerMedicoActivoOException(id);
        medico.actualizar(
                request.nombre(),
                request.apellidoPaterno(),
                request.apellidoMaterno(),
                request.edad(),
                request.email(),
                request.telefono(),
                request.cedulaProfesional(),
                EspecialidadMedico.obtenerEspecialidadPorCodigo(request.idEspecialidad()),
                medico.getDisponibilidad()
        );
        medicoRepository.save(medico);
        log.info("Médico con ID: {} actualizado con éxito.", id);
        return medicoMapper.entidadAResponse(medico);
    }

    @Override
    public void eliminar(Long id) {
        log.info("Iniciando eliminación lógica para el médico con ID: {}", id);
        validarOperacionSobreMedico(id);
        Medico medico = obtenerMedicoActivoOException(id);
        medico.eliminar();
        medicoRepository.save(medico);
        log.info("Médico con ID: {} marcado como ELIMINADO.", id);
    }

    @Override
    public void actualizarDisponibilidadMedico(Long idMedico, Long idDisponibilidad) {
        log.info("Iniciando actualización de disponibilidad para el médico con ID: {}", idMedico);
        Medico medico = obtenerMedicoActivoOException(idMedico);
        DisponibilidadMedico nuevaDisponibilidad = DisponibilidadMedico.obtenerDisponibilidadPorCodigo(idDisponibilidad);
        medico.actualizarDisponibilidad(nuevaDisponibilidad);
        medicoRepository.save(medico);
        log.info("Disponibilidad del médico con ID: {} actualizada a {}.", idMedico, nuevaDisponibilidad.getDescripcion());
    }

    @Override
    @Transactional(readOnly = true)
    public List<MedicoResponse> listar() {
        log.info("Listando todos los médicos activos");
        return medicoRepository.findByEstadoRegistro(EstadoRegistro.ACTIVO)
                .stream()
                .map(medicoMapper::entidadAResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public MedicoResponse obtenerPorId(Long id) {
        log.info("Obteniendo médico activo con ID: {}", id);
        Medico medico = obtenerMedicoActivoOException(id);
        return medicoMapper.entidadAResponse(medico);
    }

    @Override
    @Transactional(readOnly = true)
    public MedicoResponse obtenerMedicoPorIdSinEstado(Long id) {
        log.info("Obteniendo médico (cualquier estado) con ID: {}", id);
        Medico medico = medicoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró el médico con ID: " + id));
        return medicoMapper.entidadAResponse(medico);
    }

    private Medico obtenerMedicoActivoOException(Long id) {
        return medicoRepository.findByIdAndEstadoRegistro(id, EstadoRegistro.ACTIVO)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró un médico activo con ID: " + id));
    }

    private void validarDatosUnicos(MedicoRequest request) {
        if (medicoRepository.existsByEmailIgnoreCaseAndEstadoRegistro(request.email(), EstadoRegistro.ACTIVO)) {
            throw new ArgumentoNoValidoException("El email " + request.email() + " ya está en uso por otro médico activo.");
        }
        if (medicoRepository.existsByTelefonoAndEstadoRegistro(request.telefono(), EstadoRegistro.ACTIVO)) {
            throw new ArgumentoNoValidoException("El teléfono " + request.telefono() + " ya está en uso por otro médico activo.");
        }
        if (medicoRepository.existsByCedulaProfesionalIgnoreCaseAndEstadoRegistro(request.cedulaProfesional(), EstadoRegistro.ACTIVO)) {
            throw new ArgumentoNoValidoException("La cédula profesional " + request.cedulaProfesional() + " ya está en uso por otro médico activo.");
        }
    }

    private void validarCambiosUnicos(MedicoRequest request, Long id) {
        if (medicoRepository.existsByEmailIgnoreCaseAndIdNot(request.email(), id)) {
            throw new ArgumentoNoValidoException("El email " + request.email() + " ya está en uso por otro médico.");
        }
        if (medicoRepository.existsByTelefonoAndIdNot(request.telefono(), id)) {
            throw new ArgumentoNoValidoException("El teléfono " + request.telefono() + " ya está en uso por otro médico.");
        }
        if (medicoRepository.existsByCedulaProfesionalIgnoreCaseAndIdNot(request.cedulaProfesional(), id)) {
            throw new ArgumentoNoValidoException("La cédula profesional " + request.cedulaProfesional() + " ya está en uso por otro médico.");
        }
    }

    private void validarOperacionSobreMedico(Long idMedico) {
        log.info("Validando si el médico con ID: {} tiene citas que impiden la operación...", idMedico);
        List<String> estadosBloqueantes = List.of("CONFIRMADA", "EN_CURSO");
        boolean tieneCitasActivas = false;
        try {
            tieneCitasActivas = citaClient.medicoTieneCitasConEstados(idMedico, estadosBloqueantes);
        } catch (Exception e) {
            log.error("No se pudo contactar al servicio de Citas. Asumiendo que la operación no es segura.", e);
            throw new EntidadRelacionadaException("No se pudo verificar el estado de las citas del médico. Operación cancelada por seguridad.");
        }

        if (tieneCitasActivas) {
            throw new EntidadRelacionadaException("El médico con ID " + idMedico + " no puede ser modificado o eliminado porque tiene citas confirmadas o en curso.");
        }
        log.info("Validación de citas superada para el médico con ID: {}", idMedico);
    }
}
