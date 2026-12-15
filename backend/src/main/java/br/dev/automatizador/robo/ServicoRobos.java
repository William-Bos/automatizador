package br.dev.automatizador.robo;

import java.security.SecureRandom;
import java.time.Clock;
import java.util.HexFormat;
import java.util.HashSet;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.dev.automatizador.config.NaoEncontrado;
import br.dev.automatizador.config.Propriedades;
import br.dev.automatizador.config.RegraNegocio;
import br.dev.automatizador.motor.Motor;

@Service
public class ServicoRobos {

    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final RoboRepository robos;
    private final Motor motor;
    private final Clock relogio;
    private final Propriedades propriedades;

    public ServicoRobos(RoboRepository robos, Motor motor, Clock relogio, Propriedades propriedades) {
        this.robos = robos;
        this.motor = motor;
        this.relogio = relogio;
        this.propriedades = propriedades;
    }

    public record DadosRobo(String nome, String descricao, Fluxo fluxo, Integer minutosPorItem) {
    }

    @Transactional(readOnly = true)
    public List<Robo> listar() {
        return robos.findAllByOrderByNomeAsc();
    }

    @Transactional(readOnly = true)
    public Robo buscar(Long id) {
        return robos.findById(id).orElseThrow(() -> new NaoEncontrado("Robô não encontrado"));
    }

    @Transactional
    public Robo criar(DadosRobo dados) {
        var robo = new Robo();
        robo.setCriadoEm(relogio.instant());
        robo.setWebhookToken(novoToken());
        aplicar(robo, dados);
        return robos.save(robo);
    }

    @Transactional
    public Robo atualizar(Long id, DadosRobo dados) {
        var robo = buscar(id);
        aplicar(robo, dados);
        return robo;
    }

    @Transactional
    public Robo ativar(Long id, boolean ativo) {
        var robo = buscar(id);
        robo.setAtivo(ativo);
        recalcularAgenda(robo);
        return robo;
    }

    @Transactional
    public Robo duplicar(Long id) {
        var original = buscar(id);
        return criar(new DadosRobo(original.getNome() + " (cópia)", original.getDescricao(), original.getFluxo(), original.getMinutosPorItem()));
    }

    @Transactional
    public void apagar(Long id) {
        robos.delete(buscar(id));
    }

    private void aplicar(Robo robo, DadosRobo dados) {
        if (dados.nome() == null || dados.nome().isBlank()) {
            throw new RegraNegocio("Dê um nome ao robô");
        }
        var fluxo = dados.fluxo() == null ? fluxoInicial() : dados.fluxo();
        validar(fluxo);
        robo.setNome(dados.nome().trim());
        robo.setDescricao(dados.descricao());
        robo.setFluxo(fluxo);
        if (dados.minutosPorItem() != null) {
            robo.setMinutosPorItem(Math.max(0, dados.minutosPorItem()));
        }
        var gatilho = fluxo.gatilho().orElseThrow();
        var tipo = gatilho.texto("tipo").isBlank() ? "MANUAL" : gatilho.texto("tipo");
        robo.setGatilho(Gatilho.valueOf(tipo));
        robo.setAgendaCron(robo.getGatilho() == Gatilho.AGENDADO ? Agenda.cron(gatilho) : null);
        robo.setAtualizadoEm(relogio.instant());
        recalcularAgenda(robo);
    }

    public void recalcularAgenda(Robo robo) {
        robo.setProximaExecucao(robo.isAtivo() && robo.getAgendaCron() != null
                ? Agenda.proxima(robo.getAgendaCron(), relogio.instant(), propriedades.fuso())
                : null);
    }

    /** Confere o desenho antes de salvar: um início, blocos conhecidos e ligações válidas. */
    void validar(Fluxo fluxo) {
        long gatilhos = fluxo.nos().stream().filter(n -> "gatilho".equals(n.tipo())).count();
        if (gatilhos != 1) {
            throw new RegraNegocio("O robô precisa de exatamente um bloco \"Quando começar\"");
        }
        var ids = new HashSet<String>();
        for (var no : fluxo.nos()) {
            if (no.id() == null || !ids.add(no.id())) {
                throw new RegraNegocio("Há blocos com identificação repetida");
            }
            if (!motor.conhece(no.tipo())) {
                throw new RegraNegocio("Bloco desconhecido: " + no.tipo());
            }
        }
        for (var l : fluxo.ligacoes()) {
            if (!ids.contains(l.origem()) || !ids.contains(l.destino())) {
                throw new RegraNegocio("Há uma ligação solta entre blocos");
            }
        }
    }

    static Fluxo fluxoInicial() {
        var gatilho = new Fluxo.No("inicio", "gatilho", "Quando começar", new Fluxo.Posicao(80, 200),
                java.util.Map.of("tipo", "MANUAL"));
        return new Fluxo(new java.util.ArrayList<>(List.of(gatilho)), new java.util.ArrayList<>());
    }

    private static String novoToken() {
        var bytes = new byte[12];
        ALEATORIO.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
