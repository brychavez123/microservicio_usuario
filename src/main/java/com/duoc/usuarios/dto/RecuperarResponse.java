package com.duoc.usuarios.dto;

/**
 * Respuesta del paso 1. El proyecto no tiene servidor de correo, por eso el código se devuelve
 * en la respuesta para simular el email (en producción solo se enviaría por correo).
 */
public record RecuperarResponse(String mensaje, String codigo, int minutosValidez) {
}
