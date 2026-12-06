
package br.edu.uepb.clinicalstudypb.recrutamento.api;

import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.ConfiguracaoSeguranca;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.RespostaErroSeguranca;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.Criterio;
import br.edu.uepb.clinicalstudypb.estudos.EstadoEstudo;
import br.edu.uepb.clinicalstudypb.estudos.Estudo;
import br.edu.uepb.clinicalstudypb.estudos.Protocolo;
import br.edu.uepb.clinicalstudypb.estudos.TipoCriterio;
import br.edu.uepb.clinicalstudypb.estudos.repository.CriterioRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.EstudoRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.ProtocoloRepository;
import br.edu.uepb.clinicalstudypb.recrutamento.Candidato;
import br.edu.uepb.clinicalstudypb.recrutamento.RespostaCriterio;
import br.edu.uepb.clinicalstudypb.recrutamento.SituacaoElegibilidade;
import br.edu.uepb.clinicalstudypb.recrutamento.repository.AvaliacaoElegibilidadeRepository;
import br.edu.uepb.clinicalstudypb.recrutamento.repository.CandidatoRepository;
import br.edu.uepb.clinicalstudypb.recrutamento.repository.RespostaElegibilidadeRepository;
import br.edu.uepb.clinicalstudypb.recrutamento.service.AvaliacaoElegibilidadeService;
import br.edu.uepb.clinicalstudypb.usuarios.PerfilUsuario;
import br.edu.uepb.clinicalstudypb.usuarios.Usuario;
import br.edu.uepb.clinicalstudypb.usuarios.repository.UsuarioRepository;
import br.edu.uepb.clinicalstudypb.usuarios.service.AutenticacaoService;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.LinkedHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.inOrder;

/**
 * Agrupa verificações automatizadas de avaliacao elegibilidade controller test.
 *
 * @author Luiz
 * @version 1.0
 * @since 04/11/2026
 */
@WebMvcTest(AvaliacaoElegibilidadeController.class)
@Import({
        ConfiguracaoSeguranca.class,
        RespostaErroSeguranca.class,
        AutenticacaoService.class,
        AvaliacaoElegibilidadeService.class
})
class AvaliacaoElegibilidadeControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @MockitoBean
    private br.edu.uepb.clinicalstudypb.estudos.repository.ParticipacaoRepository participacoes;

    @MockitoBean
    private UsuarioRepository usuarios;

    @MockitoBean
    private EstudoRepository estudos;

    @MockitoBean
    private ProtocoloRepository protocolos;

    @MockitoBean
    private CriterioRepository criterios;

    @MockitoBean
    private CandidatoRepository candidatos;

    @MockitoBean
    private AvaliacaoElegibilidadeRepository avaliacoes;

    @MockitoBean
    private RespostaElegibilidadeRepository respostas;

    private final Map<Long, Usuario> contas = new LinkedHashMap<>();

    private Estudo estudo;
    private Candidato candidato;
    private Criterio inclusao;
    private Criterio exclusao;

    private static final String URL =
            "/estudos/10/candidatos/40/elegibilidade";

    // <-------------------PREPARAÇÃO DOS TESTES------------------->

    /**
     * Verifica o cenário de preparar Dados e o resultado esperado.
     *
     * @since 1.0
     */
    @BeforeEach
    void prepararDados() {
        conta(1, PerfilUsuario.PESQUISADOR);
        conta(2, PerfilUsuario.COORDENADOR);
        conta(3, PerfilUsuario.COORDENADOR);

        LocalDate data = LocalDate.of(2026, 11, 1);

        estudo = new Estudo(
                "Estudo de teste",
                "Objetivo",
                contas.get(1L),
                data,
                data,
                10
        );

        ReflectionTestUtils.setField(estudo, "id", 10L);
        estudo.atribuirCoordenador(contas.get(2L));

        ReflectionTestUtils.setField(
                estudo, "estado", EstadoEstudo.RECRUTAMENTO
        );

        candidato = new Candidato(
                estudo,
                "Maria Silva",
                "maria@example.test"
        );

        ReflectionTestUtils.setField(candidato, "id", 40L);

        Protocolo protocolo = new Protocolo(estudo, false);
        ReflectionTestUtils.setField(protocolo, "id", 20L);

        inclusao = new Criterio(
                protocolo,
                TipoCriterio.INCLUSAO,
                "Ter disponibilidade para as visitas."
        );
        ReflectionTestUtils.setField(inclusao, "id", 30L);

        exclusao = new Criterio(
                protocolo,
                TipoCriterio.EXCLUSAO,
                "Participar de outro estudo."
        );
        ReflectionTestUtils.setField(exclusao, "id", 31L);

        // Simula o bloqueio das contas durante a avaliação.
        when(usuarios.bloquearPorIds(anyList()))
                .thenAnswer(i -> {
                List<Long> ids = i.getArgument(0);

                return ids.stream()
                        .map(contas::get)
                        .filter(conta -> conta != null)
                        .toList();
                });

        conta(4, PerfilUsuario.PESQUISADOR);
        // Simula a busca de usuários pelo filtro de autenticação.
        when(usuarios.findById(anyLong()))
                .thenAnswer(i -> Optional.ofNullable(
                        contas.get(i.getArgument(0))
                ));
        when(estudos.findByIdAndResponsavelId(10L, 1L))
                .thenReturn(Optional.of(estudo));

        when(estudos.findByIdAndCoordenadorId(anyLong(), anyLong()))
                .thenAnswer(i ->
                        i.<Long>getArgument(0).equals(10L)
                                && i.<Long>getArgument(1).equals(2L)
                                ? Optional.of(estudo)
                                : Optional.empty()
                );

        when(estudos.bloquearPorIdECoordenadorId(anyLong(), anyLong()))
                .thenAnswer(i ->
                        i.<Long>getArgument(0).equals(10L)
                                && i.<Long>getArgument(1).equals(2L)
                                ? Optional.of(estudo)
                                : Optional.empty()
                );

        when(candidatos.findById(40L))
                .thenReturn(Optional.of(candidato));

        when(protocolos.findByEstudoId(10L))
                .thenReturn(Optional.of(protocolo));

        when(criterios.findByProtocoloIdOrderByIdAsc(20L))
                .thenReturn(List.of(inclusao, exclusao));

        when(avaliacoes.save(any()))
                .thenAnswer(i -> {
                    var avaliacao = i.getArgument(0);
                    ReflectionTestUtils.setField(
                            avaliacao, "id", 50L
                    );
                    return avaliacao;
                });
    }

    // <-------------------CONSULTA------------------->

    /**
     * Verifica o cenário de consulta Candidato Ainda Nao Avaliado e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 1.0
     */
    @Test
    void consultaCandidatoAindaNaoAvaliado() throws Exception {
        mvc.perform(como(2, get(URL)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.candidato.id").value(40))
                .andExpect(jsonPath("$.situacao")
                        .value("NAO_AVALIADO"))
                .andExpect(jsonPath("$.itens.length()").value(2))
                .andExpect(jsonPath("$.itens[0].criterioId")
                        .value(30))
                .andExpect(jsonPath("$.itens[1].criterioId")
                        .value(31))
                .andExpect(jsonPath("$.avaliadoPor").isEmpty())
                .andExpect(jsonPath("$.avaliadoEm").isEmpty());
    }

    /**
     * Verifica o cenário de consulta Candidato Sem Protocolo e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 1.0
     */
    @Test
    void consultaCandidatoSemProtocolo() throws Exception {
        when(protocolos.findByEstudoId(10L))
                .thenReturn(Optional.empty());

        mvc.perform(como(2, get(URL)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao")
                        .value("NAO_AVALIADO"))
                .andExpect(jsonPath("$.itens.length()")
                        .value(0));
    }

    // <-------------------AVALIAÇÃO ELEGÍVEL------------------->

    /**
     * Verifica o cenário de considera Elegivel Quando Todos Criterios Sao Validos e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 1.0
     */
    @Test
    void consideraElegivelQuandoTodosCriteriosSaoValidos()
            throws Exception {

        var entrada = new AvaliacaoElegibilidadeEntrada(List.of(
                new RespostaCriterioEntrada(
                        30L, RespostaCriterio.ATENDIDO
                ),
                new RespostaCriterioEntrada(
                        31L, RespostaCriterio.AUSENTE
                )
        ));

        mvc.perform(como(2, put(URL))
                        .content(json.writeValueAsString(entrada)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("ELEGIVEL"))
                .andExpect(jsonPath("$.candidato.elegibilidade")
                        .value("ELEGIVEL"))
                .andExpect(jsonPath("$.avaliadoPor")
                        .value("Pessoa 2"))
                .andExpect(jsonPath("$.avaliadoEm").exists());

        assertThat(candidato.getElegibilidade())
                .isEqualTo(SituacaoElegibilidade.ELEGIVEL);
    }

    // <-------------------AVALIAÇÃO INCOMPLETA------------------->

    /**
     * Verifica o cenário de permite Salvar Avaliacao Incompleta e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 1.0
     */
    @Test
    void permiteSalvarAvaliacaoIncompleta() throws Exception {
        var entrada = new AvaliacaoElegibilidadeEntrada(List.of(
                new RespostaCriterioEntrada(
                        30L, RespostaCriterio.ATENDIDO
                ),
                new RespostaCriterioEntrada(31L, null)
        ));

        mvc.perform(como(2, put(URL))
                        .content(json.writeValueAsString(entrada)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao")
                        .value("INCOMPLETA"))
                .andExpect(jsonPath("$.itens[0].resposta")
                        .value("ATENDIDO"))
                .andExpect(jsonPath("$.itens[1].resposta")
                        .isEmpty());
    }

    // <-------------------AVALIAÇÃO INELEGÍVEL------------------->

    /**
     * Verifica o cenário de considera Inelegivel Quando Inclusao Nao Foi Atendida e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 1.0
     */
    @Test
    void consideraInelegivelQuandoInclusaoNaoFoiAtendida()
            throws Exception {

        var entrada = new AvaliacaoElegibilidadeEntrada(List.of(
                new RespostaCriterioEntrada(
                        30L, RespostaCriterio.NAO_ATENDIDO
                ),
                new RespostaCriterioEntrada(
                        31L, RespostaCriterio.AUSENTE
                )
        ));

        mvc.perform(como(2, put(URL))
                        .content(json.writeValueAsString(entrada)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao")
                        .value("INELEGIVEL"));
    }

    /**
     * Verifica o cenário de considera Inelegivel Quando Exclusao Esta Presente e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 1.0
     */
    @Test
    void consideraInelegivelQuandoExclusaoEstaPresente()
            throws Exception {

        var entrada = new AvaliacaoElegibilidadeEntrada(List.of(
                new RespostaCriterioEntrada(
                        30L, RespostaCriterio.ATENDIDO
                ),
                new RespostaCriterioEntrada(
                        31L, RespostaCriterio.PRESENTE
                )
        ));

        mvc.perform(como(2, put(URL))
                        .content(json.writeValueAsString(entrada)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao")
                        .value("INELEGIVEL"));
    }

    /**
     * Verifica o cenário de mantem Incompleta Mesmo Com Criterio Reprovado e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 1.0
     */
    @Test
    void mantemIncompletaMesmoComCriterioReprovado()
            throws Exception {

        var entrada = new AvaliacaoElegibilidadeEntrada(List.of(
                new RespostaCriterioEntrada(
                        30L, RespostaCriterio.NAO_ATENDIDO
                ),
                new RespostaCriterioEntrada(31L, null)
        ));

        mvc.perform(como(2, put(URL))
                        .content(json.writeValueAsString(entrada)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao")
                        .value("INCOMPLETA"));
    }

    // <-------------------VALIDAÇÕES------------------->

    /**
     * Verifica o cenário de recusa Avaliacao Sem Nenhuma Resposta e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 1.0
     */
    @Test
    void recusaAvaliacaoSemNenhumaResposta() throws Exception {
        var entrada = new AvaliacaoElegibilidadeEntrada(List.of(
                new RespostaCriterioEntrada(30L, null),
                new RespostaCriterioEntrada(31L, null)
        ));

        mvc.perform(como(2, put(URL))
                        .content(json.writeValueAsString(entrada)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo")
                        .value("VALIDACAO_INVALIDA"));

        verify(avaliacoes, never()).save(any());
    }

    /**
     * Verifica o cenário de recusa Resposta Incompativel Com Tipo Do Criterio e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 1.0
     */
    @Test
    void recusaRespostaIncompativelComTipoDoCriterio()
            throws Exception {

        var entrada = new AvaliacaoElegibilidadeEntrada(List.of(
                new RespostaCriterioEntrada(
                        30L, RespostaCriterio.PRESENTE
                )
        ));

        mvc.perform(como(2, put(URL))
                        .content(json.writeValueAsString(entrada)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo")
                        .value("VALIDACAO_INVALIDA"));
    }

    /**
     * Verifica o cenário de recusa Criterio Fora Do Protocolo e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 1.0
     */
    @Test
    void recusaCriterioForaDoProtocolo() throws Exception {
        var entrada = new AvaliacaoElegibilidadeEntrada(List.of(
                new RespostaCriterioEntrada(
                        99L, RespostaCriterio.ATENDIDO
                )
        ));

        mvc.perform(como(2, put(URL))
                        .content(json.writeValueAsString(entrada)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo")
                        .value("VALIDACAO_INVALIDA"));
    }

    /**
     * Verifica o cenário de recusa Criterio Duplicado e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 1.0
     */
    @Test
    void recusaCriterioDuplicado() throws Exception {
        var entrada = new AvaliacaoElegibilidadeEntrada(List.of(
                new RespostaCriterioEntrada(
                        30L, RespostaCriterio.ATENDIDO
                ),
                new RespostaCriterioEntrada(
                        30L, RespostaCriterio.NAO_ATENDIDO
                )
        ));

        mvc.perform(como(2, put(URL))
                        .content(json.writeValueAsString(entrada)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo")
                        .value("VALIDACAO_INVALIDA"));
    }

    /**
     * Verifica o cenário de impede Avaliacao Fora Do Recrutamento e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 1.0
     */
    @Test
    void impedeAvaliacaoForaDoRecrutamento() throws Exception {
        ReflectionTestUtils.setField(
                estudo, "estado", EstadoEstudo.EXECUCAO
        );

        var entrada = new AvaliacaoElegibilidadeEntrada(List.of(
                new RespostaCriterioEntrada(
                        30L, RespostaCriterio.ATENDIDO
                )
        ));

        mvc.perform(como(2, put(URL))
                        .content(json.writeValueAsString(entrada)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo")
                        .value("ESTADO_INVALIDO"));
    }

    // <-------------------PERMISSÕES------------------->

    /**
     * Verifica o cenário de impede Pesquisador De Avaliar e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 1.0
     */
    @Test
    void impedePesquisadorDeAvaliar() throws Exception {
        var entrada = new AvaliacaoElegibilidadeEntrada(List.of(
                new RespostaCriterioEntrada(
                        30L, RespostaCriterio.ATENDIDO
                )
        ));

        mvc.perform(como(1, put(URL))
                        .content(json.writeValueAsString(entrada)))
                .andExpect(status().isForbidden());
    }

    /**
     * Verifica o cenário de impede Outro Coordenador De Avaliar e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 1.0
     */
    @Test
    void impedeOutroCoordenadorDeAvaliar() throws Exception {
        var entrada = new AvaliacaoElegibilidadeEntrada(List.of(
                new RespostaCriterioEntrada(
                        30L, RespostaCriterio.ATENDIDO
                )
        ));

        mvc.perform(como(3, put(URL))
                        .content(json.writeValueAsString(entrada)))
                .andExpect(status().isNotFound());
    }

    /**
     * Verifica o cenário de impede Consulta Por Outro Coordenador e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 1.0
     */
    @Test
    void impedeConsultaPorOutroCoordenador() throws Exception {
        mvc.perform(como(3, get(URL)))
                .andExpect(status().isNotFound());
    }

    /**
     * Verifica o cenário de impede Avaliacao De Candidato Inexistente e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 1.0
     */
    @Test
    void impedeAvaliacaoDeCandidatoInexistente()
            throws Exception {

        mvc.perform(como(2,
                        get("/estudos/10/candidatos/99/elegibilidade")))
                .andExpect(status().isNotFound());
    }

    /**
     * Verifica o cenário de exige Csrf Para Salvar Avaliacao e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 1.0
     */
    @Test
    void exigeCsrfParaSalvarAvaliacao() throws Exception {
        mvc.perform(put(URL)
                        .with(user(new UsuarioAutenticado(
                                contas.get(2L)
                        )))
                        .contentType("application/json")
                        .content("""
                                {
                                  "respostas": [
                                    {
                                      "criterioId": 30,
                                      "resposta": "ATENDIDO"
                                    }
                                  ]
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    /**
     * Verifica o cenário de bloqueia Coordenador Antes Do Estudo e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 1.0
     */
    @Test
    void bloqueiaCoordenadorAntesDoEstudo() throws Exception {
        var entrada = new AvaliacaoElegibilidadeEntrada(List.of(
                new RespostaCriterioEntrada(
                        30L, RespostaCriterio.ATENDIDO
                ),
                new RespostaCriterioEntrada(
                        31L, RespostaCriterio.AUSENTE
                )
        ));

        mvc.perform(como(2, put(URL))
                        .content(json.writeValueAsString(entrada)))
                .andExpect(status().isOk());

        var ordem = inOrder(usuarios, estudos);

        ordem.verify(usuarios).bloquearPorIds(List.of(2L));
        ordem.verify(estudos).bloquearPorIdECoordenadorId(10L, 2L);
    }

    // <-------------------MÉTODOS AUXILIARES------------------->

    /**
     * Verifica o cenário de conta e o resultado esperado.
     *
     * @param id identificador do registro
     * @param perfil valor de perfil
     * @return resultado da operação
     * @since 1.0
     */
    private Usuario conta(long id, PerfilUsuario perfil) {
        Usuario conta = new Usuario(
                "Pessoa " + id,
                "pessoa" + id + "@example.test",
                "hash-ficticio",
                perfil
        );

        ReflectionTestUtils.setField(conta, "id", id);
        contas.put(id, conta);

        return conta;
    }

    /**
     * Verifica o cenário de como e o resultado esperado.
     *
     * @param id identificador do registro
     * @param pedido pedido relacionado à operação
     * @return resultado da operação
     * @since 1.0
     */
    private MockHttpServletRequestBuilder como(
            long id,
            MockHttpServletRequestBuilder pedido) {

        return pedido
                .with(user(new UsuarioAutenticado(contas.get(id))))
                .with(csrf())
                .contentType("application/json");
    }

    // <-------------------LEITURA DO PESQUISADOR------------------->

    /**
     * Verifica o cenário de pesquisador Consulta Seu Estudo Mesmo Encerrado e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 1.0
     */
    @Test
    void pesquisadorConsultaSeuEstudoMesmoEncerrado() throws Exception {
        ReflectionTestUtils.setField(estudo, "estado", EstadoEstudo.ENCERRADO);
        mvc.perform(como(1, get(URL))).andExpect(status().isOk());
    }

    /**
     * Verifica o cenário de pesquisador Nao Consulta Estudo De Outro Responsavel e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 1.0
     */
    @Test
    void pesquisadorNaoConsultaEstudoDeOutroResponsavel() throws Exception {
        mvc.perform(como(4, get(URL))).andExpect(status().isNotFound());
    }

    // <-------------------AVALIAÇÃO PRESERVADA APÓS INCLUSÃO------------------->

    /**
     * Verifica o cenário de impede Edicao Apos Inclusao Sem Gravar Respostas Ou Registro e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 1.0
     */
    @Test
    void impedeEdicaoAposInclusaoSemGravarRespostasOuRegistro() throws Exception {
        when(participacoes.existsByCandidatoId(40L)).thenReturn(true);
        mvc.perform(como(2, put(URL)).content(json.writeValueAsString(
                new AvaliacaoElegibilidadeEntrada(List.of(
                        new RespostaCriterioEntrada(30L, RespostaCriterio.ATENDIDO))))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("CANDIDATO_JA_INCLUIDO"));
        verify(avaliacoes, never()).save(any());
        verify(respostas, never()).save(any());
        verify(respostas, never()).delete(any());
        assertThat(candidato.getElegibilidade()).isEqualTo(SituacaoElegibilidade.NAO_AVALIADO);
        // A inclusão não retira a permissão para consultar
        mvc.perform(como(2, get(URL))).andExpect(status().isOk());
        mvc.perform(como(1, get(URL))).andExpect(status().isOk());
    }
}
