package com.App.Lfarma.service;

import com.App.Lfarma.entity.Usuario;
import com.App.Lfarma.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Collections;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private RedisTemplate<String, Usuario> redisTemplate;

    private static final String PREFIX = "usuario:";

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        System.out.println("=== 🔐 INICIO CARGA USUARIO ===");
        System.out.println("🔍 Buscando usuario: " + username);

        String redisKey = PREFIX + username;
        Usuario usuario = redisTemplate.opsForValue().get(redisKey);

        if (usuario == null) {
            System.out.println("📦 Usuario no encontrado en Redis, buscando en BD...");
            usuario = usuarioRepository.findByUsername(username)
                    .orElseThrow(() -> {
                        System.out.println("❌ ERROR: Usuario no encontrado en BD: " + username);
                        return new UsernameNotFoundException("Usuario no encontrado: " + username);
                    });

            // Guardar en Redis con TTL de 30 minutos
            redisTemplate.opsForValue().set(redisKey, usuario);
            System.out.println("✅ Usuario encontrado en BD y guardado en Redis");
        } else {
            System.out.println("✅ Usuario encontrado en Redis (cache)");
        }

        // Validar que el usuario tenga rol
        if (usuario.getRol() == null || usuario.getRol().trim().isEmpty()) {
            System.out.println("❌ ERROR: Usuario sin rol asignado: " + username);
            throw new UsernameNotFoundException("Usuario sin rol asignado: " + username);
        }

        // Procesar el rol
        String rol = usuario.getRol().toUpperCase().trim();
        System.out.println("🎭 Rol procesado: '" + rol + "'");

        // Crear authorities
        Collection<? extends GrantedAuthority> authorities = Collections.singletonList(
                new SimpleGrantedAuthority("ROLE_" + rol)
        );

        System.out.println("🏷️  Authorities finales: " + authorities);

        // Validar que tenga contraseña
        if (usuario.getPassword() == null || usuario.getPassword().trim().isEmpty()) {
            System.out.println("❌ ERROR: Usuario sin contraseña: " + username);
            throw new UsernameNotFoundException("Usuario sin contraseña: " + username);
        }

        // Crear UserDetails
        UserDetails userDetails = User.builder()
                .username(usuario.getUsername())
                .password(usuario.getPassword())
                .authorities(authorities)
                .build();

        System.out.println("✅ Usuario cargado exitosamente: " + username);
        System.out.println("=== 🏁 FIN CARGA USUARIO ===\n");

        return userDetails;
    }

    // Método auxiliar para limpiar cache de usuario
    public void limpiarCacheUsuario(String username) {
        String redisKey = PREFIX + username;
        redisTemplate.delete(redisKey);
        System.out.println("🗑️  Cache limpiado para usuario: " + username);
    }

    // Método para actualizar usuario en cache
    public void actualizarCacheUsuario(Usuario usuario) {
        String redisKey = PREFIX + usuario.getUsername();
        redisTemplate.opsForValue().set(redisKey, usuario);
        System.out.println("🔄 Cache actualizado para usuario: " + usuario.getUsername());
    }
}