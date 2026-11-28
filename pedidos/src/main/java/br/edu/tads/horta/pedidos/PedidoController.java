package br.edu.tads.horta.pedidos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/pedidos")
public class PedidoController {

    private final PedidoService pedidos;

    public PedidoController(PedidoService pedidos) {
        this.pedidos = pedidos;
    }

    @PostMapping
    public ResponseEntity<Pedido> criar(@Valid @RequestBody NovoPedido novoPedido) {
        Pedido pedido = pedidos.criar(novoPedido.kitId(), novoPedido.quantidade(), novoPedido.solicitante().strip());
        return ResponseEntity.created(URI.create("/pedidos/" + pedido.id())).body(pedido);
    }

    @GetMapping
    public List<Pedido> listar() {
        return pedidos.listar();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Pedido> buscar(@PathVariable UUID id) {
        return ResponseEntity.of(pedidos.buscar(id));
    }

    public record NovoPedido(
            @Positive long kitId,
            @Positive int quantidade,
            @NotBlank @Size(max = 100) String solicitante
    ) {}
}
