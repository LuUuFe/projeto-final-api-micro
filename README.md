# Horta Comunitária

API para reservar kits de cultivo de uma horta comunitária e registrar a retirada no ponto de distribuição. O projeto foi desenvolvido para a disciplina de APIs e Microsserviços de TADS.

## Integrantes

- Luis Felipe Andrade Dias
- Gabriel da Silva Marques

## Como executar

Instale o JDK 21 ou superior e o Docker com o Compose. O Maven Wrapper baixa o Maven na primeira execução.

Na raiz do projeto, gere os arquivos executáveis dos três serviços.

```bash
./mvnw clean package
```

No PowerShell do Windows, use `.\mvnw.cmd clean package`.

Inicie o RabbitMQ e aguarde o contêiner ficar pronto. A porta `5672` atende os serviços. Para entrar no painel local na porta `15672`, use o usuário `horta` e a senha `horta`. [Painel do RabbitMQ](http://localhost:15672)

```bash
docker compose up -d rabbitmq
docker compose ps
```

Na raiz do projeto, execute um comando por terminal.

```bash
java -jar pedidos/target/pedidos-1.0.0.jar
java -jar estoque/target/estoque-1.0.0.jar
java -jar retiradas/target/retiradas-1.0.0.jar
```

Os serviços usam Java e Spring Boot. Cada um cria seu banco H2 em `dados/` na primeira execução.

| Serviço | URL padrão | Banco padrão |
| --- | --- | --- |
| Pedidos | `http://localhost:8081` | `jdbc:h2:file:./dados/pedidos` |
| Estoque | `http://localhost:8082` | `jdbc:h2:file:./dados/estoque` |
| Retiradas | `http://localhost:8083` | `jdbc:h2:file:./dados/retiradas` |

Para ajustar a execução, defina as variáveis no ambiente do serviço antes de iniciar o `.jar`.

| Variável | Uso | Padrão |
| --- | --- | --- |
| `PORTA` | Porta HTTP do serviço | Conforme a tabela acima |
| `BANCO_URL` | URL JDBC do banco do serviço | Conforme a tabela acima |
| `RABBITMQ_HOST` | Endereço do RabbitMQ | `localhost` |
| `RABBITMQ_PORT` | Porta AMQP | `5672` |
| `RABBITMQ_USUARIO` | Usuário do RabbitMQ | `horta` |
| `RABBITMQ_SENHA` | Senha do RabbitMQ | `horta` |

Para encerrar, pressione `Ctrl+C` nos terminais dos serviços e rode `docker compose down`. Os arquivos H2 e o volume do RabbitMQ persistem entre execuções.

## Rotas da API

| Serviço | Método e rota | Operação |
| --- | --- | --- |
| Estoque | `POST /kits` | Cadastra um kit com `nome` e `quantidadeDisponivel`. |
| Estoque | `GET /kits` | Lista os kits e suas quantidades disponíveis. |
| Estoque | `GET /kits/{id}` | Consulta um kit. |
| Pedidos | `POST /pedidos` | Cria um pedido com `kitId`, `quantidade` e `solicitante`. |
| Pedidos | `GET /pedidos` | Lista os pedidos com a situação atual. |
| Pedidos | `GET /pedidos/{id}` | Consulta um pedido pelo UUID. |
| Retiradas | `GET /retiradas` | Lista as retiradas dos pedidos confirmados. |
| Retiradas | `GET /retiradas/{pedidoId}` | Consulta a retirada de um pedido. |
| Retiradas | `PATCH /retiradas/{pedidoId}/concluir` | Registra a retirada do kit. A chamada dispensa corpo. |

Nas rotas `POST`, envie o corpo em JSON com `Content-Type: application/json`. Exemplo de kit com duas unidades disponíveis.

```json
{
  "nome": "Kit de temperos",
  "quantidadeDisponivel": 2
}
```

O cadastro devolve o `id` do kit. Use esse valor em `kitId` ao criar o pedido.

```json
{
  "kitId": 1,
  "quantidade": 1,
  "solicitante": "Ana Martins"
}
```

O pedido nasce como `PENDENTE` e passa a `CONFIRMADO` ou `RECUSADO` depois da conferência do estoque. A retirada de um pedido confirmado começa como `AGUARDANDO` e passa a `RETIRADO` quando é concluída.

## Demonstração

Com os três serviços em execução, rode o script em um terminal PowerShell aberto na raiz do projeto.

```powershell
./scripts/demonstrar.ps1
```

O script cadastra um kit com cinco unidades, confirma um pedido de duas unidades e conclui a retirada. Em seguida, confere a recusa de um pedido de quatro unidades, o saldo de três unidades e o retorno HTTP 404 da consulta de retirada para o pedido recusado.

O script usa as portas padrão. Para endereços diferentes, informe `-PedidosUrl`, `-EstoqueUrl` ou `-RetiradasUrl`.

Consulte o diagrama dos serviços e o fluxo dos eventos no [documento de arquitetura](docs/arquitetura.md).
