package com.universidad.solicitudes.infrastructure.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtFilter) {
        this.jwtFilter = jwtFilter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // Endpoints públicos
                .requestMatchers("/auth/**").permitAll()
                .requestMatchers("/ia/status").permitAll()
                .requestMatchers("/h2-console/**").permitAll()
                // Consultas: cualquier usuario autenticado
                .requestMatchers(HttpMethod.GET, "/solicitudes/**").authenticated()
                .requestMatchers(HttpMethod.GET, "/usuarios/**").authenticated()
                .requestMatchers(HttpMethod.GET, "/reglas-clasificacion").authenticated()
                .requestMatchers(HttpMethod.GET, "/politicas-prioridad").authenticated()
                // Registro de solicitudes: SOLICITANTE, GESTOR, ADMINISTRADOR
                .requestMatchers(HttpMethod.POST, "/solicitudes").hasAnyRole("SOLICITANTE", "GESTOR", "ADMINISTRADOR")
                // Clasificación y priorización: GESTOR, ADMINISTRADOR
                .requestMatchers(HttpMethod.POST, "/solicitudes/*/clasificar").hasAnyRole("GESTOR", "ADMINISTRADOR")
                .requestMatchers(HttpMethod.POST, "/solicitudes/*/reclasificar").hasAnyRole("GESTOR", "ADMINISTRADOR")
                .requestMatchers(HttpMethod.POST, "/solicitudes/*/recalcular-prioridad").hasAnyRole("GESTOR", "ADMINISTRADOR")
                // Asignación y gestión: GESTOR, ADMINISTRADOR
                .requestMatchers(HttpMethod.POST, "/solicitudes/*/asignar-gestor").hasAnyRole("GESTOR", "ADMINISTRADOR")
                .requestMatchers(HttpMethod.POST, "/solicitudes/*/registrar-solucion").hasAnyRole("GESTOR", "ADMINISTRADOR")
                .requestMatchers(HttpMethod.POST, "/solicitudes/*/rechazar").hasAnyRole("GESTOR", "ADMINISTRADOR")
                // Cierre y cancelación
                .requestMatchers(HttpMethod.POST, "/solicitudes/*/cerrar").hasAnyRole("GESTOR", "ADMINISTRADOR")
                .requestMatchers(HttpMethod.POST, "/solicitudes/*/cancelar").authenticated()
                .requestMatchers(HttpMethod.POST, "/solicitudes/*/reabrir").hasAnyRole("GESTOR", "ADMINISTRADOR")
                // Seguimientos
                .requestMatchers(HttpMethod.POST, "/solicitudes/*/seguimientos").authenticated()
                // Gestión de usuarios: solo ADMINISTRADOR
                .requestMatchers(HttpMethod.POST, "/usuarios").hasRole("ADMINISTRADOR")
                .requestMatchers(HttpMethod.PATCH, "/usuarios/**").hasRole("ADMINISTRADOR")
                // IA
                .requestMatchers("/ia/**").authenticated()
                .anyRequest().authenticated()
            )
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((req, res, e) -> {
                    res.setStatus(401);
                    res.setContentType("application/json");
                    res.getWriter().write("{\"error\":\"No autenticado — incluya un token JWT válido\"}");
                })
                .accessDeniedHandler((req, res, e) -> {
                    res.setStatus(403);
                    res.setContentType("application/json");
                    res.getWriter().write("{\"error\":\"Acceso denegado — permisos insuficientes\"}");
                })
            )
            .headers(headers -> headers.frameOptions(fo -> fo.sameOrigin()))
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:4200", "http://localhost:4201"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
