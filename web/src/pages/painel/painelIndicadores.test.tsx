import { act, render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes, useLocation } from 'react-router';
import { describe, expect, it, vi } from 'vitest';
import type { UsuarioSessao } from '../../api/autenticacao';
import { ErroRequisicao } from '../../api/erros';
import type { Estudo, ServicoEstudos } from '../../api/estudos';
import type { PainelEstudo, ServicoPainel } from '../../api/painel';
import type { ServicoRelatorio } from '../../api/relatorio';
import PainelIndicadores from './PainelIndicadores';

// <-------------------TESTES DO PAINEL DE INDICADORES (RF21)------------------->
const COORDENADOR: UsuarioSessao = { id: 3, nome: 'Carlos Coordenador', email: 'carlos@exemplo.com', perfil: 'COORDENADOR', deveTrocarSenha: false };
const PESQUISADORA: UsuarioSessao = { id: 2, nome: 'Paula Pesquisadora', email: 'paula@exemplo.com', perfil: 'PESQUISADOR', deveTrocarSenha: false };

const HABITOS: Estudo = {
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

const SONO: Estudo = { ...HABITOS, id: 5, titulo: 'Sono e rotina', estado: 'EXECUCAO', limiteParticipantes: 1 };

const PAINEL_HABITOS: PainelEstudo = {
  estudoId: 3,
  totalCandidatos: 8,
  totalIncluidos: 5,
  participantesAtivos: 4,
  participantesRetirados: 1,
  visitasRealizadas: 6,
  visitasPendentes: 2,
};

const PAINEL_SONO: PainelEstudo = {
  estudoId: 5,
  totalCandidatos: 1234,
  totalIncluidos: 1,
  participantesAtivos: 0,
  participantesRetirados: 1,
  visitasRealizadas: 0,
  visitasPendentes: 0,
};

function criarServicos(estudos: Estudo[] = [HABITOS, SONO], consultar?: ServicoPainel['consultar']) {
  const servicoEstudos: ServicoEstudos = {
    listar: vi.fn().mockResolvedValue(estudos),
    cadastrar: vi.fn(),
    alterarEstado: vi.fn(),
  };
  const servicoPainel: ServicoPainel = {
    consultar:
      consultar ?? vi.fn((id: number) => Promise.resolve(id === 5 ? PAINEL_SONO : PAINEL_HABITOS)),
  };
  const servicoRelatorio: ServicoRelatorio = {
    gerar: vi.fn((id: number) =>
      Promise.resolve({
        arquivo: new Blob(['%PDF'], { type: 'application/pdf' }),
        nomeArquivo: `relatorio-estudo-${id}.pdf`,
      }),
    ),
  };
  return { estudos: servicoEstudos, painel: servicoPainel, relatorio: servicoRelatorio, salvar: vi.fn() };
}

// Mostra o endereço atual, para conferir o estudo guardado em ?estudo=
function Endereco() {
  const { search } = useLocation();
  return <output aria-label="Endereço">{search}</output>;
}

function renderizar(servicos: ReturnType<typeof criarServicos>, usuario = COORDENADOR, endereco = '/painel') {
  return render(
    <MemoryRouter initialEntries={[endereco]}>
      <Routes>
        <Route
          path="/painel"
          element={
            <>
              <PainelIndicadores
                servicoEstudos={servicos.estudos}
                servicoPainel={servicos.painel}
                servicoRelatorio={servicos.relatorio}
                salvarArquivo={servicos.salvar}
                usuario={usuario}
              />
              <Endereco />
            </>
          }
        />
      </Routes>
    </MemoryRouter>,
  );
}

const indicador = (rotulo: string) => screen.getByText(rotulo).closest('li') as HTMLElement;

describe('PainelIndicadores', () => {
  it('abre o primeiro estudo da lista com as contagens do recrutamento e das visitas', async () => {
    const servicos = criarServicos();
    renderizar(servicos);

    expect(screen.getByText('Carregando estudos…')).toBeInTheDocument();
    expect(await screen.findByText('Candidatos cadastrados')).toBeInTheDocument();

    expect(screen.getByRole('heading', { name: 'Painel de indicadores' })).toBeInTheDocument();
    expect(screen.getByLabelText('Estudo')).toHaveValue('3');
    expect(screen.getByText('Recrutamento', { selector: 'span' })).toBeInTheDocument();
    expect(servicos.painel.consultar).toHaveBeenCalledWith(3);

    const recrutamento = screen.getByRole('region', { name: 'Recrutamento' });
    expect(within(recrutamento).getAllByRole('listitem')).toHaveLength(4);
    expect(indicador('Candidatos cadastrados')).toHaveTextContent('8');
    expect(indicador('Participantes incluídos')).toHaveTextContent('5 de 30 vagas preenchidas');
    expect(indicador('Ativos')).toHaveTextContent('4');
    expect(indicador('Retirados')).toHaveTextContent('1');

    const visitas = screen.getByRole('region', { name: 'Visitas' });
    expect(within(visitas).getAllByRole('listitem')).toHaveLength(2);
    expect(indicador('Visitas realizadas')).toHaveTextContent('6');
    expect(indicador('Visitas pendentes')).toHaveTextContent('2');
    expect(indicador('Visitas pendentes')).toHaveTextContent('Agendadas, inclusive com a data já passada');
    expect(screen.getByText(/inclusive de quem foi retirado depois/)).toBeInTheDocument();
  });

  it('troca de estudo pela lista, guarda a escolha no endereço e formata os números', async () => {
    const usuario = userEvent.setup();
    const servicos = criarServicos();
    renderizar(servicos);
    await screen.findByText('Candidatos cadastrados');

    await usuario.selectOptions(screen.getByLabelText('Estudo'), 'Sono e rotina');

    expect(await screen.findByText('1 de 1 vaga preenchidas')).toBeInTheDocument();
    expect(indicador('Candidatos cadastrados')).toHaveTextContent('1.234');
    expect(screen.getByText('Execução')).toBeInTheDocument();
    expect(screen.getByLabelText('Endereço')).toHaveTextContent('?estudo=5');
    expect(servicos.painel.consultar).toHaveBeenLastCalledWith(5);
  });

  it('abre o estudo indicado no endereço', async () => {
    const servicos = criarServicos();
    renderizar(servicos, COORDENADOR, '/painel?estudo=5');

    expect(await screen.findByText('1 de 1 vaga preenchidas')).toBeInTheDocument();
    expect(screen.getByLabelText('Estudo')).toHaveValue('5');
    expect(servicos.painel.consultar).not.toHaveBeenCalledWith(3);
  });

  it('com estudo fora da lista no endereço, avisa sem consultar o painel', async () => {
    const usuario = userEvent.setup();
    const servicos = criarServicos();
    renderizar(servicos, COORDENADOR, '/painel?estudo=99');

    expect(await screen.findByRole('heading', { name: 'Estudo não encontrado' })).toBeInTheDocument();
    expect(screen.getByLabelText('Estudo')).toHaveValue('');
    expect(servicos.painel.consultar).not.toHaveBeenCalled();

    await usuario.selectOptions(screen.getByLabelText('Estudo'), 'Acompanhamento de hábitos');
    expect(await screen.findByText('Candidatos cadastrados')).toBeInTheDocument();
    expect(screen.queryByRole('heading', { name: 'Estudo não encontrado' })).not.toBeInTheDocument();
  });

  it('com 404 do painel, mostra o estudo como não encontrado', async () => {
    const servicos = criarServicos(
      [HABITOS],
      vi.fn().mockRejectedValue(new ErroRequisicao(404, { codigo: 'RECURSO_NAO_ENCONTRADO', mensagem: 'Estudo não encontrado.' })),
    );
    renderizar(servicos);

    expect(await screen.findByRole('heading', { name: 'Estudo não encontrado' })).toBeInTheDocument();
    expect(screen.queryByText('Candidatos cadastrados')).not.toBeInTheDocument();
  });

  it('sem estudos, orienta o pesquisador a cadastrar um', async () => {
    renderizar(criarServicos([]), PESQUISADORA);

    expect(await screen.findByRole('heading', { name: 'Nenhum estudo disponível' })).toBeInTheDocument();
    expect(screen.getByText('Cadastre um estudo para acompanhar os indicadores.')).toBeInTheDocument();
    expect(screen.queryByLabelText('Estudo')).not.toBeInTheDocument();
  });

  it('sem estudos, explica ao coordenador que depende do vínculo', async () => {
    renderizar(criarServicos([]));

    expect(await screen.findByText('Os indicadores aparecem quando um estudo for vinculado a você.')).toBeInTheDocument();
  });

  it('com falha na lista de estudos, permite tentar de novo', async () => {
    const usuario = userEvent.setup();
    const servicos = criarServicos();
    vi.mocked(servicos.estudos.listar)
      .mockRejectedValueOnce(new ErroRequisicao(500, { codigo: 'ERRO_INTERNO', mensagem: 'Falha no servidor.' }))
      .mockRejectedValueOnce(new Error('rede'));
    renderizar(servicos);

    expect(await screen.findByRole('alert')).toHaveTextContent('Falha no servidor.');
    await usuario.click(screen.getByRole('button', { name: 'Tentar novamente' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Não foi possível carregar os estudos.');

    await usuario.click(screen.getByRole('button', { name: 'Tentar novamente' }));
    expect(await screen.findByText('Candidatos cadastrados')).toBeInTheDocument();
  });

  it('com falha no painel, mostra o erro e consulta de novo', async () => {
    const usuario = userEvent.setup();
    const consultar = vi
      .fn()
      .mockRejectedValueOnce(new Error('rede'))
      .mockRejectedValueOnce(new ErroRequisicao(500, { codigo: 'ERRO_INTERNO', mensagem: 'Falha no servidor.' }))
      .mockResolvedValue(PAINEL_HABITOS);
    renderizar(criarServicos([HABITOS], consultar));

    expect(await screen.findByRole('alert')).toHaveTextContent('Não foi possível carregar os indicadores.');
    await usuario.click(screen.getByRole('button', { name: 'Tentar novamente' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Falha no servidor.');

    await usuario.click(screen.getByRole('button', { name: 'Tentar novamente' }));
    expect(await screen.findByText('Candidatos cadastrados')).toBeInTheDocument();
    expect(consultar).toHaveBeenCalledTimes(3);
  });

  it('atualiza as contagens pelo botão Atualizar', async () => {
    const usuario = userEvent.setup();
    const consultar = vi
      .fn()
      .mockResolvedValueOnce(PAINEL_HABITOS)
      .mockResolvedValueOnce({ ...PAINEL_HABITOS, visitasRealizadas: 7 });
    renderizar(criarServicos([HABITOS], consultar));
    expect(await screen.findByText('Visitas realizadas')).toBeInTheDocument();
    expect(indicador('Visitas realizadas')).toHaveTextContent('6');

    await usuario.click(screen.getByRole('button', { name: 'Atualizar' }));

    expect(await screen.findByText('7')).toBeInTheDocument();
    expect(consultar).toHaveBeenCalledTimes(2);
  });

  it('ignora a resposta de um estudo que deixou de estar escolhido', async () => {
    const usuario = userEvent.setup();
    let responderHabitos: (painel: PainelEstudo) => void = () => undefined;
    const consultar = vi.fn((id: number) =>
      id === 3
        ? new Promise<PainelEstudo>((resolver) => {
            responderHabitos = resolver;
          })
        : Promise.resolve(PAINEL_SONO),
    );
    renderizar(criarServicos([HABITOS, SONO], consultar));
    expect(await screen.findByText('Carregando indicadores…')).toBeInTheDocument();

    await usuario.selectOptions(screen.getByLabelText('Estudo'), 'Sono e rotina');
    expect(await screen.findByText('1 de 1 vaga preenchidas')).toBeInTheDocument();

    responderHabitos(PAINEL_HABITOS);
    await Promise.resolve();
    expect(indicador('Candidatos cadastrados')).toHaveTextContent('1.234');
  });

  it('mostra o item Painel no menu do pesquisador', async () => {
    renderizar(criarServicos(), PESQUISADORA);
    await screen.findByText('Candidatos cadastrados');

    const menu = screen.getByRole('navigation', { name: 'Menu principal' });
    expect(within(menu).getByRole('link', { name: 'Painel' })).toHaveAttribute('href', '/painel');
  });

  // <-------------------RELATÓRIO EM PDF (RF22)------------------->
  it('baixa o relatório do estudo escolhido com o nome do arquivo e avisa', async () => {
    const usuario = userEvent.setup();
    const servicos = criarServicos();
    renderizar(servicos);
    await screen.findByText('Candidatos cadastrados');

    await usuario.click(screen.getByRole('button', { name: 'Baixar relatório (PDF)' }));

    expect(await screen.findByText('Relatório baixado: relatorio-estudo-3.pdf.')).toHaveAttribute('role', 'status');
    expect(servicos.relatorio.gerar).toHaveBeenCalledWith(3);
    expect(servicos.salvar).toHaveBeenCalledWith(expect.any(Blob), 'relatorio-estudo-3.pdf');
  });

  it('desabilita o botão enquanto gera e não pede o relatório duas vezes', async () => {
    const usuario = userEvent.setup();
    const servicos = criarServicos();
    let responder: () => void = () => undefined;
    vi.mocked(servicos.relatorio.gerar).mockImplementationOnce(
      () =>
        new Promise((resolver) => {
          responder = () => resolver({ arquivo: new Blob(['%PDF']), nomeArquivo: 'relatorio-estudo-3.pdf' });
        }),
    );
    renderizar(servicos);
    await screen.findByText('Candidatos cadastrados');

    await usuario.click(screen.getByRole('button', { name: 'Baixar relatório (PDF)' }));
    const botao = screen.getByRole('button', { name: 'Gerando relatório…' });
    expect(botao).toBeDisabled();
    expect(botao).toHaveAttribute('aria-busy', 'true');
    expect(servicos.salvar).not.toHaveBeenCalled();

    responder();
    expect(await screen.findByRole('button', { name: 'Baixar relatório (PDF)' })).toBeEnabled();
    expect(servicos.relatorio.gerar).toHaveBeenCalledTimes(1);
    expect(servicos.salvar).toHaveBeenCalledTimes(1);
  });

  it('com 404 no relatório, avisa que o estudo não está mais vinculado', async () => {
    const usuario = userEvent.setup();
    const servicos = criarServicos();
    vi.mocked(servicos.relatorio.gerar).mockRejectedValueOnce(
      new ErroRequisicao(404, { codigo: 'RECURSO_NAO_ENCONTRADO', mensagem: 'Estudo não encontrado.' }),
    );
    renderizar(servicos);
    await screen.findByText('Candidatos cadastrados');

    await usuario.click(screen.getByRole('button', { name: 'Baixar relatório (PDF)' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('O estudo não existe ou não está mais vinculado a você.');
    expect(servicos.salvar).not.toHaveBeenCalled();
    expect(screen.queryByText(/Relatório baixado/)).not.toBeInTheDocument();
  });

  it('com falha no relatório, mostra a mensagem e ela some ao trocar de estudo', async () => {
    const usuario = userEvent.setup();
    const servicos = criarServicos();
    vi.mocked(servicos.relatorio.gerar)
      .mockRejectedValueOnce(new ErroRequisicao(500, { codigo: 'ERRO_INTERNO', mensagem: 'Falha no servidor.' }))
      .mockRejectedValueOnce(new Error('rede'));
    renderizar(servicos);
    await screen.findByText('Candidatos cadastrados');

    await usuario.click(screen.getByRole('button', { name: 'Baixar relatório (PDF)' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Falha no servidor.');

    await usuario.click(screen.getByRole('button', { name: 'Baixar relatório (PDF)' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Não foi possível gerar o relatório. Tente novamente.');

    await usuario.selectOptions(screen.getByLabelText('Estudo'), 'Sono e rotina');
    expect(await screen.findByText('1 de 1 vaga preenchidas')).toBeInTheDocument();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('esconde a notificação depois de alguns segundos', async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true });
    try {
      const usuario = userEvent.setup({ advanceTimers: vi.advanceTimersByTime });
      renderizar(criarServicos());
      await screen.findByText('Candidatos cadastrados');

      await usuario.click(screen.getByRole('button', { name: 'Baixar relatório (PDF)' }));
      expect(await screen.findByText(/Relatório baixado/)).toBeInTheDocument();

      await act(() => vi.advanceTimersByTimeAsync(6000));
      expect(screen.queryByText(/Relatório baixado/)).not.toBeInTheDocument();
    } finally {
      vi.useRealTimers();
    }
  });

  it('não mostra o botão do relatório enquanto os indicadores não carregam', async () => {
    renderizar(criarServicos([HABITOS], () => new Promise(() => undefined)));

    expect(await screen.findByText('Carregando indicadores…')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Baixar relatório (PDF)' })).not.toBeInTheDocument();
  });

  // <-------------------VALIDAÇÕES (TASK 4073)------------------->
  it('sem ações de relatório e de atualizar quando o painel falha ou o estudo não é encontrado', async () => {
    const consultar = vi
      .fn()
      .mockRejectedValueOnce(new ErroRequisicao(500, { codigo: 'ERRO_INTERNO', mensagem: 'Falha no servidor.' }));
    renderizar(criarServicos([HABITOS], consultar));
    expect(await screen.findByRole('alert')).toHaveTextContent('Falha no servidor.');
    expect(screen.queryByRole('button', { name: 'Baixar relatório (PDF)' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Atualizar' })).not.toBeInTheDocument();
  });

  it('com estudo fora da lista, não oferece o relatório', async () => {
    const servicos = criarServicos();
    renderizar(servicos, COORDENADOR, '/painel?estudo=abc');

    expect(await screen.findByRole('heading', { name: 'Estudo não encontrado' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Baixar relatório (PDF)' })).not.toBeInTheDocument();
    expect(servicos.relatorio.gerar).not.toHaveBeenCalled();
  });

  it('mostra zero nas contagens de um estudo sem registros e no singular as vagas', async () => {
    const vazio: PainelEstudo = {
      estudoId: 5,
      totalCandidatos: 0,
      totalIncluidos: 0,
      participantesAtivos: 0,
      participantesRetirados: 0,
      visitasRealizadas: 0,
      visitasPendentes: 0,
    };
    renderizar(criarServicos([SONO], () => Promise.resolve(vazio)));

    expect(await screen.findByText('0 de 1 vaga preenchidas')).toBeInTheDocument();
    for (const rotulo of ['Candidatos cadastrados', 'Ativos', 'Retirados', 'Visitas realizadas', 'Visitas pendentes']) {
      expect(within(indicador(rotulo)).getByText('0')).toBeInTheDocument();
    }
  });

  it('a pesquisadora também baixa o relatório do próprio estudo', async () => {
    const usuario = userEvent.setup();
    const servicos = criarServicos();
    renderizar(servicos, PESQUISADORA, '/painel?estudo=5');
    expect(await screen.findByText('1 de 1 vaga preenchidas')).toBeInTheDocument();

    await usuario.click(screen.getByRole('button', { name: 'Baixar relatório (PDF)' }));

    expect(await screen.findByText('Relatório baixado: relatorio-estudo-5.pdf.')).toBeInTheDocument();
    expect(servicos.relatorio.gerar).toHaveBeenCalledWith(5);
  });

  it('depois de uma falha, um novo download com sucesso tira o aviso de erro', async () => {
    const usuario = userEvent.setup();
    const servicos = criarServicos();
    vi.mocked(servicos.relatorio.gerar).mockRejectedValueOnce(new Error('rede'));
    renderizar(servicos);
    await screen.findByText('Candidatos cadastrados');

    await usuario.click(screen.getByRole('button', { name: 'Baixar relatório (PDF)' }));
    expect(await screen.findByRole('alert')).toBeInTheDocument();

    await usuario.click(screen.getByRole('button', { name: 'Baixar relatório (PDF)' }));
    expect(await screen.findByText('Relatório baixado: relatorio-estudo-3.pdf.')).toBeInTheDocument();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
    expect(servicos.salvar).toHaveBeenCalledTimes(1);
  });

  // <-------------------RESPOSTAS ATRASADAS------------------->
  type ListaPendente = { resolver: (lista: Estudo[]) => void; rejeitar: (erro: unknown) => void };
  const terminarLista: [string, (pendente: ListaPendente) => void][] = [
    ['chega', (pendente) => pendente.resolver([HABITOS])],
    ['falha', (pendente) => pendente.rejeitar(new Error('rede'))],
  ];

  it.each(terminarLista)('ignora a lista de estudos que %s depois de sair da tela', async (_, responder) => {
    const servicos = criarServicos();
    const pendente: ListaPendente = {
      resolver: () => undefined,
      rejeitar: () => undefined,
    };
    vi.mocked(servicos.estudos.listar).mockImplementationOnce(
      () =>
        new Promise((resolver, rejeitar) => {
          pendente.resolver = resolver;
          pendente.rejeitar = rejeitar;
        }),
    );
    const erroNoConsole = vi.spyOn(console, 'error');
    const { unmount } = renderizar(servicos);

    unmount();
    await act(async () => responder(pendente));

    expect(servicos.painel.consultar).not.toHaveBeenCalled();
    expect(erroNoConsole).not.toHaveBeenCalled();
    erroNoConsole.mockRestore();
  });

  it('ignora o erro do painel de um estudo que deixou de estar escolhido', async () => {
    const usuario = userEvent.setup();
    let falharHabitos: (erro: unknown) => void = () => undefined;
    const consultar = vi.fn((id: number) =>
      id === 3
        ? new Promise<PainelEstudo>((_, rejeitar) => {
            falharHabitos = rejeitar;
          })
        : Promise.resolve(PAINEL_SONO),
    );
    renderizar(criarServicos([HABITOS, SONO], consultar));
    expect(await screen.findByText('Carregando indicadores…')).toBeInTheDocument();

    await usuario.selectOptions(screen.getByLabelText('Estudo'), 'Sono e rotina');
    expect(await screen.findByText('1 de 1 vaga preenchidas')).toBeInTheDocument();

    await act(async () => falharHabitos(new ErroRequisicao(500, { codigo: 'ERRO_INTERNO', mensagem: 'Falha.' })));
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
    expect(indicador('Candidatos cadastrados')).toHaveTextContent('1.234');
  });
});
