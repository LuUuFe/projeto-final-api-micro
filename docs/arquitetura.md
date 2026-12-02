# Arquitetura da Horta Comunitária

## Domínio e propósito

Uma horta comunitária distribui kits de cultivo para moradores interessados em plantar em casa. A quantidade de kits é limitada e a equipe precisa saber quais solicitações podem ser atendidas e quais kits ainda aguardam retirada. Esse domínio foi escolhido porque cadastro de estoque, pedidos e entrega no ponto de distribuição têm responsabilidades próprias e participam de um fluxo que pode ser demonstrado pelas APIs.

## Microsserviços

| Serviço | Responsabilidade | Funcionalidades |
| --- | --- | --- |
| Pedidos | Acompanha a solicitação de um morador. | Cria e consulta pedidos, recebe o resultado da conferência e registra a confirmação ou a recusa. |
| Estoque | Controla a disponibilidade de kits. | Cadastra e consulta kits, confere as unidades solicitadas e dá baixa no saldo quando a reserva é possível. |
| Retiradas | Acompanha os kits que os moradores vão buscar. | Abre uma retirada por pedido confirmado, lista retiradas e registra a entrega. |

Cada serviço é uma aplicação Spring Boot com seu próprio banco H2. O cliente chama as APIs por HTTP. Entre os serviços, as mensagens passam pelo exchange `horta.eventos` do RabbitMQ.

```mermaid
flowchart LR
    cliente[Cliente da API]
    pedidos[Pedidos]
    estoque[Estoque]
    retiradas[Retiradas]
    rabbit["RabbitMQ · horta.eventos"]
    bancoPedidos[(H2 Pedidos)]
    bancoEstoque[(H2 Estoque)]
    bancoRetiradas[(H2 Retiradas)]

    cliente -->|HTTP| pedidos
    cliente -->|HTTP| estoque
    cliente -->|HTTP| retiradas

    pedidos --- bancoPedidos
    estoque --- bancoEstoque
    retiradas --- bancoRetiradas

    pedidos -->|pedido.criado| rabbit
    rabbit -->|pedido.criado| estoque
    estoque -->|estoque.conferido| rabbit
    rabbit -->|estoque.conferido| pedidos
    pedidos -->|pedido.confirmado| rabbit
    rabbit -->|pedido.confirmado| retiradas
```

## Fluxo de dados

1. O cliente cadastra um kit pelo serviço de Estoque e usa o identificador retornado para solicitar unidades pelo serviço de Pedidos. As duas chamadas são síncronas via HTTP.
2. Pedidos grava a solicitação como `PENDENTE` e publica `pedido.criado`. A resposta da API pode ser consultada imediatamente e o resultado da conferência chega depois.
3. Estoque consome `pedido.criado`. Se o kit existe e há unidades suficientes, o serviço desconta a quantidade solicitada. O resultado, aprovado ou recusado, segue em `estoque.conferido`.
4. Pedidos consome `estoque.conferido` e muda o estado da solicitação para `CONFIRMADO` ou `RECUSADO`. A confirmação gera `pedido.confirmado`.
5. Retiradas consome `pedido.confirmado` e abre uma retirada `AGUARDANDO`. Quando o morador busca o kit, a chamada HTTP de conclusão muda a retirada para `RETIRADO`.

Os três eventos são assíncronos. Cada produtor grava a mensagem pendente na tabela de saída do seu próprio banco, na mesma transação da alteração de negócio. O publicador retira a mensagem da tabela depois da confirmação do RabbitMQ. Se houver falha no envio, a mensagem permanece disponível para nova tentativa. Os consumidores lidam com entregas repetidas por meio do identificador do pedido, evitando descontar o estoque duas vezes ou duplicar uma retirada.

## Demonstração na apresentação

1. Um integrante apresenta a situação da horta, as responsabilidades dos serviços e o diagrama. Em seguida, cadastra o kit e cria o pedido para mostrar o estado `PENDENTE`.
2. O outro integrante explica o caminho dos eventos e mostra o pedido confirmado, a redução do saldo e a retirada que surgiu pela integração. Depois conclui a retirada e mostra um pedido recusado por falta de estoque.

O fluxo também pode ser executado pelo [script de demonstração](../scripts/demonstrar.ps1).
