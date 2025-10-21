package com.mibanco.experiencia.service;

import com.mibanco.experiencia.dto.ExchangeRequest;
import com.mibanco.experiencia.dto.ExchangeResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import java.time.LocalDateTime;
import java.util.Map;

@Service
public class ExchangeService {
    private final WebClient webClient;
    private final WebClient soporteClient;
    private final double USD_PEN = 3.75;
    private final double PEN_USD = 0.27;

    public ExchangeService(WebClient.Builder wb, @Value("${mibanco.soporte-url}") String soporteUrl) {
        this.webClient = wb.baseUrl("https://gorest.co.in/public/v2").build();
        this.soporteClient = wb.baseUrl(soporteUrl).build();
    }

    public Mono<ExchangeResponse> process(ExchangeRequest req) {
        // ✅ Validar usuario en GoRest
        return webClient.get()
                .uri("/users/{id}", req.getUserId())
                .retrieve()
                .bodyToMono(Map.class)
                .flatMap(u -> {
                    String name = (String) u.getOrDefault("name", "usuario-no-nombrado");
                    double rate = pickRate(req.getMonedaOrigen(), req.getMonedaDestino());
                    double finalAmount = req.getMonto() * rate;

                    ExchangeResponse r = new ExchangeResponse();
                    r.setNombreUsuario(name);
                    r.setMontoInicial(req.getMonto());
                    r.setTipoCambio(rate);
                    r.setMontoFinal(finalAmount);
                    r.setFechaProceso(LocalDateTime.now());

                    // ✅ Enviar a soporte para registrar
                    Map<String, Object> payload = Map.of(
                            "userId", req.getUserId(),
                            "userName", name,
                            "montoInicial", req.getMonto(),
                            "montoFinal", finalAmount,
                            "tipoCambio", rate,
                            "monedaOrigen", req.getMonedaOrigen(),
                            "monedaDestino", req.getMonedaDestino(),
                            "fechaProceso", r.getFechaProceso().toString()
                    );

                    return soporteClient.post()
                            .bodyValue(payload)
                            .retrieve()
                            .bodyToMono(Map.class)
                            .map(saved -> r);
                })
                .onErrorMap(ex -> new RuntimeException("Usuario no encontrado o error al validar: " + ex.getMessage()));
    }

    private double pickRate(String ori, String dest) {
        if ("USD".equalsIgnoreCase(ori) && "PEN".equalsIgnoreCase(dest)) return USD_PEN;
        if ("PEN".equalsIgnoreCase(ori) && "USD".equalsIgnoreCase(dest)) return PEN_USD;
        return 1.0;
    }
}
