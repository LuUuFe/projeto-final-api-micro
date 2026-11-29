package br.edu.tads.horta.retiradas;

import java.util.UUID;

public record Retirada(UUID pedidoId, long kitId, int quantidade, String solicitante, Status status) {

    public enum Status {
        AGUARDANDO,
        RETIRADO
    }
}
