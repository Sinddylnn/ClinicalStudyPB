package br.edu.uepb.clinicalstudypb.estudos.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.edu.uepb.clinicalstudypb.compartilhado.erro.RegraNegocioException;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.ConfiguracaoSeguranca;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.RespostaErroSeguranca;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao;
import br.edu.uepb.clinicalstudypb.estudos.service.SolicitacaoReagendamentoService;
import br.edu.uepb.clinicalstudypb.usuarios.PerfilUsuario;
import br.edu.uepb.clinicalstudypb.usuarios.Usuario;
import br.edu.uepb.clinicalstudypb.usuarios.repository.UsuarioRepository;
import br.edu.uepb.clinicalstudypb.usuarios.service.AutenticacaoService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.server.ResponseStatusException;

// <-------------------CONTRATO HTTP DOS PEDIDOS DE REAGENDAMENTO------------------->
/**
 * Testa os contratos HTTP e as permissões das rotas de gestão
 * dos pedidos de reagendamento pelo coordenador.
 *
 * @author Luiz
 * @version 2.0
 * @since 28/11/2026
 */
@WebMvcTest(SolicitacaoReagendamentoController.class)
@Import({
        ConfiguracaoSeguranca.class,
        RespostaErroSeguranca.class,
        AutenticacaoService.class
})
class SolicitacaoReagendamentoControllerTest {

    private static final String ROTA =
            "/estudos/30/solicitacoes-reagendamento";

    private static final String APROVACAO = ROTA + "/701/aprovacao";
    private static final String RECUSA = ROTA + "/701/recusa";

    private static final String JSON_APROVACAO =
            "{\"dataHoraAprovada\":\"2026-12-04T14:00:00-03:00\"}";

    private static final String JSON_RECUSA =
            "{\"justificativaRecusa\":\"Sem disponibilidade\"}";

    private static final Instant DATA_ORIGINAL =
            Instant.parse("2026-12-01T13:00:00Z");

    private static final Instant DATA_DESEJADA =
            Instant.parse("2026-12-03T17:00:00Z");

    private static final Instant DATA_APROVADA =
            Instant.parse("2026-12-04T17:00:00Z");

    private static final Instant SOLICITADA_EM =
            Instant.parse("2026-11-28T13:00:00Z");

    private static final Instant ENCERRADA_EM =
            Instant.parse("2026-11-28T15:00:00Z");

    @Autowired private MockMvc mvc;

    @MockitoBean private UsuarioRepository usuarios;
    @MockitoBean private SolicitacaoReagendamentoService solicitacoes;

    private UsuarioAutenticado autenticado;

    /**
     * Verifica o cenário de preparar e o resultado esperado.
     *
     * @since 2.0
     */
    @BeforeEach
    void preparar() {
        Usuario coordenador = conta(5L, PerfilUsuario.COORDENADOR);
        autenticado = new UsuarioAutenticado(coordenador);

        when(usuarios.findById(5L))
                .thenReturn(Optional.of(coordenador));
    }

    // <-------------------LISTAGEM------------------->

    /**
     * Verifica o cenário de coordenador Lista Pedidos Sem Filtro e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void coordenadorListaPedidosSemFiltro() throws Exception {
        when(solicitacoes.listar(
                eq(30L), eq(null), any(UsuarioAutenticado.class)))
                .thenReturn(List.of(resposta(SituacaoSolicitacao.PENDENTE)));

        mvc.perform(get(ROTA).with(user(autenticado)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(701))
                .andExpect(jsonPath("$[0].visitaAgendadaId").value(40))
                .andExpect(jsonPath("$[0].visitaPrevistaId").value(31))
                .andExpect(jsonPath("$[0].visitaNome").value("Visita inicial"))
                .andExpect(jsonPath("$[0].participacaoId").value(120))
                .andExpect(jsonPath("$[0].participanteId").value(9))
                .andExpect(jsonPath("$[0].participanteNome")
                        .value("Participante Fictício"))
                .andExpect(jsonPath("$[0].situacao").value("PENDENTE"))
                .andExpect(jsonPath("$[0].dataHoraOriginal")
                        .value(DATA_ORIGINAL.toString()))
                .andExpect(jsonPath("$[0].dataHoraDesejada")
                        .value(DATA_DESEJADA.toString()))
                .andExpect(jsonPath("$[0].motivo")
                        .value("Conflito de horário"))
                .andExpect(jsonPath("$[0].solicitadaEm")
                        .value(SOLICITADA_EM.toString()));

        verify(solicitacoes).listar(
                eq(30L), eq(null), any(UsuarioAutenticado.class));
    }

    /**
     * Verifica o cenário de coordenador Lista Pedidos Com Filtro e o resultado esperado.
     *
     * @param situacao situação usada na operação
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = SituacaoSolicitacao.class,
            names = {"PENDENTE", "APROVADA", "RECUSADA", "CANCELADA"})
    void coordenadorListaPedidosComFiltro(
            SituacaoSolicitacao situacao) throws Exception {
        when(solicitacoes.listar(
                eq(30L), eq(situacao), any(UsuarioAutenticado.class)))
                .thenReturn(List.of(resposta(situacao)));

        mvc.perform(get(ROTA)
                        .param("situacao", situacao.name())
                        .with(user(autenticado)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].situacao").value(situacao.name()));

        verify(solicitacoes).listar(
                eq(30L), eq(situacao), any(UsuarioAutenticado.class));
    }

    /**
     * Verifica o cenário de retorna Lista Vazia Quando Nao Ha Pedidos e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void retornaListaVaziaQuandoNaoHaPedidos() throws Exception {
        when(solicitacoes.listar(
                eq(30L), eq(null), any(UsuarioAutenticado.class)))
                .thenReturn(List.of());

        mvc.perform(get(ROTA).with(user(autenticado)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    /**
     * Verifica o cenário de filtro Aceita Situacao Concluida De Outro Fluxo e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void filtroAceitaSituacaoConcluidaDeOutroFluxo() throws Exception {
        when(solicitacoes.listar(
                eq(30L), eq(SituacaoSolicitacao.CONCLUIDA),
                any(UsuarioAutenticado.class)))
                .thenReturn(List.of());

        mvc.perform(get(ROTA)
                        .param("situacao", "CONCLUIDA")
                        .with(user(autenticado)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());

        verify(solicitacoes).listar(
                eq(30L), eq(SituacaoSolicitacao.CONCLUIDA),
                any(UsuarioAutenticado.class));
    }

    /**
     * Verifica o cenário de filtro Invalido Retorna400 e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void filtroInvalidoRetorna400() throws Exception {
        mvc.perform(get(ROTA)
                        .param("situacao", "INVALIDA")
                        .with(user(autenticado)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo")
                        .value("REQUISICAO_INVALIDA"));

        verifyNoInteractions(solicitacoes);
    }

    // <-------------------APROVAÇÃO------------------->

    /**
     * Verifica o cenário de coordenador Aprova Pedido Com Nova Data e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void coordenadorAprovaPedidoComNovaData() throws Exception {
        when(solicitacoes.aprovar(
                eq(30L), eq(701L),
                any(AprovacaoReagendamentoEntrada.class),
                any(UsuarioAutenticado.class)))
                .thenReturn(resposta(SituacaoSolicitacao.APROVADA));

        mvc.perform(requisicao(APROVACAO)
                        .with(user(autenticado)).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(701))
                .andExpect(jsonPath("$.visitaAgendadaId").value(40))
                .andExpect(jsonPath("$.situacao").value("APROVADA"))
                .andExpect(jsonPath("$.dataHoraOriginal")
                        .value(DATA_ORIGINAL.toString()))
                .andExpect(jsonPath("$.dataHoraDesejada")
                        .value(DATA_DESEJADA.toString()))
                .andExpect(jsonPath("$.dataHoraAprovada")
                        .value(DATA_APROVADA.toString()))
                .andExpect(jsonPath("$.respondidaPorId").value(5))
                .andExpect(jsonPath("$.encerradaEm")
                        .value(ENCERRADA_EM.toString()));

        verify(solicitacoes).aprovar(
                eq(30L), eq(701L),
                eq(new AprovacaoReagendamentoEntrada(DATA_APROVADA)),
                any(UsuarioAutenticado.class));
    }

    /**
     * Verifica o cenário de data Aprovada Ausente Ou Nula Retorna400 e o resultado esperado.
     *
     * @param json valor de json
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"dataHoraAprovada\":null}"
    })
    void dataAprovadaAusenteOuNulaRetorna400(
            String json) throws Exception {
        mvc.perform(post(APROVACAO)
                        .with(user(autenticado)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo")
                        .value("VALIDACAO_INVALIDA"))
                .andExpect(jsonPath("$.errosCampos.dataHoraAprovada")
                        .exists());

        verifyNoInteractions(solicitacoes);
    }

    /**
     * Verifica o cenário de formato De Data Invalido Retorna400 e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void formatoDeDataInvalidoRetorna400() throws Exception {
        mvc.perform(post(APROVACAO)
                        .with(user(autenticado)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dataHoraAprovada\":\"invalida\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo")
                        .value("REQUISICAO_INVALIDA"));

        verifyNoInteractions(solicitacoes);
    }

    /**
     * Verifica o cenário de data Fora Do Periodo Mantem Codigo De Negocio e o resultado esperado.
     *
     * @throws RegraNegocioException quando uma regra de negócio da operação não for atendida
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void dataForaDoPeriodoMantemCodigoDeNegocio() throws Exception {
        when(solicitacoes.aprovar(
                eq(30L), eq(701L),
                any(AprovacaoReagendamentoEntrada.class),
                any(UsuarioAutenticado.class)))
                .thenThrow(new RegraNegocioException(
                        "DATA_VISITA_INVALIDA",
                        "Data fora do período do estudo."));

        mvc.perform(requisicao(APROVACAO)
                        .with(user(autenticado)).with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo")
                        .value("DATA_VISITA_INVALIDA"))
                .andExpect(jsonPath("$.mensagem")
                        .value("Data fora do período do estudo."));
    }

    // <-------------------RECUSA------------------->

    /**
     * Verifica o cenário de coordenador Recusa Pedido Com Justificativa e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void coordenadorRecusaPedidoComJustificativa() throws Exception {
        when(solicitacoes.recusar(
                eq(30L), eq(701L),
                any(RecusaReagendamentoEntrada.class),
                any(UsuarioAutenticado.class)))
                .thenReturn(resposta(SituacaoSolicitacao.RECUSADA));

        mvc.perform(requisicao(RECUSA)
                        .with(user(autenticado)).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(701))
                .andExpect(jsonPath("$.situacao").value("RECUSADA"))
                .andExpect(jsonPath("$.justificativaRecusa")
                        .value("Sem disponibilidade"))
                .andExpect(jsonPath("$.dataHoraOriginal")
                        .value(DATA_ORIGINAL.toString()))
                .andExpect(jsonPath("$.respondidaPorId").value(5))
                .andExpect(jsonPath("$.encerradaEm")
                        .value(ENCERRADA_EM.toString()));

        verify(solicitacoes).recusar(
                eq(30L), eq(701L),
                eq(new RecusaReagendamentoEntrada("Sem disponibilidade")),
                any(UsuarioAutenticado.class));
    }

    /**
     * Verifica o cenário de justificativa Invalida Mantem Codigo De Negocio e o resultado esperado.
     *
     * @param json valor de json
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"justificativaRecusa\":null}",
            "{\"justificativaRecusa\":\"\"}",
            "{\"justificativaRecusa\":\"   \"}"
    })
    void justificativaInvalidaMantemCodigoDeNegocio(
            String json) throws Exception {
        prepararErroRecusa();

        mvc.perform(post(RECUSA)
                        .with(user(autenticado)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo")
                        .value("JUSTIFICATIVA_RECUSA_INVALIDA"));

        verify(solicitacoes).recusar(
                eq(30L), eq(701L),
                any(RecusaReagendamentoEntrada.class),
                any(UsuarioAutenticado.class));
    }

    /**
     * Verifica o cenário de justificativa Acima De500 Mantem Codigo De Negocio e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void justificativaAcimaDe500MantemCodigoDeNegocio() throws Exception {
        prepararErroRecusa();

        String justificativa = "a".repeat(501);

        mvc.perform(post(RECUSA)
                        .with(user(autenticado)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"justificativaRecusa\":\""
                                + justificativa + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo")
                        .value("JUSTIFICATIVA_RECUSA_INVALIDA"));

        verify(solicitacoes).recusar(
                eq(30L), eq(701L),
                eq(new RecusaReagendamentoEntrada(justificativa)),
                any(UsuarioAutenticado.class));
    }

    // <-------------------AUTENTICAÇÃO E PERMISSÕES------------------->

    /**
     * Verifica o cenário de sem Sessao Recebe401 Nas Tres Rotas e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void semSessaoRecebe401NasTresRotas() throws Exception {
        mvc.perform(get(ROTA))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo")
                        .value("AUTENTICACAO_NECESSARIA"));

        mvc.perform(requisicao(APROVACAO).with(csrf()))
                .andExpect(status().isUnauthorized());

        mvc.perform(requisicao(RECUSA).with(csrf()))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(solicitacoes);
    }

    /**
     * Verifica o cenário de outros Perfis Recebem403 Nas Tres Rotas e o resultado esperado.
     *
     * @param perfil valor de perfil
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = PerfilUsuario.class,
            names = {"ADMINISTRADOR", "PESQUISADOR", "PARTICIPANTE"})
    void outrosPerfisRecebem403NasTresRotas(
            PerfilUsuario perfil) throws Exception {
        Usuario outro = conta(50L, perfil);

        when(usuarios.findById(50L))
                .thenReturn(Optional.of(outro));

        UsuarioAutenticado outroAutenticado =
                new UsuarioAutenticado(outro);

        mvc.perform(get(ROTA).with(user(outroAutenticado)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACESSO_NEGADO"));

        mvc.perform(requisicao(APROVACAO)
                        .with(user(outroAutenticado)).with(csrf()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACESSO_NEGADO"));

        mvc.perform(requisicao(RECUSA)
                        .with(user(outroAutenticado)).with(csrf()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACESSO_NEGADO"));

        verifyNoInteractions(solicitacoes);
    }

    /**
     * Verifica o cenário de csrf Ausente Retorna403 e o resultado esperado.
     *
     * @param rota valor de rota
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @ParameterizedTest
    @ValueSource(strings = {APROVACAO, RECUSA})
    void csrfAusenteRetorna403(String rota) throws Exception {
        mvc.perform(requisicao(rota).with(user(autenticado)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("CSRF_INVALIDO"));

        verifyNoInteractions(solicitacoes);
    }

    /**
     * Verifica o cenário de csrf Invalido Retorna403 e o resultado esperado.
     *
     * @param rota valor de rota
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @ParameterizedTest
    @ValueSource(strings = {APROVACAO, RECUSA})
    void csrfInvalidoRetorna403(String rota) throws Exception {
        mvc.perform(requisicao(rota)
                        .with(user(autenticado))
                        .with(csrf().useInvalidToken()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("CSRF_INVALIDO"));

        verifyNoInteractions(solicitacoes);
    }

    // <-------------------ERROS DE VÍNCULO E REGRAS DE NEGÓCIO------------------->

    /**
     * Verifica o cenário de estudo Fora Do Vinculo Retorna404 Na Listagem e o resultado esperado.
     *
     * @throws ResponseStatusException quando o recurso solicitado não puder ser localizado ou acessado
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void estudoForaDoVinculoRetorna404NaListagem() throws Exception {
        when(solicitacoes.listar(
                eq(30L), eq(null), any(UsuarioAutenticado.class)))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Estudo não encontrado."));

        mvc.perform(get(ROTA).with(user(autenticado)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo")
                        .value("RECURSO_NAO_ENCONTRADO"));
    }

    /**
     * Verifica o cenário de pedido Fora Do Vinculo Retorna404 Nas Respostas e o resultado esperado.
     *
     * @throws ResponseStatusException quando o recurso solicitado não puder ser localizado ou acessado
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void pedidoForaDoVinculoRetorna404NasRespostas() throws Exception {
        when(solicitacoes.aprovar(
                eq(30L), eq(701L),
                any(AprovacaoReagendamentoEntrada.class),
                any(UsuarioAutenticado.class)))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Pedido não encontrado."));

        when(solicitacoes.recusar(
                eq(30L), eq(701L),
                any(RecusaReagendamentoEntrada.class),
                any(UsuarioAutenticado.class)))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Pedido não encontrado."));

        mvc.perform(requisicao(APROVACAO)
                        .with(user(autenticado)).with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo")
                        .value("RECURSO_NAO_ENCONTRADO"));

        mvc.perform(requisicao(RECUSA)
                        .with(user(autenticado)).with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo")
                        .value("RECURSO_NAO_ENCONTRADO"));
    }

    /**
     * Verifica o cenário de preserva Codigos De Negocio Nas Respostas e o resultado esperado.
     *
     * @param codigo valor de codigo
     * @throws RegraNegocioException quando uma regra de negócio da operação não for atendida
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @ParameterizedTest
    @ValueSource(strings = {
            "SOLICITACAO_NAO_PENDENTE",
            "PARTICIPACAO_INVALIDA",
            "ESTADO_ESTUDO_INVALIDO",
            "TRANSICAO_VISITA_INVALIDA"
    })
    void preservaCodigosDeNegocioNasRespostas(
            String codigo) throws Exception {
        when(solicitacoes.aprovar(
                eq(30L), eq(701L),
                any(AprovacaoReagendamentoEntrada.class),
                any(UsuarioAutenticado.class)))
                .thenThrow(new RegraNegocioException(
                        codigo, "Operação não permitida."));

        when(solicitacoes.recusar(
                eq(30L), eq(701L),
                any(RecusaReagendamentoEntrada.class),
                any(UsuarioAutenticado.class)))
                .thenThrow(new RegraNegocioException(
                        codigo, "Operação não permitida."));

        mvc.perform(requisicao(APROVACAO)
                        .with(user(autenticado)).with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value(codigo))
                .andExpect(jsonPath("$.mensagem")
                        .value("Operação não permitida."));

        mvc.perform(requisicao(RECUSA)
                        .with(user(autenticado)).with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value(codigo));
    }

    /**
     * Verifica o cenário de json Malformado Retorna400 e o resultado esperado.
     *
     * @param rota valor de rota
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @ParameterizedTest
    @ValueSource(strings = {APROVACAO, RECUSA})
    void jsonMalformadoRetorna400(String rota) throws Exception {
        mvc.perform(post(rota)
                        .with(user(autenticado)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo")
                        .value("REQUISICAO_INVALIDA"));

        verifyNoInteractions(solicitacoes);
    }

    // <-------------------MÉTODOS AUXILIARES------------------->

    /**
     * Verifica o cenário de preparar Erro Recusa e o resultado esperado.
     *
     * @throws RegraNegocioException quando uma regra de negócio da operação não for atendida
     * @since 2.0
     */
    private void prepararErroRecusa() {
        when(solicitacoes.recusar(
                eq(30L), eq(701L),
                any(RecusaReagendamentoEntrada.class),
                any(UsuarioAutenticado.class)))
                .thenThrow(new RegraNegocioException(
                        "JUSTIFICATIVA_RECUSA_INVALIDA",
                        "Informe uma justificativa de 1 a 500 caracteres."));
    }

    /**
     * Verifica o cenário de requisicao e o resultado esperado.
     *
     * @param rota valor de rota
     * @return resultado da operação
     * @since 2.0
     */
    private MockHttpServletRequestBuilder requisicao(String rota) {
        return post(rota)
                .contentType(MediaType.APPLICATION_JSON)
                .content(APROVACAO.equals(rota)
                        ? JSON_APROVACAO : JSON_RECUSA);
    }

    /**
     * Verifica o cenário de resposta e o resultado esperado.
     *
     * @param situacao situação usada na operação
     * @return resultado da operação
     * @since 2.0
     */
    private SolicitacaoReagendamentoResposta resposta(
            SituacaoSolicitacao situacao) {
        boolean respondida = situacao == SituacaoSolicitacao.APROVADA
                || situacao == SituacaoSolicitacao.RECUSADA;

        return new SolicitacaoReagendamentoResposta(
                701L,
                40L,
                31L,
                "Visita inicial",
                120L,
                9L,
                "Participante Fictício",
                DATA_ORIGINAL,
                DATA_DESEJADA,
                "Conflito de horário",
                situacao,
                SOLICITADA_EM,
                respondida ? 5L : null,
                situacao == SituacaoSolicitacao.PENDENTE
                        ? null : ENCERRADA_EM,
                situacao == SituacaoSolicitacao.APROVADA
                        ? DATA_APROVADA : null,
                situacao == SituacaoSolicitacao.RECUSADA
                        ? "Sem disponibilidade" : null);
    }

    /**
     * Verifica o cenário de conta e o resultado esperado.
     *
     * @param id identificador do registro
     * @param perfil valor de perfil
     * @return resultado da operação
     * @since 2.0
     */
    private Usuario conta(Long id, PerfilUsuario perfil) {
        Usuario usuario = new Usuario(
                "Usuario " + id,
                "usuario" + id + "@teste.com",
                "senha-ficticia",
                perfil);

        ReflectionTestUtils.setField(usuario, "id", id);

        return usuario;
    }
}
