package com.alex.citas.enums;

import com.alex.commons.enums.DisponibilidadMedico;
import com.alex.commons.exceptions.RecursoNoEncontradoException;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

@AllArgsConstructor
@Getter
public enum EstadoCita {
    PENDIENTE (1L, "Pendiente de confirmar", true, true, DisponibilidadMedico.NO_DISPONIBLE) {
        @Override
        public Set<EstadoCita> puedeCambiar() {
            return EnumSet.of(CONFIRMADA, CANCELADA);
        }
    },
    CONFIRMADA (2L,  "Confirmada por el paciente", true, false, DisponibilidadMedico.NO_DISPONIBLE) {
        @Override
        public Set<EstadoCita> puedeCambiar() {
            return EnumSet.of(EN_CURSO, CANCELADA);
        }
    },
    EN_CURSO (3L, "Paciente en consulta", false, false, DisponibilidadMedico.EN_CONSULTA) {
        @Override
        public Set<EstadoCita> puedeCambiar() {
            return EnumSet.of(FINALIZADA, CANCELADA);
        }
    },
    FINALIZADA (4L, "Cita finalizada", false, true, DisponibilidadMedico.DISPONIBLE) {
        @Override
        public Set<EstadoCita> puedeCambiar() {
            return Set.of();
        }
    },
    CANCELADA (5L, "Cita cancelada", false, true, DisponibilidadMedico.DISPONIBLE) {
        @Override
        public Set<EstadoCita> puedeCambiar() {
            return Set.of();
        }
    };

    private final Long codigo;
    private final String descripcion;
    private final boolean actualizable;
    private final boolean eliminable;
    private final DisponibilidadMedico disponibilidadMedicoResultante;

    public abstract Set<EstadoCita> puedeCambiar();

    public boolean puedeCambiarA(EstadoCita nuevoEstado){
        return puedeCambiar().contains(nuevoEstado);
    }

    public static EstadoCita obtenerEstadoCitaPorCodigo(Long codigo){
        for (EstadoCita e : values()){
            if (Objects.equals(e.codigo, codigo)){
                return e;
            }
        }
        throw new RecursoNoEncontradoException("Código de cita no válido: " + codigo);
    }
}
