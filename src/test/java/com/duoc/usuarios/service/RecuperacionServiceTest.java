package com.duoc.usuarios.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.duoc.usuarios.dto.RecuperarResponse;
import com.duoc.usuarios.dto.RestablecerPasswordRequest;
import com.duoc.usuarios.exception.ConflictoException;
import com.duoc.usuarios.exception.RecursoNoEncontradoException;
import com.duoc.usuarios.model.Rol;
import com.duoc.usuarios.model.Usuario;
import com.duoc.usuarios.repository.UsuarioRepository;

class RecuperacionServiceTest {

    /** Reloj que se puede adelantar para probar la expiración del código. */
    static class RelojMovible extends Clock {
        private Instant ahora = Instant.parse("2026-12-01T10:00:00Z");

        void avanzar(Duration d) {
            ahora = ahora.plus(d);
        }

        @Override
        public Instant instant() {
            return ahora;
        }

        @Override
        public java.time.ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }
    }

    private UsuarioRepository repo;
    private PasswordEncoder encoder;
    private RelojMovible reloj;
    private RecuperacionService service;
    private Usuario ana;

    @BeforeEach
    void setUp() {
        repo = mock(UsuarioRepository.class);
        encoder = mock(PasswordEncoder.class);
        reloj = new RelojMovible();
        service = new RecuperacionService(repo, encoder, reloj);
        ana = UsuarioServiceTest.usuario(10L, "Ana", "ana@foro.cl", new Rol(1L, "USUARIO"));
        when(repo.findByEmailIgnoreCase("ana@foro.cl")).thenReturn(Optional.of(ana));
    }

    @Test
    void constructorPublicoUsaElRelojDelSistema() {
        RecuperacionService s = new RecuperacionService(repo, encoder);
        assertThat(s.solicitar("ana@foro.cl").codigo()).hasSize(6);
    }

    @Test
    void solicitarGeneraUnCodigoDeSeisDigitos() {
        RecuperarResponse r = service.solicitar(" ana@foro.cl ");
        assertThat(r.codigo()).matches("\\d{6}");
        assertThat(r.minutosValidez()).isEqualTo(RecuperacionService.MINUTOS_VALIDEZ);
        assertThat(r.mensaje()).contains("ana@foro.cl");
    }

    @Test
    void solicitarConEmailInexistenteLanzaNoEncontrado() {
        when(repo.findByEmailIgnoreCase("no@foro.cl")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.solicitar("no@foro.cl")).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void restablecerConCodigoCorrectoGuardaLaNuevaContrasena() {
        String codigo = service.solicitar("ana@foro.cl").codigo();
        when(encoder.encode("Nueva#123")).thenReturn("nuevo-hash");

        service.restablecer(new RestablecerPasswordRequest("ana@foro.cl", " " + codigo + " ", "Nueva#123"));

        assertThat(ana.getPassword()).isEqualTo("nuevo-hash");
        verify(repo).save(ana);
        // el código ya se usó: no sirve una segunda vez
        RestablecerPasswordRequest repetida = new RestablecerPasswordRequest("ana@foro.cl", codigo, "Otra#1234");
        assertThatThrownBy(() -> service.restablecer(repetida)).isInstanceOf(ConflictoException.class);
    }

    @Test
    void restablecerSinSolicitudPreviaLanzaConflicto() {
        RestablecerPasswordRequest req = new RestablecerPasswordRequest("ana@foro.cl", "123456", "Nueva#123");
        assertThatThrownBy(() -> service.restablecer(req)).isInstanceOf(ConflictoException.class)
                .hasMessageContaining("no es correcto");
    }

    @Test
    void restablecerConCodigoIncorrectoLanzaConflicto() {
        String codigo = service.solicitar("ana@foro.cl").codigo();
        String otro = codigo.equals("000000") ? "111111" : "000000";
        RestablecerPasswordRequest req = new RestablecerPasswordRequest("ana@foro.cl", otro, "Nueva#123");
        assertThatThrownBy(() -> service.restablecer(req)).isInstanceOf(ConflictoException.class);
        verify(repo, never()).save(ana);
    }

    @Test
    void restablecerConCodigoExpiradoLanzaConflicto() {
        String codigo = service.solicitar("ana@foro.cl").codigo();
        reloj.avanzar(Duration.ofMinutes(RecuperacionService.MINUTOS_VALIDEZ + 1L));
        RestablecerPasswordRequest req = new RestablecerPasswordRequest("ana@foro.cl", codigo, "Nueva#123");
        assertThatThrownBy(() -> service.restablecer(req)).isInstanceOf(ConflictoException.class)
                .hasMessageContaining("expiró");
        verify(repo, never()).save(ana);
    }
}
