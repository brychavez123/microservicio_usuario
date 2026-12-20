package com.duoc.usuarios.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.duoc.usuarios.dto.DisponibilidadResponse;
import com.duoc.usuarios.dto.LoginResponse;
import com.duoc.usuarios.dto.RecuperarResponse;
import com.duoc.usuarios.dto.UsuarioResponse;
import com.duoc.usuarios.exception.AccesoDenegadoException;
import com.duoc.usuarios.exception.ConflictoException;
import com.duoc.usuarios.exception.CredencialesInvalidasException;
import com.duoc.usuarios.exception.RecursoNoEncontradoException;
import com.duoc.usuarios.security.SecurityConfig;
import com.duoc.usuarios.service.RecuperacionService;
import com.duoc.usuarios.service.UsuarioService;

@WebMvcTest(controllers = { UsuarioController.class, InfoController.class })
@Import(SecurityConfig.class)
class UsuarioControllerTest {

    private static final String REGISTRO = """
            {"nombre":"Ana Pérez","email":"ana@foro.cl","password":"Clave#123"}""";
    private static final String UPDATE = """
            {"nombre":"Ana Pérez","email":"ana@foro.cl"}""";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private UsuarioService usuarioService;
    @MockitoBean
    private RecuperacionService recuperacionService;

    private final UsuarioResponse ana = new UsuarioResponse(10L, "Ana Pérez", "ana@foro.cl", "USUARIO",
            LocalDate.of(2026, 1, 1), null, "", "#5B4BDB");

    // ---------- endpoints públicos ----------

    @Test
    void infoEsPublico() throws Exception {
        mvc.perform(get("/api/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servicio").value("ms-usuarios"))
                .andExpect(jsonPath("$.estado").value("OK"));
    }

    @Test
    void registroDevuelve201() throws Exception {
        when(usuarioService.crear(any(), any())).thenReturn(ana);
        mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON).content(REGISTRO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10));
    }

    @Test
    void registroConDatosInvalidosDevuelve400ConDetalles() throws Exception {
        mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"A1\",\"email\":\"malo\",\"password\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.email").exists())
                .andExpect(jsonPath("$.detalles.password").exists());
    }

    @Test
    void registroConJsonMalFormadoDevuelve400() throws Exception {
        mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON).content("{malo"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El cuerpo de la petición no es un JSON válido"));
    }

    @Test
    void registroConEmailRepetidoDevuelve409() throws Exception {
        when(usuarioService.crear(any(), any())).thenThrow(new ConflictoException("Ya existe"));
        mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON).content(REGISTRO))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe"));
    }

    @Test
    void errorDeIntegridadDevuelve409() throws Exception {
        when(usuarioService.crear(any(), any())).thenThrow(new DataIntegrityViolationException("dup"));
        mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON).content(REGISTRO))
                .andExpect(status().isConflict());
    }

    @Test
    void errorInesperadoDevuelve500() throws Exception {
        when(usuarioService.crear(any(), any())).thenThrow(new IllegalStateException("boom"));
        mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON).content(REGISTRO))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.mensaje").value("Ocurrió un error interno en el servidor"));
    }

    @Test
    void loginCorrecto() throws Exception {
        when(usuarioService.login(any())).thenReturn(new LoginResponse("Bienvenida", ana));
        mvc.perform(post("/api/usuarios/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"ana@foro.cl\",\"password\":\"Clave#123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.email").value("ana@foro.cl"));
    }

    @Test
    void loginIncorrectoDevuelve401() throws Exception {
        when(usuarioService.login(any())).thenThrow(new CredencialesInvalidasException("Email o contraseña incorrectos"));
        mvc.perform(post("/api/usuarios/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"ana@foro.cl\",\"password\":\"mala\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void emailDisponibleEsPublico() throws Exception {
        when(usuarioService.emailDisponible("nuevo@foro.cl"))
                .thenReturn(new DisponibilidadResponse("nuevo@foro.cl", true));
        mvc.perform(get("/api/usuarios/email-disponible").param("email", "nuevo@foro.cl"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.disponible").value(true));
    }

    @Test
    void parametroFaltanteDevuelve400() throws Exception {
        mvc.perform(get("/api/usuarios/email-disponible"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Falta el parámetro obligatorio 'email'"));
    }

    @Test
    void recuperarContrasenaPasoUno() throws Exception {
        when(recuperacionService.solicitar("ana@foro.cl"))
                .thenReturn(new RecuperarResponse("Enviamos un código", "123456", 10));
        mvc.perform(post("/api/usuarios/recuperar").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"ana@foro.cl\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("123456"));
    }

    @Test
    void recuperarContrasenaPasoDos() throws Exception {
        mvc.perform(post("/api/usuarios/recuperar/confirmar").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"ana@foro.cl\",\"codigo\":\"123456\",\"password\":\"Nueva#123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").exists());
        verify(recuperacionService).restablecer(any());
    }

    // ---------- seguridad ----------

    @Test
    void listarSinAutenticacionDevuelve401() throws Exception {
        mvc.perform(get("/api/usuarios"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Debes autenticarte con un email y contraseña válidos"));
    }

    @Test
    void credencialesBasicIncorrectasDevuelven401() throws Exception {
        mvc.perform(get("/api/usuarios").with(httpBasic("nadie@foro.cl", "mala")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "ana@foro.cl", roles = "USUARIO")
    void listarComoUsuarioDevuelve403() throws Exception {
        mvc.perform(get("/api/usuarios"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("Tu rol no tiene permisos para realizar esta acción"));
    }

    // ---------- endpoints de ADMIN y del propio usuario ----------

    @Test
    @WithMockUser(username = "admin@foro.cl", roles = "ADMIN")
    void listarComoAdmin() throws Exception {
        when(usuarioService.listar()).thenReturn(List.of(ana));
        mvc.perform(get("/api/usuarios")).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(10));
    }

    @Test
    @WithMockUser(username = "admin@foro.cl", roles = "ADMIN")
    void listarPorRolYBuscar() throws Exception {
        when(usuarioService.listarPorRol("USUARIO")).thenReturn(List.of(ana));
        when(usuarioService.buscarPorNombre("ana")).thenReturn(List.of(ana));
        mvc.perform(get("/api/usuarios/rol/USUARIO")).andExpect(status().isOk());
        mvc.perform(get("/api/usuarios/buscar").param("nombre", "ana"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].nombre").value("Ana Pérez"));
    }

    @Test
    @WithMockUser(username = "ana@foro.cl", roles = "USUARIO")
    void obtenerPropiaCuenta() throws Exception {
        when(usuarioService.obtener(eq(10L), any())).thenReturn(ana);
        mvc.perform(get("/api/usuarios/10")).andExpect(status().isOk()).andExpect(jsonPath("$.email").value("ana@foro.cl"));
    }

    @Test
    @WithMockUser(username = "ana@foro.cl", roles = "USUARIO")
    void obtenerCuentaAjenaDevuelve403() throws Exception {
        when(usuarioService.obtener(eq(11L), any())).thenThrow(new AccesoDenegadoException("No"));
        mvc.perform(get("/api/usuarios/11")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "ana@foro.cl", roles = "USUARIO")
    void idConFormatoInvalidoDevuelve400() throws Exception {
        mvc.perform(get("/api/usuarios/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El parámetro 'id' tiene un valor inválido: abc"));
    }

    @Test
    @WithMockUser(username = "ana@foro.cl", roles = "USUARIO")
    void actualizarPropiaCuenta() throws Exception {
        when(usuarioService.actualizar(eq(10L), any(), any())).thenReturn(ana);
        mvc.perform(put("/api/usuarios/10").contentType(MediaType.APPLICATION_JSON).content(UPDATE))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nombre").value("Ana Pérez"));
    }

    @Test
    @WithMockUser(username = "admin@foro.cl", roles = "ADMIN")
    void eliminarComoAdmin() throws Exception {
        mvc.perform(delete("/api/usuarios/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Usuario con id 10 eliminado correctamente"));
        verify(usuarioService).eliminar(10L);
    }

    @Test
    @WithMockUser(username = "admin@foro.cl", roles = "ADMIN")
    void eliminarInexistenteDevuelve404() throws Exception {
        doThrow(new RecursoNoEncontradoException("No existe")).when(usuarioService).eliminar(99L);
        mvc.perform(delete("/api/usuarios/99")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin@foro.cl", roles = "ADMIN")
    void metodoNoSoportadoDevuelve405() throws Exception {
        mvc.perform(patch("/api/usuarios/10")).andExpect(status().isMethodNotAllowed());
    }

    @Test
    @WithMockUser(username = "admin@foro.cl", roles = "ADMIN")
    void rutaInexistenteDevuelve404() throws Exception {
        mvc.perform(get("/api/no-existe"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("La ruta solicitada no existe"));
    }
}
