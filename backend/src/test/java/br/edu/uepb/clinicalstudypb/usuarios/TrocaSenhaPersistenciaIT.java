package br.edu.uepb.clinicalstudypb.usuarios;

import br.edu.uepb.clinicalstudypb.usuarios.repository.UsuarioRepository;
import br.edu.uepb.clinicalstudypb.usuarios.service.UsuarioService;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifica a evolução do banco e a troca obrigatória de senha com PostgreSQL real.
 * Cada execução utiliza schemas exclusivos e requisições com os filtros reais.
 *
 * @author Luiz
 * @version 2.0
 * @since 05/12/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@EnabledIfEnvironmentVariable(named = "CLINICALSTUDYPB_TEST_DB_URL", matches = ".+")
class TrocaSenhaPersistenciaIT {

    private static final String SCHEMA = "teste_senha_" + UUID.randomUUID().toString().replace("-", "");
    private static final String SENHA_DEMO = "Demo@123";
    private static final String SENHA_INICIAL = "Inicial-ficticia-123";
    private static final String SENHA_NOVA = "Nova-ficticia-456";

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private PasswordEncoder senhas;
    @Autowired private UsuarioService servicoUsuarios;

    /**
     * Configura um schema independente, conforme o padrão dos testes de persistência.
     *
     * @param propriedades propriedades do contexto Spring
     * @since 2.0
     */
    @DynamicPropertySource
    static void configurarBanco(DynamicPropertyRegistry propriedades) {
        try (var conexao = conectar(); var sql = conexao.createStatement()) {
            sql.execute("CREATE SCHEMA IF NOT EXISTS " + SCHEMA);
        } catch (SQLException erro) {
            throw new IllegalStateException("Não foi possível preparar o schema de troca de senha.", erro);
        }
        propriedades.add("spring.datasource.url", () -> System.getenv("CLINICALSTUDYPB_TEST_DB_URL"));
        propriedades.add("spring.datasource.username", () -> System.getenv("CLINICALSTUDYPB_TEST_DB_USER"));
        propriedades.add("spring.datasource.password", () -> System.getenv("CLINICALSTUDYPB_TEST_DB_PASSWORD"));
        propriedades.add("spring.datasource.hikari.schema", () -> SCHEMA);
        propriedades.add("spring.flyway.schemas", () -> SCHEMA);
        propriedades.add("spring.flyway.default-schema", () -> SCHEMA);
        propriedades.add("spring.jpa.properties.hibernate.default_schema", () -> SCHEMA);
    }

    /**
     * Verifica a migração de uma V13 com contas existentes e o padrão para novas inserções SQL.
     *
     * @throws SQLException se a criação do schema temporário ou a execução das instruções SQL falhar
     * @since 2.0
     */
    @Test
    void migraV13PreservandoContasEAplicaPadraoFalse() throws SQLException {
        String schema = SCHEMA + "_v13";
        try (var conexao = conectar(); var sql = conexao.createStatement()) {
            try {
                flyway(schema).target("13").load().migrate();
                sql.execute("SET search_path TO " + schema);
                assertThat(sql.executeUpdate("""
                        INSERT INTO usuarios (nome, email, senha_hash, perfil)
                        VALUES ('Conta anterior', 'anterior@example.test', 'hash-ficticio', 'PESQUISADOR')
                        """)).isEqualTo(1);
                long quantidade;
                try (var linhas = sql.executeQuery("SELECT COUNT(*) FROM usuarios")) {
                    assertThat(linhas.next()).isTrue();
                    quantidade = linhas.getLong(1);
                }
                flyway(schema).load().migrate();
                try (var linhas = sql.executeQuery("""
                        SELECT COUNT(*), COUNT(*) FILTER (WHERE deve_trocar_senha = FALSE)
                        FROM usuarios
                        """)) {
                    assertThat(linhas.next()).isTrue();
                    assertThat(linhas.getLong(1)).isEqualTo(quantidade);
                    assertThat(linhas.getLong(2)).isEqualTo(quantidade);
                }
                try (var linhas = sql.executeQuery("""
                        SELECT nome, senha_hash FROM usuarios WHERE email = 'anterior@example.test'
                        """)) {
                    assertThat(linhas.next()).isTrue();
                    assertThat(linhas.getString("nome")).isEqualTo("Conta anterior");
                    assertThat(linhas.getString("senha_hash")).isEqualTo("hash-ficticio");
                }
                try (var linhas = sql.executeQuery("""
                        SELECT data_type, is_nullable FROM information_schema.columns
                        WHERE table_schema = current_schema() AND table_name = 'usuarios'
                          AND column_name = 'deve_trocar_senha'
                        """)) {
                    assertThat(linhas.next()).isTrue();
                    assertThat(linhas.getString("data_type")).isEqualTo("boolean");
                    assertThat(linhas.getString("is_nullable")).isEqualTo("NO");
                }
                sql.executeUpdate("""
                        INSERT INTO usuarios (nome, email, senha_hash, perfil)
                        VALUES ('Conta SQL', 'nova-sql@example.test', 'hash-ficticio', 'PESQUISADOR')
                        """);
                try (var linhas = sql.executeQuery("""
                        SELECT deve_trocar_senha FROM usuarios WHERE email = 'nova-sql@example.test'
                        """)) {
                    assertThat(linhas.next()).isTrue();
                    assertThat(linhas.getBoolean(1)).isFalse();
                    assertThat(linhas.wasNull()).isFalse();
                }
                assertThat(flyway(schema).load().migrate().migrationsExecuted).isZero();
            } finally {
                sql.execute("SET search_path TO public");
                sql.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
            }
        }
    }

    /**
     * Confirma que as quatro contas fictícias mantêm acesso normal após a migração.
     *
     * @param prefixo prefixo do e-mail de demonstração
     * @param rota rota protegida permitida para o perfil
     * @throws Exception se a requisição falhar
     * @since 2.0
     */
    @ParameterizedTest
    @CsvSource({"admin,/usuarios", "pesquisador,/estudos", "coordenador,/estudos", "participante,/participante/estudos"})
    void contasDemonstracaoContinuamSemBloqueio(String prefixo, String rota) throws Exception {
        String email = prefixo + "@clinicalstudypb.test";
        assertThat(conta(email).isDeveTrocarSenha()).isFalse();
        MockHttpSession sessao = entrar(email, SENHA_DEMO, false);
        mvc.perform(get(rota).session(sessao)).andExpect(status().isOk());
        mvc.perform(get("/auth/sessao").session(sessao)).andExpect(status().isOk())
                .andExpect(jsonPath("$.deveTrocarSenha").value(false));
    }

    /**
     * Confere cadastro, login, bloqueio, troca persistida e liberação na mesma sessão.
     * As transações do service são efetivamente confirmadas no banco.
     *
     * @throws Exception se a requisição falhar
     * @since 2.0
     */
    @Test
    void cadastraBloqueiaEAlteraSenhaNaMesmaSessao() throws Exception {
        String email = "primeiro-acesso@example.test";
        MockHttpSession admin = entrar("admin@clinicalstudypb.test", SENHA_DEMO, false);
        mvc.perform(comCsrf(post("/usuarios"), admin).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("nome", "Pessoa fictícia", "email", email,
                                "senha", SENHA_INICIAL, "perfil", "PESQUISADOR"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.deveTrocarSenha").doesNotExist());
        Usuario cadastrada = conta(email);
        assertThat(cadastrada.isDeveTrocarSenha()).isTrue();
        String hashInicial = cadastrada.getSenhaHash();
        assertThat(senhas.matches(SENHA_INICIAL, hashInicial)).isTrue();

        MockHttpSession sessao = entrar(email, SENHA_INICIAL, true);
        String idSessao = sessao.getId();
        mvc.perform(get("/estudos").session(sessao)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("TROCA_SENHA_OBRIGATORIA"));
        mvc.perform(get("/auth/sessao").session(sessao)).andExpect(status().isOk())
                .andExpect(jsonPath("$.deveTrocarSenha").value(true));

        mvc.perform(comCsrf(put("/auth/senha"), sessao).contentType(MediaType.APPLICATION_JSON)
                        .content(corpoSenha("senha-incorreta", SENHA_NOVA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("SENHA_ATUAL_INCORRETA"));
        assertThat(conta(email).getSenhaHash()).isEqualTo(hashInicial);
        assertThat(conta(email).isDeveTrocarSenha()).isTrue();

        mvc.perform(comCsrf(put("/auth/senha"), sessao).contentType(MediaType.APPLICATION_JSON)
                        .content(corpoSenha(SENHA_INICIAL, SENHA_NOVA)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.deveTrocarSenha").value(false))
                .andExpect(jsonPath("$.senhaHash").doesNotExist());
        Usuario atualizada = conta(email);
        assertThat(atualizada.isDeveTrocarSenha()).isFalse();
        assertThat(atualizada.getSenhaHash()).isNotEqualTo(hashInicial);
        assertThat(senhas.matches(SENHA_NOVA, atualizada.getSenhaHash())).isTrue();
        assertThat(senhas.matches(SENHA_INICIAL, atualizada.getSenhaHash())).isFalse();
        assertThat(sessao.getId()).isEqualTo(idSessao);
        mvc.perform(get("/estudos").session(sessao)).andExpect(status().isOk());
        mvc.perform(get("/auth/sessao").session(sessao)).andExpect(status().isOk())
                .andExpect(jsonPath("$.deveTrocarSenha").value(false));

        mvc.perform(comCsrf(post("/auth/login"), new MockHttpSession()).contentType(MediaType.APPLICATION_JSON)
                        .content(credenciais(email, SENHA_INICIAL)))
                .andExpect(status().isUnauthorized());
        entrar(email, SENHA_NOVA, false);
    }

    /**
     * Garante que a mudança de situação não restaure um hash nem uma pendência antigos.
     * Mantém uma alteração de senha não confirmada até a operação administrativa
     * ficar bloqueada no PostgreSQL, reproduzindo a disputa pela mesma conta.
     *
     * @param reativar true para reativação; false para desativação
     * @throws Exception se a execução concorrente for interrompida, falhar ou exceder o tempo limite
     * @since 2.0
     */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void alteracaoDeSituacaoPreservaSenhaConcorrente(boolean reativar) throws Exception {
        String email = "concorrencia-" + reativar + "@example.test";
        Usuario usuario = new Usuario("Conta concorrente", email,
                senhas.encode(SENHA_INICIAL), PerfilUsuario.PESQUISADOR);
        usuario.exigirTrocaDeSenha();
        if (reativar) {
            usuario.desativar();
        }
        Long id = usuarios.saveAndFlush(usuario).getId();
        String hashNovo = senhas.encode(SENHA_NOVA);

        var executor = Executors.newSingleThreadExecutor();
        try (var conexao = conectar()) {
            conexao.setAutoCommit(false);
            try {
                // Simula a escrita da troca de senha enquanto mantém o bloqueio da linha.
                try (var atualizacao = conexao.prepareStatement("UPDATE " + SCHEMA
                        + ".usuarios SET senha_hash = ?, deve_trocar_senha = FALSE WHERE id = ?")) {
                    atualizacao.setString(1, hashNovo);
                    atualizacao.setLong(2, id);
                    assertThat(atualizacao.executeUpdate()).isEqualTo(1);
                }
                var alteracao = executor.submit(() -> {
                    if (reativar) {
                        servicoUsuarios.reativar(id);
                    } else {
                        servicoUsuarios.desativar(id);
                    }
                });

                // Aguarda a disputa real pelo bloqueio, sem depender de um atraso fixo.
                long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
                boolean aguardando = false;
                try (var sql = conexao.createStatement()) {
                    do {
                        try (var linhas = sql.executeQuery("""
                                SELECT EXISTS (
                                    SELECT 1 FROM pg_locks
                                    WHERE NOT granted AND pid <> pg_backend_pid()
                                      AND pg_backend_pid() = ANY(pg_blocking_pids(pid))
                                )
                                """)) {
                            linhas.next();
                            aguardando = linhas.getBoolean(1);
                        }
                        if (!aguardando) {
                            Thread.sleep(25);
                        }
                    } while (!aguardando && System.nanoTime() < limite);
                }
                assertThat(aguardando).as("Operação administrativa aguardou o bloqueio").isTrue();

                conexao.commit();
                alteracao.get(15, TimeUnit.SECONDS);
            } finally {
                conexao.rollback();
            }
        } finally {
            executor.shutdownNow();
            assertThat(executor.awaitTermination(15, TimeUnit.SECONDS)).isTrue();
        }

        Usuario atualizada = conta(email);
        assertThat(atualizada.isAtivo()).isEqualTo(reativar);
        assertThat(atualizada.isDeveTrocarSenha()).isFalse();
        assertThat(atualizada.getSenhaHash()).isEqualTo(hashNovo);
        assertThat(senhas.matches(SENHA_NOVA, atualizada.getSenhaHash())).isTrue();
        assertThat(senhas.matches(SENHA_INICIAL, atualizada.getSenhaHash())).isFalse();
    }

    /**
     * Remove somente o schema temporário criado por esta classe.
     *
     * @throws SQLException se a remoção do schema falhar
     * @since 2.0
     */
    @AfterAll
    static void removerSchema() throws SQLException {
        try (var conexao = conectar(); var sql = conexao.createStatement()) {
            sql.execute("DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
        }
    }

    /**
     * Abre conexão direta com o PostgreSQL isolado dos testes.
     *
     * @return conexão para operações SQL auxiliares
     * @throws SQLException se não for possível conectar ao banco
     * @since 2.0
     */
    private static Connection conectar() throws SQLException {
        return DriverManager.getConnection(System.getenv("CLINICALSTUDYPB_TEST_DB_URL"),
                System.getenv("CLINICALSTUDYPB_TEST_DB_USER"), System.getenv("CLINICALSTUDYPB_TEST_DB_PASSWORD"));
    }

    /**
     * Configura o Flyway para aplicar migrações no schema informado.
     *
     * @param schema schema isolado do cenário
     * @return configuração do Flyway para o banco de testes
     * @since 2.0
     */
    private static org.flywaydb.core.api.configuration.FluentConfiguration flyway(String schema) {
        return Flyway.configure().dataSource(System.getenv("CLINICALSTUDYPB_TEST_DB_URL"),
                System.getenv("CLINICALSTUDYPB_TEST_DB_USER"), System.getenv("CLINICALSTUDYPB_TEST_DB_PASSWORD"))
                .schemas(schema).defaultSchema(schema);
    }

    /**
     * Localiza uma conta persistida pelo e-mail.
     *
     * @param email e-mail usado na busca
     * @return conta encontrada
     * @since 2.0
     */
    private Usuario conta(String email) {
        return usuarios.buscarPorEmail(email).orElseThrow();
    }

    /**
     * Autentica uma conta e confirma o estado de pendência exposto pela sessão.
     *
     * @param email e-mail da conta
     * @param senha senha usada na autenticação
     * @param pendencia estado de troca obrigatória esperado
     * @return sessão autenticada
     * @throws Exception se a autenticação falhar
     * @since 2.0
     */
    private MockHttpSession entrar(String email, String senha, boolean pendencia) throws Exception {
        MockHttpSession sessao = new MockHttpSession();
        mvc.perform(comCsrf(post("/auth/login"), sessao).contentType(MediaType.APPLICATION_JSON)
                        .content(credenciais(email, senha)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.deveTrocarSenha").value(pendencia));
        return sessao;
    }

    /**
     * Acrescenta à requisição o token CSRF obtido para a sessão.
     *
     * @param requisicao requisição HTTP que receberá o token
     * @param sessao sessão usada para obter o token
     * @return requisição com sessão e cabeçalho CSRF
     * @throws Exception se a obtenção do token falhar
     * @since 2.0
     */
    private MockHttpServletRequestBuilder comCsrf(MockHttpServletRequestBuilder requisicao,
            MockHttpSession sessao) throws Exception {
        var resultado = mvc.perform(get("/auth/csrf").session(sessao)).andExpect(status().isOk()).andReturn();
        var token = json.readTree(resultado.getResponse().getContentAsString());
        return requisicao.session(sessao).header(token.get("headerName").asText(), token.get("token").asText());
    }

    /**
     * Serializa as credenciais usadas no login.
     *
     * @param email e-mail da conta
     * @param senha senha da conta
     * @return objeto JSON de credenciais
     * @since 2.0
     */
    private String credenciais(String email, String senha) {
        return json.writeValueAsString(Map.of("email", email, "senha", senha));
    }

    /**
     * Serializa as senhas atual e nova para a operação de troca.
     *
     * @param atual senha atual da conta
     * @param nova senha desejada
     * @return objeto JSON para a troca de senha
     * @since 2.0
     */
    private String corpoSenha(String atual, String nova) {
        return json.writeValueAsString(Map.of("senhaAtual", atual, "novaSenha", nova));
    }
}
