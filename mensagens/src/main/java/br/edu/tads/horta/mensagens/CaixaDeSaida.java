package br.edu.tads.horta.mensagens;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

public class CaixaDeSaida {
    private static final Logger LOG = LoggerFactory.getLogger(CaixaDeSaida.class);

    private final JdbcClient banco;
    private final ObjectMapper json;
    private final RabbitTemplate rabbit;

    public CaixaDeSaida(JdbcClient banco, ObjectMapper json, RabbitTemplate rabbit) {
        this.banco = banco;
        this.json = json;
        this.rabbit = rabbit;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(String rota, Object evento) {
        try {
            banco.sql("INSERT INTO mensagens_pendentes (rota, conteudo) VALUES (:rota, :conteudo)")
                    .param("rota", rota)
                    .param("conteudo", json.writeValueAsString(evento))
                    .update();
        } catch (JsonProcessingException erro) {
            throw new IllegalStateException("Falha ao registrar evento " + rota, erro);
        }
    }

    @Scheduled(fixedDelay = 1000)
    public void publicarPendentes() {
        var pendentes = banco.sql("SELECT id, rota, conteudo FROM mensagens_pendentes ORDER BY id LIMIT 20")
                .query((linha, numero) -> new MensagemPendente(linha.getLong("id"),
                        linha.getString("rota"), linha.getString("conteudo")))
                .list();

        for (var mensagem : pendentes) {
            try {
                var confirmacao = new CorrelationData();
                var evento = MessageBuilder.withBody(mensagem.conteudo().getBytes(StandardCharsets.UTF_8))
                        .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                        .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                        .build();
                rabbit.send(Mensageria.EXCHANGE, mensagem.rota(), evento, confirmacao);
                var resposta = confirmacao.getFuture().get(5, TimeUnit.SECONDS);
                if (!resposta.isAck() || confirmacao.getReturned() != null) {
                    LOG.warn("RabbitMQ não aceitou o evento {}. O envio será repetido.", mensagem.rota());
                    return;
                }
                banco.sql("DELETE FROM mensagens_pendentes WHERE id = :id")
                        .param("id", mensagem.id())
                        .update();
            } catch (AmqpException | ExecutionException | TimeoutException erro) {
                LOG.warn("Falha ao publicar o evento {}. O envio será repetido.", mensagem.rota());
                return;
            } catch (InterruptedException erro) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private record MensagemPendente(long id, String rota, String conteudo) {
    }
}
