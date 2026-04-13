package com.App.Lfarma.repository;

import com.App.Lfarma.entity.Usuario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {


    // ✅ Buscar por username
    Optional<Usuario> findByUsername(String username);

    // ✅ Buscar por email
    Optional<Usuario> findByEmail(String email);

    // ✅ Buscar por rol
    Optional<Usuario> findByRol(String rol);

    // ✅ Buscar por rol paginado
    Page<Usuario> findByRol(String rol, Pageable pageable);

    // ✅ Buscar por username que contenga texto (ignore case)
    Page<Usuario> findByUsernameContainingIgnoreCase(String username, Pageable pageable);

    // ✅ Buscar por email que contenga texto (ignore case)
    Page<Usuario> findByEmailContainingIgnoreCase(String email, Pageable pageable);

    // ✅ Búsqueda combinada por username o email
    @Query("SELECT u FROM Usuario u WHERE LOWER(u.username) LIKE LOWER(CONCAT('%', :termino, '%')) OR LOWER(u.email) LIKE LOWER(CONCAT('%', :termino, '%'))")
    Page<Usuario> findByUsernameContainingIgnoreCaseOrEmailContainingIgnoreCase(@Param("termino") String termino, @Param("termino") String termino2, Pageable pageable);

    // ✅ Búsqueda por username y rol
    Page<Usuario> findByUsernameContainingAndRol(String username, String rol, Pageable pageable);

    // ✅ Búsqueda avanzada con múltiples filtros
    Page<Usuario> findByUsernameContainingAndEmailContainingAndRol(String username, String email, String rol, Pageable pageable);

    // ✅ Contar por rol
    long countByRol(String rol);

    // ✅ Verificar si existe por username
    boolean existsByUsername(String username);

    // ✅ Verificar si existe por email
    boolean existsByEmail(String email);

    // ✅ Eliminar por username
    void deleteByUsername(String username);
}