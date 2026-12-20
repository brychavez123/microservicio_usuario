package com.duoc.usuarios.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.duoc.usuarios.dto.DisponibilidadResponse;
import com.duoc.usuarios.dto.LoginRequest;
import com.duoc.usuarios.dto.LoginResponse;
import com.duoc.usuarios.dto.UsuarioRequest;
import com.duoc.usuarios.dto.UsuarioResponse;
import com.duoc.usuarios.dto.UsuarioUpdateRequest;
import com.duoc.usuarios.exception.AccesoDenegadoException;
import com.duoc.usuarios.exception.ConflictoException;
import com.duoc.usuarios.exception.CredencialesInvalidasException;
import com.duoc.usuarios.exception.RecursoNoEncontradoException;
import com.duoc.usuarios.model.Rol;
import com.duoc.usuarios.model.Usuario;
import com.duoc.usuarios.repository.RolRepository;
import com.duoc.usuarios.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private RolRepository rolRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioService service;

    private final Rol rolUsuario = new Rol(1L, "USUARIO");
    private final Rol rolAdmin = new Rol(3L, "ADMIN");
    private Usuario ana;

    @BeforeEach
    void setUp() {
        ana = usuario(10L, "Ana Pérez", "ana@foro.cl", rolUsuario);
    }

    static Usuario usuario(Long id, String nombre, String email, Rol rol) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setNombre(nombre);
        u.setEmail(email);
        u.setPassword("hash");
        u.setRol(rol);
        u.setFechaRegistro(LocalDate.of(2026, 1, 1));
        u.setBio("");
        u.setColor("#5B4BDB");
        return u;
    }

    static Authentication auth(String email, String rol) {
        return new UsernamePasswordAuthenticationToken(email, "x", List.of(new SimpleGrantedAuthority("ROLE_" + rol)));
    }

    private UsuarioUpdateRequest update(String email, String password, String rol, String bio, String color,
            LocalDate nacimiento) {
        return new UsuarioUpdateRequest("Ana María", email, password, rol, nacimiento, bio, color);
    }

    // ---------- consultas ----------

    @Test
    void listarDevuelveTodosLosUsuarios() {
        when(usuarioRepository.findAll()).thenReturn(List.of(ana));
        List<UsuarioResponse> lista = service.listar();
        assertThat(lista).hasSize(1);
        assertThat(lista.get(0).email()).isEqualTo("ana@foro.cl");
        assertThat(lista.get(0).rol()).isEqualTo("USUARIO");
    }

    @Test
    void obtenerComoAdminDevuelveCualquierUsuario() {
        when(usuarioRepository.findById(10L)).thenReturn(Optional.of(ana));
        UsuarioResponse r = service.obtener(10L, auth("admin@foro.cl", "ADMIN"));
        assertThat(r.id()).isEqualTo(10L);
    }

    @Test
    void obtenerComoPropietarioDevuelveSuCuenta() {
        when(usuarioRepository.findByEmailIgnoreCase("ana@foro.cl")).thenReturn(Optional.of(ana));
        when(usuarioRepository.findById(10L)).thenReturn(Optional.of(ana));
        assertThat(service.obtener(10L, auth("ana@foro.cl", "USUARIO")).nombre()).isEqualTo("Ana Pérez");
    }

    @Test
    void obtenerCuentaAjenaLanzaAccesoDenegado() {
        when(usuarioRepository.findByEmailIgnoreCase("ana@foro.cl")).thenReturn(Optional.of(ana));
        Authentication a = auth("ana@foro.cl", "USUARIO");
        assertThatThrownBy(() -> service.obtener(99L, a)).isInstanceOf(AccesoDenegadoException.class);
    }

    @Test
    void obtenerSinAutenticacionLanzaAccesoDenegado() {
        assertThatThrownBy(() -> service.obtener(10L, null)).isInstanceOf(AccesoDenegadoException.class);
    }

    @Test
    void obtenerConEmailQueNoExisteLanzaAccesoDenegado() {
        when(usuarioRepository.findByEmailIgnoreCase("x@foro.cl")).thenReturn(Optional.empty());
        Authentication a = auth("x@foro.cl", "USUARIO");
        assertThatThrownBy(() -> service.obtener(10L, a)).isInstanceOf(AccesoDenegadoException.class);
    }

    @Test
    void obtenerIdInexistenteLanzaNoEncontrado() {
        when(usuarioRepository.findById(5L)).thenReturn(Optional.empty());
        Authentication a = auth("admin@foro.cl", "ADMIN");
        assertThatThrownBy(() -> service.obtener(5L, a)).isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessageContaining("5");
    }

    @Test
    void listarPorRolValidaQueElRolExista() {
        when(rolRepository.findByNombreIgnoreCase("USUARIO")).thenReturn(Optional.of(rolUsuario));
        when(usuarioRepository.findByRolNombreIgnoreCaseOrderByNombreAsc("USUARIO")).thenReturn(List.of(ana));
        assertThat(service.listarPorRol("USUARIO")).hasSize(1);
    }

    @Test
    void listarPorRolInexistenteLanzaNoEncontrado() {
        when(rolRepository.findByNombreIgnoreCase("JEFE")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.listarPorRol("JEFE")).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void buscarPorNombreQuitaEspacios() {
        when(usuarioRepository.findByNombreContainingIgnoreCaseOrderByNombreAsc("ana")).thenReturn(List.of(ana));
        assertThat(service.buscarPorNombre("  ana ")).hasSize(1);
    }

    @Test
    void emailDisponibleCuandoNoExiste() {
        when(usuarioRepository.existsByEmailIgnoreCase("nuevo@foro.cl")).thenReturn(false);
        DisponibilidadResponse r = service.emailDisponible(" Nuevo@Foro.cl ");
        assertThat(r.email()).isEqualTo("nuevo@foro.cl");
        assertThat(r.disponible()).isTrue();
    }

    @Test
    void emailNoDisponibleCuandoYaExiste() {
        when(usuarioRepository.existsByEmailIgnoreCase("ana@foro.cl")).thenReturn(true);
        assertThat(service.emailDisponible("ana@foro.cl").disponible()).isFalse();
    }

    @Test
    void emailVacioONuloNoEstaDisponible() {
        assertThat(service.emailDisponible(null).disponible()).isFalse();
        assertThat(service.emailDisponible("   ").disponible()).isFalse();
    }

    // ---------- crear ----------

    @Test
    void crearRegistraUsuarioConRolPorDefectoYColorCalculado() {
        UsuarioRequest req = new UsuarioRequest(" Bruno Díaz ", " Bruno@Foro.cl ", "Clave#123", null,
                LocalDate.of(2000, 5, 5), null);
        when(usuarioRepository.existsByEmailIgnoreCase(req.email())).thenReturn(false);
        when(rolRepository.findByNombreIgnoreCase("USUARIO")).thenReturn(Optional.of(rolUsuario));
        when(passwordEncoder.encode("Clave#123")).thenReturn("bcrypt");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(20L);
            return u;
        });

        UsuarioResponse r = service.crear(req, null);

        assertThat(r.id()).isEqualTo(20L);
        assertThat(r.nombre()).isEqualTo("Bruno Díaz");
        assertThat(r.email()).isEqualTo("bruno@foro.cl");
        assertThat(r.rol()).isEqualTo("USUARIO");
        assertThat(r.color()).startsWith("#");
        assertThat(r.bio()).isEmpty();
    }

    @Test
    void crearUsaElColorEnviado() {
        UsuarioRequest req = new UsuarioRequest("Bruno", "b@foro.cl", "Clave#123", "usuario", null, "#FF0000");
        when(rolRepository.findByNombreIgnoreCase("USUARIO")).thenReturn(Optional.of(rolUsuario));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        assertThat(service.crear(req, null).color()).isEqualTo("#FF0000");
    }

    @Test
    void crearConEmailRepetidoLanzaConflicto() {
        UsuarioRequest req = new UsuarioRequest("Ana", "ana@foro.cl", "Clave#123", null, null, null);
        when(usuarioRepository.existsByEmailIgnoreCase("ana@foro.cl")).thenReturn(true);
        assertThatThrownBy(() -> service.crear(req, null)).isInstanceOf(ConflictoException.class);
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void crearAdminSinSerAdminLanzaAccesoDenegado() {
        UsuarioRequest req = new UsuarioRequest("Eva", "eva@foro.cl", "Clave#123", "ADMIN", null, null);
        Authentication a = auth("ana@foro.cl", "USUARIO");
        assertThatThrownBy(() -> service.crear(req, a)).isInstanceOf(AccesoDenegadoException.class);
    }

    @Test
    void crearModeradorSiendoAdminFunciona() {
        Rol rolModerador = new Rol(2L, "MODERADOR");
        UsuarioRequest req = new UsuarioRequest("Eva", "eva@foro.cl", "Clave#123", "moderador", null, null);
        when(rolRepository.findByNombreIgnoreCase("MODERADOR")).thenReturn(Optional.of(rolModerador));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        assertThat(service.crear(req, auth("admin@foro.cl", "ADMIN")).rol()).isEqualTo("MODERADOR");
    }

    // ---------- actualizar ----------

    @Test
    void actualizarPropiaCuentaCambiaTodosLosCampos() {
        when(usuarioRepository.findByEmailIgnoreCase("ana@foro.cl")).thenReturn(Optional.of(ana));
        when(usuarioRepository.findById(10L)).thenReturn(Optional.of(ana));
        when(usuarioRepository.existsByEmailIgnoreCase("ana.maria@foro.cl")).thenReturn(false);
        when(passwordEncoder.encode("Nueva#123")).thenReturn("nuevo-hash");
        when(usuarioRepository.save(ana)).thenReturn(ana);

        UsuarioResponse r = service.actualizar(10L, update(" Ana.Maria@Foro.cl ", "Nueva#123", "usuario",
                "  Hola  ", "#123456", LocalDate.of(1999, 1, 1)), auth("ana@foro.cl", "USUARIO"));

        assertThat(r.nombre()).isEqualTo("Ana María");
        assertThat(r.email()).isEqualTo("ana.maria@foro.cl");
        assertThat(r.bio()).isEqualTo("Hola");
        assertThat(r.color()).isEqualTo("#123456");
        assertThat(r.fechaNacimiento()).isEqualTo(LocalDate.of(1999, 1, 1));
        assertThat(ana.getPassword()).isEqualTo("nuevo-hash");
    }

    @Test
    void actualizarSinCamposOpcionalesMantieneLosValores() {
        when(usuarioRepository.findById(10L)).thenReturn(Optional.of(ana));
        when(usuarioRepository.save(ana)).thenReturn(ana);

        UsuarioResponse r = service.actualizar(10L, update("ana@foro.cl", null, null, null, null, null),
                auth("admin@foro.cl", "ADMIN"));

        assertThat(r.color()).isEqualTo("#5B4BDB");
        assertThat(ana.getPassword()).isEqualTo("hash");
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void actualizarConEmailDeOtroUsuarioLanzaConflicto() {
        when(usuarioRepository.findById(10L)).thenReturn(Optional.of(ana));
        when(usuarioRepository.existsByEmailIgnoreCase("otro@foro.cl")).thenReturn(true);
        UsuarioUpdateRequest req = update("otro@foro.cl", null, null, null, null, null);
        Authentication a = auth("admin@foro.cl", "ADMIN");
        assertThatThrownBy(() -> service.actualizar(10L, req, a)).isInstanceOf(ConflictoException.class);
    }

    @Test
    void actualizarRolSiendoAdminCambiaElRol() {
        when(usuarioRepository.findById(10L)).thenReturn(Optional.of(ana));
        when(rolRepository.findByNombreIgnoreCase("ADMIN")).thenReturn(Optional.of(rolAdmin));
        when(usuarioRepository.save(ana)).thenReturn(ana);
        UsuarioResponse r = service.actualizar(10L, update("ana@foro.cl", null, "ADMIN", null, null, null),
                auth("admin@foro.cl", "ADMIN"));
        assertThat(r.rol()).isEqualTo("ADMIN");
    }

    @Test
    void actualizarRolSinSerAdminLanzaAccesoDenegado() {
        when(usuarioRepository.findByEmailIgnoreCase("ana@foro.cl")).thenReturn(Optional.of(ana));
        when(usuarioRepository.findById(10L)).thenReturn(Optional.of(ana));
        UsuarioUpdateRequest req = update("ana@foro.cl", null, "ADMIN", null, null, null);
        Authentication a = auth("ana@foro.cl", "USUARIO");
        assertThatThrownBy(() -> service.actualizar(10L, req, a)).isInstanceOf(AccesoDenegadoException.class);
    }

    // ---------- eliminar y login ----------

    @Test
    void eliminarBorraElUsuario() {
        when(usuarioRepository.findById(10L)).thenReturn(Optional.of(ana));
        service.eliminar(10L);
        verify(usuarioRepository).delete(ana);
    }

    @Test
    void eliminarInexistenteLanzaNoEncontrado() {
        when(usuarioRepository.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.eliminar(9L)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void loginCorrectoDevuelveElUsuario() {
        when(usuarioRepository.findByEmailIgnoreCase("ana@foro.cl")).thenReturn(Optional.of(ana));
        when(passwordEncoder.matches("Clave#123", "hash")).thenReturn(true);
        LoginResponse r = service.login(new LoginRequest(" ana@foro.cl ", "Clave#123"));
        assertThat(r.mensaje()).contains("Ana Pérez");
        assertThat(r.usuario().id()).isEqualTo(10L);
    }

    @Test
    void loginConContrasenaIncorrectaLanzaCredencialesInvalidas() {
        when(usuarioRepository.findByEmailIgnoreCase("ana@foro.cl")).thenReturn(Optional.of(ana));
        when(passwordEncoder.matches("mala", "hash")).thenReturn(false);
        LoginRequest req = new LoginRequest("ana@foro.cl", "mala");
        assertThatThrownBy(() -> service.login(req)).isInstanceOf(CredencialesInvalidasException.class);
    }

    @Test
    void loginConEmailInexistenteLanzaCredencialesInvalidas() {
        when(usuarioRepository.findByEmailIgnoreCase("no@foro.cl")).thenReturn(Optional.empty());
        LoginRequest req = new LoginRequest("no@foro.cl", "x");
        assertThatThrownBy(() -> service.login(req)).isInstanceOf(CredencialesInvalidasException.class);
    }
}
