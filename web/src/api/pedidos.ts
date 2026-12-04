import { api } from './cliente';
import { servicoPedidosSimulado } from './pedidosSimulado';

// <-------------------CONTRATO DOS PEDIDOS DO PARTICIPANTE------------------->
// Pedidos de reagendamento (RF19, task #4060) e de retirada voluntária (RF20, task #4057) que o
// participante faz pelo aplicativo e o coordenador vinculado responde na web. Segue
// docs/api/acompanhamento-de-participantes.md e os records SolicitacaoReagendamentoResposta,
// SolicitacaoRetiradaResposta, AprovacaoReagendamentoEntrada e RecusaReagendamentoEntrada do backend.

/**
 * Enum SituacaoSolicitacao, compartilhado pelos dois pedidos. O reagendamento usa PENDENTE, APROVADA,
 * RECUSADA e CANCELADA; a retirada usa PENDENTE e CONCLUIDA.
 */
export type SituacaoSolicitacao = 'PENDENTE' | 'APROVADA' | 'RECUSADA' | 'CANCELADA' | 'CONCLUIDA';

/** Item de GET /estudos/{estudoId}/solicitacoes-reagendamento e resposta da aprovação e da recusa. */
export type SolicitacaoReagendamento = {
  id: number;
  visitaAgendadaId: number;
  visitaPrevistaId: number;
  visitaNome: string;
  participacaoId: number;
  participanteId: number;
  participanteNome: string;
  /** Data da visita no momento do pedido (Instant, ISO 8601). */
  dataHoraOriginal: string;
  /** Nova data desejada pelo participante (Instant). */
  dataHoraDesejada: string;
  /** Motivo opcional informado no pedido. */
  motivo: string | null;
  situacao: SituacaoSolicitacao;
  solicitadaEm: string;
  respondidaPorId: number | null;
  encerradaEm: string | null;
  /** Data aprovada pelo coordenador; null enquanto pendente ou quando recusado. */
  dataHoraAprovada: string | null;
  justificativaRecusa: string | null;
};

/** Item de GET /estudos/{estudoId}/solicitacoes-retirada e resposta da conclusão. */
export type SolicitacaoRetirada = {
  id: number;
  participacaoId: number;
  participanteId: number;
  participanteNome: string;
  /** Motivo opcional: sem ele, a retirada grava o texto automático do backend. */
  motivo: string | null;
  situacao: SituacaoSolicitacao;
  solicitadaEm: string;
  respondidaPorId: number | null;
  encerradaEm: string | null;
};

/** Corpo de POST .../aprovacao: a data aprovada pode ser diferente da desejada. */
export type AprovacaoReagendamentoEntrada = {
  /** Instant com fuso, por exemplo "2026-12-04T17:00:00Z". */
  dataHoraAprovada: string;
};

/** Corpo de POST .../recusa: justificativa de 1 a 500 caracteres depois de aparar. */
export type RecusaReagendamentoEntrada = {
  justificativaRecusa: string;
};

export type ServicoPedidos = {
  /** Pedidos de reagendamento PENDENTE do estudo, do mais recente para o mais antigo. */
  listarReagendamentosPendentes(estudoId: number): Promise<SolicitacaoReagendamento[]>;
  aprovarReagendamento(
    estudoId: number,
    solicitacaoId: number,
    entrada: AprovacaoReagendamentoEntrada,
  ): Promise<SolicitacaoReagendamento>;
  recusarReagendamento(
    estudoId: number,
    solicitacaoId: number,
    entrada: RecusaReagendamentoEntrada,
  ): Promise<SolicitacaoReagendamento>;
  /** Pedidos de retirada PENDENTE do estudo, do mais recente para o mais antigo. */
  listarRetiradasPendentes(estudoId: number): Promise<SolicitacaoRetirada[]>;
  /** Efetiva a retirada do RF16 a partir do pedido. Não existe recusa do pedido de retirada. */
  concluirRetirada(estudoId: number, solicitacaoId: number): Promise<SolicitacaoRetirada>;
};

const caminhoReagendamentos = (estudoId: number) => `/estudos/${estudoId}/solicitacoes-reagendamento`;
const caminhoRetiradas = (estudoId: number) => `/estudos/${estudoId}/solicitacoes-retirada`;

// <-------------------SERVIÇO REAL------------------->
// Só o coordenador vinculado ao estudo: o pesquisador recebe 403 e o coordenador sem vínculo, 404.
// As listagens não exigem CSRF; as respostas exigem. Nas respostas, 400 SOLICITACAO_NAO_PENDENTE
// (pedido já respondido, concluído ou cancelado, inclusive por outra resposta concorrente),
// ESTADO_ESTUDO_INVALIDO (estudo fora de recrutamento ou execução) e 404 RECURSO_NAO_ENCONTRADO
// (pedido de outro estudo)
export const servicoPedidosApi: ServicoPedidos = {
  async listarReagendamentosPendentes(estudoId) {
    const { data } = await api.get<SolicitacaoReagendamento[]>(caminhoReagendamentos(estudoId), {
      params: { situacao: 'PENDENTE' },
    });
    return data;
  },
  // Também 400 VALIDACAO_INVALIDA (dataHoraAprovada ausente), TRANSICAO_VISITA_INVALIDA (visita que não
  // está AGENDADA), PARTICIPACAO_INVALIDA (participação retirada) e DATA_VISITA_INVALIDA (dia anterior a
  // hoje ou fora do período do estudo, no fuso de Recife). Altera a data da mesma visita
  async aprovarReagendamento(estudoId, solicitacaoId, entrada) {
    const { data } = await api.post<SolicitacaoReagendamento>(
      `${caminhoReagendamentos(estudoId)}/${solicitacaoId}/aprovacao`,
      entrada,
    );
    return data;
  },
  // Também 400 JUSTIFICATIVA_RECUSA_INVALIDA (vazia ou acima de 500 caracteres, sem errosCampos)
  async recusarReagendamento(estudoId, solicitacaoId, entrada) {
    const { data } = await api.post<SolicitacaoReagendamento>(
      `${caminhoReagendamentos(estudoId)}/${solicitacaoId}/recusa`,
      entrada,
    );
    return data;
  },
  async listarRetiradasPendentes(estudoId) {
    const { data } = await api.get<SolicitacaoRetirada[]>(caminhoRetiradas(estudoId), {
      params: { situacao: 'PENDENTE' },
    });
    return data;
  },
  // Sem corpo: o motivo vem do pedido. Também 400 PARTICIPACAO_JA_RETIRADA
  async concluirRetirada(estudoId, solicitacaoId) {
    const { data } = await api.post<SolicitacaoRetirada>(`${caminhoRetiradas(estudoId)}/${solicitacaoId}/conclusao`);
    return data;
  },
};

// <-------------------SERVIÇO EM USO------------------->
// Acompanha o serviço de acompanhamento: os pedidos simulados mexem nas mesmas participações e visitas
const usaBackend = import.meta.env.VITE_ACOMPANHAMENTO_API === 'real';

export const servicoPedidos: ServicoPedidos = usaBackend ? servicoPedidosApi : servicoPedidosSimulado;
