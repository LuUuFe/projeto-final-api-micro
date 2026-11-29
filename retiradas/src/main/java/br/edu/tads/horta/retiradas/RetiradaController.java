package br.edu.tads.horta.retiradas;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/retiradas")
public class RetiradaController {

    private final RetiradaService retiradas;

    public RetiradaController(RetiradaService retiradas) {
        this.retiradas = retiradas;
    }

    @GetMapping
    public List<Retirada> listar() {
        return retiradas.listar();
    }

    @GetMapping("/{pedidoId}")
    public Retirada buscar(@PathVariable UUID pedidoId) {
        return retiradas.buscar(pedidoId);
    }

    @PatchMapping("/{pedidoId}/concluir")
    public Retirada concluir(@PathVariable UUID pedidoId) {
        return retiradas.concluir(pedidoId);
    }
}
