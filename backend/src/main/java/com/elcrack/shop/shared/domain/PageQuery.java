package com.elcrack.shop.shared.domain;

/** Paginación con tope: evita que un cliente pida la tabla completa. */
public record PageQuery(int page, int size) {

    public static final int MAX_SIZE = 50;

    public PageQuery {
        if (page < 0 || size < 1 || size > MAX_SIZE) {
            throw DomainException.invalid("INVALID_PAGE", "La página debe ser >= 0 y el tamaño entre 1 y " + MAX_SIZE);
        }
        if ((long) page * size > Integer.MAX_VALUE) {
            throw DomainException.invalid("INVALID_PAGE", "La página está fuera de rango");
        }
    }
}
