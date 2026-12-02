package com.comandas.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class Valores {
    private Valores() {
    }

    public static BigDecimal dinheiro(BigDecimal valor) {
        if (valor == null) throw new IllegalArgumentException("Valor monetário obrigatório.");
        return valor.setScale(2, RoundingMode.HALF_UP);
    }
}
