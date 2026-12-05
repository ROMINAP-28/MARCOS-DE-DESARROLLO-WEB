package com.gestionproyectos.dto;

import java.time.LocalDate;

public record InformeRequest(Integer idProyecto, LocalDate fechaDesde, LocalDate fechaHasta) {
}