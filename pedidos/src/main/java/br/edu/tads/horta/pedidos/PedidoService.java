package br.edu.tads.horta.pedidos;

import br.edu.tads.horta.mensagens.CaixaDeSaida;
import br.edu.tads.horta.mensagens.EstoqueConferido;
import br.edu.tads.horta.mensagens.Mensageria;
import br.edu.tads.horta.mensagens.PedidoConfirmado;
import br.edu.tads.horta.mensagens.PedidoCriado;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PedidoService {

    private final JdbcClient banco;
    private final CaixaDeSaida caixaDeSaida;

    public PedidoService(JdbcClient banco, CaixaDeSaida caixaDeSaida) {
        this.banco = banco;
        this.caixaDeSaida = caixaDeSaida;
    }

    @Transactional
    public Pedido criar(long kitId, int quantidade, String solicitante) {
        UUID id = UUID.randomUUID();
        banco.sql("""
                INSERT INTO pedidos (id, kit_id, quantidade, solicitante, status)
                VALUES (:id, :kitId, :quantidade, :solicitante, 'PENDENTE')
                """)
                .param("id", id)
                .param("kitId", kitId)
                .param("quantidade", quantidade)
                .param("solicitante", solicitante)
                .update();

        caixaDeSaida.registrar(Mensageria.PEDIDO_CRIADO, new PedidoCriado(id, kitId, quantidade, solicitante));
        return new Pedido(id, kitId, quantidade, solicitante, Pedido.Status.PENDENTE);
    }

    public List<Pedido> listar() {
        return banco.sql("SELECT id, kit_id, quantidade, solicitante, status FROM pedidos ORDER BY criado_em, id")
                .query(PedidoService::lerPedido)
                .list();
    }

    public Optional<Pedido> buscar(UUID id) {
        return banco.sql("SELECT id, kit_id, quantidade, solicitante, status FROM pedidos WHERE id = :id")
                .param("id", id)
                .query(PedidoService::lerPedido)
                .optional();
    }

    @RabbitListener(queues = Mensageria.FILA_ESTOQUE_CONFERIDO)
    @Transactional
    public void receberConferencia(EstoqueConferido conferencia) {
        Pedido.Status novoStatus = conferencia.aprovado() ? Pedido.Status.CONFIRMADO : Pedido.Status.RECUSADO;
        int atualizados = banco.sql("UPDATE pedidos SET status = :status WHERE id = :id AND status = 'PENDENTE'")
                .param("status", novoStatus.name())
                .param("id", conferencia.pedidoId())
                .update();

        if (atualizados == 1 && conferencia.aprovado()) {
            Pedido pedido = buscar(conferencia.pedidoId()).orElseThrow();
            caixaDeSaida.registrar(Mensageria.PEDIDO_CONFIRMADO,
                    new PedidoConfirmado(pedido.id(), pedido.kitId(), pedido.quantidade(), pedido.solicitante()));
        }
    }

    private static Pedido lerPedido(ResultSet linha, int numero) throws SQLException {
        return new Pedido(
                linha.getObject("id", UUID.class),
                linha.getLong("kit_id"),
                linha.getInt("quantidade"),
                linha.getString("solicitante"),
                Pedido.Status.valueOf(linha.getString("status"))
        );
    }
}
