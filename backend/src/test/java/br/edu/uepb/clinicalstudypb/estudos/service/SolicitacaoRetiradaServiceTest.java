package br.edu.uepb.clinicalstudypb.estudos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.edu.uepb.clinicalstudypb.compartilhado.erro.ConflitoException;
import br.edu.uepb.clinicalstudypb.compartilhado.erro.RegraNegocioException;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.EstadoEstudo;
import br.edu.uepb.clinicalstudypb.estudos.Estudo;
import br.edu.uepb.clinicalstudypb.estudos.Participacao;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoParticipacao;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao;
import br.edu.uepb.clinicalstudypb.estudos.SolicitacaoRetirada;
import br.edu.uepb.clinicalstudypb.estudos.api.PedidoRetiradaEntrada;
import br.edu.uepb.clinicalstudypb.estudos.repository.EstudoRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.ParticipacaoRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.SolicitacaoRetiradaRepository;
import br.edu.uepb.clinicalstudypb.usuarios.PerfilUsuario;
import br.edu.uepb.clinicalstudypb.usuarios.Usuario;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

// <-------------------REGRAS DOS PEDIDOS DE RETIRADA------------------->
/**
 * Testa as validações, permissões e consultas dos pedidos de retirada.
 *
 * @author Georis
 * @version 1.0
 * @since 28/11/2026
 */
@ExtendWith(MockitoExtension.class)
class SolicitacaoRetiradaServiceTest {

    @Mock private EstudoRepository estudos;
    @Mock private ParticipacaoRepository participacoes;
    @Mock private SolicitacaoRetiradaRepository pedidos;
    @InjectMocks private SolicitacaoRetiradaService servico;

    private Estudo estudo;
    private Participacao participacao;
    private Usuario coordenador;
    private UsuarioAutenticado participanteAutenticado;
    private UsuarioAutenticado coordenadorAutenticado;

    @BeforeEach
    void preparar() {
        Usuario pesquisador = conta("Pesquisador", PerfilUsuario.PESQUISADOR, 2L);
        coordenador = conta("Coordenador", PerfilUsuario.COORDENADOR, 3L);
        Usuario participante = conta("Participante", PerfilUsuario.PARTICIPANTE, 4L);
        estudo = new Estudo("Estudo", "Objetivo", pesquisador,
                LocalDate.now().minusDays(2), LocalDate.now().plusDays(30), 10);
        ReflectionTestUtils.setField(estudo, "id", 10L);
        ReflectionTestUtils.setField(estudo, "estado", EstadoEstudo.RECRUTAMENTO);
        estudo.atribuirCoordenador(coordenador);
        participacao = new Participacao(estudo, participante, Instant.now());
        ReflectionTestUtils.setField(participacao, "id", 20L);
        participanteAutenticado = new UsuarioAutenticado(participante);
        coordenadorAutenticado = new UsuarioAutenticado(coordenador);
    }

    @Test
    void criaPedidoSemCorpo() {
        prepararPedidoComPersistencia();

        var resposta = servico.pedir(10L, null, participanteAutenticado);

        assertThat(resposta.situacao()).isEqualTo(SituacaoSolicitacao.PENDENTE);
        assertThat(resposta.motivo()).isNull();
        assertThat(resposta.solicitadaEm()).isNotNull();
        assertThat(resposta.encerradaEm()).isNull();
        assertThat(participacao.getSituacao()).isEqualTo(SituacaoParticipacao.ATIVA);
        assertThat(participacao.getDataRetirada()).isNull();
        assertThat(participacao.getMotivoRetirada()).isNull();
        assertThat(participacao.getRetiradaPor()).isNull();
    }

    @Test
    void criaPedidoComMotivoNormalizado() {
        prepararPedidoComPersistencia();

        var resposta = servico.pedir(
                10L, new PedidoRetiradaEntrada("  Mudança de cidade  "), participanteAutenticado);

        assertThat(resposta.motivo()).isEqualTo("Mudança de cidade");
    }

    @Test
    void motivoEmBrancoEhTratadoComoAusente() {
        prepararPedidoComPersistencia();

        var resposta = servico.pedir(
                10L, new PedidoRetiradaEntrada("   "), participanteAutenticado);

        assertThat(resposta.motivo()).isNull();
    }

    @ParameterizedTest
    @EnumSource(value = EstadoEstudo.class, names = {"RECRUTAMENTO", "EXECUCAO"})
    void aceitaPedidoDuranteRecrutamentoOuExecucao(EstadoEstudo estado) {
        ReflectionTestUtils.setField(estudo, "estado", estado);
        prepararPedidoComPersistencia();

        assertThat(servico.pedir(10L, null, participanteAutenticado).situacao())
                .isEqualTo(SituacaoSolicitacao.PENDENTE);
    }

    @Test
    void perfilNaoParticipanteNaoAcessaRepositorios() {
        UsuarioAutenticado outroPerfil =
                new UsuarioAutenticado(conta("Coordenador", PerfilUsuario.COORDENADOR, 8L));

        assertThatThrownBy(() -> servico.pedir(10L, null, outroPerfil))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(estudos, participacoes, pedidos);
    }

    @Test
    void participanteSemVinculoRecebe404SemBloquearEstudo() {
        when(participacoes.buscarIdDaParticipacaoDoParticipante(10L, 4L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.pedir(10L, null, participanteAutenticado))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        erro -> assertThat(erro.getStatusCode().value()).isEqualTo(404));

        verify(estudos, never()).bloquearPorId(10L);
        verify(participacoes, never()).findById(20L);
    }

    @Test
    void participacaoDeOutroParticipanteNaoEhEncontrada() {
        when(participacoes.buscarIdDaParticipacaoDoParticipante(10L, 4L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.pedir(10L, null, participanteAutenticado))
                .isInstanceOf(ResponseStatusException.class);

        verify(estudos, never()).bloquearPorId(10L);
    }

    @Test
    void estudoInexistenteDuranteBloqueioRetorna404SemCriarPedido() {
        when(participacoes.buscarIdDaParticipacaoDoParticipante(10L, 4L))
                .thenReturn(Optional.of(20L));
        when(estudos.bloquearPorId(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.pedir(10L, null, participanteAutenticado))
                .isInstanceOfSatisfying(ResponseStatusException.class, erro -> {
                    assertThat(erro.getStatusCode().value()).isEqualTo(404);
                    assertThat(erro.getReason()).isEqualTo("Estudo não encontrado.");
                });

        verify(participacoes, never()).findById(20L);
        verifyNoInteractions(pedidos);
        assertThat(participacao.getSituacao()).isEqualTo(SituacaoParticipacao.ATIVA);
    }

    @Test
    void participacaoInexistenteDepoisDoBloqueioRetorna404SemCriarPedido() {
        when(participacoes.buscarIdDaParticipacaoDoParticipante(10L, 4L))
                .thenReturn(Optional.of(20L));
        when(estudos.bloquearPorId(10L)).thenReturn(Optional.of(estudo));
        when(participacoes.findById(20L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.pedir(10L, null, participanteAutenticado))
                .isInstanceOfSatisfying(ResponseStatusException.class, erro -> {
                    assertThat(erro.getStatusCode().value()).isEqualTo(404);
                    assertThat(erro.getReason()).isEqualTo("Participação não encontrada.");
                });

        verifyNoInteractions(pedidos);
    }

    @Test
    void bloqueiaEstudoAntesDeRelerParticipacao() {
        prepararPedidoComPersistencia();

        servico.pedir(10L, null, participanteAutenticado);

        InOrder ordem = inOrder(participacoes, estudos);
        ordem.verify(participacoes).buscarIdDaParticipacaoDoParticipante(10L, 4L);
        ordem.verify(estudos).bloquearPorId(10L);
        ordem.verify(participacoes).findById(20L);
    }

    @Test
    void participacaoRetiradaNaoPodeSolicitarNovamente() {
        participacao.registrarRetirada("Motivo", Instant.now(), coordenador);
        prepararPedido();

        assertThatThrownBy(() -> servico.pedir(10L, null, participanteAutenticado))
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo()).isEqualTo("PARTICIPACAO_INVALIDA"));

        verify(pedidos, never()).saveAndFlush(org.mockito.ArgumentMatchers.any());
    }

    @ParameterizedTest
    @EnumSource(value = EstadoEstudo.class, names = {"PLANEJAMENTO", "ENCERRADO"})
    void estadoInvalidoImpedePedido(EstadoEstudo estado) {
        ReflectionTestUtils.setField(estudo, "estado", estado);
        prepararPedido();

        assertThatThrownBy(() -> servico.pedir(10L, null, participanteAutenticado))
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo()).isEqualTo("ESTADO_ESTUDO_INVALIDO"));

        verify(pedidos, never()).saveAndFlush(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void pedidoPendenteExistenteRetornaConflito() {
        prepararPedido();
        when(pedidos.existsByParticipacaoIdAndSituacao(
                20L, SituacaoSolicitacao.PENDENTE)).thenReturn(true);

        assertThatThrownBy(() -> servico.pedir(10L, null, participanteAutenticado))
                .isInstanceOfSatisfying(ConflitoException.class,
                        erro -> assertThat(erro.getCodigo()).isEqualTo("SOLICITACAO_JA_PENDENTE"));

        verify(pedidos, never()).saveAndFlush(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void listaPedidosDoCoordenadorSemFiltro() {
        SolicitacaoRetirada pedido = pedido(30L, "Motivo");
        when(estudos.findByIdAndCoordenadorId(10L, 3L)).thenReturn(Optional.of(estudo));
        when(pedidos.findByParticipacao_Estudo_IdOrderBySolicitadaEmDescIdDesc(10L))
                .thenReturn(List.of(pedido));

        var respostas = servico.listar(10L, null, coordenadorAutenticado);

        assertThat(respostas).hasSize(1);
        assertThat(respostas.get(0).participacaoId()).isEqualTo(20L);
        assertThat(respostas.get(0).participanteId()).isEqualTo(4L);
        assertThat(respostas.get(0).participanteNome()).isEqualTo("Participante");
        verify(pedidos, never())
                .findByParticipacao_Estudo_IdAndSituacaoOrderBySolicitadaEmDescIdDesc(
                        org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void listaPedidosDoCoordenadorComFiltro() {
        when(estudos.findByIdAndCoordenadorId(10L, 3L)).thenReturn(Optional.of(estudo));
        when(pedidos.findByParticipacao_Estudo_IdAndSituacaoOrderBySolicitadaEmDescIdDesc(
                10L, SituacaoSolicitacao.PENDENTE)).thenReturn(List.of(pedido(30L, null)));

        assertThat(servico.listar(
                10L, SituacaoSolicitacao.PENDENTE, coordenadorAutenticado))
                .hasSize(1);
        verify(pedidos, never())
                .findByParticipacao_Estudo_IdOrderBySolicitadaEmDescIdDesc(10L);
    }

    @Test
    void coordenadorNaoVinculadoRecebe404() {
        when(estudos.findByIdAndCoordenadorId(10L, 3L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.listar(10L, null, coordenadorAutenticado))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        erro -> assertThat(erro.getStatusCode().value()).isEqualTo(404));

        verifyNoInteractions(pedidos);
    }

    @Test
    void perfilNaoCoordenadorNaoPodeListar() {
        assertThatThrownBy(() -> servico.listar(10L, null, participanteAutenticado))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(estudos, pedidos);
    }

    private void prepararPedido() {
        when(participacoes.buscarIdDaParticipacaoDoParticipante(10L, 4L))
                .thenReturn(Optional.of(20L));
        when(estudos.bloquearPorId(10L)).thenReturn(Optional.of(estudo));
        when(participacoes.findById(20L)).thenReturn(Optional.of(participacao));
    }

    private void prepararPedidoComPersistencia() {
        prepararPedido();
        when(pedidos.existsByParticipacaoIdAndSituacao(
                20L, SituacaoSolicitacao.PENDENTE)).thenReturn(false);
        when(pedidos.saveAndFlush(
                org.mockito.ArgumentMatchers.any(SolicitacaoRetirada.class)))
                .thenAnswer(invocacao -> {
                    SolicitacaoRetirada pedido = invocacao.getArgument(0);
                    ReflectionTestUtils.setField(pedido, "id", 30L);
                    return pedido;
                });
    }

    private SolicitacaoRetirada pedido(Long id, String motivo) {
        SolicitacaoRetirada pedido = new SolicitacaoRetirada(participacao, motivo, Instant.now());
        ReflectionTestUtils.setField(pedido, "id", id);
        return pedido;
    }

    private Usuario conta(String nome, PerfilUsuario perfil, Long id) {
        Usuario conta = new Usuario(nome, nome.toLowerCase() + "@teste.com", "senha", perfil);
        ReflectionTestUtils.setField(conta, "id", id);
        return conta;
    }
}
