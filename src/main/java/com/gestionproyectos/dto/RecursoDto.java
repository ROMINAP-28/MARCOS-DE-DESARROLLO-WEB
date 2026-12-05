package com.gestionproyectos.dto;

public record RecursoDto(Integer id, String nombre, String tipo, Integer cantidad,
                         Integer idProyecto, String proyecto) {
}