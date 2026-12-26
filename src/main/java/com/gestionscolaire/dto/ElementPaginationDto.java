package com.gestionscolaire.dto;

public class ElementPaginationDto {

    private final Integer numero;
    private final boolean ellipse;

    private ElementPaginationDto(Integer numero, boolean ellipse) {
        this.numero = numero;
        this.ellipse = ellipse;
    }

    public static ElementPaginationDto page(int numero) {
        return new ElementPaginationDto(numero, false);
    }

    public static ElementPaginationDto ellipse() {
        return new ElementPaginationDto(null, true);
    }

    public Integer getNumero() {
        return numero;
    }

    public boolean isEllipse() {
        return ellipse;
    }
}
