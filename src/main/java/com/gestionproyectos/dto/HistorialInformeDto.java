package com.gestionproyectos.dto;

import java.time.LocalDateTime;

public record HistorialInformeDto(Integer id, String nombre, String tipo, String usuario,
                                  LocalDateTime fecha, String proyecto, String formato,
                                  Integer idProyecto, String filtros) {
}