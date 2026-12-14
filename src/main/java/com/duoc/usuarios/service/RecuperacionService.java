package com.duoc.usuarios.service;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.duoc.usuarios.dto.RecuperarResponse;
import com.duoc.usuarios.dto.RestablecerPasswordRequest;
import com.duoc.usuarios.exception.ConflictoException;
import com.duoc.usuarios.exception.RecursoNoEncontradoException;
import com.duoc.usuarios.model.Usuario;
import com.duoc.usuarios.repository.UsuarioRepository;

import lombok.extern.slf4j.Slf4j;

/**
 * Recuperación de contraseña en dos pasos: se genera un código de 6 dígitos válido por 10 minutos
 * y luego se usa para definir una nueva contraseña. Los códigos se guardan en memoria.
 */
@Slf4j
@Service
public class RecuperacionService {

    static final int MINUTOS_VALIDEZ = 10;

    private record Solicitud(String codigo, Instant expira) {
    }

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Solicitud> solicitudes = new ConcurrentHashMap<>();

    @Autowired
    public RecuperacionService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this(usuarioRepository, passwordEncoder, Clock.systemUTC());
    }

    RecuperacionService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, Clock clock) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    public RecuperarResponse solicitar(String email) {
        Usuario usuario = buscar(email);
        String codigo = String.valueOf(100000 + random.nextInt(900000));
        solicitudes.put(usuario.getEmail(), new Solicitud(codigo,
                Instant.now(clock).plus(MINUTOS_VALIDEZ, ChronoUnit.MINUTES)));
        log.info("Código de recuperación generado para {}", usuario.getEmail());
        return new RecuperarResponse("Enviamos un código de verificación a " + usuario.getEmail(), codigo,
                MINUTOS_VALIDEZ);
    }

    @Transactional
    public void restablecer(RestablecerPasswordRequest request) {
        Usuario usuario = buscar(request.email());
        Solicitud solicitud = solicitudes.get(usuario.getEmail());
        if (solicitud == null || !solicitud.codigo().equals(request.codigo().trim())) {
            throw new ConflictoException("El código ingresado no es correcto");
        }
        if (Instant.now(clock).isAfter(solicitud.expira())) {
            solicitudes.remove(usuario.getEmail());
            throw new ConflictoException("El código expiró. Solicita uno nuevo");
        }
        usuario.setPassword(passwordEncoder.encode(request.password()));
        usuarioRepository.save(usuario);
        solicitudes.remove(usuario.getEmail());
        log.info("Contraseña restablecida para {}", usuario.getEmail());
    }

    private Usuario buscar(String email) {
        return usuarioRepository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe una cuenta registrada con el email " + email));
    }
}
