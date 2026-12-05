package com.gestionproyectos.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name = "notificacion")
@Getter
@Setter
public class Notificacion {

    // Tipos de aviso que genera la plataforma.
    public static final String NUEVA_ASIGNACION = "NUEVA_ASIGNACION";
    public static final String TAREA_POR_VENCER = "TAREA_POR_VENCER";
    public static final String TAREA_VENCIDA = "TAREA_VENCIDA";
    public static final String CAMBIO_ESTADO = "CAMBIO_ESTADO";
    public static final String NUEVO_PROYECTO = "NUEVO_PROYECTO";
    public static final String PROYECTO_MODIFICADO = "PROYECTO_MODIFICADO";
    public static final String RECURSO_ASIGNADO = "RECURSO_ASIGNADO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_notificacion")
    private Integer idNotificacion;

    @Size(max = 255)
    @Column(name = "tipo")
    private String tipo;

    @NotBlank
    @Size(max = 255)
    @Column(name = "mensaje", nullable = false)
    private String mensaje;

    // Detalle opcional, separado del mensaje breve usado en las notificaciones actuales.
    @Column(name = "contenido", length = 255)
    private String contenido;

    @Column(name = "leido")
    private Boolean leido = false;

    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion;

    @PrePersist
    void iniciarFechaCreacion() {
        if (fechaCreacion == null) fechaCreacion = LocalDateTime.now();
    }

    @NotNull
    @ManyToOne
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    // Opcional: los avisos de proyecto o de recursos no pertenecen a una tarea concreta.
    @ManyToOne
    @JoinColumn(name = "id_tarea")
    private Tarea tarea;

    // Proyecto relacionado con el aviso (sin clave foránea: el historial se conserva).
    @Column(name = "id_proyecto")
    private Integer idProyecto;
}