package com.alex.medicos.service;

import com.alex.commons.dto.medicos.MedicoRequest;
import com.alex.commons.dto.medicos.MedicoResponse;
import com.alex.commons.enums.DisponibilidadMedico;
import com.alex.commons.enums.EstadoRegistro;
import com.alex.commons.enums.EspecialidadMedico;
import com.alex.commons.exceptions.RecursoNoEncontradoException;
import com.alex.medicos.entity.Medico;
import com.alex.medicos.repository.MedicoRepository;
import com.alex.medicos.mapper.MedicoMapper;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@AllArgsConstructor
@Transactional
@Slf4j
public class MedicoServiceImpl implements MedicoService{

    private final MedicoRepository medicoRepository;
    private final MedicoMapper medicoMapper;

    @Override
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public List<MedicoResponse> listar() {
        return medicoRepository.findAll().stream()
                .map(medicoMapper::entidadAResponse).toList();
    }

    @Override
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public MedicoResponse obtenerPorId(Long id) {
        return medicoMapper.entidadAResponse(obtenerMedicoActivoOException(id));
    }

    @Override
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public MedicoResponse obtenerMedicoPorIdSinEstado(Long id) {
        log.info("Buscando médico sin estado con id {}", id);
        return medicoMapper.entidadAResponse(medicoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Médico no encontrado con id: " + id)));
    }

    @Override
    public MedicoResponse registrar(MedicoRequest request) {
        log.info("Registrando nuevo médico {}", request.nombre());
        validarDatosUnicos(request);
        Medico medico = medicoMapper.requestAEntidad(request);
        medico.actualizarEspecialidad(
                EspecialidadMedico.obtenerEspecialidadPorCodigo(request.idEspecialidad())
        );
        medicoRepository.save(medico);
        log.info("Nuevo médico registrado: {}", medico.getNombre());
        return medicoMapper.entidadAResponse(medico);
    }

    @Override
    public MedicoResponse actualizar(MedicoRequest request, Long id) {
        Medico medico = obtenerMedicoActivoOException(id);
        log.info("Actualizando Médico con id: {}", id);

        validarCambiosUnicos(request, id);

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

        log.info("Médico actualizado con éxito: {}", id);
        return medicoMapper.entidadAResponse(medico);
    }

    @Override
    public void eliminar(Long id) {
        Medico medico = obtenerMedicoActivoOException(id);
        log.info("Eliminando Médico con id: {}", id);
        medico.eliminar();
        log.info("Médico con id {} ha sido eliminado", id);
    }

    @Override
    public void actualizarDisponibilidadMedico(Long idMedico, Long idDisponibilidad) {
        Medico medico = obtenerMedicoActivoOException(idMedico);
        log.info("Actualizando la disponibilidad del médico con id: {}", idMedico);
        DisponibilidadMedico nuevaDisponibilidad = DisponibilidadMedico
                .obtenerDisponibilidadPorCodigo(idDisponibilidad);
        DisponibilidadMedico anteriorDisponibilidad = medico.getDisponibilidad();
        medico.actualizarDisponibilidad(nuevaDisponibilidad);
        log.info("Disponibilidad del médico con id {} cambió de {} a {}",
                idMedico, anteriorDisponibilidad, nuevaDisponibilidad);
    }

    private Medico obtenerMedicoActivoOException(Long id) {
        return medicoRepository.findByIdAndEstadoRegistro(id, EstadoRegistro.ACTIVO)
                .orElseThrow(() -> new RecursoNoEncontradoException("Médico activo no encontrado con id: " + id));
    }

    public void validarDatosUnicos(MedicoRequest request) {
        log.info("Validando email único...");
        if (medicoRepository.existsByEmailIgnoreCaseAndEstadoRegistro(
                request.email().trim(), EstadoRegistro.ACTIVO)) {
            throw new IllegalArgumentException("Ya existe un médico activo registrado con el email: " + request.email());
        }
        log.info("Validando teléfono único...");
        if (medicoRepository.existsByTelefonoAndEstadoRegistro(
                request.telefono().trim(), EstadoRegistro.ACTIVO)) {
            throw new IllegalArgumentException("Ya existe un médico activo registrado con el teléfono: " + request.telefono());
        }
        log.info("Validando cédula profesional única...");
        if (medicoRepository.existsByCedulaProfesionalIgnoreCaseAndEstadoRegistro(
                request.cedulaProfesional().trim(), EstadoRegistro.ACTIVO)) {
            throw new IllegalArgumentException("Ya existe un médico activo registrado con la cédula profesional: " + request.cedulaProfesional());
        }
    }

    public void validarCambiosUnicos(MedicoRequest request, Long id) {
        log.info("Validando cambio en email único...");
        if (medicoRepository.existsByEmailIgnoreCaseAndEstadoRegistroAndIdNot(
                request.email().trim(), EstadoRegistro.ACTIVO, id)) {
            throw new IllegalArgumentException("Ya existe otro médico activo registrado con el email: " + request.email());
        }

        log.info("Validando cambio en teléfono único...");
        if (medicoRepository.existsByTelefonoAndEstadoRegistroAndIdNot(
                request.telefono().trim(), EstadoRegistro.ACTIVO, id)) {
            throw new IllegalArgumentException("Ya existe otro médico activo registrado con el teléfono: " + request.telefono());
        }

        log.info("Validando cambio en cédula profesional única...");
        if (medicoRepository.existsByCedulaProfesionalIgnoreCaseAndEstadoRegistroAndIdNot(
                request.cedulaProfesional().trim(), EstadoRegistro.ACTIVO, id)) {
            throw new IllegalArgumentException("Ya existe otra médico activo registrado con la cédula profesional: " + request.cedulaProfesional());
        }
    }
}
