package com.alex.commons.dto.medicos;

public record MedicoResponse(
        Long id,
        String nombre,
        Integer edad,
        String email,
        String telefono,
        String cedulaProfesional,
        String especialidad,
        String disponibilidad,
        Long idDisponibilidad
) {}