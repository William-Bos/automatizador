package br.dev.automatizador.arquivo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/arquivos")
public class ArquivoController {

    private final ServicoArquivos servico;

    public ArquivoController(ServicoArquivos servico) {
        this.servico = servico;
    }

    @GetMapping
    public List<ArquivoRepository.Resumo> listar() {
        return servico.listar();
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Long enviar(@RequestParam("arquivo") MultipartFile arquivo) throws IOException {
        var nome = arquivo.getOriginalFilename() == null ? "arquivo" : arquivo.getOriginalFilename();
        return servico.salvar(nome, Planilhas.tipoDe(nome), arquivo.getBytes(), Arquivo.ENTRADA, null).getId();
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> baixar(@PathVariable Long id) {
        var a = servico.buscar(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(a.getNome(), StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType(a.getTipo()))
                .body(a.getConteudo());
    }

    @GetMapping("/{id}/previa")
    public List<java.util.Map<String, Object>> previa(@PathVariable Long id) {
        var a = servico.buscar(id);
        var linhas = Planilhas.ler(a.getNome(), a.getConteudo());
        return linhas.size() > 100 ? linhas.subList(0, 100) : linhas;
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void apagar(@PathVariable Long id) {
        servico.apagar(id);
    }
}
