import type { Estudo, ServicoEstudos } from './estudos';
import { servicoEstudos } from './estudos';
import {
  ID_COORDENADOR,
  aceitaAgendamento,
  agoraInstant,
  aguardar,
  camposInvalidos,
  conferirData,
  efetivarRetirada,
  memoriaAcompanhamentoSimulada,
  naoEncontrado,
  recusa,
  type MemoriaAcompanhamento,
  type PedidoReagendamentoSimulado,
  type PedidoRetiradaSimulado,
} from './acompanhamentoSimulado';
import type { ServicoPedidos, SolicitacaoReagendamento, SolicitacaoRetirada } from './pedidos';
import { MENSAGEM_JUSTIFICATIVA_INVALIDA, MOTIVO_RETIRADA_VOLUNTARIA } from '../pages/acompanhamento/pedidos';

// <-------------------SERVIÇO DE PEDIDOS SIMULADO------------------->
// Responde como SolicitacaoReagendamentoService e RetiradaParticipanteService do backend, na mesma
// ordem de conferência, sobre a memória do acompanhamento simulado: aprovar muda a data da mesma visita
// e concluir a retirada usa a mesma retirada do RF16 (efetivarRetirada).
// Os dados são fictícios e voltam ao estado inicial ao recarregar a página.

/** Do mais recente para o mais antigo; no empate, o maior id primeiro (como o backend). */
const maisRecentes = <T extends { id: number; solicitadaEm: string }>(a: T, b: T) =>
  b.solicitadaEm.localeCompare(a.solicitadaEm) || b.id - a.id;

/** Instant em UTC sem milissegundos, como o backend devolve a data aprovada. */
const normalizarInstant = (valor: string) => new Date(valor).toISOString().replace(/\.\d{3}Z$/, 'Z');

export function criarServicoPedidosSimulado(estudos: ServicoEstudos, memoria: MemoriaAcompanhamento): ServicoPedidos {
  async function buscarEstudo(estudoId: number): Promise<Estudo> {
    const estudo = (await estudos.listar()).find((e) => e.id === estudoId);
    if (!estudo) throw naoEncontrado('Estudo não encontrado.');
    return estudo;
  }

  const participacaoDoEstudo = (estudoId: number, participacaoId: number) =>
    memoria.participacoes.find((p) => p.estudoId === estudoId && p.id === participacaoId);

  // Pedido de reagendamento com a participação e a visita; pedido de outro estudo é "não encontrado"
  function buscarReagendamento(estudoId: number, solicitacaoId: number) {
    const pedido = memoria.reagendamentos.find((p) => p.id === solicitacaoId);
    const participacao = pedido && participacaoDoEstudo(estudoId, pedido.participacaoId);
    const visita = participacao?.visitas.find((v) => v.id === pedido?.visitaAgendadaId);
    if (!pedido || !participacao || !visita) throw naoEncontrado('Pedido de reagendamento não encontrado.');
    return { pedido, participacao, visita };
  }

  function buscarRetirada(estudoId: number, solicitacaoId: number) {
    const pedido = memoria.retiradas.find((p) => p.id === solicitacaoId);
    const participacao = pedido && participacaoDoEstudo(estudoId, pedido.participacaoId);
    if (!pedido || !participacao) throw naoEncontrado('Pedido de retirada não encontrado.');
    return { pedido, participacao };
  }

  // validarResposta do backend: pedido pendente, visita agendada, participação ativa e estudo aberto
  function validarResposta(estudo: Estudo, encontrado: ReturnType<typeof buscarReagendamento>) {
    if (encontrado.pedido.situacao !== 'PENDENTE') {
      throw recusa('SOLICITACAO_NAO_PENDENTE', 'O pedido já foi respondido ou cancelado.');
    }
    if (encontrado.visita.situacao !== 'AGENDADA') {
      throw recusa('TRANSICAO_VISITA_INVALIDA', 'A visita não está agendada.');
    }
    if (encontrado.participacao.situacao !== 'ATIVA') {
      throw recusa('PARTICIPACAO_INVALIDA', 'A participação não está ativa.');
    }
    if (!aceitaAgendamento(estudo)) {
      throw recusa('ESTADO_ESTUDO_INVALIDO', 'O estudo não permite responder pedidos de reagendamento.');
    }
  }

  function paraReagendamento(pedido: PedidoReagendamentoSimulado): SolicitacaoReagendamento {
    const participacao = memoria.participacoes.find((p) => p.id === pedido.participacaoId);
    const visita = participacao?.visitas.find((v) => v.id === pedido.visitaAgendadaId);
    return {
      id: pedido.id,
      visitaAgendadaId: pedido.visitaAgendadaId,
      visitaPrevistaId: visita?.visitaPrevistaId ?? 0,
      visitaNome: visita?.nomeVisita ?? '',
      participacaoId: pedido.participacaoId,
      participanteId: participacao?.participanteId ?? 0,
      participanteNome: participacao?.participanteNome ?? '',
      dataHoraOriginal: pedido.dataHoraOriginal,
      dataHoraDesejada: pedido.dataHoraDesejada,
      motivo: pedido.motivo,
      situacao: pedido.situacao,
      solicitadaEm: pedido.solicitadaEm,
      respondidaPorId: pedido.respondidaPorId,
      encerradaEm: pedido.encerradaEm,
      dataHoraAprovada: pedido.dataHoraAprovada,
      justificativaRecusa: pedido.justificativaRecusa,
    };
  }

  function paraRetirada(pedido: PedidoRetiradaSimulado): SolicitacaoRetirada {
    const participacao = memoria.participacoes.find((p) => p.id === pedido.participacaoId);
    return {
      id: pedido.id,
      participacaoId: pedido.participacaoId,
      participanteId: participacao?.participanteId ?? 0,
      participanteNome: participacao?.participanteNome ?? '',
      motivo: pedido.motivo,
      situacao: pedido.situacao,
      solicitadaEm: pedido.solicitadaEm,
      respondidaPorId: pedido.respondidaPorId,
      encerradaEm: pedido.encerradaEm,
    };
  }

  return {
    async listarReagendamentosPendentes(estudoId) {
      await aguardar();
      await buscarEstudo(estudoId);
      return memoria.reagendamentos
        .filter((p) => p.situacao === 'PENDENTE' && participacaoDoEstudo(estudoId, p.participacaoId))
        .sort(maisRecentes)
        .map(paraReagendamento);
    },

    // Ordem do backend: corpo (@Valid), estudo, pedido, validarResposta e regra da data (RF12)
    async aprovarReagendamento(estudoId, solicitacaoId, { dataHoraAprovada }) {
      await aguardar();
      if (!dataHoraAprovada) throw camposInvalidos({ dataHoraAprovada: 'Informe a nova data e hora.' });

      const estudo = await buscarEstudo(estudoId);
      const encontrado = buscarReagendamento(estudoId, solicitacaoId);
      validarResposta(estudo, encontrado);
      conferirData(estudo, dataHoraAprovada);

      const dataHora = normalizarInstant(dataHoraAprovada);
      const { pedido, visita } = encontrado;
      pedido.situacao = 'APROVADA';
      pedido.dataHoraAprovada = dataHora;
      pedido.respondidaPorId = ID_COORDENADOR;
      pedido.encerradaEm = agoraInstant();
      // A mesma visita muda de data: mesmo ID, mesma visita prevista e ainda AGENDADA
      // e perde a confirmação de presença, que valia para a data antiga
      if (visita.dataHora !== dataHora) visita.presencaConfirmadaEm = null;
      visita.dataHora = dataHora;
      return paraReagendamento(pedido);
    },

    // Ordem do backend: estudo, pedido, validarResposta e, por último, a justificativa
    async recusarReagendamento(estudoId, solicitacaoId, { justificativaRecusa }) {
      await aguardar();
      const estudo = await buscarEstudo(estudoId);
      const encontrado = buscarReagendamento(estudoId, solicitacaoId);
      validarResposta(estudo, encontrado);

      const aparada = justificativaRecusa?.trim() ?? '';
      if (!aparada || aparada.length > 500) {
        throw recusa('JUSTIFICATIVA_RECUSA_INVALIDA', MENSAGEM_JUSTIFICATIVA_INVALIDA);
      }
      const { pedido } = encontrado;
      pedido.situacao = 'RECUSADA';
      pedido.justificativaRecusa = aparada;
      pedido.respondidaPorId = ID_COORDENADOR;
      pedido.encerradaEm = agoraInstant();
      return paraReagendamento(pedido);
    },

    async listarRetiradasPendentes(estudoId) {
      await aguardar();
      await buscarEstudo(estudoId);
      return memoria.retiradas
        .filter((p) => p.situacao === 'PENDENTE' && participacaoDoEstudo(estudoId, p.participacaoId))
        .sort(maisRecentes)
        .map(paraRetirada);
    },

    // Ordem do backend: estudo, pedido, pendente, estado do estudo e retirada repetida
    async concluirRetirada(estudoId, solicitacaoId) {
      await aguardar();
      const estudo = await buscarEstudo(estudoId);
      const { pedido, participacao } = buscarRetirada(estudoId, solicitacaoId);
      if (pedido.situacao !== 'PENDENTE') {
        throw recusa('SOLICITACAO_NAO_PENDENTE', 'O pedido já foi concluído.');
      }
      if (!aceitaAgendamento(estudo)) {
        throw recusa('ESTADO_ESTUDO_INVALIDO', 'O estudo não permite registrar retiradas.');
      }
      if (participacao.situacao === 'RETIRADA') {
        throw recusa('PARTICIPACAO_JA_RETIRADA', 'A participação já foi retirada.');
      }
      // Conclui também este pedido, como a retirada direta faz com o pedido pendente
      efetivarRetirada(memoria, participacao, pedido.motivo ?? MOTIVO_RETIRADA_VOLUNTARIA, agoraInstant());
      return paraRetirada(pedido);
    },
  };
}

export const servicoPedidosSimulado = criarServicoPedidosSimulado(servicoEstudos, memoriaAcompanhamentoSimulada);
