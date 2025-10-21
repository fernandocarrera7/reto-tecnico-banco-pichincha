package com.mibanco.experiencia.GlobalHandler;

import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class GlobalErrorHandler {

    @Bean
    @Order(-2)
    public ErrorWebExceptionHandler globalExceptionHandler() {
        return (ServerWebExchange exchange, Throwable ex) -> {
            // 📘 Determinar código de estado y código de error personalizado
            HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
            String code = "INTERNAL_ERROR";
            String message = "Ocurrió un error inesperado.";

            if (ex instanceof InvalidCredentialsException) {
                status = HttpStatus.UNAUTHORIZED;
                code = "INVALID_CREDENTIALS";
                message = ex.getMessage();
            }

            if (ex.getMessage() != null) {
                String msg = ex.getMessage().toLowerCase();

                if (msg.contains("token inválido")) {
                    status = HttpStatus.UNAUTHORIZED;
                    code = "AUTH_ERROR";
                    message = "Token inválido o expirado.";
                } else if (msg.contains("usuario no encontrado")) {
                    status = HttpStatus.NOT_FOUND;
                    code = "USER_NOT_FOUND";
                    message = "Usuario no encontrado o error al validar.";
                }
            }

            // 🧱 Crear estructura JSON uniforme
            Map<String, Object> body = new HashMap<>();
            body.put("timestamp", LocalDateTime.now().toString());
            body.put("code", code);
            body.put("status", status.value());
            body.put("message", message);
            body.put("path", exchange.getRequest().getPath().value());

            // ✉️ Serializar a JSON simple
            String json = toJson(body);

            // 🧩 Configurar respuesta HTTP
            exchange.getResponse().setStatusCode(status);
            exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);

            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            return exchange.getResponse()
                    .writeWith(Mono.just(exchange.getResponse()
                            .bufferFactory().wrap(bytes)));
        };
    }

    // 🔧 Conversión simple a JSON (sin usar ObjectMapper para mantenerlo liviano)
    private String toJson(Map<String, Object> map) {
        StringBuilder sb = new StringBuilder("{");
        map.forEach((k, v) -> {
            sb.append("\"").append(k).append("\":\"").append(String.valueOf(v)).append("\",");
        });
        if (sb.charAt(sb.length() - 1) == ',') sb.deleteCharAt(sb.length() - 1);
        sb.append("}");
        return sb.toString();
    }
}
