package com.App.Lfarma.DTO;

public class RegistroDTO {
    private String username; // puede ser email o nombre de usuario
    private String password;
    private String nombre;
    private String email;
    private String telefono;
    // ✅ ELIMINADO: private String role;

    // Constructor por defecto
    public RegistroDTO() {
        // Sin inicialización de role
    }

    // Constructor con parámetros principales
    public RegistroDTO(String username, String password, String nombre, String email) {
        this.username = username;
        this.password = password;
        this.nombre = nombre;
        this.email = email;
        // ✅ NO se incluye role
    }

    // getters y setters
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    // ✅ ELIMINADOS: getter y setter para role
    // NO HAY getRole() NI setRole()
}