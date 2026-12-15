package br.dev.automatizador.robo;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.dev.automatizador.config.NaoEncontrado;

@RestController
@RequestMapping("/api/modelos")
public class ModeloController {

    private final ServicoRobos robos;

    public ModeloController(ServicoRobos robos) {
        this.robos = robos;
    }

    public record ModeloResumo(String id, String nome, String descricao, String categoria, int blocos, List<String> tipos) {
    }

    @GetMapping
    public List<ModeloResumo> listar() {
        return ModelosProntos.todos().stream()
                .map(m -> new ModeloResumo(m.id(), m.nome(), m.descricao(), m.categoria(), m.fluxo().nos().size(),
                        m.fluxo().nos().stream().map(Fluxo.No::tipo).distinct().toList()))
                .toList();
    }

    @PostMapping("/{id}/usar")
    @ResponseStatus(HttpStatus.CREATED)
    public RoboController.RoboDetalhe usar(@PathVariable String id) {
        var modelo = ModelosProntos.porId().get(id);
        if (modelo == null) {
            throw new NaoEncontrado("Modelo não encontrado");
        }
        return RoboController.RoboDetalhe.de(robos.criar(new ServicoRobos.DadosRobo(modelo.nome(), modelo.descricao(),
                modelo.fluxo(), modelo.minutosPorItem())));
    }
}
