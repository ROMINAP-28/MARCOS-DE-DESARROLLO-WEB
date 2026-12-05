package com.gestionproyectos.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record RecursoRequest(@NotBlank @Size(max = 150) String nombre,
                             @NotBlank @Size(max = 100) String tipo,
                             @NotNull @Min(0) Integer cantidad,
                             @NotNull @Positive Integer idProyecto) {
}