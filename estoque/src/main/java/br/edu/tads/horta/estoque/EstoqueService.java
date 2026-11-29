package br.edu.tads.horta.estoque;

import br.edu.tads.horta.mensagens.CaixaDeSaida;
import br.edu.tads.horta.mensagens.EstoqueConferido;
import br.edu.tads.horta.mensagens.Mensageria;
import br.edu.tads.horta.mensagens.PedidoCriado;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class EstoqueService {
    private final JdbcClient banco;
    private final CaixaDeSaida caixaDeSaida;

    public EstoqueService(JdbcClient banco, CaixaDeSaida caixaDeSaida) {
        this.banco = banco;
        this.caixaDeSaida = caixaDeSaida;
    }

    public Kit cadastrar(String nome, int quantidadeDisponivel) {
        var chave = new GeneratedKeyHolder();
        banco.sql("INSERT INTO kits (nome, quantidade_disponivel) VALUES (:nome, :quantidade)")
                .param("nome", nome)
                .param("quantidade", quantidadeDisponivel)
                .update(chave, "ID");
        return new Kit(chave.getKey().longValue(), nome, quantidadeDisponivel);
    }

    public List<Kit> listar() {
        return banco.sql("SELECT id, nome, quantidade_disponivel FROM kits ORDER BY id")
                .query(Kit.class)
                .list();
    }

    public Optional<Kit> buscar(long id) {
        return banco.sql("SELECT id, nome, quantidade_disponivel FROM kits WHERE id = :id")
                .param("id", id)
                .query(Kit.class)
                .optional();
    }

    @RabbitListener(queues = Mensageria.FILA_PEDIDO_CRIADO)
    @Transactional
    public void conferirPedido(PedidoCriado pedido) {
        try {
            banco.sql("INSERT INTO pedidos_conferidos (pedido_id) VALUES (:pedidoId)")
                    .param("pedidoId", pedido.pedidoId())
                    .update();
        } catch (DuplicateKeyException pedidoJaConferido) {
            return;
        }

        boolean aprovado = banco.sql("""
                        UPDATE kits
                        SET quantidade_disponivel = quantidade_disponivel - :quantidade
                        WHERE id = :kitId AND quantidade_disponivel >= :quantidade
                        """)
                .param("kitId", pedido.kitId())
                .param("quantidade", pedido.quantidade())
                .update() == 1;

        caixaDeSaida.registrar(Mensageria.ESTOQUE_CONFERIDO, new EstoqueConferido(pedido.pedidoId(), aprovado));
    }
}
