package br.edu.tads.horta.mensagens;

import java.util.UUID;

public record EstoqueConferido(UUID pedidoId, boolean aprovado) {
}
