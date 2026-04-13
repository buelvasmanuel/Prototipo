package com.App.Lfarma.config;

import com.App.Lfarma.entity.Usuario;
import com.App.Lfarma.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private static final String ADMIN_USERNAME = "admin";
    private static final String ADMIN_PASSWORD = "admin123";
    private static final String ADMIN_ROL = "ADMIN";

    @Bean
    public CommandLineRunner initDatabase() {
        return args -> {
            log.info("🔍 Verificando si existe el administrador por defecto...");

            if (usuarioRepository.findByRol("ADMIN").isEmpty()) {
                log.info("⚠️ No se encontró administrador. Creando admin por defecto...");

                Usuario admin = new Usuario();
                admin.setUsername(ADMIN_USERNAME);
                admin.setPassword(passwordEncoder.encode(ADMIN_PASSWORD));
                admin.setRol(ADMIN_ROL);

                usuarioRepository.save(admin);

                log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
                log.info("✅ ADMINISTRADOR POR DEFECTO CREADO:");
                log.info("   👤 Usuario: {}", ADMIN_USERNAME);
                log.info("   🔑 Contraseña: {}", ADMIN_PASSWORD);
                log.info("   🎭 Rol: {}", ADMIN_ROL);
                log.info("   🔗 URL: http://localhost:8091/login");
                log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
            } else {
                log.info("✅ Ya existe un administrador en el sistema.");
                usuarioRepository.findByRol("ADMIN").ifPresent(admin -> {
                    log.info("👤 Admin existente: {}", admin.getUsername());
                });
            }
        };
    }
}