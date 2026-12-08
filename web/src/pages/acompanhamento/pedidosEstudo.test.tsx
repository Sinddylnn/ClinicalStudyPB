import { fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import type { UsuarioSessao } from '../../api/autenticacao';
import { ErroRequisicao } from '../../api/erros';
import type { Estudo, ServicoEstudos } from '../../api/estudos';
import type { ServicoPedidos, SolicitacaoReagendamento, SolicitacaoRetirada } from '../../api/pedidos';
import PedidosEstudo from './PedidosEstudo';

// <-------------------TESTES DA TELA DE PEDIDOS------------------->
// Hoje é 30/11/2026 (12:00 em Recife); o estudo vai de 20/10 a 20/12/2026
const AGORA = '2026-11-30T15:00:00Z';

const COORDENADOR: UsuarioSessao = { id: 3, nome: 'Carlos Coordenador', email: 'carlos@exemplo.com', perfil: 'COORDENADOR', deveTrocarSenha: false };

const ESTUDO: Estudo = {
  id: 3,
  titulo: 'Acompanhamento de hábitos',
  objetivo: 'Objetivo.',
  dataInicio: '2026-10-20',
  dataFim: '2026-12-20',
  limiteParticipantes: 30,
  estado: 'RECRUTAMENTO',
  responsavelId: 2,
  coordenadorId: 3,
};

const REAGENDAMENTO: SolicitacaoReagendamento = {
  id: 1,
  visitaAgendadaId: 3,
  visitaPrevistaId: 5,
  visitaNome: 'Visita final',
  participacaoId: 1,
  participanteId: 14,
  participanteNome: 'Maria Souza',
  dataHoraOriginal: '2026-12-10T12:00:00Z',
  dataHoraDesejada: '2026-12-12T17:00:00Z',
  motivo: 'Consulta médica no mesmo horário (fictício).',
  situacao: 'PENDENTE',
  solicitadaEm: '2026-11-28T13:30:00Z',
  respondidaPorId: null,
  encerradaEm: null,
  dataHoraAprovada: null,
  justificativaRecusa: null,
};

const RETIRADA: SolicitacaoRetirada = {
  id: 1,
  participacaoId: 6,
  participanteId: 15,
  participanteNome: 'João Pereira',
  motivo: 'Mudança de cidade (fictício).',
  situacao: 'PENDENTE',
  solicitadaEm: '2026-11-29T14:00:00Z',
  respondidaPorId: null,
  encerradaEm: null,
};

const erroApi = (status: number, codigo: string, mensagem: string, errosCampos?: Record<string, string>) =>
  new ErroRequisicao(status, { codigo, mensagem, errosCampos });

function criarServicos(parcial: Partial<ServicoPedidos> = {}, estudos: Estudo[] = [ESTUDO]) {
  const servicoEstudos: ServicoEstudos = {
    listar: vi.fn().mockResolvedValue(estudos),
    cadastrar: vi.fn(),
    alterarEstado: vi.fn(),
  };
  const pedidos: ServicoPedidos = {
    listarReagendamentosPendentes: vi.fn().mockResolvedValue([REAGENDAMENTO]),
    listarRetiradasPendentes: vi.fn().mockResolvedValue([RETIRADA]),
    aprovarReagendamento: vi.fn(),
    recusarReagendamento: vi.fn(),
    concluirRetirada: vi.fn(),
    ...parcial,
  };
  return { estudos: servicoEstudos, pedidos };
}

function renderizar(servicos: ReturnType<typeof criarServicos>) {
  render(
    <MemoryRouter initialEntries={['/estudos/3/pedidos']}>
      <Routes>
        <Route
          path="/estudos/:id/pedidos"
          element={<PedidosEstudo servicoEstudos={servicos.estudos} servicoPedidos={servicos.pedidos} usuario={COORDENADOR} />}
        />
        <Route path="/estudos/:id/participacoes" element={<h1>Participantes</h1>} />
      </Routes>
    </MemoryRouter>,
  );
}

const linhaDe = async (nome: string) => (await screen.findByText(nome)).closest('li') as HTMLElement;
const dialogo = (nome: string) => screen.getByRole('dialog', { name: nome });

async function abrirAprovacao() {
  await userEvent.click(within(await linhaDe('Maria Souza')).getByRole('button', { name: 'Aprovar o reagendamento de Maria Souza' }));
  return dialogo('Aprovar o reagendamento?');
}

async function abrirRecusa() {
  await userEvent.click(within(await linhaDe('Maria Souza')).getByRole('button', { name: 'Recusar o reagendamento de Maria Souza' }));
  return dialogo('Recusar o reagendamento?');
}

async function abrirConclusao() {
  await userEvent.click(within(await linhaDe('João Pereira')).getByRole('button', { name: 'Concluir a retirada de João Pereira' }));
  return dialogo('Concluir a retirada?');
}

beforeEach(() => {
  vi.useFakeTimers({ toFake: ['Date'] });
  vi.setSystemTime(new Date(AGORA));
});

afterEach(() => {
  vi.useRealTimers();
});

describe('PedidosEstudo: listagem', () => {
  it('lista os pedidos pendentes de cada tipo, com as datas no horário de Recife', async () => {
    const servicos = criarServicos();
    renderizar(servicos);

    expect(await screen.findByRole('heading', { name: 'Pedidos do estudo' })).toBeInTheDocument();
    const maria = await linhaDe('Maria Souza');
    expect(within(maria).getByText('Visita final')).toBeInTheDocument();
    expect(within(maria).getByText('10/12/2026 às 09:00')).toBeInTheDocument();
    expect(within(maria).getByText('12/12/2026 às 14:00')).toBeInTheDocument();
    expect(within(maria).getByText('Consulta médica no mesmo horário (fictício).')).toBeInTheDocument();
    expect(within(maria).getByText('28/11/2026 às 10:30')).toBeInTheDocument();

    const joao = await linhaDe('João Pereira');
    expect(within(joao).getByText('Mudança de cidade (fictício).')).toBeInTheDocument();
    expect(within(joao).getByText('29/11/2026 às 11:00')).toBeInTheDocument();

    expect(screen.getByRole('region', { name: 'Reagendamento' })).toHaveTextContent('1 pedido pendente');
    expect(servicos.pedidos.listarReagendamentosPendentes).toHaveBeenCalledWith(3);
    expect(servicos.pedidos.listarRetiradasPendentes).toHaveBeenCalledWith(3);
    expect(screen.getByRole('link', { name: 'Participantes' })).toHaveAttribute('href', '/estudos/3/participacoes');
    expect(screen.getByRole('link', { name: 'Acompanhamento de hábitos' })).toHaveAttribute('href', '/estudos/3/recrutamento');
  });

  it('mostra "Sem motivo informado" quando o pedido não tem motivo', async () => {
    renderizar(
      criarServicos({
        listarReagendamentosPendentes: vi.fn().mockResolvedValue([{ ...REAGENDAMENTO, motivo: null }]),
        listarRetiradasPendentes: vi.fn().mockResolvedValue([{ ...RETIRADA, motivo: null }]),
      }),
    );

    expect(within(await linhaDe('Maria Souza')).getByText('Sem motivo informado')).toBeInTheDocument();
    expect(within(await linhaDe('João Pereira')).getByText('Sem motivo informado')).toBeInTheDocument();
  });

  it('mostra "Sem motivo informado" quando o motivo é texto vazio', async () => {
    renderizar(
      criarServicos({
        listarReagendamentosPendentes: vi.fn().mockResolvedValue([{ ...REAGENDAMENTO, motivo: '' }]),
        listarRetiradasPendentes: vi.fn().mockResolvedValue([{ ...RETIRADA, motivo: '' }]),
      }),
    );

    expect(within(await linhaDe('Maria Souza')).getByText('Sem motivo informado')).toBeInTheDocument();
    expect(within(await linhaDe('João Pereira')).getByText('Sem motivo informado')).toBeInTheDocument();
  });

  it('sem pedidos, cada seção mostra "Nenhum pedido pendente"', async () => {
    renderizar(
      criarServicos({
        listarReagendamentosPendentes: vi.fn().mockResolvedValue([]),
        listarRetiradasPendentes: vi.fn().mockResolvedValue([]),
      }),
    );

    expect(await screen.findAllByText('Nenhum pedido pendente')).toHaveLength(2);
    expect(within(screen.getByRole('region', { name: 'Retirada' })).getByText('Nenhum pedido pendente')).toBeInTheDocument();
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
  });

  it('mostra o erro da listagem e tenta de novo', async () => {
    const listarRetiradasPendentes = vi
      .fn()
      .mockRejectedValueOnce(erroApi(0, 'SEM_CONEXAO', 'Não foi possível conectar ao servidor. Tente novamente.'))
      .mockResolvedValue([RETIRADA]);
    renderizar(criarServicos({ listarRetiradasPendentes }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Não foi possível conectar ao servidor. Tente novamente.');
    await userEvent.click(screen.getByRole('button', { name: 'Tentar novamente' }));

    expect(await linhaDe('João Pereira')).toBeInTheDocument();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('usa uma mensagem padrão quando a falha não vem da API', async () => {
    renderizar(criarServicos({ listarReagendamentosPendentes: vi.fn().mockRejectedValue(new Error('falha')) }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Não foi possível carregar os pedidos.');
  });

  it('estudo fora da lista da sessão ou 404 da API é "não encontrado"', async () => {
    renderizar(criarServicos({}, []));
    expect(await screen.findByRole('heading', { name: 'Estudo não encontrado' })).toBeInTheDocument();
  });

  it('404 da listagem também é "não encontrado"', async () => {
    renderizar(
      criarServicos({
        listarReagendamentosPendentes: vi.fn().mockRejectedValue(erroApi(404, 'RECURSO_NAO_ENCONTRADO', 'Estudo não encontrado.')),
      }),
    );
    expect(await screen.findByRole('heading', { name: 'Estudo não encontrado' })).toBeInTheDocument();
  });

  it('com o estudo encerrado, só consulta: sem ações e com o aviso', async () => {
    renderizar(criarServicos({}, [{ ...ESTUDO, estado: 'ENCERRADO' }]));

    await linhaDe('Maria Souza');
    expect(screen.getByText('Os pedidos só podem ser respondidos com o estudo em Recrutamento ou Execução.')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Aprovar|Recusar|Concluir/ })).not.toBeInTheDocument();
  });
});

describe('PedidosEstudo: aprovação do reagendamento', () => {
  it('abre com a data desejada, aprova a data editada, notifica e recarrega a lista', async () => {
    const aprovarReagendamento = vi
      .fn()
      .mockResolvedValue({ ...REAGENDAMENTO, situacao: 'APROVADA', dataHoraAprovada: '2026-12-12T18:30:00Z' });
    const listarReagendamentosPendentes = vi.fn().mockResolvedValueOnce([REAGENDAMENTO]).mockResolvedValue([]);
    renderizar(criarServicos({ aprovarReagendamento, listarReagendamentosPendentes }));

    const janela = await abrirAprovacao();
    expect(within(janela).getByText(/Visita final de Maria Souza, hoje em 10\/12\/2026 às 09:00/)).toBeInTheDocument();
    const data = within(janela).getByLabelText('Data');
    expect(data).toHaveValue('2026-12-12');
    expect(data).toHaveAttribute('min', '2026-11-30');
    expect(data).toHaveAttribute('max', '2026-12-20');
    expect(within(janela).getByLabelText('Hora')).toHaveValue('14:00');

    fireEvent.change(within(janela).getByLabelText('Hora'), { target: { value: '15:30' } });
    await userEvent.click(within(janela).getByRole('button', { name: 'Aprovar' }));

    expect(aprovarReagendamento).toHaveBeenCalledWith(3, 1, { dataHoraAprovada: '2026-12-12T18:30:00Z' });
    expect(await screen.findByRole('status')).toHaveTextContent(
      'Reagendamento de Maria Souza aprovado: Visita final em 12/12/2026 às 15:30.',
    );
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    await waitFor(() => expect(listarReagendamentosPendentes).toHaveBeenCalledTimes(2));
    expect(within(screen.getByRole('region', { name: 'Reagendamento' })).getByText('Nenhum pedido pendente')).toBeInTheDocument();
  });

  it('valida a data como no agendamento: não antes de hoje e dentro do período do estudo', async () => {
    const servicos = criarServicos();
    renderizar(servicos);
    const janela = await abrirAprovacao();
    const data = within(janela).getByLabelText('Data');

    fireEvent.change(data, { target: { value: '2026-11-29' } });
    await userEvent.click(within(janela).getByRole('button', { name: 'Aprovar' }));
    expect(within(janela).getByText('A data da visita não pode ser anterior a hoje.')).toBeInTheDocument();

    fireEvent.change(data, { target: { value: '2026-12-21' } });
    await userEvent.click(within(janela).getByRole('button', { name: 'Aprovar' }));
    expect(
      within(janela).getByText('A data da visita deve estar dentro do período do estudo (20/10/2026 a 20/12/2026).'),
    ).toBeInTheDocument();

    fireEvent.change(within(janela).getByLabelText('Hora'), { target: { value: '' } });
    await userEvent.click(within(janela).getByRole('button', { name: 'Aprovar' }));
    expect(within(janela).getByText('Informe a hora da visita.')).toBeInTheDocument();
    expect(servicos.pedidos.aprovarReagendamento).not.toHaveBeenCalled();
  });

  it('mostra no campo a data recusada pelo backend (DATA_VISITA_INVALIDA e VALIDACAO_INVALIDA)', async () => {
    const aprovarReagendamento = vi
      .fn()
      .mockRejectedValueOnce(erroApi(400, 'DATA_VISITA_INVALIDA', 'A data da visita está fora do período permitido.'))
      .mockRejectedValueOnce(
        erroApi(400, 'VALIDACAO_INVALIDA', 'Confira os campos informados.', { dataHoraAprovada: 'Informe a nova data e hora.' }),
      );
    renderizar(criarServicos({ aprovarReagendamento }));
    const janela = await abrirAprovacao();

    await userEvent.click(within(janela).getByRole('button', { name: 'Aprovar' }));
    expect(await within(janela).findByText('A data da visita está fora do período permitido.')).toBeInTheDocument();
    expect(within(janela).getByLabelText('Data')).toHaveAttribute('aria-invalid', 'true');

    await userEvent.click(within(janela).getByRole('button', { name: 'Aprovar' }));
    expect(await within(janela).findByText('Informe a nova data e hora.')).toBeInTheDocument();
  });

  it('pedido que não está mais pendente: mostra a mensagem no diálogo e recarrega a lista ao fechar', async () => {
    const aprovarReagendamento = vi
      .fn()
      .mockRejectedValue(erroApi(400, 'SOLICITACAO_NAO_PENDENTE', 'O pedido já foi respondido ou cancelado.'));
    const listarReagendamentosPendentes = vi.fn().mockResolvedValueOnce([REAGENDAMENTO]).mockResolvedValue([]);
    renderizar(criarServicos({ aprovarReagendamento, listarReagendamentosPendentes }));
    const janela = await abrirAprovacao();

    await userEvent.click(within(janela).getByRole('button', { name: 'Aprovar' }));
    expect(await within(janela).findByRole('alert')).toHaveTextContent('O pedido já foi respondido ou cancelado.');
    expect(listarReagendamentosPendentes).toHaveBeenCalledTimes(1);

    await userEvent.click(within(janela).getByRole('button', { name: 'Cancelar' }));
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    await waitFor(() => expect(screen.queryByText('Maria Souza')).not.toBeInTheDocument());
    expect(listarReagendamentosPendentes).toHaveBeenCalledTimes(2);
  });

  it('outros erros aparecem no aviso do diálogo, sem recarregar ao fechar', async () => {
    const aprovarReagendamento = vi
      .fn()
      .mockRejectedValueOnce(erroApi(400, 'ESTADO_ESTUDO_INVALIDO', 'O estudo não permite responder pedidos de reagendamento.'))
      .mockRejectedValueOnce(new Error('falha'));
    const servicos = criarServicos({ aprovarReagendamento });
    renderizar(servicos);
    const janela = await abrirAprovacao();

    await userEvent.click(within(janela).getByRole('button', { name: 'Aprovar' }));
    expect(await within(janela).findByRole('alert')).toHaveTextContent('O estudo não permite responder pedidos de reagendamento.');
    await userEvent.click(within(janela).getByRole('button', { name: 'Aprovar' }));
    expect(await within(janela).findByText('Não foi possível aprovar o pedido.')).toBeInTheDocument();

    await userEvent.click(within(janela).getByRole('button', { name: 'Cancelar' }));
    expect(servicos.pedidos.listarReagendamentosPendentes).toHaveBeenCalledTimes(1);
  });
});

describe('PedidosEstudo: recusa do reagendamento', () => {
  it('exige a justificativa, conta os caracteres e recusa com o texto aparado', async () => {
    const recusarReagendamento = vi.fn().mockResolvedValue({ ...REAGENDAMENTO, situacao: 'RECUSADA' });
    renderizar(criarServicos({ recusarReagendamento }));
    const janela = await abrirRecusa();
    const campo = within(janela).getByLabelText('Justificativa da recusa (obrigatória)');

    await userEvent.click(within(janela).getByRole('button', { name: 'Recusar' }));
    expect(within(janela).getByText('Informe a justificativa da recusa.')).toBeInTheDocument();
    expect(campo).toHaveFocus();
    expect(recusarReagendamento).not.toHaveBeenCalled();
    expect(within(janela).getByText('0/500')).toBeInTheDocument();

    await userEvent.type(campo, '  Sem horário livre.  ');
    expect(within(janela).getByText('18/500')).toBeInTheDocument();
    await userEvent.click(within(janela).getByRole('button', { name: 'Recusar' }));

    expect(recusarReagendamento).toHaveBeenCalledWith(3, 1, { justificativaRecusa: 'Sem horário livre.' });
    expect(await screen.findByRole('status')).toHaveTextContent('Pedido de reagendamento de Maria Souza recusado.');
  });

  it('mostra no campo a justificativa recusada pelo backend e, nos outros erros, o aviso', async () => {
    const recusarReagendamento = vi
      .fn()
      .mockRejectedValueOnce(erroApi(400, 'JUSTIFICATIVA_RECUSA_INVALIDA', 'A justificativa deve ter entre 1 e 500 caracteres.'))
      .mockRejectedValueOnce(new Error('falha'));
    renderizar(criarServicos({ recusarReagendamento }));
    const janela = await abrirRecusa();

    await userEvent.type(within(janela).getByLabelText('Justificativa da recusa (obrigatória)'), 'Ok.');
    await userEvent.click(within(janela).getByRole('button', { name: 'Recusar' }));
    expect(await within(janela).findByText('A justificativa deve ter entre 1 e 500 caracteres.')).toBeInTheDocument();
    await waitFor(() => expect(within(janela).getByLabelText('Justificativa da recusa (obrigatória)')).toHaveFocus());

    await userEvent.click(within(janela).getByRole('button', { name: 'Recusar' }));
    expect(await within(janela).findByRole('alert')).toHaveTextContent('Não foi possível recusar o pedido.');
  });

  it('recusa local de justificativa acima de 500 caracteres', async () => {
    const servicos = criarServicos();
    renderizar(servicos);
    const janela = await abrirRecusa();

    fireEvent.change(within(janela).getByLabelText('Justificativa da recusa (obrigatória)'), {
      target: { value: 'a'.repeat(501) },
    });
    await userEvent.click(within(janela).getByRole('button', { name: 'Recusar' }));

    expect(within(janela).getByText('A justificativa pode ter até 500 caracteres.')).toBeInTheDocument();
    expect(servicos.pedidos.recusarReagendamento).not.toHaveBeenCalled();
  });
});

describe('PedidosEstudo: conclusão da retirada', () => {
  it('mostra as consequências e o motivo do pedido, conclui, notifica e recarrega a lista', async () => {
    const concluirRetirada = vi.fn().mockResolvedValue({ ...RETIRADA, situacao: 'CONCLUIDA' });
    const listarRetiradasPendentes = vi.fn().mockResolvedValueOnce([RETIRADA]).mockResolvedValue([]);
    renderizar(criarServicos({ concluirRetirada, listarRetiradasPendentes }));

    const janela = await abrirConclusao();
    expect(within(janela).getByText('As visitas ainda agendadas serão canceladas.')).toBeInTheDocument();
    expect(within(janela).getByText(/A retirada não pode ser desfeita/)).toBeInTheDocument();
    expect(within(janela).getByText('Mudança de cidade (fictício).')).toBeInTheDocument();
    expect(within(janela).queryByRole('textbox')).not.toBeInTheDocument();

    await userEvent.click(within(janela).getByRole('button', { name: 'Concluir retirada' }));

    expect(concluirRetirada).toHaveBeenCalledWith(3, 1);
    expect(await screen.findByRole('status')).toHaveTextContent('Retirada de João Pereira concluída.');
    await waitFor(() => expect(screen.queryByText('João Pereira')).not.toBeInTheDocument());
    expect(listarRetiradasPendentes).toHaveBeenCalledTimes(2);
  });

  it('sem motivo no pedido, avisa que fica o texto automático', async () => {
    renderizar(criarServicos({ listarRetiradasPendentes: vi.fn().mockResolvedValue([{ ...RETIRADA, motivo: null }]) }));

    const janela = await abrirConclusao();
    expect(
      within(janela).getByText(
        'Não informado. Fica registrado no histórico: "Retirada voluntária solicitada pelo participante".',
      ),
    ).toBeInTheDocument();
  });

  it('pedido já concluído: mostra a mensagem no diálogo e recarrega ao fechar', async () => {
    const concluirRetirada = vi
      .fn()
      .mockRejectedValueOnce(erroApi(400, 'SOLICITACAO_NAO_PENDENTE', 'O pedido já foi concluído.'))
      .mockRejectedValueOnce(new Error('falha'));
    const listarRetiradasPendentes = vi.fn().mockResolvedValue([RETIRADA]);
    renderizar(criarServicos({ concluirRetirada, listarRetiradasPendentes }));
    const janela = await abrirConclusao();

    await userEvent.click(within(janela).getByRole('button', { name: 'Concluir retirada' }));
    expect(await within(janela).findByRole('alert')).toHaveTextContent('O pedido já foi concluído.');
    await userEvent.click(within(janela).getByRole('button', { name: 'Concluir retirada' }));
    expect(await within(janela).findByRole('alert')).toHaveTextContent('Não foi possível concluir a retirada.');

    await userEvent.click(within(janela).getByRole('button', { name: 'Cancelar' }));
    await waitFor(() => expect(listarRetiradasPendentes).toHaveBeenCalledTimes(2));
  });

  it('se a lista não puder ser recarregada depois da ação, mantém a anterior', async () => {
    const listarRetiradasPendentes = vi.fn().mockResolvedValueOnce([RETIRADA]).mockRejectedValue(new Error('falha'));
    renderizar(
      criarServicos({ concluirRetirada: vi.fn().mockResolvedValue({ ...RETIRADA }), listarRetiradasPendentes }),
    );
    const janela = await abrirConclusao();

    await userEvent.click(within(janela).getByRole('button', { name: 'Concluir retirada' }));

    expect(await screen.findByRole('status')).toHaveTextContent('Retirada de João Pereira concluída.');
    await waitFor(() => expect(listarRetiradasPendentes).toHaveBeenCalledTimes(2));
    expect(screen.getByText('João Pereira')).toBeInTheDocument();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });
});
