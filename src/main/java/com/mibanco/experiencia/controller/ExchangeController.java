package com.mibanco.experiencia.controller;

import com.mibanco.experiencia.dto.ExchangeRequest;
import com.mibanco.experiencia.dto.ExchangeResponse;
import com.mibanco.experiencia.service.ExchangeService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1/tipo-cambio")
public class ExchangeController {
    private final ExchangeService service;

    public ExchangeController(ExchangeService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.OK)
    public Mono<ExchangeResponse> convert(@RequestBody ExchangeRequest req) {
        return service.process(req);
    }
}
