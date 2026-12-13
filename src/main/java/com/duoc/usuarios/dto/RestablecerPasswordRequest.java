package com.duoc.usuarios.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Paso 2 de la recuperación: código de 6 dígitos y nueva contraseña. */
public record RestablecerPasswordRequest(
        @NotBlank(message = "El email es obligatorio")
        @Email(message = "El email no tiene un formato válido")
        String email,

        @NotBlank(message = "El código es obligatorio")
        @Pattern(regexp = "^\\d{6}$", message = "El código debe tener 6 dígitos")
        String codigo,

        @NotBlank(message = "La contraseña es obligatoria")
        @Pattern(regexp = Reglas.PASSWORD, message = Reglas.MENSAJE_PASSWORD)
        String password) {
}
