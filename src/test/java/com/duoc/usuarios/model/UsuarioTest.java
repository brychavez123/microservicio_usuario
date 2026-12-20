package com.duoc.usuarios.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class UsuarioTest {

    @Test
    void prePersistAsignaLaFechaDeRegistroSiFalta() {
        Usuario u = new Usuario();
        u.prePersist();
        assertThat(u.getFechaRegistro()).isEqualTo(LocalDate.now());
    }

    @Test
    void prePersistRespetaLaFechaExistente() {
        Usuario u = new Usuario();
        u.setFechaRegistro(LocalDate.of(2020, 2, 2));
        u.prePersist();
        assertThat(u.getFechaRegistro()).isEqualTo(LocalDate.of(2020, 2, 2));
    }
}
