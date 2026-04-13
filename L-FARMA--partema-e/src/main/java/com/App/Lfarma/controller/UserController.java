package com.App.Lfarma.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.App.Lfarma.entity.Usuario;
import com.App.Lfarma.service.UsuarioService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Validated
@Controller
@RequestMapping("/admin/usuarios")
@CrossOrigin(origins = "*")
public class UserController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    @Autowired
    private UsuarioService usuarioService;

    // ✅ MÉTODO PARA VERIFICAR SI EL USUARIO ACTUAL ES ADMIN
    private boolean esAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(grantedAuthority -> grantedAuthority.getAuthority().equals("ROLE_ADMIN"));
    }

    // ✅ PASAR EL ATRIBUTO A TODAS LAS VISTAS
    @ModelAttribute("esAdmin")
    public boolean esAdminAttribute() {
        return esAdmin();
    }

    // ✅ OBTENER USUARIO ACTUAL
    private String getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getName() : "SISTEMA";
    }

    // ✅ MÉTODO PRINCIPAL CORREGIDO: vistaGestionUsuarios
    @GetMapping
    public String vistaGestionUsuarios(
            @RequestParam(defaultValue = "0") @PositiveOrZero int page,
            @RequestParam(defaultValue = "15") @Positive int size,
            @RequestParam(required = false) String search,
            HttpServletRequest request,
            Model model) {

        String user = getCurrentUser();
        log.info("👤 Usuario {} accediendo a gestión de usuarios - Página: {}, Tamaño: {}, Búsqueda: {}",
                user, page, size, search);

        // ✅ VERIFICAR PERMISOS DE ADMIN
        if (!esAdmin()) {
            log.warn("🚫 Usuario {} sin permisos de admin intentó acceder a gestión de usuarios", user);
            return "redirect:/dashboard_admin";
        }

        try {
            // ✅ CORREGIDO: Validar parámetros de paginación
            if (size <= 0) size = 15;
            if (size > 100) size = 100;

            Pageable pageable = PageRequest.of(page, size);
            Page<Usuario> usuariosPage;

            if (search != null && !search.trim().isEmpty()) {
                String terminoBusqueda = search.trim();
                log.info("🔍 Buscando usuarios con término: {}", terminoBusqueda);
                usuariosPage = usuarioService.buscarUsuarios(terminoBusqueda, pageable);
                model.addAttribute("search", terminoBusqueda);
            } else {
                log.info("📋 Listando todos los usuarios paginados");
                usuariosPage = usuarioService.listarUsuariosPaginados(pageable);
            }

            // ✅ NUEVO: Obtener estadísticas reales
            Map<String, Object> estadisticas = usuarioService.obtenerEstadisticasUsuarios();

            // ✅ CORREGIDO: Agregar todos los atributos necesarios para el template
            model.addAttribute("usuarios", usuariosPage.getContent());
            model.addAttribute("currentPage", page);
            model.addAttribute("totalPages", usuariosPage.getTotalPages());
            model.addAttribute("totalItems", usuariosPage.getTotalElements());
            model.addAttribute("pageSize", size);
            model.addAttribute("esAdmin", true);
            model.addAttribute("username", user);
            model.addAttribute("rolesDisponibles", List.of("ADMIN", "EMPLEADO", "CLIENTE"));

            // ✅ NUEVO: Atributo para el menu activo en el sidebar
            model.addAttribute("activePage", "gestion-usuarios");

            // ✅ NUEVO: Agregar estadísticas al modelo
            model.addAttribute("totalUsuarios", estadisticas.get("totalUsuarios"));
            model.addAttribute("totalAdmins", estadisticas.get("totalAdmins"));
            model.addAttribute("totalEmpleados", estadisticas.get("totalEmpleados"));
            model.addAttribute("totalClientes", estadisticas.get("totalClientes"));

            // ✅ NUEVO: Agregar información de la request para debugging
            model.addAttribute("requestURI", request.getRequestURI());
            model.addAttribute("contextPath", request.getContextPath());

            log.info("✅ Administrador {} cargó gestión de usuarios exitosamente - {} usuarios encontrados",
                    user, usuariosPage.getTotalElements());

        } catch (Exception e) {
            log.error("❌ Error al cargar gestión de usuarios para admin {}: {}", user, e.getMessage(), e);
            model.addAttribute("error", "Error al cargar la gestión de usuarios: " + e.getMessage());

            // ✅ CORREGIDO: En caso de error, establecer valores por defecto
            model.addAttribute("usuarios", List.of());
            model.addAttribute("currentPage", 0);
            model.addAttribute("totalPages", 0);
            model.addAttribute("totalItems", 0);
            model.addAttribute("pageSize", size);
            model.addAttribute("rolesDisponibles", List.of("ADMIN", "EMPLEADO", "CLIENTE"));
            model.addAttribute("activePage", "gestion-usuarios");

            // ✅ Estadísticas por defecto en caso de error
            model.addAttribute("totalUsuarios", 0);
            model.addAttribute("totalAdmins", 0);
            model.addAttribute("totalEmpleados", 0);
            model.addAttribute("totalClientes", 0);
        }

        return "usuarios";
    }

    // ✅ MÉTODO PARA MOSTRAR FORMULARIO DE NUEVO USUARIO (MODAL)
    @GetMapping("/nuevo")
    public String mostrarFormularioNuevoUsuario(Model model) {
        String user = getCurrentUser();
        log.info("👤 Usuario {} accediendo a formulario nuevo usuario", user);

        if (!esAdmin()) {
            log.warn("🚫 Usuario {} sin permisos intentó acceder a formulario nuevo usuario", user);
            return "redirect:/admin/usuarios";
        }

        // ✅ Agregar usuario vacío para el formulario
        model.addAttribute("usuario", new Usuario());
        model.addAttribute("rolesDisponibles", List.of("ADMIN", "EMPLEADO")); // Solo admin y empleado
        model.addAttribute("activePage", "gestion-usuarios");

        return "usuarios :: #agregarUsuarioModal"; // Retorna solo el modal
    }

    // ✅ CREAR NUEVO USUARIO (SOLO ADMIN Y EMPLEADO)
    @PostMapping("/crear")
    public String crearUsuario(
            @RequestParam String username,
            @RequestParam String password,
            @RequestParam String role,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String telefono,
            RedirectAttributes redirectAttributes) {

        String user = getCurrentUser();
        log.info("👤 Usuario {} creando nuevo usuario: {}", user, username);

        // ✅ VERIFICAR PERMISOS DE ADMIN
        if (!esAdmin()) {
            log.warn("🚫 Usuario {} sin permisos intentó crear usuario: {}", user, username);
            redirectAttributes.addFlashAttribute("error", "No tienes permisos para crear usuarios");
            return "redirect:/admin/usuarios";
        }

        try {
            // ✅ VALIDACIONES BÁSICAS
            if (username == null || username.trim().isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "El username es obligatorio");
                return "redirect:/admin/usuarios";
            }

            if (password == null || password.trim().isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "La contraseña es obligatoria");
                return "redirect:/admin/usuarios";
            }

            // ✅ SOLO PERMITIR ADMIN Y EMPLEADO
            if (role == null || (!role.equals("ADMIN") && !role.equals("EMPLEADO"))) {
                redirectAttributes.addFlashAttribute("error", "Rol inválido. Solo ADMIN o EMPLEADO");
                return "redirect:/admin/usuarios";
            }

            String usernameLimpio = username.trim();
            String roleLimpio = role.trim();

            // ✅ VERIFICAR SI EL USUARIO YA EXISTE
            if (usuarioService.existeUsuario(usernameLimpio)) {
                redirectAttributes.addFlashAttribute("error", "El usuario '" + usernameLimpio + "' ya existe");
                return "redirect:/admin/usuarios";
            }

            // ✅ CREAR NUEVO USUARIO
            Usuario nuevoUsuario = new Usuario();
            nuevoUsuario.setUsername(usernameLimpio);
            nuevoUsuario.setPassword(password); // Se encriptará en el servicio
            nuevoUsuario.setRol(roleLimpio);
            nuevoUsuario.setEmail(email != null ? email.trim() : null);
            nuevoUsuario.setTelefono(telefono != null ? telefono.trim() : null);
            nuevoUsuario.setEmailVerificado(false); // Por defecto no verificado

            Usuario usuarioGuardado = usuarioService.registrar(nuevoUsuario);

            redirectAttributes.addFlashAttribute("success",
                    "Usuario '" + usuarioGuardado.getUsername() + "' (" + usuarioGuardado.getRol() + ") creado exitosamente");

            log.info("✅ Usuario {} creó usuario {} exitosamente", user, usernameLimpio);

        } catch (Exception e) {
            log.error("❌ Error al crear usuario {} para admin {}: {}", username, user, e.getMessage(), e);
            redirectAttributes.addFlashAttribute("error", "Error al crear usuario: " + e.getMessage());
        }

        return "redirect:/admin/usuarios";
    }

    // ✅ ELIMINAR USUARIO (SOLO ADMIN, NO PUEDE ELIMINARSE A SÍ MISMO)
    @PostMapping("/eliminar")
    public String eliminarUsuario(
            @RequestParam String username,
            RedirectAttributes redirectAttributes) {

        String currentUser = getCurrentUser();
        log.info("👤 Usuario {} eliminando usuario: {}", currentUser, username);

        // ✅ VERIFICAR PERMISOS DE ADMIN
        if (!esAdmin()) {
            log.warn("🚫 Usuario {} sin permisos intentó eliminar usuario: {}", currentUser, username);
            redirectAttributes.addFlashAttribute("error", "No tienes permisos para eliminar usuarios");
            return "redirect:/admin/usuarios";
        }

        try {
            // ✅ VALIDACIONES BÁSICAS
            if (username == null || username.trim().isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "Username inválido");
                return "redirect:/admin/usuarios";
            }

            String usernameLimpio = username.trim();

            // ✅ VERIFICAR QUE NO SE ESTÉ ELIMINANDO A SÍ MISMO
            if (usernameLimpio.equals(currentUser)) {
                redirectAttributes.addFlashAttribute("error", "No puedes eliminarte a ti mismo");
                return "redirect:/admin/usuarios";
            }

            // ✅ BUSCAR EL USUARIO A ELIMINAR
            Optional<Usuario> usuarioOpt = usuarioService.findByUsername(usernameLimpio);

            if (usuarioOpt.isPresent()) {
                Usuario usuario = usuarioOpt.get();

                // ✅ ELIMINAR USUARIO
                usuarioService.eliminarUsuarioPorUsername(usernameLimpio);

                redirectAttributes.addFlashAttribute("success",
                        "Usuario '" + usuario.getUsername() + "' eliminado exitosamente");

                log.info("✅ Usuario {} eliminó usuario {} exitosamente", currentUser, usernameLimpio);
            } else {
                log.warn("⚠️ Usuario {} intentó eliminar usuario no encontrado: {}", currentUser, usernameLimpio);
                redirectAttributes.addFlashAttribute("error", "Usuario no encontrado");
            }

        } catch (Exception e) {
            log.error("❌ Error al eliminar usuario {} para admin {}: {}", username, currentUser, e.getMessage(), e);
            redirectAttributes.addFlashAttribute("error", "Error al eliminar usuario: " + e.getMessage());
        }

        return "redirect:/admin/usuarios";
    }

    // ✅ ACTUALIZAR ROL DE USUARIO
    @PostMapping("/actualizar-rol")
    public String actualizarRolUsuario(
            @RequestParam String username,
            @RequestParam String nuevoRol,
            RedirectAttributes redirectAttributes) {

        String currentUser = getCurrentUser();
        log.info("👤 Usuario {} actualizando rol de usuario: {} -> {}", currentUser, username, nuevoRol);

        // ✅ VERIFICAR PERMISOS DE ADMIN
        if (!esAdmin()) {
            log.warn("🚫 Usuario {} sin permisos intentó actualizar rol de usuario: {}", currentUser, username);
            redirectAttributes.addFlashAttribute("error", "No tienes permisos para actualizar roles");
            return "redirect:/admin/usuarios";
        }

        try {
            // ✅ VALIDACIONES BÁSICAS
            if (username == null || username.trim().isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "Username inválido");
                return "redirect:/admin/usuarios";
            }

            if (nuevoRol == null || (!nuevoRol.equals("ADMIN") && !nuevoRol.equals("EMPLEADO") && !nuevoRol.equals("CLIENTE"))) {
                redirectAttributes.addFlashAttribute("error", "Rol inválido. Solo ADMIN, EMPLEADO o CLIENTE");
                return "redirect:/admin/usuarios";
            }

            String usernameLimpio = username.trim();
            String nuevoRolLimpio = nuevoRol.trim();

            // ✅ VERIFICAR QUE NO SE ESTÉ ACTUALIZANDO A SÍ MISMO
            if (usernameLimpio.equals(currentUser)) {
                redirectAttributes.addFlashAttribute("error", "No puedes cambiar tu propio rol");
                return "redirect:/admin/usuarios";
            }

            // ✅ BUSCAR EL USUARIO
            Optional<Usuario> usuarioOpt = usuarioService.findByUsername(usernameLimpio);

            if (usuarioOpt.isPresent()) {
                Usuario usuario = usuarioOpt.get();
                String rolAnterior = usuario.getRol();

                // ✅ ACTUALIZAR ROL
                usuarioService.actualizarRol(usernameLimpio, nuevoRolLimpio);

                redirectAttributes.addFlashAttribute("success",
                        "Rol de usuario '" + usuario.getUsername() + "' actualizado de " +
                                rolAnterior + " a " + nuevoRolLimpio + " exitosamente");

                log.info("✅ Usuario {} actualizó rol de usuario {} de {} a {}",
                        currentUser, usernameLimpio, rolAnterior, nuevoRolLimpio);
            } else {
                log.warn("⚠️ Usuario {} intentó actualizar rol de usuario no encontrado: {}", currentUser, usernameLimpio);
                redirectAttributes.addFlashAttribute("error", "Usuario no encontrado");
            }

        } catch (Exception e) {
            log.error("❌ Error al actualizar rol de usuario {} para admin {}: {}", username, currentUser, e.getMessage(), e);
            redirectAttributes.addFlashAttribute("error", "Error al actualizar rol: " + e.getMessage());
        }

        return "redirect:/admin/usuarios";
    }

    // ✅ MÉTODO AUXILIAR: Buscar usuarios
    private Page<Usuario> buscarUsuarios(String termino, Pageable pageable) {
        return usuarioService.buscarUsuarios(termino, pageable);
    }

    // ✅ MÉTODO AUXILIAR: Listar usuarios paginados
    private Page<Usuario> listarUsuariosPaginados(Pageable pageable) {
        return usuarioService.listarUsuariosPaginados(pageable);
    }

    // ✅ API PARA LISTAR USUARIOS (JSON)
    @GetMapping("/api")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> listarUsuariosApi(
            @RequestParam(defaultValue = "0") @PositiveOrZero int page,
            @RequestParam(defaultValue = "20") @Positive int size,
            @RequestParam(required = false) String search) {

        String user = getCurrentUser();
        log.info("👤 Usuario {} solicitando listado de usuarios API", user);

        // ✅ VERIFICAR PERMISOS DE ADMIN
        if (!esAdmin()) {
            log.warn("🚫 Usuario {} sin permisos intentó acceder a API de usuarios", user);
            return buildErrorResponse("No tienes permisos para acceder a esta información", HttpStatus.FORBIDDEN);
        }

        try {
            // Validar parámetros
            if (size <= 0) size = 20;
            if (size > 100) size = 100;

            Pageable pageable = PageRequest.of(page, size);
            Page<Usuario> usuariosPage;

            if (search != null && !search.trim().isEmpty()) {
                usuariosPage = usuarioService.buscarUsuarios(search.trim(), pageable);
            } else {
                usuariosPage = usuarioService.listarUsuariosPaginados(pageable);
            }

            Map<String, Object> response = buildSuccessResponse("Usuarios obtenidos exitosamente");
            response.put("data", Map.of(
                    "usuarios", usuariosPage.getContent(),
                    "currentPage", page,
                    "totalPages", usuariosPage.getTotalPages(),
                    "totalItems", usuariosPage.getTotalElements(),
                    "pageSize", size,
                    "search", search != null ? search : ""
            ));

            log.info("✅ Usuario {} obtuvo {} usuarios exitosamente", user, usuariosPage.getNumberOfElements());
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error en /admin/usuarios/api para usuario {}: {}", user, e.getMessage(), e);
            return buildErrorResponse("Error al cargar usuarios: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ✅ API PARA BUSCAR USUARIO POR USERNAME
    @GetMapping("/api/{username}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> obtenerUsuarioPorUsernameApi(@PathVariable String username) {
        String user = getCurrentUser();
        log.info("👤 Usuario {} solicitando usuario por username: {}", user, username);

        // ✅ VERIFICAR PERMISOS DE ADMIN
        if (!esAdmin()) {
            log.warn("🚫 Usuario {} sin permisos intentó buscar usuario: {}", user, username);
            return buildErrorResponse("No tienes permisos para acceder a esta información", HttpStatus.FORBIDDEN);
        }

        try {
            if (username == null || username.trim().isEmpty()) {
                return buildErrorResponse("Username inválido", HttpStatus.BAD_REQUEST);
            }

            String usernameLimpio = username.trim();
            Optional<Usuario> usuario = usuarioService.findByUsername(usernameLimpio);

            if (usuario.isPresent()) {
                Map<String, Object> response = buildSuccessResponse("Usuario obtenido exitosamente");
                response.put("data", Map.of("usuario", usuario.get()));

                log.info("✅ Usuario {} obtuvo usuario {} exitosamente", user, usernameLimpio);
                return ResponseEntity.ok(response);
            } else {
                log.warn("⚠️ Usuario {} solicitó usuario no encontrado: {}", user, usernameLimpio);
                return buildErrorResponse("Usuario no encontrado con username: " + usernameLimpio, HttpStatus.NOT_FOUND);
            }
        } catch (Exception e) {
            log.error("❌ Error en /admin/usuarios/api/{} para usuario {}: {}", username, user, e.getMessage(), e);
            return buildErrorResponse(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ✅ API PARA ESTADÍSTICAS DE USUARIOS
    @GetMapping("/api/estadisticas")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> obtenerEstadisticasUsuarios() {
        String user = getCurrentUser();
        log.info("👤 Usuario {} solicitando estadísticas de usuarios", user);

        // ✅ VERIFICAR PERMISOS DE ADMIN
        if (!esAdmin()) {
            log.warn("🚫 Usuario {} sin permisos intentó acceder a estadísticas", user);
            return buildErrorResponse("No tienes permisos para acceder a esta información", HttpStatus.FORBIDDEN);
        }

        try {
            Map<String, Object> estadisticas = usuarioService.obtenerEstadisticasUsuarios();

            Map<String, Object> response = buildSuccessResponse("Estadísticas obtenidas exitosamente");
            response.put("data", Map.of("estadisticas", estadisticas));

            log.info("✅ Usuario {} obtuvo estadísticas de usuarios exitosamente", user);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error en /admin/usuarios/api/estadisticas para usuario {}: {}", user, e.getMessage(), e);
            return buildErrorResponse("Error al obtener estadísticas: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ✅ MÉTODOS AUXILIARES PARA RESPUESTAS ESTANDARIZADAS
    private Map<String, Object> buildSuccessResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", message);
        response.put("timestamp", LocalDateTime.now());
        return response;
    }

    private ResponseEntity<Map<String, Object>> buildErrorResponse(String error, HttpStatus status) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", error);
        response.put("timestamp", LocalDateTime.now());
        return ResponseEntity.status(status).body(response);
    }
}