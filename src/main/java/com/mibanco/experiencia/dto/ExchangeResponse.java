package com.mibanco.experiencia.dto;

import java.time.LocalDateTime;

public class ExchangeResponse {
    private String nombreUsuario;
    private Double montoInicial;
    private Double tipoCambio;
    private Double montoFinal;
    private LocalDateTime fechaProceso;

    public ExchangeResponse() {}

    // getters and setters
    public String getNombreUsuario() { return nombreUsuario; }
    public void setNombreUsuario(String nombreUsuario) { this.nombreUsuario = nombreUsuario; }
    public Double getMontoInicial() { return montoInicial; }
    public void setMontoInicial(Double montoInicial) { this.montoInicial = montoInicial; }
    public Double getTipoCambio() { return tipoCambio; }
    public void setTipoCambio(Double tipoCambio) { this.tipoCambio = tipoCambio; }
    public Double getMontoFinal() { return montoFinal; }
    public void setMontoFinal(Double montoFinal) { this.montoFinal = montoFinal; }
    public LocalDateTime getFechaProceso() { return fechaProceso; }
    public void setFechaProceso(LocalDateTime fechaProceso) { this.fechaProceso = fechaProceso; }
}
