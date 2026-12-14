package com.duoc.usuarios.dto;

/** Indica si un email todavía no está registrado. */
public record DisponibilidadResponse(String email, boolean disponible) {
}
