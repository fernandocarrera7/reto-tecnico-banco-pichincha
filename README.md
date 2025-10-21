# Arquitectura del microservicio `mibanco-experiencia`

## Resumen
`mibanco-experiencia` es un microservicio reactivo (Spring WebFlux) que expone endpoints para:
- Autenticar usuarios (`/auth/login`) y emitir JWT.
- Procesar solicitudes de conversión de moneda (`/api/v1/tipo-cambio`) validando usuario en un servicio externo (GoRest) y registrando la operación en el microservicio `mibanco-soporte`.

Stack principal:
- Java 17, Maven
- Spring Boot 3.2.2 (WebFlux, Security, R2DBC en el otro MS)
- Reactor (reactive streams)
- WebClient (consumo HTTP reactivo)
- JWT (jjwt) para autenticación
- Pruebas: JUnit 5 + Mockito, WebTestClient
- Formato de configuración: `application.yml`

---

## Diagrama lógico (texto)
```
[Client (Postman / Front)] 
     |
     | HTTP (JSON) + Authorization: Bearer <token>
     v
[mibanco-experiencia (WebFlux)]
  - AuthController (/auth/login)
  - ExchangeController (/api/v1/tipo-cambio)
  - ExchangeService (orquestador)
  - SecurityConfig (JWT filter)
  - GlobalErrorHandler (errores centralizados)
     |
     +-> (HTTP) GoRest API (https://gorest.co.in/public/v2/users/{id})    // validar usuario
     |
     +-> (HTTP) mibanco-soporte (mibanco-soporte URL)                    // persistir registro
```

---

## Componentes y responsabilidades

### 1. AuthController
- Endpoint: `POST /auth/login`
- Valida credenciales (actualmente usuario `admin` / contraseña `password123` hardcodeada).
- Genera JWT con `jjwt` (`jwt.secret` y `jwt.expiration-ms` desde properties).
- Responde con `{ "token": "<jwt>" }` o error en caso de credenciales inválidas.

**Mejora recomendada**: mover lógica de validación a un `AuthService`. Nunca dejar credenciales hardcodeadas en producción.

---

### 2. SecurityConfig (filtro JWT)
- Extrae token de `Authorization` header.
- Valida firma/fecha (expiración).
- En caso de token inválido/expirado actualmente se lanza `RuntimeException("Token inválido o expirado")` — esto produce un `500`.
- **Recomendación**: devolver 401 con body claro. Implementar `ServerAuthenticationEntryPoint` o usar `onErrorResume` en el filtro para devolver `Mono<Void>` con `ServerHttpResponse` con JSON `{code, message, timestamp, path, status}`.

---

### 3. ExchangeController
- Endpoint: `POST /api/v1/tipo-cambio`
- Recibe `ExchangeRequest` (userId, monto, monedaOrigen, monedaDestino).
- Llama a `ExchangeService.process(req)` y devuelve `ExchangeResponse`.

---

### 4. ExchangeService
- Orquesta el flujo:
  1. `webClient` hacia GoRest: `GET /users/{id}` para validar usuario y obtener nombre.
  2. Calcula tasa con `pickRate`.
  3. Crea `ExchangeResponse`.
  4. Construye payload y `soporteClient.post()` hacia `mibanco-soporte` para persistir.
  5. Devuelve `Mono<ExchangeResponse>`.
- Maneja errores: `onErrorMap` para convertir errores a `RuntimeException("Usuario no encontrado...")`.

**Observaciones**:
- `webClient` está inicializado con baseUrl de GoRest y `soporteClient` con la URL configurada `mibanco.soporte-url`.
- Se asume que `mibanco-soporte` expone `POST /api/v1/tipo-cambio` y responde con un body JSON.

---

### 5. DTOs
- `ExchangeRequest` — datos de entrada (userId, monto, monedas).
- `ExchangeResponse` — datos de salida (nombreUsuario, montoInicial, tipoCambio, montoFinal, fechaProceso).

---

### 6. GlobalErrorHandler
- Centraliza errores y construye respuestas JSON legibles.
- Devolver HTTP 4xx/5xx según el tipo de excepción.
- Formato sugerido:
```json
{
  "timestamp": "2025-10-21T14:52:23.292230",
  "path": "/api/v1/tipo-cambio",
  "status": "401",
  "code": "UNAUTHORIZED",
  "message": "Token inválido o expirado",
  "requestId": "uuid"
}
```

---

## Endpoints públicos

- `POST /auth/login`  
  Body: `{"username":"admin","password":"password123"}`  
  Respuesta 200: `{"token": "<jwt>"}`  
  Respuesta 401: `{... mensaje de credenciales inválidas ...}`

- `POST /api/v1/tipo-cambio` (protegido — requiere Bearer token)  
  Body:  
  ```json
  {
    "userId": 8196638,
    "monto": 100,
    "monedaOrigen": "USD",
    "monedaDestino": "PEN"
  }
  ```
  Respuesta 200: `ExchangeResponse`  
  Errores: 401 (token inválido), 400 (payload inválido), 500 (errores internos)

---

## Configuración (application.yml)
```yaml
server:
  port: 8083

mibanco:
  soporte-url: http://localhost:8082

jwt:
  secret: <tu-secret-aqui>
  expiration-ms: 3600000
```

---

## Flujo de una petición `POST /api/v1/tipo-cambio`

1. Cliente llama `POST /api/v1/tipo-cambio` con `Authorization: Bearer <jwt>`.
2. `SecurityConfig` valida token; rechaza si inválido.
3. `ExchangeController` delega en `ExchangeService.process()`.
4. `ExchangeService` llama GoRest para validar `userId`.
5. Calcula `tipoCambio` y `montoFinal`.
6. Envía POST a `mibanco-soporte`.
7. Devuelve `ExchangeResponse`.

---

## Pruebas
### Unit tests recomendados
- `ExchangeServiceTest`
- `ExchangeControllerTest`


### Cobertura objetivo
- Unit: >= 80%

---

## Ejemplo de error sugerido
```json
{
  "timestamp": "2025-10-21T14:52:23.292230",
  "path": "/api/v1/tipo-cambio",
  "status": 401,
  "error": "UNAUTHORIZED",
  "message": "Token inválido o expirado",
  "requestId": "8104c3b6-7"
}
```
