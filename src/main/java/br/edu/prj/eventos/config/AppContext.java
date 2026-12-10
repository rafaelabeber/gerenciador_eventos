package br.edu.prj.eventos.config;

import br.edu.prj.eventos.controller.AutenticacaoController;
import br.edu.prj.eventos.controller.CompartilhamentoController;
import br.edu.prj.eventos.controller.ContaController;
import br.edu.prj.eventos.controller.EventoController;
import br.edu.prj.eventos.controller.ExportacaoController;
import br.edu.prj.eventos.controller.MidiaController;
import br.edu.prj.eventos.controller.UsuarioController;
import br.edu.prj.eventos.repository.CompartilhamentoRepository;
import br.edu.prj.eventos.repository.EventoRepository;
import br.edu.prj.eventos.repository.MidiaRepository;
import br.edu.prj.eventos.repository.UsuarioRepository;
import br.edu.prj.eventos.repository.jdbc.Database;
import br.edu.prj.eventos.repository.jdbc.JdbcCompartilhamentoRepository;
import br.edu.prj.eventos.repository.jdbc.JdbcEventoRepository;
import br.edu.prj.eventos.repository.jdbc.JdbcMidiaRepository;
import br.edu.prj.eventos.repository.jdbc.JdbcUsuarioRepository;
import br.edu.prj.eventos.service.AuthService;
import br.edu.prj.eventos.service.CompartilhamentoService;
import br.edu.prj.eventos.service.ContaService;
import br.edu.prj.eventos.service.ControleAcesso;
import br.edu.prj.eventos.service.EventoService;
import br.edu.prj.eventos.service.ExportacaoService;
import br.edu.prj.eventos.service.MidiaService;
import br.edu.prj.eventos.service.UsuarioService;
import br.edu.prj.eventos.service.midia.ProcessadorMidia;
import br.edu.prj.eventos.service.security.LimitadorTentativasLogin;
import br.edu.prj.eventos.service.security.PasswordHasher;
import br.edu.prj.eventos.service.security.Sessao;

/**
 * Raiz de composição: cria e conecta todas as dependências (injeção manual via construtores).
 * Repositories → Services → Controllers; as Views recebem apenas os Controllers.
 */
public final class AppContext {

    private final AppConfig config;
    private final Database database;
    private final Sessao sessao = new Sessao();
    private final PasswordHasher hasher;

    private final UsuarioRepository usuarioRepository;
    private final EventoRepository eventoRepository;
    private final MidiaRepository midiaRepository;
    private final CompartilhamentoRepository compartilhamentoRepository;

    private final MidiaService midiaService;
    private final ProcessadorMidia processadorMidia = new ProcessadorMidia();

    private final AutenticacaoController autenticacaoController;
    private final UsuarioController usuarioController;
    private final EventoController eventoController;
    private final MidiaController midiaController;
    private final CompartilhamentoController compartilhamentoController;
    private final ContaController contaController;
    private final ExportacaoController exportacaoController;

    public AppContext(AppConfig config) {
        this(config, new PasswordHasher());
    }

    public AppContext(AppConfig config, PasswordHasher hasher) {
        this.config = config;
        this.hasher = hasher;
        this.database = new Database(config.jdbcUrl());

        usuarioRepository = new JdbcUsuarioRepository(database);
        eventoRepository = new JdbcEventoRepository(database);
        midiaRepository = new JdbcMidiaRepository(database);
        compartilhamentoRepository = new JdbcCompartilhamentoRepository(database);

        ControleAcesso acesso = new ControleAcesso(eventoRepository, compartilhamentoRepository, sessao);
        AuthService authService = new AuthService(usuarioRepository, hasher, sessao, new LimitadorTentativasLogin());
        UsuarioService usuarioService = new UsuarioService(usuarioRepository, eventoRepository,
                compartilhamentoRepository, hasher, sessao, database);
        EventoService eventoService = new EventoService(eventoRepository, acesso, sessao);
        midiaService = new MidiaService(midiaRepository, acesso, processadorMidia, config.diretorioTemporario());
        CompartilhamentoService compartilhamentoService = new CompartilhamentoService(compartilhamentoRepository,
                usuarioRepository, acesso, sessao, database);
        ContaService contaService = new ContaService(usuarioRepository, hasher, sessao);
        ExportacaoService exportacaoService = new ExportacaoService(eventoRepository, midiaRepository,
                compartilhamentoRepository, usuarioRepository, processadorMidia, sessao, database);

        autenticacaoController = new AutenticacaoController(authService, sessao);
        usuarioController = new UsuarioController(usuarioService);
        eventoController = new EventoController(eventoService);
        midiaController = new MidiaController(midiaService);
        compartilhamentoController = new CompartilhamentoController(compartilhamentoService);
        contaController = new ContaController(contaService);
        exportacaoController = new ExportacaoController(exportacaoService);
    }

    /** Prepara diretórios, esquema do banco e (se configurado) os dados de demonstração. */
    public void inicializar() {
        config.prepararDiretorios();
        database.inicializarEsquema();
        midiaService.limparTemporarios();
        new DadosIniciais(usuarioRepository, eventoRepository, midiaRepository, compartilhamentoRepository,
                hasher, processadorMidia, database).carregarSeVazio(config.carregarDadosDemo());
    }

    public AppConfig config() {
        return config;
    }

    public Sessao sessao() {
        return sessao;
    }

    public AutenticacaoController autenticacao() {
        return autenticacaoController;
    }

    public UsuarioController usuarios() {
        return usuarioController;
    }

    public EventoController eventos() {
        return eventoController;
    }

    public MidiaController midias() {
        return midiaController;
    }

    public CompartilhamentoController compartilhamentos() {
        return compartilhamentoController;
    }

    public ContaController conta() {
        return contaController;
    }

    public ExportacaoController exportacao() {
        return exportacaoController;
    }
}
