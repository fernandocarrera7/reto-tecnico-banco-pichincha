package com.mibanco.experiencia.controller;

import com.mibanco.experiencia.dto.ExchangeRequest;
import com.mibanco.experiencia.dto.ExchangeResponse;
import com.mibanco.experiencia.service.ExchangeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class ExchangeControllerTest {

    private ExchangeService exchangeService;
    private WebTestClient webTestClient;

    @BeforeEach
    void setup() {
        exchangeService = Mockito.mock(ExchangeService.class);
        ExchangeController controller = new ExchangeController(exchangeService);

        webTestClient = WebTestClient.bindToController(controller).build();
    }

    @Test
    void convert_ok_deberiaRetornarExchangeResponse() {
        ExchangeResponse resp = new ExchangeResponse();
        resp.setNombreUsuario("Juan Pérez");
        resp.setMontoInicial(100.0);
        resp.setMontoFinal(375.0);
        resp.setTipoCambio(3.75);
        resp.setFechaProceso(LocalDateTime.now());

        when(exchangeService.process(any(ExchangeRequest.class))).thenReturn(Mono.just(resp));

        webTestClient.post()
                .uri("/api/v1/tipo-cambio")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                    {
                      "userId": 1,
                      "monto": 100,
                      "monedaOrigen": "USD",
                      "monedaDestino": "PEN"
                    }
                """)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.nombreUsuario").isEqualTo("Juan Pérez")
                .jsonPath("$.montoFinal").isEqualTo(375.0);
    }

    @Test
    void convert_error_deberiaRetornarErrorInterno() {
        when(exchangeService.process(any())).thenReturn(Mono.error(new RuntimeException("Usuario no encontrado")));

        webTestClient.post()
                .uri("/api/v1/tipo-cambio")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                    {
                      "userId": 999,
                      "monto": 100,
                      "monedaOrigen": "USD",
                      "monedaDestino": "PEN"
                    }
                """)
                .exchange()
                .expectStatus().is5xxServerError();
    }
}
