import { requisitar, requisitarAlteracao } from './authService';

// ---------- Estudos (#3952) ----------

export type SituacaoParticipacao = 'ATIVA' | 'RETIRADA';

// Campos de ParticipanteEstudoResposta
export type EstudoParticipante = {
  estudoId: number;
  titulo: string;
  objetivo: string;
  estado: string; // estado do estudo
  dataInicio: string; // AAAA-MM-DD
  dataFim: string; // AAAA-MM-DD
  situacaoParticipacao: SituacaoParticipacao;
  dataInclusao?: string | null; // T103; AAAA-MM-DD ou instante ISO
  dataRetirada?: string | null; // CONFIRMAR o nome do campo com ParticipanteEstudoResposta.java
  solicitacoesRetirada?: PedidoRetirada[];
};

// CONFIRMAR os campos com SolicitacaoRetiradaParticipanteResposta.java
export type PedidoRetirada = {
  id: number;
  situacao: SituacaoPedido; // PENDENTE ou CONCLUIDA
  solicitadaEm: string;
  encerradaEm?: string | null;
  motivo?: string | null;
};

// GET /participante/estudos: o servidor identifica o participante pela sessão
export async function listarEstudos(): Promise<EstudoParticipante[]> {
  const res = await requisitar('/participante/estudos'); // 401 volta o app ao login
  if (!res.ok) throw new Error('Falha ao listar os estudos.');
  const dados: any[] = await res.json();
  return dados.map((d) => ({
    ...d,
    dataInclusao: d.dataInclusao ?? null,
    dataRetirada: d.dataRetirada ?? null,
    solicitacoesRetirada: d.solicitacoesRetirada ?? [],
  }));
}

// ---------- Visitas (#3953) ----------

export type SituacaoVisita = 'AGENDADA' | 'REALIZADA' | 'AUSENTE' | 'CANCELADA';

// Valores de SituacaoSolicitacao. O reagendamento usa PENDENTE, APROVADA, RECUSADA e CANCELADA;
// CONCLUIDA é da retirada voluntária.
export type SituacaoPedido = 'PENDENTE' | 'APROVADA' | 'RECUSADA' | 'CONCLUIDA' | 'CANCELADA';

// Campos de SolicitacaoReagendamentoParticipanteResposta (o pedido que a API devolve)
export type PedidoReagendamento = {
  id: number;
  situacao: SituacaoPedido;
  dataHoraOriginal: string;
  dataHoraDesejada: string; // instante ISO com Z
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
  titulo: string; // nome da visita prevista
  dataHora: string; // instante ISO com Z; a tela formata no fuso America/Recife
  situacao: SituacaoVisita;
  presencaConfirmadaEm?: string | null; // instante da confirmação de presença
  pedidoReagendamento?: PedidoReagendamento | null; // pedido mais recente da visita
};

// Campos de ProximaVisitaParticipanteResposta e HistoricoVisitaParticipanteResposta
type VisitaApi = {
  visitaAgendadaId: number;
  estudoId: number;
  tituloEstudo: string;
  nomeVisita: string;
  dataHora: string;
  situacao?: SituacaoVisita; // só o histórico devolve
  presencaConfirmadaEm?: string | null;
  solicitacoesReagendamento?: PedidoReagendamento[];
};

// A API já devolve do mais recente para o mais antigo; a ordem é conferida aqui também
function maisRecente(pedidos: PedidoReagendamento[] = []): PedidoReagendamento | null {
  if (pedidos.length === 0) return null;
  return [...pedidos].sort(
    (a, b) =>
      new Date(b.solicitadaEm).getTime() - new Date(a.solicitadaEm).getTime() || b.id - a.id
  )[0];
}

// As próximas visitas não trazem situação: a rota só devolve visitas AGENDADA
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

async function listarVisitas(caminho: string, estudoId?: number): Promise<VisitaParticipante[]> {
  const url = estudoId === undefined ? caminho : `${caminho}?estudoId=${estudoId}`;
  const res = await requisitar(url); // 401 volta o app ao login
  if (!res.ok) throw new Error('Falha ao listar as visitas.');
  const dados: VisitaApi[] = await res.json();
  return dados.map(paraVisita);
}

// GET /participante/visitas/proximas e /historico: o servidor usa a sessão
export const listarProximasVisitas = (estudoId?: number) =>
  listarVisitas('/participante/visitas/proximas', estudoId);
export const listarHistoricoVisitas = (estudoId?: number) =>
  listarVisitas('/participante/visitas/historico', estudoId);

// ---------- Ações do participante nas visitas (#4077 e #4078) ----------

// Erro com os dados que a API devolveu (formato ErroApi: codigo, mensagem e errosCampos)
export type ErroDaApi = Error & {
  status?: number;
  codigo?: string;
  mensagemApi?: string;
  errosCampos?: Record<string, string>;
};

async function erroDaApi(res: Response, mensagem: string): Promise<ErroDaApi> {
  const erro: ErroDaApi = new Error(mensagem);
  erro.status = res.status;
  try {
    const corpo = await res.json();
    erro.codigo = corpo?.codigo;
    erro.mensagemApi = corpo?.mensagem;
    erro.errosCampos = corpo?.errosCampos;
  } catch {
    // resposta sem corpo JSON
  }
  return erro;
}

// POST /participante/visitas/{id}/confirmacao (200 com ConfirmacaoPresencaResposta).
// A visita continua AGENDADA. O corpo da resposta não é usado: a tela recarrega as listas.
export async function confirmarPresenca(visitaId: number): Promise<void> {
  const res = await requisitarAlteracao(`/participante/visitas/${visitaId}/confirmacao`);
  if (!res.ok) throw await erroDaApi(res, 'Falha ao confirmar a presença.');
}

// Corpo de PedidoReagendamentoEntrada
export type PedidoReagendamentoEntrada = {
  dataHoraDesejada: string; // instante ISO em UTC
  motivo?: string; // opcional, até 500 caracteres
};

// POST /participante/visitas/{id}/reagendamentos (201 com o pedido criado).
// O pedido fica PENDENTE e a visita mantém a data atual. A tela recarrega as listas depois.
export async function pedirReagendamento(
  visitaId: number,
  pedido: PedidoReagendamentoEntrada
): Promise<void> {
  const res = await requisitarAlteracao(`/participante/visitas/${visitaId}/reagendamentos`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(pedido),
  });
  if (!res.ok) throw await erroDaApi(res, 'Falha ao pedir o reagendamento.');
}

// POST /participante/estudos/{id}/retirada-solicitacoes: o pedido fica PENDENTE.
// O motivo é opcional (até 500 caracteres) e só vai no corpo quando preenchido.
export async function pedirRetirada(estudoId: number, motivo?: string): Promise<void> {
  const texto = motivo?.trim();
  const res = await requisitarAlteracao(`/participante/estudos/${estudoId}/retirada-solicitacoes`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(texto ? { motivo: texto } : {}),
  });
  if (!res.ok) throw await erroDaApi(res, 'Falha ao pedir a retirada.');
}