package com.gestionproyectos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TokenRequest(@NotBlank @Size(max = 150) String correo,
                           @NotBlank @Size(max = 200) String contrasena) {
}