package br.edu.tads.horta.retiradas;

import br.edu.tads.horta.mensagens.Mensageria;
import br.edu.tads.horta.mensagens.PedidoConfirmado;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class RetiradaService {

    private final JdbcClient banco;

    public RetiradaService(JdbcClient banco) {
        this.banco = banco;
    }

    @RabbitListener(queues = Mensageria.FILA_PEDIDO_CONFIRMADO)
    public void receberConfirmacao(PedidoConfirmado pedido) {
        try {
            banco.sql("""
                    INSERT INTO retiradas (pedido_id, kit_id, quantidade, solicitante, status)
                    VALUES (:pedidoId, :kitId, :quantidade, :solicitante, 'AGUARDANDO')
                    """)
                    .param("pedidoId", pedido.pedidoId())
                    .param("kitId", pedido.kitId())
                    .param("quantidade", pedido.quantidade())
                    .param("solicitante", pedido.solicitante())
                    .update();
        } catch (DuplicateKeyException ignorada) {
            // O pedido já tem uma retirada registrada.
        }
    }

    public List<Retirada> listar() {
        return banco.sql("SELECT * FROM retiradas ORDER BY pedido_id")
                .query(Retirada.class)
                .list();
    }

    public Retirada buscar(UUID pedidoId) {
        return banco.sql("SELECT * FROM retiradas WHERE pedido_id = :pedidoId")
                .param("pedidoId", pedidoId)
                .query(Retirada.class)
                .optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Retirada não encontrada"));
    }

    @Transactional
    public Retirada concluir(UUID pedidoId) {
        int retiradasAtualizadas = banco.sql("""
                UPDATE retiradas SET status = 'RETIRADO'
                WHERE pedido_id = :pedidoId
                """)
                .param("pedidoId", pedidoId)
                .update();
        if (retiradasAtualizadas == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Retirada não encontrada");
        }
        return buscar(pedidoId);
    }
}
