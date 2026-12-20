package com.duoc.usuarios.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.duoc.usuarios.model.Rol;
import com.duoc.usuarios.model.Usuario;
import com.duoc.usuarios.repository.UsuarioRepository;

class UsuarioDetailsServiceTest {

    private final UsuarioRepository repo = mock(UsuarioRepository.class);
    private final UsuarioDetailsService service = new UsuarioDetailsService(repo);

    @Test
    void cargaElUsuarioConSuRol() {
        Usuario u = new Usuario();
        u.setEmail("mod@foro.cl");
        u.setPassword("hash");
        u.setRol(new Rol(2L, "moderador"));
        when(repo.findByEmailIgnoreCase("mod@foro.cl")).thenReturn(Optional.of(u));

        UserDetails d = service.loadUserByUsername("mod@foro.cl");

        assertThat(d.getUsername()).isEqualTo("mod@foro.cl");
        assertThat(d.getPassword()).isEqualTo("hash");
        assertThat(d.getAuthorities()).extracting("authority").containsExactly("ROLE_MODERADOR");
    }

    @Test
    void usuarioInexistenteLanzaExcepcion() {
        when(repo.findByEmailIgnoreCase("no@foro.cl")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.loadUserByUsername("no@foro.cl"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
