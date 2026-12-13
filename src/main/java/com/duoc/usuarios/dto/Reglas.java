package com.duoc.usuarios.dto;

/** Expresiones regulares compartidas por las validaciones de los DTO (las mismas reglas que aplica el FrontEnd). */
public final class Reglas {

    /**
     * Contraseña segura: 8 a 20 caracteres, sin espacios, con al menos una minúscula, una mayúscula,
     * un número y un carácter especial.
     */
    public static final String PASSWORD =
            "^(?=.*[a-záéíóúñ])(?=.*[A-ZÁÉÍÓÚÑ])(?=.*\\d)(?=.*[^A-Za-z0-9áéíóúÁÉÍÓÚñÑ\\s])\\S{8,20}$";

    public static final String MENSAJE_PASSWORD =
            "La contraseña debe tener entre 8 y 20 caracteres, sin espacios, con mayúscula, minúscula, número y carácter especial";

    /** Solo letras (con tildes), apóstrofo y espacios. */
    public static final String NOMBRE = "^[A-Za-zÁÉÍÓÚáéíóúÑñÜü' ]+$";

    /** Color hexadecimal #RRGGBB. */
    public static final String COLOR = "^#[0-9A-Fa-f]{6}$";

    private Reglas() {
    }
}
