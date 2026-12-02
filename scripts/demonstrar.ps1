param(
    [string] $PedidosUrl = 'http://localhost:8081',
    [string] $EstoqueUrl = 'http://localhost:8082',
    [string] $RetiradasUrl = 'http://localhost:8083'
)

$ErrorActionPreference = 'Stop'
$PedidosUrl = $PedidosUrl.TrimEnd('/')
$EstoqueUrl = $EstoqueUrl.TrimEnd('/')
$RetiradasUrl = $RetiradasUrl.TrimEnd('/')
$http = @{ TimeoutSec = 5; UseBasicParsing = $true }

function Aguardar-Resultado($Descricao, [scriptblock] $Consultar) {
    $limite = [DateTime]::UtcNow.AddSeconds(20)
    do {
        $resultado = & $Consultar
        if ($null -ne $resultado) {
            return $resultado
        }
        Start-Sleep -Milliseconds 500
    } while ([DateTime]::UtcNow -lt $limite)

    throw "Tempo esgotado ao aguardar $Descricao. Confira se os serviços e o RabbitMQ estão em execução."
}

function Confirmar-Valor($Descricao, $Esperado, $Recebido) {
    if ($Recebido -ne $Esperado) {
        throw "Falha ao conferir $Descricao. Valor esperado: '$Esperado'. Valor recebido: '$Recebido'."
    }
}

function Enviar-Pedido($KitId, $Quantidade) {
    $dados = @{ kitId = $KitId; quantidade = $Quantidade; solicitante = 'Demonstracao' } | ConvertTo-Json
    $pedido = Invoke-RestMethod @http -Method Post -Uri "$PedidosUrl/pedidos" -ContentType 'application/json' -Body $dados
    Confirmar-Valor 'o status inicial do pedido' 'PENDENTE' $pedido.status
    Aguardar-Resultado "a análise do pedido $($pedido.id)" {
        $registro = Invoke-RestMethod @http -Uri "$PedidosUrl/pedidos/$($pedido.id)"
        if ($registro.status -ne 'PENDENTE') {
            $registro
        }
    }
}

function Consultar-Retirada($PedidoId) {
    try {
        Invoke-RestMethod @http -Uri "$RetiradasUrl/retiradas/$PedidoId"
    } catch {
        $resposta = $_.Exception.Response
        if ($null -eq $resposta -or [int] $resposta.StatusCode -ne 404) {
            throw
        }
    }
}

$dadosKit = @{ nome = 'Kit de temperos'; quantidadeDisponivel = 5 } | ConvertTo-Json
$kit = Invoke-RestMethod @http -Method Post -Uri "$EstoqueUrl/kits" -ContentType 'application/json' -Body $dadosKit
Confirmar-Valor 'o estoque inicial' 5 $kit.quantidadeDisponivel
Write-Host "Kit $($kit.id) cadastrado com 5 unidades."

$confirmado = Enviar-Pedido $kit.id 2
Confirmar-Valor 'o pedido de 2 unidades' 'CONFIRMADO' $confirmado.status
$saldo = Invoke-RestMethod @http -Uri "$EstoqueUrl/kits/$($kit.id)"
Confirmar-Valor 'o estoque após a confirmação' 3 $saldo.quantidadeDisponivel
Write-Host "Pedido $($confirmado.id) confirmado. Restam 3 unidades no estoque."

$retirada = Aguardar-Resultado "a retirada do pedido $($confirmado.id)" { Consultar-Retirada $confirmado.id }
Confirmar-Valor 'o status inicial da retirada' 'AGUARDANDO' $retirada.status
Write-Host 'Retirada registrada com status AGUARDANDO.'

$concluirUrl = "$RetiradasUrl/retiradas/$($confirmado.id)/concluir"
$retirada = Invoke-RestMethod @http -Method Patch -Uri $concluirUrl
Confirmar-Valor 'a conclusão da retirada' 'RETIRADO' $retirada.status
$retirada = Invoke-RestMethod @http -Method Patch -Uri $concluirUrl
Confirmar-Valor 'a repetição da conclusão' 'RETIRADO' $retirada.status
Write-Host 'Retirada concluída. A repetição manteve o status RETIRADO.'

$recusado = Enviar-Pedido $kit.id 4
Confirmar-Valor 'o pedido de 4 unidades' 'RECUSADO' $recusado.status
$saldo = Invoke-RestMethod @http -Uri "$EstoqueUrl/kits/$($kit.id)"
Confirmar-Valor 'o estoque após a recusa' 3 $saldo.quantidadeDisponivel
if ($null -ne (Consultar-Retirada $recusado.id)) {
    throw 'Foi encontrada uma retirada para o pedido recusado.'
}
Write-Host "Pedido $($recusado.id) recusado. O estoque segue com 3 unidades e a retirada retorna HTTP 404."
