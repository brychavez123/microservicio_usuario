package com.duoc.usuarios.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Datos para registrar un usuario. Si no se indica rol, se asigna USUARIO (MODERADOR y ADMIN solo los crea un ADMIN). */
public record UsuarioRequest(

        @NotBlank(message = "El nombre es obligatorio")
        @Size(min = 3, max = 100, message = "El nombre debe tener entre 3 y 100 caracteres")
        @Pattern(regexp = Reglas.NOMBRE, message = "El nombre solo puede contener letras y espacios")
        String nombre,

        @NotBlank(message = "El email es obligatorio")
        @Email(message = "El email no tiene un formato válido")
        @Size(max = 150, message = "El email no puede superar los 150 caracteres")
        String email,

        @NotBlank(message = "La contraseña es obligatoria")
        @Pattern(regexp = Reglas.PASSWORD, message = Reglas.MENSAJE_PASSWORD)
        String password,

        @Pattern(regexp = "(?i)USUARIO|MODERADOR|ADMIN", message = "El rol debe ser USUARIO, MODERADOR o ADMIN")
        String rol,

        @Past(message = "La fecha de nacimiento debe ser anterior a hoy")
        LocalDate fechaNacimiento,

        @Pattern(regexp = Reglas.COLOR, message = "El color debe tener el formato #RRGGBB")
        String color) {
}
