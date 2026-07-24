package com.alex.pacientes.repository;

import com.alex.commons.enums.EstadoRegistro;
import com.alex.pacientes.entity.Paciente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface PacienteRepository extends JpaRepository<Paciente, Long> {

    List<Paciente> findByEstadoRegistro(EstadoRegistro estadoRegistro);

    Optional<Paciente> findByIdAndEstadoRegistro(Long id, EstadoRegistro estadoRegistro);

    boolean existsByEmailIgnoreCaseAndEstadoRegistro(String email, EstadoRegistro estadoRegistro);
    boolean existsByTelefonoAndEstadoRegistro(String telefono, EstadoRegistro estadoRegistro);
    boolean existsByNumExpedienteIgnoreCaseAndEstadoRegistro(String numExpediente, EstadoRegistro estadoRegistro);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
    boolean existsByTelefonoAndIdNot(String telefono, Long id);
    boolean existsByNumExpedienteIgnoreCaseAndIdNot(String numExpediente, Long id);
}
