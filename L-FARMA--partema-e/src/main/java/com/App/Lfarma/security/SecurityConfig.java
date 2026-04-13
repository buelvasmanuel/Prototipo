package com.App.Lfarma.security;

import com.App.Lfarma.service.UserDetailsServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final AuthenticationSuccessHandler successHandler;
    private final UserDetailsServiceImpl userDetailsService;

    public SecurityConfig(AuthenticationSuccessHandler successHandler,
                          UserDetailsServiceImpl userDetailsService) {
        this.successHandler = successHandler;
        this.userDetailsService = userDetailsService;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        // Recursos estáticos - SIEMPRE PÚBLICOS
                        .requestMatchers(
                                "/css/**", "/js/**", "/images/**", "/webjars/**",
                                "/favicon.ico", "/estiloprincipal.css", "/login.css",
                                "/vistaClientes.css", "/styles.css", "/stylesvisualizarproductos.css"
                        ).permitAll()

                        // Páginas públicas
                        .requestMatchers("/login", "/register", "/auth/register").permitAll()

                        // ==================== RUTAS EXCLUSIVAS PARA ADMIN ====================
                        .requestMatchers(
                                "/dashboard_admin",
                                "/admin/**",
                                "/predicciones/**",
                                "/productos/registrar-productos",
                                "/productos/actualizar-productos",
                                "/productos/actualizar",
                                "/productos/eliminar",
                                "/productos/{id}/imagen",
                                "/clientes/eliminar",
                                "/clientes/actualizar",
                                "/clientes/editar/**"
                        ).hasRole("ADMIN")

                        // ==================== RUTAS PARA EMPLEADO ====================
                        .requestMatchers("/dashboard_empleado").hasRole("EMPLEADO")

                        // ==================== RUTAS PARA CLIENTE ====================
                        .requestMatchers(
                                "/vistaClientes",
                                "/carrito/**",
                                "/checkout/**"
                        ).hasRole("CLIENTE")

                        // ==================== RUTAS COMPARTIDAS ====================
                        // ✅ NUEVO: Chat - Admin y Empleado
                        .requestMatchers("/chat", "/chat/ask").hasAnyRole("ADMIN", "EMPLEADO")

                        // Productos - Admin y Empleado (visualización)
                        .requestMatchers(
                                "/productos",
                                "/productos/buscar-productos",
                                "/productos/buscar",
                                "/productos/images/**",
                                "/productos/api/**"
                        ).hasAnyRole("ADMIN", "EMPLEADO")

                        // Clientes - Admin y Empleado
                        .requestMatchers(
                                "/clientes",
                                "/clientes/agregar",
                                "/clientes/api/**"
                        ).hasAnyRole("ADMIN", "EMPLEADO")

                        // Facturas - Admin y Empleado
                        .requestMatchers(
                                "/facturas",
                                "/facturas/crear",
                                "/facturas/guardar",
                                "/facturas/api/**"
                        ).hasAnyRole("ADMIN", "EMPLEADO")

                        // API de productos para la vista pública
                        .requestMatchers(
                                "/productos/api/categoria-home/**",
                                "/productos/api/nuevos-home/**",
                                "/productos/api/destacados-home/**",
                                "/productos/api/home-categorias"
                        ).hasAnyRole("ADMIN", "EMPLEADO", "CLIENTE")

                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .successHandler(successHandler)
                        .failureUrl("/login?error=true")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                );

        return http.build();
    }

    @Bean
    AuthenticationManager authenticationManager(HttpSecurity http) throws Exception {
        AuthenticationManagerBuilder authenticationManagerBuilder =
                http.getSharedObject(AuthenticationManagerBuilder.class);
        authenticationManagerBuilder
                .userDetailsService(userDetailsService)
                .passwordEncoder(passwordEncoder());
        return authenticationManagerBuilder.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}