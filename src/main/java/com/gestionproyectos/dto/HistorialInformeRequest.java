package com.gestionproyectos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record HistorialInformeRequest(@NotBlank @Size(max = 100) String tipo, Integer idProyecto,
                                      @NotBlank @Size(max = 20) String formato,
                                      @Size(max = 500) String filtros) {
}