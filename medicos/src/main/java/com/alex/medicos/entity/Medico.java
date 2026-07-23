package com.alex.medicos.entity;

import com.alex.commons.Utils.StringCustomUtils;
import com.alex.commons.enums.DisponibilidadMedico;
import com.alex.commons.enums.EspecialidadMedico;
import com.alex.commons.enums.EstadoRegistro;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table (name = "MEDICOS")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Medico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_MEDICO")
    private Long id;

    @Column(name = "NOMBRE", length = 50, nullable = false)
    private String nombre;

    @Column(name = "APELLIDO_PATERNO", length = 50, nullable = false)
    private String apellidoPaterno;

    @Column(name = "APELLIDO_MATERNO", length = 50, nullable = false)
    private String apellidoMaterno;

    @Column(name = "EDAD", nullable = false)
    private Integer edad;

    @Column(name = "EMAIL", length = 100, nullable = false)
    private String email;

    @Column(name = "TELEFONO", length = 10, nullable = false)
    private String telefono;

    @Column(name = "CEDULA_PROFESIONAL", length = 12, nullable = false)
    private String cedulaProfesional;

    @Enumerated(EnumType.STRING)
    @Column(name = "ESPECIALIDAD", nullable = false)
    private EspecialidadMedico especialidad;

    @Enumerated(EnumType.STRING)
    @Column(name = "DISPONIBILIDAD", nullable = false)
    private DisponibilidadMedico disponibilidad;

    @Enumerated(EnumType.STRING)
    @Column(name = "ESTADO_REGISTRO", nullable = false)
    private EstadoRegistro estadoRegistro;


    public void actualizar(String nombre, String apellidoPaterno, String apellidoMaterno,
                           Integer edad, String email, String telefono,
                           String cedulaProfesional, EspecialidadMedico especialidad, DisponibilidadMedico disponibilidad) {
        validarNoEliminado();

        validarDatos(
                nombre, apellidoPaterno, apellidoMaterno, edad, email, telefono,
                especialidad, disponibilidad);
        actualizarEspecialidad(especialidad);

        this.nombre = nombre.trim();
        this.apellidoPaterno = apellidoPaterno.trim();
        this.apellidoMaterno = apellidoMaterno.trim();
        this.edad = edad;
        this.email = email.trim();
        this.telefono = telefono.trim();
        this.cedulaProfesional = cedulaProfesional.trim();
        this.disponibilidad = disponibilidad;

    }

    public void actualizarDisponibilidad(DisponibilidadMedico nuevaDisponibilidad) {
        validarNoEliminado();
        if (nuevaDisponibilidad == null)
        {
            throw new IllegalArgumentException("La disponibilidad es requerida");
        }
        this.disponibilidad = nuevaDisponibilidad;
    }

    public void eliminar() {
        this.estadoRegistro = EstadoRegistro.ELIMINADO;
    }

    private void validarNoEliminado() {

        if (this.estadoRegistro == EstadoRegistro.ELIMINADO)
            throw new IllegalStateException("El médico ya está eliminado");
    }

    public void actualizarEspecialidad(EspecialidadMedico nuevaEspecialidad) {

        validarNoEliminado();

        if (nuevaEspecialidad == null)
            throw new IllegalArgumentException("La disponibilidad es requerida");

        this.especialidad = nuevaEspecialidad;
    }

    private void validarDatos(String nombre, String apellidoPaterno, String apellidoMaterno,
                              Integer edad, String email, String telefono,
                              EspecialidadMedico especialidad, DisponibilidadMedico disponibilidad) {

        StringCustomUtils.validarTamanio(nombre, 1, 50,
                "El nombre es requerido y debe tener entre 3 y 50 caracteres");

        StringCustomUtils.validarTamanio(apellidoPaterno, 3, 50,
                "El apellido paterno es requerido y debe tener entre 3 y 50 caracteres");

        StringCustomUtils.validarTamanio(apellidoMaterno, 3, 50,
                "El apellido materno es requerido y debe tener entre 3 y 50 caracteres");

        StringCustomUtils.validarTamanio(email, 5, 100,
                "El email es requerido y debe tener entre 5 y 100 caracteres");

        StringCustomUtils.validarTamanio(telefono, 10, 10,
                "El teléfono es requerido y debe tener 10 dígitos");

        if (edad == null || edad < 18 || edad > 100) {
            throw new IllegalArgumentException("La edad debe estar entre 18 y 100 años");
        }
        if (especialidad == null) {
            throw new IllegalArgumentException("La especialidad es requerida");
        }
        if (disponibilidad == null) {
            throw new IllegalArgumentException("La disponibilidad es requerida");
        }
    }

}
