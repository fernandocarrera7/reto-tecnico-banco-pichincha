package com.mibanco.experiencia.service;

import com.mibanco.experiencia.dto.ExchangeRequest;
import com.mibanco.experiencia.dto.ExchangeResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDateTime;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ExchangeServiceTest {

    private WebClient webClientMock;
    private WebClient soporteClientMock;
    private ExchangeService exchangeService;

    @BeforeEach
    void setup() {
        // Mocks del WebClient
        webClientMock = mock(WebClient.class, RETURNS_DEEP_STUBS);
        soporteClientMock = mock(WebClient.class, RETURNS_DEEP_STUBS);

        // Builder simulado
        WebClient.Builder builderMock = mock(WebClient.Builder.class);
        when(builderMock.baseUrl(any())).thenReturn(builderMock);
        when(builderMock.build()).thenReturn(webClientMock, soporteClientMock);

        exchangeService = new ExchangeService(builderMock, "http://soporte.test");
    }

    @Test
    void process_ok_deberiaRetornarExchangeResponse() {
        // Arrange
        ExchangeRequest req = new ExchangeRequest();
        req.setUserId(1L);
        req.setMonto(100.0);
        req.setMonedaOrigen("USD");
        req.setMonedaDestino("PEN");

        Map<String, Object> mockUser = Map.of("name", "Juan Pérez");

        when(webClientMock.get()
                .uri("/users/{id}", 1L)
                .retrieve()
                .bodyToMono(Map.class))
                .thenReturn(Mono.just(mockUser));

        when(soporteClientMock.post()
                .bodyValue(any())
                .retrieve()
                .bodyToMono(Map.class))
                .thenReturn(Mono.just(Map.of("status", "OK")));

        // Act
        Mono<ExchangeResponse> result = exchangeService.process(req);

        // Assert
        StepVerifier.create(result)
                .assertNext(r -> {
                    assert r.getNombreUsuario().equals("Juan Pérez");
                    assert r.getMontoInicial() == 100.0;
                    assert r.getMontoFinal() == 375.0; // 100 * 3.75
                    assert r.getTipoCambio() == 3.75;
                    assert r.getFechaProceso().isBefore(LocalDateTime.now().plusSeconds(2));
                })
                .verifyComplete();
    }

    @Test
    void process_usuarioNoEncontrado_deberiaEmitirError() {
        // Arrange
        ExchangeRequest req = new ExchangeRequest();
        req.setUserId(999L);
        req.setMonto(50.0);
        req.setMonedaOrigen("USD");
        req.setMonedaDestino("PEN");

        when(webClientMock.get()
                .uri("/users/{id}", 999L)
                .retrieve()
                .bodyToMono(Map.class))
                .thenReturn(Mono.error(new RuntimeException("404 Not Found")));

        // Act
        Mono<ExchangeResponse> result = exchangeService.process(req);

        // Assert
        StepVerifier.create(result)
                .expectErrorMatches(ex -> ex.getMessage().contains("Usuario no encontrado"))
                .verify();
    }

    @Test
    void pickRate_deberiaRetornarValoresCorrectos() throws Exception {
        var pickRate = ExchangeService.class.getDeclaredMethod("pickRate", String.class, String.class);
        pickRate.setAccessible(true);

        double usdPen = (double) pickRate.invoke(exchangeService, "USD", "PEN");
        double penUsd = (double) pickRate.invoke(exchangeService, "PEN", "USD");
        double same = (double) pickRate.invoke(exchangeService, "EUR", "EUR");

        assert usdPen == 3.75;
        assert penUsd == 0.27;
        assert same == 1.0;
    }
}
