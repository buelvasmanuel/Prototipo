package com.App.Lfarma.service;

import com.App.Lfarma.entity.Usuario;
import com.App.Lfarma.repository.UsuarioRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @org.springframework.beans.factory.annotation.Autowired
    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // ✅ MÉTODO MEJORADO: Autenticar usuario
    public Usuario autenticar(String username, String password) {
        Optional<Usuario> usuarioOpt = usuarioRepository.findByUsername(username);
        if (usuarioOpt.isPresent()) {
            Usuario usuario = usuarioOpt.get();
            if (passwordEncoder.matches(password, usuario.getPassword())) {
                return usuario;
            }
        }
        return null;
    }

    // ✅ VERIFICAR SI USUARIO EXISTE
    public boolean existeUsuario(String username) {
        return usuarioRepository.findByUsername(username).isPresent();
    }

    // ✅ MÉTODO MEJORADO: Registrar usuario con validaciones
    public Usuario registrar(Usuario usuario) {
        // ✅ VALIDACIONES BÁSICAS
        if (usuario.getUsername() == null || usuario.getUsername().trim().isEmpty()) {
            throw new RuntimeException("El username es obligatorio");
        }

        if (usuario.getPassword() == null || usuario.getPassword().trim().isEmpty()) {
            throw new RuntimeException("La contraseña es obligatoria");
        }

        if (usuario.getRol() == null || usuario.getRol().trim().isEmpty()) {
            throw new RuntimeException("El rol es obligatorio");
        }

        String usernameLimpio = usuario.getUsername().trim();
        String rolLimpio = usuario.getRol().trim();

        // ✅ VERIFICAR QUE EL USERNAME NO EXISTA
        if (existeUsuario(usernameLimpio)) {
            throw new RuntimeException("El usuario '" + usernameLimpio + "' ya existe");
        }

        // ✅ VALIDAR ROLES PERMITIDOS
        if (!rolLimpio.equals("ADMIN") && !rolLimpio.equals("EMPLEADO") && !rolLimpio.equals("CLIENTE")) {
            throw new RuntimeException("Rol inválido. Solo se permiten: ADMIN, EMPLEADO, CLIENTE");
        }

        // ✅ CONFIGURAR VALORES POR DEFECTO
        if (usuario.getEmailVerificado() == null) {
            usuario.setEmailVerificado(false);
        }

        // ✅ LOG PARA DEBUG
        System.out.println("🔐 Registrando usuario: " + usernameLimpio);
        System.out.println("🎭 Rol asignado: " + rolLimpio);
        System.out.println("✅ Email verificado: " + usuario.getEmailVerificado());

        // ✅ ENCRIPTAR CONTRASEÑA
        usuario.setPassword(passwordEncoder.encode(usuario.getPassword()));

        // ✅ GUARDAR USUARIO
        Usuario usuarioGuardado = usuarioRepository.save(usuario);

        System.out.println("✅ Usuario registrado exitosamente: " + usuarioGuardado.getUsername());

        return usuarioGuardado;
    }

    // ✅ MÉTODO MEJORADO: Registrar usuario con parámetros
    public Usuario registrarUsuario(String username, String password, String rol, String email, String telefono) {
        Usuario usuario = new Usuario();
        usuario.setUsername(username.trim());
        usuario.setPassword(password);
        usuario.setRol(rol.trim());
        usuario.setEmail(email != null ? email.trim() : null);
        usuario.setTelefono(telefono != null ? telefono.trim() : null);
        usuario.setEmailVerificado(false);

        return registrar(usuario);
    }

    // ✅ MÉTODO MEJORADO: Eliminar usuario por ID
    public void eliminarUsuario(Long id) {
        if (!usuarioRepository.existsById(id)) {
            throw new RuntimeException("Usuario no encontrado con id: " + id);
        }
        usuarioRepository.deleteById(id);
    }

    // ✅ NUEVO MÉTODO: Eliminar usuario por username
    public void eliminarUsuarioPorUsername(String username) {
        Optional<Usuario> usuarioOpt = usuarioRepository.findByUsername(username);
        if (usuarioOpt.isPresent()) {
            usuarioRepository.delete(usuarioOpt.get());
        } else {
            throw new RuntimeException("Usuario no encontrado: " + username);
        }
    }

    // ✅ BUSCAR USUARIO POR USERNAME
    public Optional<Usuario> findByUsername(String username) {
        return usuarioRepository.findByUsername(username);
    }

    // ✅ NUEVO MÉTODO: Obtener usuario por ID
    public Optional<Usuario> findById(Long id) {
        return usuarioRepository.findById(id);
    }

    // ✅ NUEVO MÉTODO: Listar todos los usuarios
    public List<Usuario> listarTodos() {
        return usuarioRepository.findAll();
    }

    // ✅ NUEVO MÉTODO: Listar usuarios paginados
    public Page<Usuario> listarUsuariosPaginados(Pageable pageable) {
        return usuarioRepository.findAll(pageable);
    }

    // ✅ NUEVO MÉTODO: Buscar usuarios por término
    public Page<Usuario> buscarUsuarios(String termino, Pageable pageable) {
        return usuarioRepository.findByUsernameContainingIgnoreCaseOrEmailContainingIgnoreCase(termino, termino, pageable);
    }

    // ✅ NUEVO MÉTODO: Buscar usuarios por rol
    public Optional<Usuario> buscarPorRol(String rol) {
        return usuarioRepository.findByRol(rol);
    }

    // ✅ NUEVO MÉTODO: Buscar usuarios por rol paginados
    public Page<Usuario> buscarPorRolPaginado(String rol, Pageable pageable) {
        return usuarioRepository.findByRol(rol, pageable);
    }

    // ✅ NUEVO MÉTODO: Actualizar información de usuario
    public Usuario actualizarUsuario(Usuario usuario) {
        if (usuario.getId() == null) {
            throw new RuntimeException("El ID del usuario es requerido para actualizar");
        }

        if (!usuarioRepository.existsById(usuario.getId())) {
            throw new RuntimeException("Usuario no encontrado con id: " + usuario.getId());
        }

        // ✅ VERIFICAR QUE EL USERNAME NO ESTÉ EN USO POR OTRO USUARIO
        Optional<Usuario> usuarioExistente = usuarioRepository.findByUsername(usuario.getUsername());
        if (usuarioExistente.isPresent() && !usuarioExistente.get().getId().equals(usuario.getId())) {
            throw new RuntimeException("El username '" + usuario.getUsername() + "' ya está en uso por otro usuario");
        }

        return usuarioRepository.save(usuario);
    }

    // ✅ NUEVO MÉTODO: Actualizar rol de usuario
    public Usuario actualizarRol(String username, String nuevoRol) {
        Optional<Usuario> usuarioOpt = usuarioRepository.findByUsername(username);
        if (usuarioOpt.isPresent()) {
            Usuario usuario = usuarioOpt.get();

            // ✅ VALIDAR ROL
            if (!nuevoRol.equals("ADMIN") && !nuevoRol.equals("EMPLEADO") && !nuevoRol.equals("CLIENTE")) {
                throw new RuntimeException("Rol inválido: " + nuevoRol);
            }

            usuario.setRol(nuevoRol);
            return usuarioRepository.save(usuario);
        } else {
            throw new RuntimeException("Usuario no encontrado: " + username);
        }
    }

    // ✅ NUEVO MÉTODO: Actualizar contraseña
    public Usuario actualizarPassword(String username, String nuevaPassword) {
        Optional<Usuario> usuarioOpt = usuarioRepository.findByUsername(username);
        if (usuarioOpt.isPresent()) {
            Usuario usuario = usuarioOpt.get();
            usuario.setPassword(passwordEncoder.encode(nuevaPassword));
            return usuarioRepository.save(usuario);
        } else {
            throw new RuntimeException("Usuario no encontrado: " + username);
        }
    }

    // ✅ NUEVO MÉTODO: Contar total de usuarios
    public long contarTotalUsuarios() {
        return usuarioRepository.count();
    }

    // ✅ NUEVO MÉTODO: Contar usuarios por rol
    public long contarUsuariosPorRol(String rol) {
        return usuarioRepository.countByRol(rol);
    }

    // ✅ NUEVO MÉTODO: Obtener estadísticas de usuarios
    public java.util.Map<String, Object> obtenerEstadisticasUsuarios() {
        java.util.Map<String, Object> estadisticas = new java.util.HashMap<>();

        estadisticas.put("totalUsuarios", usuarioRepository.count());
        estadisticas.put("totalAdmins", usuarioRepository.countByRol("ADMIN"));
        estadisticas.put("totalEmpleados", usuarioRepository.countByRol("EMPLEADO"));
        estadisticas.put("totalClientes", usuarioRepository.countByRol("CLIENTE"));

        return estadisticas;
    }

    // ✅ NUEVO MÉTODO: Verificar si el usuario tiene un rol específico
    public boolean tieneRol(String username, String rol) {
        Optional<Usuario> usuarioOpt = usuarioRepository.findByUsername(username);
        return usuarioOpt.isPresent() && usuarioOpt.get().getRol().equals(rol);
    }

    // ✅ NUEVO MÉTODO: Buscar usuarios con filtros múltiples
    public Page<Usuario> buscarUsuariosConFiltros(String username, String email, String rol, Pageable pageable) {
        if (username != null && email != null && rol != null) {
            return usuarioRepository.findByUsernameContainingAndEmailContainingAndRol(username, email, rol, pageable);
        } else if (username != null && rol != null) {
            return usuarioRepository.findByUsernameContainingAndRol(username, rol, pageable);
        } else if (username != null) {
            return usuarioRepository.findByUsernameContainingIgnoreCase(username, pageable);
        } else if (rol != null) {
            return usuarioRepository.findByRol(rol, pageable);
        } else {
            return usuarioRepository.findAll(pageable);
        }
    }

    // ✅ NUEVO MÉTODO: Validar credenciales sin autenticar
    public boolean validarCredenciales(String username, String password) {
        Optional<Usuario> usuarioOpt = usuarioRepository.findByUsername(username);
        if (usuarioOpt.isPresent()) {
            Usuario usuario = usuarioOpt.get();
            return passwordEncoder.matches(password, usuario.getPassword());
        }
        return false;
    }

    // ✅ NUEVO MÉTODO: Verificar si existe por email
    public boolean existeEmail(String email) {
        return usuarioRepository.existsByEmail(email);
    }

    // ✅ NUEVO MÉTODO: Buscar por email
    public Optional<Usuario> findByEmail(String email) {
        return usuarioRepository.findByEmail(email);
    }

    // ✅ NUEVO MÉTODO: Obtener usuarios recientes
    public List<Usuario> obtenerUsuariosRecientes(int limite) {
        return usuarioRepository.findAll().stream()
                .limit(limite)
                .toList();
    }

    // ✅ NUEVO MÉTODO: Actualizar información básica
    public Usuario actualizarInformacionBasica(String username, String email, String telefono) {
        Optional<Usuario> usuarioOpt = usuarioRepository.findByUsername(username);
        if (usuarioOpt.isPresent()) {
            Usuario usuario = usuarioOpt.get();

            if (email != null && !email.trim().isEmpty()) {
                usuario.setEmail(email.trim());
            }

            if (telefono != null && !telefono.trim().isEmpty()) {
                usuario.setTelefono(telefono.trim());
            }

            return usuarioRepository.save(usuario);
        } else {
            throw new RuntimeException("Usuario no encontrado: " + username);
        }
    }

    // ✅ NUEVO MÉTODO: Verificar y activar email
    public Usuario verificarEmail(String username) {
        Optional<Usuario> usuarioOpt = usuarioRepository.findByUsername(username);
        if (usuarioOpt.isPresent()) {
            Usuario usuario = usuarioOpt.get();
            usuario.setEmailVerificado(true);
            return usuarioRepository.save(usuario);
        } else {
            throw new RuntimeException("Usuario no encontrado: " + username);
        }
    }

    // ✅ NUEVO MÉTODO: Obtener usuarios por múltiples roles
    public List<Usuario> buscarPorRoles(List<String> roles) {
        return usuarioRepository.findAll().stream()
                .filter(usuario -> roles.contains(usuario.getRol()))
                .toList();
    }

    // ✅ NUEVO MÉTODO: Buscar usuarios con email no verificado
    public List<Usuario> buscarUsuariosEmailNoVerificado() {
        return usuarioRepository.findAll().stream()
                .filter(usuario -> !usuario.getEmailVerificado())
                .toList();
    }

    // ✅ NUEVO MÉTODO: Obtener conteo de usuarios por estado de verificación
    public java.util.Map<String, Long> obtenerConteoPorVerificacion() {
        java.util.Map<String, Long> conteo = new java.util.HashMap<>();

        List<Usuario> todosUsuarios = usuarioRepository.findAll();
        long verificados = todosUsuarios.stream()
                .filter(Usuario::getEmailVerificado)
                .count();
        long noVerificados = todosUsuarios.size() - verificados;

        conteo.put("verificados", verificados);
        conteo.put("noVerificados", noVerificados);

        return conteo;
    }

    // ✅ NUEVO MÉTODO: Buscar usuarios con filtros avanzados
    public Page<Usuario> buscarUsuariosAvanzado(String username, String email, String rol, Boolean emailVerificado, Pageable pageable) {
        // Implementación básica - puedes expandir esto según tus necesidades
        if (username != null || email != null || rol != null) {
            return buscarUsuariosConFiltros(username, email, rol, pageable);
        } else {
            return usuarioRepository.findAll(pageable);
        }
    }

    // ✅ NUEVO MÉTODO: Obtener resumen de usuarios
    public java.util.Map<String, Object> obtenerResumenUsuarios() {
        java.util.Map<String, Object> resumen = new java.util.HashMap<>();

        // Estadísticas básicas
        resumen.put("totalUsuarios", usuarioRepository.count());
        resumen.put("totalAdmins", usuarioRepository.countByRol("ADMIN"));
        resumen.put("totalEmpleados", usuarioRepository.countByRol("EMPLEADO"));
        resumen.put("totalClientes", usuarioRepository.countByRol("CLIENTE"));

        // Usuarios recientes (últimos 5)
        List<Usuario> usuariosRecientes = obtenerUsuariosRecientes(5);
        resumen.put("usuariosRecientes", usuariosRecientes);

        // Conteo por verificación
        java.util.Map<String, Long> conteoVerificacion = obtenerConteoPorVerificacion();
        resumen.put("emailVerificados", conteoVerificacion.get("verificados"));
        resumen.put("emailNoVerificados", conteoVerificacion.get("noVerificados"));

        return resumen;
    }

    // ✅ NUEVO MÉTODO: Validar usuario antes de guardar
    private void validarUsuario(Usuario usuario) {
        if (usuario.getUsername() == null || usuario.getUsername().trim().isEmpty()) {
            throw new RuntimeException("El username es obligatorio");
        }

        if (usuario.getUsername().length() < 3) {
            throw new RuntimeException("El username debe tener al menos 3 caracteres");
        }

        if (usuario.getPassword() == null || usuario.getPassword().trim().isEmpty()) {
            throw new RuntimeException("La contraseña es obligatoria");
        }

        if (usuario.getPassword().length() < 6) {
            throw new RuntimeException("La contraseña debe tener al menos 6 caracteres");
        }

        if (usuario.getRol() == null || usuario.getRol().trim().isEmpty()) {
            throw new RuntimeException("El rol es obligatorio");
        }

        if (!usuario.getRol().equals("ADMIN") && !usuario.getRol().equals("EMPLEADO") && !usuario.getRol().equals("CLIENTE")) {
            throw new RuntimeException("Rol inválido. Solo se permiten: ADMIN, EMPLEADO, CLIENTE");
        }
    }

    // ✅ NUEVO MÉTODO: Crear usuario con validaciones mejoradas
    public Usuario crearUsuarioConValidacion(Usuario usuario) {
        // Validar usuario
        validarUsuario(usuario);

        // Verificar si el username ya existe
        if (existeUsuario(usuario.getUsername().trim())) {
            throw new RuntimeException("El usuario '" + usuario.getUsername() + "' ya existe");
        }

        // Verificar si el email ya existe (si se proporciona)
        if (usuario.getEmail() != null && !usuario.getEmail().trim().isEmpty() &&
                existeEmail(usuario.getEmail().trim())) {
            throw new RuntimeException("El email '" + usuario.getEmail() + "' ya está registrado");
        }

        // Configurar valores por defecto
        if (usuario.getEmailVerificado() == null) {
            usuario.setEmailVerificado(false);
        }

        // Encriptar contraseña
        usuario.setPassword(passwordEncoder.encode(usuario.getPassword()));

        // Guardar usuario
        return usuarioRepository.save(usuario);
    }
}