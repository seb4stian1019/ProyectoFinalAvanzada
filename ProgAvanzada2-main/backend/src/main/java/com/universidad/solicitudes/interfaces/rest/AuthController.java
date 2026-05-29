package com.universidad.solicitudes.interfaces.rest;

import com.universidad.solicitudes.application.dto.LoginRequestDTO;
import com.universidad.solicitudes.application.dto.LoginResponseDTO;
import com.universidad.solicitudes.domain.model.CuentaUsuario;
import com.universidad.solicitudes.domain.repository.CuentaUsuarioRepository;
import com.universidad.solicitudes.infrastructure.security.JwtUtil;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final CuentaUsuarioRepository usuarioRepo;

    public AuthController(AuthenticationManager authenticationManager,
                          JwtUtil jwtUtil,
                          CuentaUsuarioRepository usuarioRepo) {
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
        this.usuarioRepo = usuarioRepo;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequestDTO request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.email(), request.contrasena())
            );
        } catch (BadCredentialsException | DisabledException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(java.util.Map.of("error", "Credenciales inválidas"));
        }

        CuentaUsuario usuario = usuarioRepo.findByEmail(request.email())
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado tras autenticación"));

        String rol   = usuario.getPerfil().getTipoPerfil().name();
        String token = jwtUtil.generateToken(request.email(), rol);

        return ResponseEntity.ok(new LoginResponseDTO(
                token, "Bearer",
                usuario.getId(),
                usuario.getEmail(),
                usuario.getNombreCompleto(),
                rol
        ));
    }
}
