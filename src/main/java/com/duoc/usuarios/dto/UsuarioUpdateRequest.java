package com.duoc.usuarios.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Datos para modificar un usuario. Contraseña, rol, fecha de nacimiento, bio y color son opcionales. */
public record UsuarioUpdateRequest(

        @NotBlank(message = "El nombre es obligatorio")
        @Size(min = 3, max = 100, message = "El nombre debe tener entre 3 y 100 caracteres")
        @Pattern(regexp = Reglas.NOMBRE, message = "El nombre solo puede contener letras y espacios")
        String nombre,

        @NotBlank(message = "El email es obligatorio")
        @Email(message = "El email no tiene un formato válido")
        @Size(max = 150, message = "El email no puede superar los 150 caracteres")
        String email,

        @Pattern(regexp = Reglas.PASSWORD, message = Reglas.MENSAJE_PASSWORD)
        String password,

        @Pattern(regexp = "(?i)USUARIO|MODERADOR|ADMIN", message = "El rol debe ser USUARIO, MODERADOR o ADMIN")
        String rol,

        @Past(message = "La fecha de nacimiento debe ser anterior a hoy")
        LocalDate fechaNacimiento,

        @Size(max = 160, message = "La biografía no puede superar los 160 caracteres")
        String bio,

        @Pattern(regexp = Reglas.COLOR, message = "El color debe tener el formato #RRGGBB")
        String color) {
}
