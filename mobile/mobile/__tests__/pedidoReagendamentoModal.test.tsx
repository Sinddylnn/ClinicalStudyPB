import React from 'react';
import { fireEvent, render, screen } from '@testing-library/react-native';
import PedidoReagendamentoModal from '../../components/PedidoReagendamentoModal';

// Fontes não existem no ambiente de teste (mesmo mock dos outros testes)
jest.mock('expo-font', () => ({
  useFonts: () => [true, null],
  isLoaded: () => true,
  loadAsync: jest.fn(),
}));

const MSG_DATA = 'Informe a nova data no formato DD/MM/AAAA.';
const MSG_HORA = 'Informe a nova hora no formato HH:mm.';

async function montar(
  extra: Partial<React.ComponentProps<typeof PedidoReagendamentoModal>> = {}
) {
  const props = {
    tituloVisita: 'Visita 2 • Acompanhamento',
    dataAtual: 'Quinta, 05/11/2026 • 09:00',
    enviando: false,
    erro: null,
    aoEnviar: jest.fn(),
    aoCancelar: jest.fn(),
    ...extra,
  };
  await render(<PedidoReagendamentoModal {...props} />);
  return props;
}

async function preencher(data: string, hora: string, motivo?: string) {
  await fireEvent.changeText(screen.getByTestId('campo-data-reagendamento'), data);
  await fireEvent.changeText(screen.getByTestId('campo-hora-reagendamento'), hora);
  if (motivo) {
    await fireEvent.changeText(screen.getByTestId('campo-motivo-reagendamento'), motivo);
  }
}

async function enviar() {
  await fireEvent.press(screen.getByTestId('botao-enviar-reagendamento'));
}

describe('Formulário de pedido de reagendamento', () => {
  it('exibe a visita, a data atual e os campos', async () => {
    await montar();

    expect(screen.getByText('Novo pedido de reagendamento')).toBeTruthy();
    expect(screen.getByText('Visita 2 • Acompanhamento')).toBeTruthy();
    expect(screen.getByText('Data atual: Quinta, 05/11/2026 • 09:00')).toBeTruthy();
    expect(screen.getByTestId('campo-data-reagendamento')).toBeTruthy();
    expect(screen.getByTestId('campo-hora-reagendamento')).toBeTruthy();
    expect(screen.getByTestId('campo-motivo-reagendamento')).toBeTruthy();
    expect(screen.queryByTestId('erro-reagendamento')).toBeNull();
  });

  it('coloca a barra e os dois pontos sozinhos ao digitar', async () => {
    await montar();

    await fireEvent.changeText(screen.getByTestId('campo-data-reagendamento'), '05122026');
    await fireEvent.changeText(screen.getByTestId('campo-hora-reagendamento'), '1400');

    expect(screen.getByTestId('campo-data-reagendamento').props.value).toBe('05/12/2026');
    expect(screen.getByTestId('campo-hora-reagendamento').props.value).toBe('14:00');
  });

  it('mostra o contador de caracteres do motivo', async () => {
    await montar();

    await fireEvent.changeText(screen.getByTestId('campo-motivo-reagendamento'), 'abc');

    expect(screen.getByText('3/500')).toBeTruthy();
  });

  it('não envia e avisa quando a data está vazia', async () => {
    const props = await montar();

    await enviar();

    expect(await screen.findByText(MSG_DATA)).toBeTruthy();
    expect(props.aoEnviar).not.toHaveBeenCalled();
  });

  it('não envia e avisa quando a data não existe', async () => {
    const props = await montar();

    await preencher('31/02/2026', '14:00');
    await enviar();

    expect(await screen.findByText(MSG_DATA)).toBeTruthy();
    expect(props.aoEnviar).not.toHaveBeenCalled();
  });

  it('não envia e avisa quando a hora é inválida', async () => {
    const props = await montar();

    await preencher('05/12/2026', '25:00');
    await enviar();

    expect(await screen.findByText(MSG_HORA)).toBeTruthy();
    expect(props.aoEnviar).not.toHaveBeenCalled();
  });

  it('envia a data e a hora de Recife convertidas para UTC, com o motivo sem espaços nas pontas', async () => {
    const props = await montar();

    await preencher('05/12/2026', '14:00', '  Consulta médica  ');
    await enviar();

    expect(props.aoEnviar).toHaveBeenCalledWith('2026-12-05T17:00:00.000Z', 'Consulta médica');
  });

  it('muda o dia quando a hora de Recife passa da meia-noite em UTC', async () => {
    const props = await montar();

    await preencher('05/12/2026', '23:30');
    await enviar();

    expect(props.aoEnviar).toHaveBeenCalledWith('2026-12-06T02:30:00.000Z', '');
  });

  it('mostra o erro devolvido pela API', async () => {
    await montar({ erro: 'A data deve estar dentro do período do estudo.' });

    expect(screen.getByText('A data deve estar dentro do período do estudo.')).toBeTruthy();
    expect(screen.getByTestId('erro-reagendamento')).toBeTruthy();
  });

  it('não envia de novo enquanto o pedido está sendo enviado', async () => {
    const props = await montar({ enviando: true });

    await enviar();

    expect(props.aoEnviar).not.toHaveBeenCalled();
  });

  it('chama o cancelamento ao tocar em Cancelar', async () => {
    const props = await montar();

    await fireEvent.press(screen.getByTestId('botao-cancelar-reagendamento'));

    expect(props.aoCancelar).toHaveBeenCalledTimes(1);
  });
});