package br.edu.tads.horta.mensagens;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@PropertySource("classpath:mensageria.properties")
public class Mensageria {
    public static final String EXCHANGE = "horta.eventos";
    public static final String PEDIDO_CRIADO = "pedido.criado";
    public static final String ESTOQUE_CONFERIDO = "estoque.conferido";
    public static final String PEDIDO_CONFIRMADO = "pedido.confirmado";
    public static final String FILA_PEDIDO_CRIADO = "horta.estoque.pedido-criado";
    public static final String FILA_ESTOQUE_CONFERIDO = "horta.pedidos.estoque-conferido";
    public static final String FILA_PEDIDO_CONFIRMADO = "horta.retiradas.pedido-confirmado";

    @Bean
    Declarables filasDaHorta() {
        var eventos = new DirectExchange(EXCHANGE);
        var pedidosCriados = QueueBuilder.durable(FILA_PEDIDO_CRIADO).build();
        var estoquesConferidos = QueueBuilder.durable(FILA_ESTOQUE_CONFERIDO).build();
        var pedidosConfirmados = QueueBuilder.durable(FILA_PEDIDO_CONFIRMADO).build();

        return new Declarables(eventos, pedidosCriados, estoquesConferidos, pedidosConfirmados,
                BindingBuilder.bind(pedidosCriados).to(eventos).with(PEDIDO_CRIADO),
                BindingBuilder.bind(estoquesConferidos).to(eventos).with(ESTOQUE_CONFERIDO),
                BindingBuilder.bind(pedidosConfirmados).to(eventos).with(PEDIDO_CONFIRMADO));
    }

    @Bean
    Jackson2JsonMessageConverter conversorDeEventos(ObjectMapper json) {
        return new Jackson2JsonMessageConverter(json, "br.edu.tads.horta.mensagens");
    }

    @Bean
    CaixaDeSaida caixaDeSaida(JdbcClient banco, ObjectMapper json, RabbitTemplate rabbit) {
        return new CaixaDeSaida(banco, json, rabbit);
    }
}
