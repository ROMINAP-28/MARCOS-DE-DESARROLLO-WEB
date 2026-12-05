package com.gestionproyectos.dto;

import jakarta.validation.constraints.NotBlank;

public record RolRequest(@NotBlank String rol) {
}