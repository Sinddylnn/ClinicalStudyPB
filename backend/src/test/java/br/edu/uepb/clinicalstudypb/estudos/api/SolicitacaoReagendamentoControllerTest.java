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
     * Prepara os dados, usuários e vínculos necessários ao cenário de teste.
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
     * Coordenador lista pedidos sem filtro.
     *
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
     * Coordenador lista pedidos com filtro.
     *
     * @param situacao situação solicitada no filtro da listagem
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
     * Retorna lista vazia quando não há pedidos.
     *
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
     * Filtro aceita situação concluída de outro fluxo.
     *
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
     * Filtro inválido retorna HTTP 400.
     *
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
     * Coordenador aprova pedido com nova data.
     *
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
     * Data aprovada ausente ou nula retorna HTTP 400.
     *
     * @param json corpo JSON enviado ao endpoint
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
     * Formato de data inválido retorna HTTP 400.
     *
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
     * Data fora do período mantém código de negócio.
     *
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
     * Coordenador recusa pedido com justificativa.
     *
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
     * Justificativa inválida mantém código de negócio.
     *
     * @param json corpo JSON enviado ao endpoint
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
     * Preserva o código de negócio quando a justificativa excede 500 caracteres.
     *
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
     * Sem sessão recebe HTTP 401 nas três rotas.
     *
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
     * Outros perfis recebem HTTP 403 nas três rotas.
     *
     * @param perfil perfil atribuído à conta usada no cenário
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
     * Rejeita a requisição sem token CSRF com HTTP 403.
     *
     * @param rota caminho HTTP da rota a chamar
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
     * Rejeita a requisição com token CSRF inválido e retorna HTTP 403.
     *
     * @param rota caminho HTTP da rota a chamar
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
     * Estudo fora do vínculo retorna HTTP 404 na listagem.
     *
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
     * Pedido fora do vínculo retorna HTTP 404 nas respostas.
     *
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
     * Preserva códigos de negócio nas respostas.
     *
     * @param codigo código de erro esperado na resposta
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
     * Rejeita um corpo JSON malformado com HTTP 400.
     *
     * @param rota caminho HTTP da rota a chamar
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
     * Configura o serviço para simular a recusa da solicitação.
     *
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
     * Monta uma requisição HTTP com a rota e o corpo de entrada selecionados.
     *
     * @param rota caminho HTTP da rota a chamar
     * @return requisição HTTP configurada para a rota indicada
     * @since 2.0
     */
    private MockHttpServletRequestBuilder requisicao(String rota) {
        return post(rota)
                .contentType(MediaType.APPLICATION_JSON)
                .content(APROVACAO.equals(rota)
                        ? JSON_APROVACAO : JSON_RECUSA);
    }

    /**
     * Monta a resposta do pedido de reagendamento com a situação e as datas informadas.
     *
     * @param situacao situação atribuída à resposta preparada para o teste
     * @return resposta do pedido de reagendamento com a situação e as datas correspondentes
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
     * Cria uma conta de teste com o perfil informado.
     *
     * @param id identificador atribuído à conta de teste
     * @param perfil perfil atribuído à conta usada no cenário
     * @return conta persistida com o perfil informado para o teste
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
