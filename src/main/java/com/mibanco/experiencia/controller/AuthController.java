package com.mibanco.experiencia.controller;

import com.mibanco.experiencia.GlobalHandler.InvalidCredentialsException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.Date;
import java.util.Map;
import javax.crypto.SecretKey;

@RestController
@RequestMapping("/auth")
public class AuthController {
    @Value("${jwt.secret}")
    private String secret;
    @Value("${jwt.expiration-ms}")
    private long expirationMs;

    @PostMapping("/login")
    @ResponseStatus(HttpStatus.OK)
    public Mono<Map<String, String>> login(@RequestBody Map<String, String> body) {
        String u = body.get("username");
        String p = body.get("password");
        if ("admin".equals(u) && "password123".equals(p)) {
            SecretKey key = Keys.hmacShaKeyFor(secret.getBytes());
            String jws = Jwts.builder()
                    .setSubject(u)
                    .setIssuedAt(new Date())
                    .setExpiration(new Date(System.currentTimeMillis() + expirationMs))
                    .signWith(key, SignatureAlgorithm.HS256)
                    .compact();
            return Mono.just(Map.of("token", jws));
        } else {
            return Mono.error(new InvalidCredentialsException("Credenciales inválidas"));

        }
    }
}
