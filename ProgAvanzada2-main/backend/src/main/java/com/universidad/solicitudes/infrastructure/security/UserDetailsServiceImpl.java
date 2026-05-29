package com.universidad.solicitudes.infrastructure.security;

import com.universidad.solicitudes.domain.model.CuentaUsuario;
import com.universidad.solicitudes.domain.repository.CuentaUsuarioRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    private final CuentaUsuarioRepository usuarioRepo;

    public UserDetailsServiceImpl(CuentaUsuarioRepository usuarioRepo) {
        this.usuarioRepo = usuarioRepo;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        CuentaUsuario usuario = usuarioRepo.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado: " + email));

        if (!usuario.isActivo()) {
            throw new UsernameNotFoundException("Usuario inactivo: " + email);
        }

        String rol = "ROLE_" + usuario.getPerfil().getTipoPerfil().name();
        return new User(
                usuario.getEmail(),
                usuario.getContrasena(),
                List.of(new SimpleGrantedAuthority(rol))
        );
    }
}
