package br.edu.tads.horta.mensagens;

import java.util.UUID;

public record PedidoConfirmado(UUID pedidoId, long kitId, int quantidade, String solicitante) {
}
