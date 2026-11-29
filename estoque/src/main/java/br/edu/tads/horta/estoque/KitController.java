package br.edu.tads.horta.estoque;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/kits")
public class KitController {
    private final EstoqueService estoque;

    public KitController(EstoqueService estoque) {
        this.estoque = estoque;
    }

    @PostMapping
    public ResponseEntity<Kit> cadastrar(@Valid @RequestBody NovoKit dados) {
        Kit kit = estoque.cadastrar(dados.nome().strip(), dados.quantidadeDisponivel());
        return ResponseEntity.created(URI.create("/kits/" + kit.id())).body(kit);
    }

    @GetMapping
    public List<Kit> listar() {
        return estoque.listar();
    }

    @GetMapping("/{id}")
    public Kit buscar(@PathVariable long id) {
        return estoque.buscar(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Kit não encontrado"));
    }

    public record NovoKit(
            @NotBlank @Size(max = 120) String nome,
            @NotNull @PositiveOrZero Integer quantidadeDisponivel
    ) {
    }
}
