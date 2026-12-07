package br.edu.uepb.clinicalstudypb.estudos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.edu.uepb.clinicalstudypb.compartilhado.erro.RegraNegocioException;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.EstadoEstudo;
import br.edu.uepb.clinicalstudypb.estudos.Estudo;
import br.edu.uepb.clinicalstudypb.estudos.Participacao;
import br.edu.uepb.clinicalstudypb.estudos.Protocolo;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoParticipacao;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoVisita;
import br.edu.uepb.clinicalstudypb.estudos.SolicitacaoReagendamento;
import br.edu.uepb.clinicalstudypb.estudos.VisitaAgendada;
import br.edu.uepb.clinicalstudypb.estudos.VisitaPrevista;
import br.edu.uepb.clinicalstudypb.estudos.api.AprovacaoReagendamentoEntrada;
import br.edu.uepb.clinicalstudypb.estudos.api.RecusaReagendamentoEntrada;
import br.edu.uepb.clinicalstudypb.estudos.repository.EstudoRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.SolicitacaoReagendamentoRepository;
import br.edu.uepb.clinicalstudypb.usuarios.PerfilUsuario;
import br.edu.uepb.clinicalstudypb.usuarios.Usuario;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

// <-------------------TESTES DA RESPOSTA AO REAGENDAMENTO------------------->
/**
 * Testa as consultas, permissões e regras de resposta aos pedidos de reagendamento.
 *
 * @author Luiz
 * @version 2.0
 * @since 28/11/2026
 */
@ExtendWith(MockitoExtension.class)
class SolicitacaoReagendamentoServiceTest {

    /**
     * Identifica a operação de listagem, aprovação ou recusa selecionada pelo teste.
     *
     * <ul>
     * <li>{@code LISTAR}: valor listar</li>
     * <li>{@code APROVAR}: valor aprovar</li>
     * <li>{@code RECUSAR}: valor recusar</li>
     * </ul>
     *
     * @author Luiz
     * @version 2.0
     * @since 28/11/2026
     */
    enum Acao {
        LISTAR,
        APROVAR,
        RECUSAR
    }

    private static final ZoneId ZONA = ZoneId.of("America/Recife");

    @Mock private EstudoRepository estudos;
    @Mock private SolicitacaoReagendamentoRepository pedidos;

    @InjectMocks private SolicitacaoReagendamentoService servico;

    private Estudo estudo;
    private Participacao participacao;
    private VisitaAgendada visita;
    private SolicitacaoReagendamento pedido;
    private Usuario coordenador;
    private UsuarioAutenticado autenticado;

    private Instant dataOriginal;
    private Instant dataDesejada;
    private Instant dataAprovada;
    private Instant confirmacao;

    /**
     * Prepara os dados, usuários e vínculos necessários ao cenário de teste.
     *
     * @since 2.0
     */
    @BeforeEach
    void preparar() {
        LocalDate hoje = LocalDate.now(ZONA);

        Usuario pesquisador = conta(
                "Pesquisador", PerfilUsuario.PESQUISADOR, 2L);
        coordenador = conta(
                "Coordenador", PerfilUsuario.COORDENADOR, 3L);
        Usuario participante = conta(
                "Participante", PerfilUsuario.PARTICIPANTE, 4L);

        autenticado = new UsuarioAutenticado(coordenador);

        estudo = new Estudo(
                "Estudo", "Objetivo", pesquisador,
                hoje.minusDays(2), hoje.plusDays(30), 10);

        ReflectionTestUtils.setField(estudo, "id", 10L);
        ReflectionTestUtils.setField(
                estudo, "estado", EstadoEstudo.RECRUTAMENTO);

        estudo.atribuirCoordenador(coordenador);

        participacao = new Participacao(
                estudo, participante, Instant.now());
        ReflectionTestUtils.setField(participacao, "id", 20L);

        VisitaPrevista prevista = new VisitaPrevista(
                new Protocolo(estudo, false),
                "Visita inicial", null, 1);
        ReflectionTestUtils.setField(prevista, "id", 30L);

        dataOriginal = hoje.plusDays(2)
                .atTime(10, 0).atZone(ZONA).toInstant();

        dataDesejada = hoje.plusDays(3)
                .atTime(10, 0).atZone(ZONA).toInstant();

        dataAprovada = hoje.plusDays(4)
                .atTime(14, 0).atZone(ZONA).toInstant();

        visita = new VisitaAgendada(
                participacao, prevista, dataOriginal);
        ReflectionTestUtils.setField(visita, "id", 40L);

        confirmacao = Instant.now();
        visita.confirmarPresenca(confirmacao);

        pedido = new SolicitacaoReagendamento(
                visita, dataDesejada,
                "Indisponibilidade no horário original", Instant.now());

        ReflectionTestUtils.setField(pedido, "id", 50L);
    }

    // <-------------------LISTAGEM------------------->

    /**
     * Lista pedidos do estudo sem filtro.
     *
     * @since 2.0
     */
    @Test
    void listaPedidosDoEstudoSemFiltro() {
        prepararConsulta();

        when(pedidos
                .findByVisitaAgendada_Participacao_Estudo_IdOrderBySolicitadaEmDescIdDesc(
                        10L))
                .thenReturn(List.of(pedido));

        var resposta = servico.listar(10L, null, autenticado);

        assertThat(resposta).hasSize(1);

        var item = resposta.getFirst();

        assertThat(item.id()).isEqualTo(50L);
        assertThat(item.visitaAgendadaId()).isEqualTo(40L);
        assertThat(item.visitaPrevistaId()).isEqualTo(30L);
        assertThat(item.visitaNome()).isEqualTo("Visita inicial");
        assertThat(item.participacaoId()).isEqualTo(20L);
        assertThat(item.participanteId()).isEqualTo(4L);
        assertThat(item.participanteNome()).isEqualTo("Participante");
        assertThat(item.dataHoraOriginal()).isEqualTo(dataOriginal);
        assertThat(item.dataHoraDesejada()).isEqualTo(dataDesejada);
        assertThat(item.situacao()).isEqualTo(SituacaoSolicitacao.PENDENTE);
        assertThat(item.respondidaPorId()).isNull();
        assertThat(item.encerradaEm()).isNull();
    }

    /**
     * Lista pedidos com filtro de situação.
     *
     * @since 2.0
     */
    @Test
    void listaPedidosComFiltroDeSituacao() {
        prepararConsulta();

        pedido.recusar(coordenador, "Sem disponibilidade", Instant.now());

        when(pedidos
                .findByVisitaAgendada_Participacao_Estudo_IdAndSituacaoOrderBySolicitadaEmDescIdDesc(
                        10L, SituacaoSolicitacao.RECUSADA))
                .thenReturn(List.of(pedido));

        var resposta = servico.listar(
                10L, SituacaoSolicitacao.RECUSADA, autenticado);

        assertThat(resposta).hasSize(1);
        assertThat(resposta.getFirst().situacao())
                .isEqualTo(SituacaoSolicitacao.RECUSADA);
        assertThat(resposta.getFirst().justificativaRecusa())
                .isEqualTo("Sem disponibilidade");
    }

    /**
     * Retorna lista vazia quando não há pedidos.
     *
     * @since 2.0
     */
    @Test
    void retornaListaVaziaQuandoNaoHaPedidos() {
        prepararConsulta();

        when(pedidos
                .findByVisitaAgendada_Participacao_Estudo_IdOrderBySolicitadaEmDescIdDesc(
                        10L))
                .thenReturn(List.of());

        assertThat(servico.listar(10L, null, autenticado)).isEmpty();
    }

    /**
     * Permite consultar pedidos encerrados em estudo encerrado.
     *
     * @since 2.0
     */
    @Test
    void permiteConsultarPedidosEncerradosEmEstudoEncerrado() {
        ReflectionTestUtils.setField(
                estudo, "estado", EstadoEstudo.ENCERRADO);

        pedido.cancelar(Instant.now());

        prepararConsulta();

        when(pedidos
                .findByVisitaAgendada_Participacao_Estudo_IdOrderBySolicitadaEmDescIdDesc(
                        10L))
                .thenReturn(List.of(pedido));

        var resposta = servico.listar(10L, null, autenticado);

        assertThat(resposta).hasSize(1);
        assertThat(resposta.getFirst().situacao())
                .isEqualTo(SituacaoSolicitacao.CANCELADA);
    }

    // <-------------------APROVAÇÃO------------------->

    /**
     * Aprova pedido e reagenda a mesma visita.
     *
     * @param estado estado do estudo usado para parametrizar o teste
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = EstadoEstudo.class,
            names = {"RECRUTAMENTO", "EXECUCAO"})
    void aprovaPedidoEReagendaAMesmaVisita(EstadoEstudo estado) {
        ReflectionTestUtils.setField(estudo, "estado", estado);
        prepararResposta();

        var resposta = servico.aprovar(
                10L, 50L,
                new AprovacaoReagendamentoEntrada(dataAprovada),
                autenticado);

        assertThat(resposta.situacao())
                .isEqualTo(SituacaoSolicitacao.APROVADA);
        assertThat(resposta.dataHoraOriginal()).isEqualTo(dataOriginal);
        assertThat(resposta.dataHoraDesejada()).isEqualTo(dataDesejada);
        assertThat(resposta.dataHoraAprovada()).isEqualTo(dataAprovada);
        assertThat(resposta.respondidaPorId()).isEqualTo(3L);
        assertThat(resposta.encerradaEm()).isNotNull();
        assertThat(resposta.justificativaRecusa()).isNull();

        assertThat(pedido.getVisitaAgendada()).isSameAs(visita);
        assertThat(pedido.getRespondidaPor()).isSameAs(coordenador);
        assertThat(pedido.getSituacao())
                .isEqualTo(SituacaoSolicitacao.APROVADA);

        assertThat(visita.getId()).isEqualTo(40L);
        assertThat(visita.getDataHora()).isEqualTo(dataAprovada);
        assertThat(visita.getSituacao()).isEqualTo(SituacaoVisita.AGENDADA);
        assertThat(visita.getPresencaConfirmadaEm()).isNull();
    }

    /**
     * Rejeita data aprovada nula.
     *
     * @since 2.0
     */
    @Test
    void rejeitaDataAprovadaNula() {
        prepararResposta();

        assertCodigo(() -> servico.aprovar(
                10L, 50L,
                new AprovacaoReagendamentoEntrada(null),
                autenticado), "DATA_VISITA_INVALIDA");

        verificarPedidoInalterado();
    }

    /**
     * Rejeita data anterior a hoje.
     *
     * @since 2.0
     */
    @Test
    void rejeitaDataAnteriorAHoje() {
        prepararResposta();

        Instant ontem = LocalDate.now(ZONA).minusDays(1)
                .atTime(10, 0).atZone(ZONA).toInstant();

        assertCodigo(() -> servico.aprovar(
                10L, 50L,
                new AprovacaoReagendamentoEntrada(ontem),
                autenticado), "DATA_VISITA_INVALIDA");

        verificarPedidoInalterado();
    }

    /**
     * Rejeita data posterior ao fim do estudo.
     *
     * @since 2.0
     */
    @Test
    void rejeitaDataPosteriorAoFimDoEstudo() {
        prepararResposta();

        Instant foraDoPeriodo = estudo.getDataFim().plusDays(1)
                .atTime(10, 0).atZone(ZONA).toInstant();

        assertCodigo(() -> servico.aprovar(
                10L, 50L,
                new AprovacaoReagendamentoEntrada(foraDoPeriodo),
                autenticado), "DATA_VISITA_INVALIDA");

        verificarPedidoInalterado();
    }

    /**
     * Rejeita data anterior ao início do estudo.
     *
     * @since 2.0
     */
    @Test
    void rejeitaDataAnteriorAoInicioDoEstudo() {
        LocalDate hoje = LocalDate.now(ZONA);

        ReflectionTestUtils.setField(
                estudo, "dataInicio", hoje.plusDays(2));

        prepararResposta();

        Instant antesDoInicio = hoje.plusDays(1)
                .atTime(10, 0).atZone(ZONA).toInstant();

        assertCodigo(() -> servico.aprovar(
                10L, 50L,
                new AprovacaoReagendamentoEntrada(antesDoInicio),
                autenticado), "DATA_VISITA_INVALIDA");

        verificarPedidoInalterado();
    }

    /**
     * Aceita hoje e o último dia do estudo.
     *
     * @param dias quantidade de dias a partir da data de referência
     * @since 2.0
     */
    @ParameterizedTest
    @ValueSource(ints = {0, 30})
    void aceitaHojeEOUltimoDiaDoEstudo(int dias) {
        prepararResposta();

        Instant data = LocalDate.now(ZONA).plusDays(dias)
                .atTime(14, 0).atZone(ZONA).toInstant();

        var resposta = servico.aprovar(
                10L, 50L,
                new AprovacaoReagendamentoEntrada(data),
                autenticado);

        assertThat(resposta.situacao())
                .isEqualTo(SituacaoSolicitacao.APROVADA);
        assertThat(visita.getDataHora()).isEqualTo(data);
    }

    /**
     * Aceita data aprovada no início do estudo.
     *
     * @since 2.0
     */
    @Test
    void aceitaDataAprovadaNoInicioDoEstudo() {
        LocalDate inicio = LocalDate.now(ZONA).plusDays(1);
        ReflectionTestUtils.setField(estudo, "dataInicio", inicio);
        prepararResposta();

        Instant data = inicio.atStartOfDay(ZONA).toInstant();

        var resposta = servico.aprovar(
                10L, 50L,
                new AprovacaoReagendamentoEntrada(data),
                autenticado);

        assertThat(resposta.situacao())
                .isEqualTo(SituacaoSolicitacao.APROVADA);
        assertThat(resposta.dataHoraAprovada()).isEqualTo(data);
        assertThat(pedido.getDataHoraAprovada()).isEqualTo(data);
        assertThat(visita.getDataHora()).isEqualTo(data);
        assertThat(visita.getPresencaConfirmadaEm()).isNull();
    }

    // <-------------------RECUSA------------------->

    /**
     * Recusa pedido sem alterar visita.
     *
     * @param estado estado do estudo usado para parametrizar o teste
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = EstadoEstudo.class,
            names = {"RECRUTAMENTO", "EXECUCAO"})
    void recusaPedidoSemAlterarVisita(EstadoEstudo estado) {
        ReflectionTestUtils.setField(estudo, "estado", estado);
        prepararResposta();

        var resposta = servico.recusar(
                10L, 50L,
                new RecusaReagendamentoEntrada("  Sem disponibilidade  "),
                autenticado);

        assertThat(resposta.situacao())
                .isEqualTo(SituacaoSolicitacao.RECUSADA);
        assertThat(resposta.justificativaRecusa())
                .isEqualTo("Sem disponibilidade");
        assertThat(resposta.respondidaPorId()).isEqualTo(3L);
        assertThat(resposta.encerradaEm()).isNotNull();
        assertThat(resposta.dataHoraAprovada()).isNull();

        assertThat(pedido.getRespondidaPor()).isSameAs(coordenador);
        assertThat(pedido.getSituacao())
                .isEqualTo(SituacaoSolicitacao.RECUSADA);

        verificarVisitaInalterada();
    }

    /**
     * Rejeita justificativa ausente ou vazia.
     *
     * @param justificativa justificativa registrada para a recusa do pedido
     * @since 2.0
     */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t"})
    void rejeitaJustificativaAusenteOuVazia(String justificativa) {
        prepararResposta();

        assertCodigo(() -> servico.recusar(
                10L, 50L,
                new RecusaReagendamentoEntrada(justificativa),
                autenticado), "JUSTIFICATIVA_RECUSA_INVALIDA");

        verificarPedidoInalterado();
    }

    /**
     * Rejeita justificativas com mais de 500 caracteres.
     *
     * @since 2.0
     */
    @Test
    void rejeitaJustificativaComMaisDe500Caracteres() {
        prepararResposta();

        assertCodigo(() -> servico.recusar(
                10L, 50L,
                new RecusaReagendamentoEntrada("a".repeat(501)),
                autenticado), "JUSTIFICATIVA_RECUSA_INVALIDA");

        verificarPedidoInalterado();
    }

    /**
     * Aceita justificativa nos limites permitidos.
     *
     * @param tamanho comprimento do motivo submetido para validação
     * @since 2.0
     */
    @ParameterizedTest
    @ValueSource(ints = {1, 500})
    void aceitaJustificativaNosLimitesPermitidos(int tamanho) {
        prepararResposta();

        String justificativa = "a".repeat(tamanho);

        var resposta = servico.recusar(
                10L, 50L,
                new RecusaReagendamentoEntrada(justificativa),
                autenticado);

        assertThat(resposta.situacao())
                .isEqualTo(SituacaoSolicitacao.RECUSADA);
        assertThat(resposta.justificativaRecusa())
                .isEqualTo(justificativa);

        verificarVisitaInalterada();
    }

    /**
     * Aceita justificativa com 500 caracteres após remover os espaços externos.
     *
     * @since 2.0
     */
    @Test
    void aceitaJustificativaDe500CaracteresAposRemoverEspacos() {
        prepararResposta();

        String justificativa = "a".repeat(500);

        var resposta = servico.recusar(
                10L, 50L,
                new RecusaReagendamentoEntrada("  " + justificativa + "  "),
                autenticado);

        assertThat(resposta.situacao())
                .isEqualTo(SituacaoSolicitacao.RECUSADA);
        assertThat(resposta.justificativaRecusa()).isEqualTo(justificativa);
        assertThat(pedido.getJustificativaRecusa()).isEqualTo(justificativa);
        assertThat(pedido.getRespondidaPor()).isSameAs(coordenador);
        assertThat(pedido.getEncerradaEm()).isNotNull();
        verificarVisitaInalterada();
    }

    // <-------------------REGRAS COMPARTILHADAS------------------->

    /**
     * Rejeita participação retirada.
     *
     * @param acao operação do serviço exercitada pelo teste
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = Acao.class, names = {"APROVAR", "RECUSAR"})
    void rejeitaParticipacaoRetirada(Acao acao) {
        participacao.registrarRetirada(
                "Retirada", Instant.now(), coordenador);

        prepararResposta();

        assertCodigo(() -> executar(acao, autenticado),
                "PARTICIPACAO_INVALIDA");

        assertThat(participacao.getSituacao())
                .isEqualTo(SituacaoParticipacao.RETIRADA);

        verificarPedidoInalterado();
    }

    /**
     * Rejeita estudo fora dos estados permitidos.
     *
     * @param acao operação do serviço exercitada pelo teste
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = Acao.class, names = {"APROVAR", "RECUSAR"})
    void rejeitaEstudoForaDosEstadosPermitidos(Acao acao) {
        prepararResposta();

        for (EstadoEstudo estado : List.of(
                EstadoEstudo.PLANEJAMENTO,
                EstadoEstudo.ENCERRADO)) {

            ReflectionTestUtils.setField(estudo, "estado", estado);

            assertCodigo(() -> executar(acao, autenticado),
                    "ESTADO_ESTUDO_INVALIDO");

            verificarPedidoInalterado();
        }
    }

    /**
     * Rejeita visita que não esta agendada.
     *
     * @param acao operação do serviço exercitada pelo teste
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = Acao.class, names = {"APROVAR", "RECUSAR"})
    void rejeitaVisitaQueNaoEstaAgendada(Acao acao) {
        prepararResposta();

        for (SituacaoVisita situacao : List.of(
                SituacaoVisita.REALIZADA,
                SituacaoVisita.AUSENTE,
                SituacaoVisita.CANCELADA)) {

            visita.registrarSituacao(
                    situacao, "Motivo", coordenador, Instant.now());

            assertCodigo(() -> executar(acao, autenticado),
                    "TRANSICAO_VISITA_INVALIDA");

            assertThat(pedido.getSituacao())
                    .isEqualTo(SituacaoSolicitacao.PENDENTE);
            assertThat(pedido.getEncerradaEm()).isNull();
            assertThat(visita.getSituacao()).isEqualTo(situacao);
            assertThat(visita.getDataHora()).isEqualTo(dataOriginal);
        }
    }

    /**
     * Rejeita pedido que não esta pendente.
     *
     * @param acao operação do serviço exercitada pelo teste
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = Acao.class, names = {"APROVAR", "RECUSAR"})
    void rejeitaPedidoQueNaoEstaPendente(Acao acao) {
        prepararResposta();

        for (SituacaoSolicitacao situacao : List.of(
                SituacaoSolicitacao.APROVADA,
                SituacaoSolicitacao.RECUSADA,
                SituacaoSolicitacao.CANCELADA)) {

            ReflectionTestUtils.setField(pedido, "situacao", situacao);

            assertCodigo(() -> executar(acao, autenticado),
                    "SOLICITACAO_NAO_PENDENTE");

            assertThat(pedido.getSituacao()).isEqualTo(situacao);
            verificarVisitaInalterada();
        }
    }

    // <-------------------PERMISSÕES E VÍNCULOS------------------->

    /**
     * Rejeita perfis não autorizados.
     *
     * @param acao operação do serviço exercitada pelo teste
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(Acao.class)
    void rejeitaPerfisNaoAutorizados(Acao acao) {
        for (PerfilUsuario perfil : List.of(
                PerfilUsuario.ADMINISTRADOR,
                PerfilUsuario.PESQUISADOR,
                PerfilUsuario.PARTICIPANTE)) {

            UsuarioAutenticado outroUsuario =
                    new UsuarioAutenticado(conta("Usuario", perfil, 9L));

            assertThatThrownBy(() -> executar(acao, outroUsuario))
                    .isInstanceOf(AccessDeniedException.class);
        }

        assertThatThrownBy(() -> executar(acao, null))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(estudos, pedidos);
        verificarPedidoInalterado();
    }

    /**
     * Listagem de estudo sem vínculo retorna HTTP 404.
     *
     * @since 2.0
     */
    @Test
    void listagemDeEstudoSemVinculoRetorna404() {
        when(estudos.findByIdAndCoordenadorId(10L, 3L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.listar(10L, null, autenticado))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        erro -> assertThat(erro.getStatusCode().value())
                                .isEqualTo(404));

        verifyNoInteractions(pedidos);
    }

    /**
     * Resposta de estudo sem vínculo retorna HTTP 404.
     *
     * @param acao operação do serviço exercitada pelo teste
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = Acao.class, names = {"APROVAR", "RECUSAR"})
    void respostaDeEstudoSemVinculoRetorna404(Acao acao) {
        when(estudos.bloquearPorIdECoordenadorId(10L, 3L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> executar(acao, autenticado))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        erro -> assertThat(erro.getStatusCode().value())
                                .isEqualTo(404));

        verifyNoInteractions(pedidos);
        verificarPedidoInalterado();
    }

    /**
     * Pedido inexistente ou de outro estudo retorna HTTP 404.
     *
     * @param acao operação do serviço exercitada pelo teste
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = Acao.class, names = {"APROVAR", "RECUSAR"})
    void pedidoInexistenteOuDeOutroEstudoRetorna404(Acao acao) {
        when(estudos.bloquearPorIdECoordenadorId(10L, 3L))
                .thenReturn(Optional.of(estudo));

        when(pedidos.buscarPorIdEEstudoId(50L, 10L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> executar(acao, autenticado))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        erro -> assertThat(erro.getStatusCode().value())
                                .isEqualTo(404));

        verificarPedidoInalterado();
    }

    /**
     * Bloqueia estudo antes de consultar pedido.
     *
     * @param acao operação do serviço exercitada pelo teste
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = Acao.class, names = {"APROVAR", "RECUSAR"})
    void bloqueiaEstudoAntesDeConsultarPedido(Acao acao) {
        prepararResposta();

        executar(acao, autenticado);

        InOrder ordem = inOrder(estudos, pedidos);

        ordem.verify(estudos)
                .bloquearPorIdECoordenadorId(10L, 3L);

        ordem.verify(pedidos)
                .buscarPorIdEEstudoId(50L, 10L);
    }

    // <-------------------MÉTODOS AUXILIARES------------------->

    /**
     * Cria uma conta de teste com o perfil informado.
     *
     * @param nome nome informado
     * @param perfil perfil atribuído à conta usada no cenário
     * @param id identificador atribuído à conta de teste
     * @return conta persistida com o perfil informado para o teste
     * @since 2.0
     */
    private Usuario conta(String nome, PerfilUsuario perfil, Long id) {
        Usuario usuario = new Usuario(
                nome, nome.toLowerCase() + "@teste.com", "senha", perfil);

        ReflectionTestUtils.setField(usuario, "id", id);

        return usuario;
    }

    /**
     * Configura os dados de estudo e os repositórios usados na consulta.
     *
     * @since 2.0
     */
    private void prepararConsulta() {
        when(estudos.findByIdAndCoordenadorId(10L, 3L))
                .thenReturn(Optional.of(estudo));
    }

    /**
     * Configura os repositórios para responder à solicitação pendente.
     *
     * @since 2.0
     */
    private void prepararResposta() {
        when(estudos.bloquearPorIdECoordenadorId(10L, 3L))
                .thenReturn(Optional.of(estudo));

        when(pedidos.buscarPorIdEEstudoId(50L, 10L))
                .thenReturn(Optional.of(pedido));
    }

    /**
     * Executa no serviço a ação de listagem, aprovação ou recusa indicada pelo cenário.
     *
     * @param acao operação do serviço exercitada pelo teste
     * @param usuario identidade autenticada usada na consulta
     * @since 2.0
     */
    private void executar(Acao acao, UsuarioAutenticado usuario) {
        switch (acao) {
            case LISTAR -> servico.listar(10L, null, usuario);
            case APROVAR -> servico.aprovar(
                    10L, 50L,
                    new AprovacaoReagendamentoEntrada(dataAprovada),
                    usuario);
            case RECUSAR -> servico.recusar(
                    10L, 50L,
                    new RecusaReagendamentoEntrada("Sem disponibilidade"),
                    usuario);
        }
    }

    /**
     * Verifica que a operação lança uma exceção de regra de negócio com o código informado.
     *
     * @param acao operação do serviço exercitada pelo teste
     * @param codigo código de erro esperado na resposta
     * @since 2.0
     */
    private void assertCodigo(Runnable acao, String codigo) {
        assertThatThrownBy(acao::run)
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo())
                                .isEqualTo(codigo));
    }

    /**
     * Verifica que data, situação e identificação da visita permanecem inalteradas.
     *
     * @since 2.0
     */
    private void verificarVisitaInalterada() {
        assertThat(visita.getId()).isEqualTo(40L);
        assertThat(visita.getDataHora()).isEqualTo(dataOriginal);
        assertThat(visita.getSituacao()).isEqualTo(SituacaoVisita.AGENDADA);
        assertThat(visita.getPresencaConfirmadaEm()).isEqualTo(confirmacao);
    }

    /**
     * Verifica que situação, responsável e data de resposta do pedido permanecem inalterados.
     *
     * @since 2.0
     */
    private void verificarPedidoInalterado() {
        assertThat(pedido.getSituacao())
                .isEqualTo(SituacaoSolicitacao.PENDENTE);
        assertThat(pedido.getRespondidaPor()).isNull();
        assertThat(pedido.getEncerradaEm()).isNull();
        assertThat(pedido.getDataHoraAprovada()).isNull();
        assertThat(pedido.getJustificativaRecusa()).isNull();

        verificarVisitaInalterada();
    }
}
