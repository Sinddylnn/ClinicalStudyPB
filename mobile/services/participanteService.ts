import { requisitar, requisitarAlteracao } from './authService';

// ---------- Estudos (#3952 e #4079) ----------

export type SituacaoParticipacao = 'ATIVA' | 'RETIRADA';

export type SituacaoPedidoRetirada = 'PENDENTE' | 'CONCLUIDA';

// Campos de SolicitacaoRetiradaParticipanteResposta
export type PedidoRetirada = {
  id: number;
  situacao: SituacaoPedidoRetirada;
  motivo: string | null;
  solicitadaEm: string;
  encerradaEm: string | null;
};

// Campos de ParticipanteEstudoResposta
export type EstudoParticipante = {
  estudoId: number;
  titulo: string;
  objetivo: string;
  estado: string;
  dataInicio: string;
  dataFim: string;
  situacaoParticipacao: SituacaoParticipacao;
  dataInclusao?: string | null;
  solicitacoesRetirada?: PedidoRetirada[];
};

// GET /participante/estudos
export async function listarEstudos(): Promise<EstudoParticipante[]> {
  const res = await requisitar('/participante/estudos');

  if (!res.ok) throw new Error('Falha ao listar os estudos.');

  return res.json();
}

// ---------- Visitas (#3953) ----------

export type SituacaoVisita =
  | 'AGENDADA'
  | 'REALIZADA'
  | 'AUSENTE'
  | 'CANCELADA';

export type SituacaoPedido =
  | 'PENDENTE'
  | 'APROVADA'
  | 'RECUSADA'
  | 'CONCLUIDA'
  | 'CANCELADA';

// Campos de SolicitacaoReagendamentoParticipanteResposta
export type PedidoReagendamento = {
  id: number;
  situacao: SituacaoPedido;
  dataHoraOriginal: string;
  dataHoraDesejada: string;
  motivo: string | null;
  solicitadaEm: string;
  dataHoraAprovada: string | null;
  justificativaRecusa: string | null;
  encerradaEm: string | null;
};

// Formato usado pela tela
export type VisitaParticipante = {
  id: number;
  estudoTitulo: string;
  titulo: string;
  dataHora: string;
  situacao: SituacaoVisita;
  presencaConfirmadaEm?: string | null;
  pedidoReagendamento?: PedidoReagendamento | null;
};

// Campos de ProximaVisitaParticipanteResposta
// e HistoricoVisitaParticipanteResposta
type VisitaApi = {
  visitaAgendadaId: number;
  estudoId: number;
  tituloEstudo: string;
  nomeVisita: string;
  dataHora: string;
  situacao?: SituacaoVisita;
  presencaConfirmadaEm?: string | null;
  solicitacoesReagendamento?: PedidoReagendamento[];
};

// Retorna o pedido de reagendamento mais recente
function maisRecente(
  pedidos: PedidoReagendamento[] = []
): PedidoReagendamento | null {
  if (pedidos.length === 0) return null;

  return [...pedidos].sort(
    (a, b) =>
      new Date(b.solicitadaEm).getTime() -
        new Date(a.solicitadaEm).getTime() ||
      b.id - a.id
  )[0];
}

// Converte a resposta da API para o formato usado pela tela
function paraVisita(d: VisitaApi): VisitaParticipante {
  return {
    id: d.visitaAgendadaId,
    estudoTitulo: d.tituloEstudo,
    titulo: d.nomeVisita,
    dataHora: d.dataHora,
    situacao: d.situacao ?? 'AGENDADA',
    presencaConfirmadaEm: d.presencaConfirmadaEm ?? null,
    pedidoReagendamento: maisRecente(d.solicitacoesReagendamento),
  };
}

async function listarVisitas(
  caminho: string
): Promise<VisitaParticipante[]> {
  const res = await requisitar(caminho);

  if (!res.ok) throw new Error('Falha ao listar as visitas.');

  const dados: VisitaApi[] = await res.json();

  return dados.map(paraVisita);
}

// O filtro por estudo é opcional para preservar
// o funcionamento da aba Visitas.
export const listarProximasVisitas = (estudoId?: number) =>
  listarVisitas(
    estudoId === undefined
      ? '/participante/visitas/proximas'
      : `/participante/visitas/proximas?estudoId=${estudoId}`
  );

export const listarHistoricoVisitas = (estudoId?: number) =>
  listarVisitas(
    estudoId === undefined
      ? '/participante/visitas/historico'
      : `/participante/visitas/historico?estudoId=${estudoId}`
  );

// ---------- Tratamento de erros da API ----------

export type ErroDaApi = Error & {
  status?: number;
  codigo?: string;
  mensagemApi?: string;
  errosCampos?: Record<string, string>;
};

async function erroDaApi(
  res: Response,
  mensagem: string
): Promise<ErroDaApi> {
  const erro: ErroDaApi = new Error(mensagem);

  erro.status = res.status;

  try {
    const corpo = await res.json();

    erro.codigo = corpo?.codigo;
    erro.mensagemApi = corpo?.mensagem;
    erro.errosCampos = corpo?.errosCampos;
  } catch {
    // Resposta sem corpo JSON
  }

  return erro;
}

// ---------- Confirmação de presença (#4077) ----------

// POST /participante/visitas/{id}/confirmacao
export async function confirmarPresenca(
  visitaId: number
): Promise<void> {
  const res = await requisitarAlteracao(
    `/participante/visitas/${visitaId}/confirmacao`
  );

  if (!res.ok) {
    throw await erroDaApi(res, 'Falha ao confirmar a presença.');
  }
}

// ---------- Reagendamento (#4078) ----------

export type PedidoReagendamentoEntrada = {
  dataHoraDesejada: string;
  motivo?: string;
};

// POST /participante/visitas/{id}/reagendamentos
export async function pedirReagendamento(
  visitaId: number,
  pedido: PedidoReagendamentoEntrada
): Promise<void> {
  const res = await requisitarAlteracao(
    `/participante/visitas/${visitaId}/reagendamentos`,
    {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(pedido),
    }
  );

  if (!res.ok) {
    throw await erroDaApi(res, 'Falha ao pedir o reagendamento.');
  }
}

// ---------- Retirada voluntária (#4079) ----------

// Campos de PedidoRetiradaEntrada
export type PedidoRetiradaEntrada = {
  motivo?: string;
};

// POST /participante/estudos/{estudoId}/retirada-solicitacoes
// Retorna 201 com o pedido criado.
// A participação permanece ATIVA enquanto o pedido estiver pendente.
export async function pedirRetirada(
  estudoId: number,
  pedido: PedidoRetiradaEntrada = {}
): Promise<PedidoRetirada> {
  const res = await requisitarAlteracao(
    `/participante/estudos/${estudoId}/retirada-solicitacoes`,
    {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(pedido),
    }
  );

  if (!res.ok) {
    throw await erroDaApi(res, 'Falha ao solicitar a retirada.');
  }

  return res.json();
}