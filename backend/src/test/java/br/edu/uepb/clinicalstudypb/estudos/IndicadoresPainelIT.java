package br.edu.uepb.clinicalstudypb.estudos;

import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.recrutamento.Candidato;
import br.edu.uepb.clinicalstudypb.recrutamento.RespostaConsentimento;
import br.edu.uepb.clinicalstudypb.recrutamento.SituacaoElegibilidade;
import br.edu.uepb.clinicalstudypb.usuarios.PerfilUsuario;
import br.edu.uepb.clinicalstudypb.usuarios.Usuario;
import jakarta.persistence.EntityManager;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.UUID;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Confere o painel (RF21) e o relatório PDF (RF22) com PostgreSQL real.
 * Os dados são preparados em um schema exclusivo e descartável.
 *
 * @author Luiz
 * @version 2.0
 * @since 26/11/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@EnabledIfEnvironmentVariable(named = "CLINICALSTUDYPB_TEST_DB_URL", matches = ".+")
class IndicadoresPainelIT {

    private static final String SCHEMA = "teste_painel_"
            + UUID.randomUUID().toString().replace("-", "");
    private static final String URL = "/estudos/{estudoId}/indicadores";
    private static final String URL_RELATORIO = "/estudos/{estudoId}/relatorio";

    @Autowired private EntityManager entidades;
    @Autowired private PlatformTransactionManager transacoes;
    @Autowired private MockMvc mvc;

    private UsuarioAutenticado pesquisador;
    private UsuarioAutenticado coordenador;
    private UsuarioAutenticado outroPesquisador;
    private UsuarioAutenticado outroCoordenador;
    private Long estudoId;
    private Long outroEstudoId;
    private Long estudoVazioId;
    private Long estudoEncerradoId;
    private Long estudoRecrutamentoId;
    private String[] dadosIndividuais;

    /**
     * Configura um schema independente no banco exclusivo de testes.
     *
     * @param propriedades propriedades do contexto Spring
     * @since 2.0
     */
    @DynamicPropertySource
    static void configurarBanco(DynamicPropertyRegistry propriedades) {
        try (var conexao = DriverManager.getConnection(
                System.getenv("CLINICALSTUDYPB_TEST_DB_URL"),
                System.getenv("CLINICALSTUDYPB_TEST_DB_USER"),
                System.getenv("CLINICALSTUDYPB_TEST_DB_PASSWORD"));
                var sql = conexao.createStatement()) {
            sql.execute("CREATE SCHEMA IF NOT EXISTS " + SCHEMA);
        } catch (SQLException erro) {
            throw new IllegalStateException("Não foi possível preparar o schema de testes do painel.", erro);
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
     * Prepara e confirma os registros antes de executar as requisições HTTP.
     * A transação do service não fica subordinada a uma transação do teste.
     *
     * @since 2.0
     */
    @BeforeAll
    void prepararDados() {
        new TransactionTemplate(transacoes).executeWithoutResult(transacao -> {
            Instant agora = Instant.now().truncatedTo(ChronoUnit.SECONDS);
            Usuario responsavel = conta(PerfilUsuario.PESQUISADOR);
            Usuario vinculado = conta(PerfilUsuario.COORDENADOR);
            Usuario responsavelExterno = conta(PerfilUsuario.PESQUISADOR);
            Usuario coordenadorExterno = conta(PerfilUsuario.COORDENADOR);

            Estudo estudo = estudo("Estudo do painel", responsavel, vinculado);
            Estudo externo = estudo("Outro estudo", responsavelExterno, coordenadorExterno);
            Estudo vazio = estudo("Estudo sem registros", responsavel, vinculado);
            Estudo encerrado = estudo("Estudo encerrado", responsavel, vinculado);
            Estudo recrutamento = estudo("Estudo em recrutamento", responsavel, vinculado);
            recrutamento.alterarEstado(EstadoEstudo.RECRUTAMENTO, null);
            for (SituacaoElegibilidade situacao : SituacaoElegibilidade.values()) {
                Candidato candidato = new Candidato(recrutamento, "Candidato " + situacao,
                        situacao.name() + "@example.test");
                candidato.atualizarElegibilidade(situacao);
                entidades.persist(candidato);
            }
            encerrado.alterarEstado(EstadoEstudo.ENCERRADO, "Encerramento antecipado");

            estudo.alterarEstado(EstadoEstudo.RECRUTAMENTO, null);
            estudo.alterarEstado(EstadoEstudo.EXECUCAO, null);
            externo.alterarEstado(EstadoEstudo.RECRUTAMENTO, null);
            externo.alterarEstado(EstadoEstudo.EXECUCAO, null);

            Participacao ativa = incluir(estudo, agora);
            Participacao retirada = incluir(estudo, agora);
            entidades.persist(new Candidato(estudo, "Candidato sem inclusão",
                    "candidato-pendente@example.test"));
            Participacao outra = incluir(externo, agora);

            Protocolo protocolo = new Protocolo(estudo, false);
            Protocolo protocoloExterno = new Protocolo(externo, false);
            entidades.persist(protocolo);
            entidades.persist(protocoloExterno);

            VisitaPrevista primeira = prevista(protocolo, 1);
            VisitaPrevista segunda = prevista(protocolo, 2);
            VisitaPrevista terceira = prevista(protocolo, 3);
            VisitaPrevista quarta = prevista(protocolo, 4);
            VisitaPrevista quinta = prevista(protocolo, 5);

            visita(retirada, primeira, agora.minus(2, ChronoUnit.DAYS),
                    SituacaoVisita.REALIZADA, null, vinculado, agora.minus(1, ChronoUnit.DAYS));
            retirada.registrarRetirada("Retirada solicitada", agora, vinculado);
            dadosIndividuais = new String[]{
                    ativa.getParticipante().getNome(), ativa.getParticipante().getEmail(),
                    retirada.getParticipante().getNome(), retirada.getParticipante().getEmail(),
                    "Candidato sem inclusão", "candidato-pendente@example.test",
                    "Retirada solicitada"};
            visita(ativa, segunda, agora.minus(1, ChronoUnit.DAYS),
                    SituacaoVisita.AGENDADA, null, vinculado, agora);
            visita(ativa, terceira, agora.plus(1, ChronoUnit.DAYS),
                    SituacaoVisita.AGENDADA, null, vinculado, agora);
            visita(ativa, quarta, agora.minus(1, ChronoUnit.DAYS),
                    SituacaoVisita.CANCELADA, "Cancelamento solicitado", vinculado, agora);
            visita(ativa, quinta, agora.minus(1, ChronoUnit.DAYS),
                    SituacaoVisita.AUSENTE, null, vinculado, agora);

            visita(outra, prevista(protocoloExterno, 1), agora.minus(1, ChronoUnit.DAYS),
                    SituacaoVisita.REALIZADA, null, coordenadorExterno, agora);
            visita(outra, prevista(protocoloExterno, 2), agora.plus(1, ChronoUnit.DAYS),
                    SituacaoVisita.AGENDADA, null, coordenadorExterno, agora);

            entidades.flush();
            estudoId = estudo.getId();
            outroEstudoId = externo.getId();
            estudoVazioId = vazio.getId();
            estudoEncerradoId = encerrado.getId();
            estudoRecrutamentoId = recrutamento.getId();
            pesquisador = new UsuarioAutenticado(responsavel);
            coordenador = new UsuarioAutenticado(vinculado);
            outroPesquisador = new UsuarioAutenticado(responsavelExterno);
            outroCoordenador = new UsuarioAutenticado(coordenadorExterno);
        });
    }

    /**
     * Confere os indicadores do estudo para o pesquisador responsável.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void pesquisadorConsultaContagensDoEstudo() throws Exception {
        conferirIndicadores(pesquisador, estudoId, 3, 2, 1, 1, 1, 2);
    }

    /**
     * Confere os mesmos indicadores para o coordenador vinculado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void coordenadorConsultaContagensDoEstudo() throws Exception {
        conferirIndicadores(coordenador, estudoId, 3, 2, 1, 1, 1, 2);
    }

    /**
     * Confere as contagens independentes do outro estudo.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void outroEstudoPossuiContagensIndependentes() throws Exception {
        conferirIndicadores(outroCoordenador, outroEstudoId, 1, 1, 1, 0, 1, 1);
    }

    /**
     * Confere o retorno zerado para um estudo acessível sem registros.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void estudoSemRegistrosRetornaZeros() throws Exception {
        conferirIndicadores(pesquisador, estudoVazioId, 0, 0, 0, 0, 0, 0);
    }

    /**
     * Confere todos os candidatos, independentemente da elegibilidade e sem inclusões.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void estudoEmRecrutamentoContaCandidatosSemInclusao() throws Exception {
        conferirIndicadores(pesquisador, estudoRecrutamentoId, 4, 0, 0, 0, 0, 0);
        conferirIndicadores(coordenador, estudoRecrutamentoId, 4, 0, 0, 0, 0, 0);
    }

    /**
     * Confere que estudos inexistentes retornam 404 para ambos os perfis autorizados.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void estudoInexistenteRetorna404() throws Exception {
        for (UsuarioAutenticado usuario : new UsuarioAutenticado[]{pesquisador, coordenador}) {
            mvc.perform(get(URL, Long.MAX_VALUE).with(user(usuario)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.codigo").value("RECURSO_NAO_ENCONTRADO"));
        }
    }

    /**
     * Confere o bloqueio de ambos os perfis sem vínculo com o estudo.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void usuariosSemVinculoRecebem404() throws Exception {
        for (UsuarioAutenticado usuario : new UsuarioAutenticado[]{outroPesquisador, outroCoordenador}) {
            mvc.perform(get(URL, estudoId).with(user(usuario)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.codigo").value("RECURSO_NAO_ENCONTRADO"));
        }
    }

    /**
     * Confere o relatório do pesquisador com as mesmas contagens do painel.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void pesquisadorBaixaRelatorioDoEstudo() throws Exception {
        conferirRelatorio(pesquisador, estudoId, "Estudo do painel", "Execução",
                3, 2, 1, 1, 1, 2);
    }

    /**
     * Confere o relatório do coordenador vinculado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void coordenadorBaixaRelatorioDoEstudo() throws Exception {
        conferirRelatorio(coordenador, estudoId, "Estudo do painel", "Execução",
                3, 2, 1, 1, 1, 2);
    }

    /**
     * Confere que os registros de outros estudos não entram no relatório.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void relatorioDeOutroEstudoPossuiContagensIndependentes() throws Exception {
        conferirRelatorio(outroCoordenador, outroEstudoId, "Outro estudo", "Execução",
                1, 1, 1, 0, 1, 1);
    }

    /**
     * Confere a geração do PDF de um estudo sem registros.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void relatorioDeEstudoSemRegistrosRetornaZeros() throws Exception {
        conferirRelatorio(pesquisador, estudoVazioId, "Estudo sem registros", "Planejamento",
                0, 0, 0, 0, 0, 0);
    }

    /**
     * Confere que o coordenador vinculado pode consultar um estudo encerrado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void coordenadorBaixaRelatorioDeEstudoEncerrado() throws Exception {
        conferirRelatorio(coordenador, estudoEncerradoId, "Estudo encerrado", "Encerrado",
                0, 0, 0, 0, 0, 0);
    }

    /**
     * Confere o relatório de recrutamento para os dois perfis autorizados.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void relatorioDeEstudoEmRecrutamentoContaCandidatosSemInclusao() throws Exception {
        conferirRelatorio(pesquisador, estudoRecrutamentoId, "Estudo em recrutamento",
                "Recrutamento", 4, 0, 0, 0, 0, 0);
        conferirRelatorio(coordenador, estudoRecrutamentoId, "Estudo em recrutamento",
                "Recrutamento", 4, 0, 0, 0, 0, 0);
    }

    /**
     * Confere que o PDF não expõe dados individuais dos registros do estudo.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void relatorioNaoExpoeDadosIndividuais() throws Exception {
        for (UsuarioAutenticado usuario : new UsuarioAutenticado[]{pesquisador, coordenador}) {
            var resposta = mvc.perform(get(URL_RELATORIO, estudoId).with(user(usuario))
                            .accept(MediaType.APPLICATION_PDF, MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PDF))
                    .andReturn().getResponse();
            byte[] arquivo = resposta.getContentAsByteArray();
            assertThat(resposta.getHeader(HttpHeaders.CONTENT_LENGTH))
                    .isEqualTo(String.valueOf(arquivo.length));
            try (var documento = Loader.loadPDF(arquivo)) {
                String texto = new PDFTextStripper().getText(documento);
                assertThat(texto).contains("Total de candidatos: 3", "Total de incluídos: 2")
                        .doesNotContain(dadosIndividuais);
            }
        }
    }

    /**
     * Confere que usuários sem vínculo e estudos inexistentes não retornam PDF.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void relatorioNaoDisponibilizaEstudoInacessivel() throws Exception {
        for (UsuarioAutenticado usuario : new UsuarioAutenticado[]{outroPesquisador, outroCoordenador}) {
            conferirRelatorioNaoEncontrado(usuario, estudoId);
        }
        conferirRelatorioNaoEncontrado(pesquisador, Long.MAX_VALUE);
        conferirRelatorioNaoEncontrado(coordenador, Long.MAX_VALUE);
    }

    /**
     * Remove apenas o schema temporário criado por esta classe.
     *
     * @throws SQLException quando ocorrer uma falha do tipo SQLException
     * @since 2.0
     */
    @AfterAll
    static void removerSchema() throws SQLException {
        try (var conexao = DriverManager.getConnection(
                System.getenv("CLINICALSTUDYPB_TEST_DB_URL"),
                System.getenv("CLINICALSTUDYPB_TEST_DB_USER"),
                System.getenv("CLINICALSTUDYPB_TEST_DB_PASSWORD"));
                var sql = conexao.createStatement()) {
            sql.execute("DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
        }
    }

    /**
     * Verifica o cenário de conferir Indicadores e o resultado esperado.
     *
     * @param usuario valor de usuario
     * @param id identificador do registro
     * @param candidatos valor de candidatos
     * @param incluidos valor de incluidos
     * @param ativos valor de ativos
     * @param retirados valor de retirados
     * @param realizadas valor de realizadas
     * @param pendentes valor de pendentes
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    private void conferirIndicadores(UsuarioAutenticado usuario, Long id,
            int candidatos, int incluidos, int ativos, int retirados,
            int realizadas, int pendentes) throws Exception {
        assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
        mvc.perform(get(URL, id).with(user(usuario)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estudoId").value(id.intValue()))
                .andExpect(jsonPath("$.totalCandidatos").value(candidatos))
                .andExpect(jsonPath("$.totalIncluidos").value(incluidos))
                .andExpect(jsonPath("$.participantesAtivos").value(ativos))
                .andExpect(jsonPath("$.participantesRetirados").value(retirados))
                .andExpect(jsonPath("$.visitasRealizadas").value(realizadas))
                .andExpect(jsonPath("$.visitasPendentes").value(pendentes));
    }

    /**
     * Verifica o cenário de conferir Relatorio e o resultado esperado.
     *
     * @param usuario valor de usuario
     * @param id identificador do registro
     * @param titulo valor de titulo
     * @param estado valor de estado
     * @param candidatos valor de candidatos
     * @param incluidos valor de incluidos
     * @param ativos valor de ativos
     * @param retirados valor de retirados
     * @param realizadas valor de realizadas
     * @param pendentes valor de pendentes
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    private void conferirRelatorio(UsuarioAutenticado usuario, Long id, String titulo,
            String estado, int candidatos, int incluidos, int ativos, int retirados,
            int realizadas, int pendentes) throws Exception {
        conferirIndicadores(usuario, id, candidatos, incluidos, ativos, retirados, realizadas, pendentes);

        Instant antes = Instant.now();
        byte[] arquivo = mvc.perform(get(URL_RELATORIO, id).with(user(usuario))
                        .accept(MediaType.APPLICATION_PDF, MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PDF))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"relatorio-estudo-" + id + ".pdf\""))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL,
                        org.hamcrest.Matchers.containsString("no-store")))
                .andReturn().getResponse().getContentAsByteArray();
        Instant depois = Instant.now();

        try (var documento = Loader.loadPDF(arquivo)) {
            assertThat(documento.getNumberOfPages()).isPositive();
            String texto = new PDFTextStripper().getText(documento);
            var linhas = texto.lines().map(String::strip).toList();
            assertThat(linhas).contains(
                    "ClinicalStudyPB - Relatório do estudo",
                    "Identificador do estudo: " + id,
                    "Título: " + titulo,
                    "Estado: " + estado,
                    "Total de candidatos: " + candidatos,
                    "Total de incluídos: " + incluidos,
                    "Participantes ativos: " + ativos,
                    "Participantes retirados: " + retirados,
                    "Visitas realizadas: " + realizadas,
                    "Visitas pendentes: " + pendentes);
            String prefixo = "Data de geração: ";
            String linhaData = linhas.stream().filter(linha -> linha.startsWith(prefixo))
                    .findFirst().orElseThrow();
            var formato = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm '(UTC)'", Locale.ROOT)
                    .withResolverStyle(ResolverStyle.STRICT);
            Instant data = LocalDateTime.parse(linhaData.substring(prefixo.length()), formato)
                    .toInstant(ZoneOffset.UTC);
            assertThat(data).isBetween(antes.truncatedTo(ChronoUnit.MINUTES),
                    depois.truncatedTo(ChronoUnit.MINUTES));
        }
    }

    /**
     * Verifica o cenário de conferir Relatorio Nao Encontrado e o resultado esperado.
     *
     * @param usuario valor de usuario
     * @param id identificador do registro
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    private void conferirRelatorioNaoEncontrado(UsuarioAutenticado usuario, Long id) throws Exception {
        mvc.perform(get(URL_RELATORIO, id).with(user(usuario))
                        .accept(MediaType.APPLICATION_PDF, MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(header().doesNotExist(HttpHeaders.CONTENT_DISPOSITION))
                .andExpect(jsonPath("$.codigo").value("RECURSO_NAO_ENCONTRADO"));
    }

    /**
     * Verifica o cenário de conta e o resultado esperado.
     *
     * @param perfil valor de perfil
     * @return resultado da operação
     * @since 2.0
     */
    private Usuario conta(PerfilUsuario perfil) {
        Usuario usuario = new Usuario("Teste " + perfil, UUID.randomUUID() + "@example.test",
                "hash-ficticio", perfil);
        entidades.persist(usuario);
        return usuario;
    }

    /**
     * Verifica o cenário de estudo e o resultado esperado.
     *
     * @param titulo valor de titulo
     * @param responsavel valor de responsavel
     * @param coordenador valor de coordenador
     * @return resultado da operação
     * @since 2.0
     */
    private Estudo estudo(String titulo, Usuario responsavel, Usuario coordenador) {
        Estudo estudo = new Estudo(titulo, "Objetivo fictício", responsavel,
                LocalDate.now().minusDays(30), LocalDate.now().plusDays(30), 10);
        estudo.atribuirCoordenador(coordenador);
        entidades.persist(estudo);
        return estudo;
    }

    /**
     * Verifica o cenário de incluir e o resultado esperado.
     *
     * @param estudo estudo relacionado à operação
     * @param agora valor de agora
     * @return resultado da operação
     * @since 2.0
     */
    private Participacao incluir(Estudo estudo, Instant agora) {
        Usuario participante = conta(PerfilUsuario.PARTICIPANTE);
        Candidato candidato = new Candidato(estudo, participante.getNome(), participante.getEmail());
        candidato.atualizarElegibilidade(SituacaoElegibilidade.ELEGIVEL);
        candidato.registrarConsentimento(RespostaConsentimento.ACEITOU);
        entidades.persist(candidato);
        Participacao participacao = new Participacao(candidato, participante, agora.minus(3, ChronoUnit.DAYS));
        entidades.persist(participacao);
        return participacao;
    }

    /**
     * Verifica o cenário de prevista e o resultado esperado.
     *
     * @param protocolo valor de protocolo
     * @param ordem posição na sequência
     * @return resultado da operação
     * @since 2.0
     */
    private VisitaPrevista prevista(Protocolo protocolo, int ordem) {
        VisitaPrevista prevista = new VisitaPrevista(protocolo, "Visita " + ordem, null, ordem);
        entidades.persist(prevista);
        return prevista;
    }

    /**
     * Verifica o cenário de visita e o resultado esperado.
     *
     * @param participacao participação relacionada à operação
     * @param prevista valor de prevista
     * @param data valor de data
     * @param situacao situação usada na operação
     * @param motivo motivo informado para a operação
     * @param coordenador valor de coordenador
     * @param registro valor de registro
     * @since 2.0
     */
    private void visita(Participacao participacao, VisitaPrevista prevista, Instant data,
            SituacaoVisita situacao, String motivo, Usuario coordenador, Instant registro) {
        VisitaAgendada visita = new VisitaAgendada(participacao, prevista, data);
        if (situacao != SituacaoVisita.AGENDADA) {
            visita.registrarSituacao(situacao, motivo, coordenador, registro);
        }
        entidades.persist(visita);
    }
}
