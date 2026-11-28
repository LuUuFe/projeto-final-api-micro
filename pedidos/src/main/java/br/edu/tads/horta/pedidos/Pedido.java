package br.edu.tads.horta.pedidos;

import java.util.UUID;

public record Pedido(UUID id, long kitId, int quantidade, String solicitante, Status status) {

    public enum Status {
        PENDENTE,
        CONFIRMADO,
        RECUSADO
    }
}
