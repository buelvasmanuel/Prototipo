package com.App.Lfarma.service;

import com.App.Lfarma.entity.Producto;
import com.App.Lfarma.entity.Cliente;
import com.App.Lfarma.repository.ProductoRepository;
import com.App.Lfarma.repository.ClienteRepository;
import com.App.Lfarma.repository.FacturaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class ChatbotService {

    private static final Logger log = LoggerFactory.getLogger(ChatbotService.class);

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private FacturaRepository facturaRepository;

    @Value("${grok.api.key:}")
    private String grokApiKey;

    private final RestTemplate restTemplate = new RestTemplate();
    private final String GROK_URL = "https://api.x.ai/v1/chat/completions";

    public String responder(String mensajeUsuario, String username) {
        log.info("📝 Procesando mensaje: '{}' de usuario: {}", mensajeUsuario, username);

        // ✅ PRIMERO: Intentar responder con datos reales de la BD
        String respuestaBD = responderConDatosReales(mensajeUsuario, username);
        if (respuestaBD != null) {
            log.info("✅ Respondiendo con datos reales de la BD");
            return respuestaBD;
        }

        // ✅ SEGUNDO: Si no es consulta de BD, usar Grok AI
        if (grokApiKey != null && !grokApiKey.isEmpty() && !grokApiKey.equals("tu-api-key-aqui")) {
            log.info("🤖 Usando Grok AI para responder");
            String respuestaGrok = responderConGrok(mensajeUsuario, username);
            if (respuestaGrok != null) {
                return respuestaGrok;
            }
        }

        // ✅ TERCERO: Fallback a simulación
        log.info("⚠️ Usando modo simulación");
        return generarRespuestaSimulada(mensajeUsuario, username);
    }

    /**
     * Intenta responder con datos reales de la base de datos
     */
    private String responderConDatosReales(String mensaje, String username) {
        String mensajeLower = mensaje.toLowerCase().trim();
        log.debug("🔍 Analizando consulta: '{}'", mensajeLower);

        try {
            // ========== CONSULTAS DE PRODUCTOS ==========
            if (mensajeLower.contains("cuantos productos") ||
                    mensajeLower.contains("cuántos productos") ||
                    mensajeLower.contains("total productos") ||
                    mensajeLower.contains("número de productos") ||
                    mensajeLower.contains("cantidad de productos")) {

                long total = productoRepository.count();
                log.info("📦 Total de productos en BD: {}", total);
                return "📦 Actualmente tienes **" + total + " productos** registrados en el inventario de FARMASIS.";
            }

            if (mensajeLower.contains("productos con stock bajo") ||
                    mensajeLower.contains("stock bajo") ||
                    mensajeLower.contains("poco stock")) {

                List<Producto> todos = productoRepository.findAll();
                List<Producto> stockBajo = todos.stream()
                        .filter(p -> p.getCantidad() < 10)
                        .limit(10)
                        .collect(Collectors.toList());

                if (stockBajo.isEmpty()) {
                    return "✅ ¡Buenas noticias! No hay productos con stock bajo (menos de 10 unidades).";
                }

                StringBuilder sb = new StringBuilder("⚠️ **Productos con stock bajo:**\n\n");
                for (Producto p : stockBajo) {
                    sb.append("• ").append(p.getNombre())
                            .append(" - Stock: ").append(p.getCantidad())
                            .append(" unidades\n");
                }
                return sb.toString();
            }

            // ========== CONSULTAS DE CLIENTES ==========
            if (mensajeLower.contains("cuantos clientes") ||
                    mensajeLower.contains("cuántos clientes") ||
                    mensajeLower.contains("total clientes") ||
                    mensajeLower.contains("número de clientes")) {

                long total = clienteRepository.count();
                log.info("👥 Total de clientes en BD: {}", total);
                return "👥 Actualmente tienes **" + total + " clientes** registrados en FARMASIS.";
            }

            // ========== CONSULTAS DE FACTURAS ==========
            if (mensajeLower.contains("cuantas facturas") ||
                    mensajeLower.contains("cuántas facturas") ||
                    mensajeLower.contains("total facturas") ||
                    mensajeLower.contains("cuantas ventas")) {

                long total = facturaRepository.count();
                log.info("🧾 Total de facturas en BD: {}", total);
                return "🧾 Se han emitido **" + total + " facturas/ventas** en total.";
            }

            // ========== RESUMEN GENERAL ==========
            if (mensajeLower.contains("resumen") ||
                    mensajeLower.contains("estadísticas") ||
                    mensajeLower.contains("estado general") ||
                    mensajeLower.contains("dashboard") ||
                    mensajeLower.contains("cómo vamos") ||
                    mensajeLower.contains("como vamos")) {

                long totalProductos = productoRepository.count();
                long totalClientes = clienteRepository.count();
                long totalFacturas = facturaRepository.count();

                List<Producto> todos = productoRepository.findAll();
                long stockBajo = todos.stream().filter(p -> p.getCantidad() < 10).count();
                double valorInventario = todos.stream().mapToDouble(p -> p.getPrecio() * p.getCantidad()).sum();

                return "📊 **RESUMEN GENERAL DE FARMASIS**\n\n" +
                        "📦 Productos: " + totalProductos + "\n" +
                        "👥 Clientes: " + totalClientes + "\n" +
                        "🧾 Facturas: " + totalFacturas + "\n" +
                        "⚠️ Stock bajo: " + stockBajo + "\n" +
                        "💰 Valor inventario: $" + String.format("%,.0f", valorInventario);
            }
        } catch (Exception e) {
            log.error("❌ Error conectando a la base de datos desde el chatbot", e);
            return "⚠️ **Error de conexión**: Lo siento, no pude comunicarme con la base de datos ahora mismo. Por favor, verifica que tanto MySQL como MongoDB estén ejecutándose en tu máquina.";
        }

        // Si no coincide, retornar null para usar Grok o simulación
        return null;
    }

    /**
     * Usa Grok AI para respuestas más complejas
     */
    private String responderConGrok(String mensajeUsuario, String username) {
        try {
            long totalProductos = productoRepository.count();
            long totalClientes = clienteRepository.count();

            String systemPrompt = """
                    Eres el asistente virtual de FARMASIS.
                    CONTEXTO ACTUAL: %d productos, %d clientes registrados.
                    Responde en español, de forma clara y amable.
                    Usuario: %s
                    """.formatted(totalProductos, totalClientes, username);

            Map<String, Object> body = new HashMap<>();
            body.put("model", "grok-2");
            body.put("messages", List.of(
                    Map.of("role", "system", "content", systemPrompt),
                    Map.of("role", "user", "content", mensajeUsuario)));
            body.put("temperature", 0.7);
            body.put("max_tokens", 500);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(grokApiKey);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<Map> response = restTemplate.exchange(GROK_URL, HttpMethod.POST, entity, Map.class);

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> choices = (List<Map<String, Object>>) response.getBody().get("choices");
            Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");

            return (String) message.get("content");

        } catch (Exception e) {
            log.error("❌ Error con Grok: {}", e.getMessage());
            return null;
        }
    }

    private String generarRespuestaSimulada(String mensaje, String username) {
        String mensajeLower = mensaje.toLowerCase();

        if (mensajeLower.contains("hola") || mensajeLower.contains("buenos")) {
            return "¡Hola " + username + "! 👋 Soy el asistente de FARMASIS. ¿En qué puedo ayudarte?";
        } else if (mensajeLower.contains("gracias")) {
            return "¡De nada " + username + "! 😊 Estoy aquí para ayudarte.";
        } else {
            return "🤔 Puedo ayudarte con: productos, stock, clientes, facturas y estadísticas. ¿Qué te gustaría saber?";
        }
    }
}