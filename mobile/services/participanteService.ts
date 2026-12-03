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
};

// GET /participante/estudos: o servidor identifica o participante pela sessão
export async function listarEstudos(): Promise<EstudoParticipante[]> {
  const res = await requisitar('/participante/estudos'); // 401 volta o app ao login
  if (!res.ok) throw new Error('Falha ao listar os estudos.');
  return res.json();
}

// ---------- Visitas (#3953) ----------

export type SituacaoVisita = 'AGENDADA' | 'REALIZADA' | 'AUSENTE' | 'CANCELADA';

// Formato usado pela tela
export type VisitaParticipante = {
  id: number;
  estudoTitulo: string;
  titulo: string; // nome da visita prevista
  dataHora: string; // instante ISO com Z; a tela formata no fuso America/Recife
  situacao: SituacaoVisita;
  presencaConfirmadaEm?: string | null; // instante da confirmação de presença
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
};

// As próximas visitas não trazem situação: a rota só devolve visitas AGENDADA
function paraVisita(d: VisitaApi): VisitaParticipante {
  return {
    id: d.visitaAgendadaId,
    estudoTitulo: d.tituloEstudo,
    titulo: d.nomeVisita,
    dataHora: d.dataHora,
    situacao: d.situacao ?? 'AGENDADA',
    presencaConfirmadaEm: d.presencaConfirmadaEm ?? null,
  };
}

async function listarVisitas(caminho: string): Promise<VisitaParticipante[]> {
  const res = await requisitar(caminho); // 401 volta o app ao login
  if (!res.ok) throw new Error('Falha ao listar as visitas.');
  const dados: VisitaApi[] = await res.json();
  return dados.map(paraVisita);
}

// GET /participante/visitas/proximas e /historico: o servidor usa a sessão
export const listarProximasVisitas = () => listarVisitas('/participante/visitas/proximas');
export const listarHistoricoVisitas = () => listarVisitas('/participante/visitas/historico');

// ---------- Confirmação de presença (#4077) ----------

// Erro com o status e o código que a API devolveu (formato ErroApi)
export type ErroDaApi = Error & { status?: number; codigo?: string };

async function erroDaApi(res: Response, mensagem: string): Promise<ErroDaApi> {
  const erro: ErroDaApi = new Error(mensagem);
  erro.status = res.status;
  try {
    const corpo = await res.json();
    erro.codigo = corpo?.codigo; // CONFIRMAR o nome do campo com ErroApi.java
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