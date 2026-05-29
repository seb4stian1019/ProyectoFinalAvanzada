package com.universidad.solicitudes.infrastructure.config;

import com.universidad.solicitudes.domain.model.*;
import com.universidad.solicitudes.domain.model.enums.*;
import com.universidad.solicitudes.domain.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeder de datos iniciales para desarrollo y pruebas.
 * Carga Perfiles, Usuarios base y Reglas del motor de decisiones.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final PerfilRepository perfilRepo;
    private final CuentaUsuarioRepository usuarioRepo;
    private final ReglaClasificacionRepository reglaRepo;
    private final PoliticaPrioritadRepository politicaRepo;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(PerfilRepository perfilRepo, CuentaUsuarioRepository usuarioRepo,
                      ReglaClasificacionRepository reglaRepo, PoliticaPrioritadRepository politicaRepo,
                      PasswordEncoder passwordEncoder) {
        this.perfilRepo = perfilRepo;
        this.usuarioRepo = usuarioRepo;
        this.reglaRepo = reglaRepo;
        this.politicaRepo = politicaRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        // Ejecutar solo si la DB está vacía
        if (perfilRepo.count() > 0) return;

        // 1. Perfiles
        Perfil pSolicitante = perfilRepo.save(new Perfil(TipoPerfil.SOLICITANTE, "Estudiante Registrado"));
        Perfil pGestor = perfilRepo.save(new Perfil(TipoPerfil.GESTOR, "Coordinación Académica"));
        Perfil pAdmin = perfilRepo.save(new Perfil(TipoPerfil.ADMINISTRADOR, "Admin Sistema"));

        // 2. Usuarios Base (contraseña: "password123" hasheada con BCrypt)
        usuarioRepo.save(new CuentaUsuario("maria.perez@universidad.edu.co", "Maria Perez",
                passwordEncoder.encode("password123"), pSolicitante));

        usuarioRepo.save(new CuentaUsuario("carlos.gestor@universidad.edu.co", "Carlos Ruiz",
                passwordEncoder.encode("password123"), pGestor));

        usuarioRepo.save(new CuentaUsuario("admin@universidad.edu.co", "Administrador Root",
                passwordEncoder.encode("admin123"), pAdmin));

        // 3. Reglas de Clasificación (RF-02)
        reglaRepo.save(new ReglaClasificacion(
                "Inscripción automáticas",
                "DESCRIPCION_CONTIENE=inscribir",
                "ACADEMICO"
        ));
        reglaRepo.save(new ReglaClasificacion(
                "Homologación externa",
                "TIPO=HOMOLOGACION",
                "ACADEMICO"
        ));

        // 4. Políticas de Prioridad (RF-03)
        politicaRepo.save(new PoliticaPrioridad(
                "Urgencia por cupo",
                "DESCRIPCION_CONTIENE=urgente",
                NivelPrioridad.URGENTE
        ));
        politicaRepo.save(new PoliticaPrioridad(
                "Priorización de Homologaciones",
                "TIPO=HOMOLOGACION",
                NivelPrioridad.ALTA
        ));

        System.out.println("✅ Data Seeder ejecutado con éxito.");
    }
}
