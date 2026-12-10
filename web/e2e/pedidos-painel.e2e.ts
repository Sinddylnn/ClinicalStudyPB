import { expect, test, type Page } from '@playwright/test';
import { prepararCenario, prepararPedidos, pedirReagendamento, type Cenario, type Pedidos } from './api';

// <-------------------E2E: PEDIDOS DO PARTICIPANTE E PAINEL (RF19, RF20 e RF21)------------------->
// Fluxo do coordenador na web, com o backend real. Os pedidos são feitos pela API, como o aplicativo
// faria. Os prints ficam em test-results/capturas/.

let cenario: Cenario;
let pedidos: Pedidos;

test.describe.configure({ mode: 'serial' });

test.beforeAll(async () => {
  cenario = await prepararCenario();
  pedidos = await prepararPedidos(cenario);
});

async function entrarComoCoordenador(page: Page) {
  await page.goto('/login');
  await page.locator('#login-email').fill(cenario.coordenadorEmail);
  await page.locator('#login-senha').fill(cenario.coordenadorSenha);
  await page.locator('button[type="submit"]').click();
  await expect(page).not.toHaveURL(/\/login/);
}

async function abrirPedidos(page: Page) {
  await page.goto(`/estudos/${cenario.estudoId}/pedidos`);
  await expect(page.getByRole('heading', { name: 'Pedidos do estudo' })).toBeVisible();
}

const secaoReagendamento = (page: Page) => page.getByRole('region', { name: 'Reagendamento' });
const secaoRetirada = (page: Page) => page.getByRole('region', { name: 'Retirada' });

/** Confere o valor de um indicador do painel pelo nome (por exemplo, "Ativos" com valor 1). */
async function conferirIndicador(page: Page, rotulo: string, valor: string) {
  const indicador = page.locator('.painel-indicador').filter({ hasText: rotulo });
  await expect(indicador.locator('.painel-indicador-valor')).toHaveText(valor);
}

const capturar = (page: Page, nome: string) =>
  page.screenshot({ path: `test-results/capturas/${nome}.png`, fullPage: true });

test('coordenador recusa o reagendamento e a justificativa é obrigatória', async ({ page }) => {
  await pedirReagendamento(cenario, pedidos);
  await entrarComoCoordenador(page);
  await abrirPedidos(page);

  const reagendamento = secaoReagendamento(page);
  await expect(reagendamento).toContainText(cenario.participanteNome);
  await expect(reagendamento).toContainText('Consulta médica no mesmo horário');
  await expect(secaoRetirada(page)).toContainText('Mudança de cidade');
  await capturar(page, '01-rf19-e2e-pedidos-pendentes');

  await page.getByRole('button', { name: `Recusar o reagendamento de ${cenario.participanteNome}` }).click();
  await expect(page.getByRole('dialog')).toContainText('Recusar o reagendamento?');
  await page.getByRole('button', { name: 'Recusar', exact: true }).click();
  await expect(page.getByText('Informe a justificativa da recusa.')).toBeVisible();
  await capturar(page, '02-rf19-e2e-recusa-erro-justificativa');

  await page.locator('#justificativa-recusa').fill('Não há horário livre nesse dia.');
  await page.getByRole('button', { name: 'Recusar', exact: true }).click();

  await expect(page.getByRole('status')).toContainText(`Pedido de reagendamento de ${cenario.participanteNome} recusado.`);
  await expect(reagendamento).toContainText('Nenhum pedido pendente');
  await capturar(page, '03-rf19-e2e-recusa-sucesso');
});

test('coordenador aprova o reagendamento com a data desejada', async ({ page }) => {
  await pedirReagendamento(cenario, pedidos);
  await entrarComoCoordenador(page);
  await abrirPedidos(page);

  await page.getByRole('button', { name: `Aprovar o reagendamento de ${cenario.participanteNome}` }).click();
  await expect(page.getByRole('dialog')).toContainText('Aprovar o reagendamento?');
  await expect(page.locator('#aprovacao-hora')).toHaveValue('14:00');
  await capturar(page, '04-rf19-e2e-aprovacao-dialogo');
  await page.getByRole('button', { name: 'Aprovar', exact: true }).click();

  await expect(page.getByRole('status')).toContainText(
    `Reagendamento de ${cenario.participanteNome} aprovado: ${cenario.visitaPrevista} em`,
  );
  await expect(secaoReagendamento(page)).toContainText('Nenhum pedido pendente');
  await capturar(page, '05-rf19-e2e-aprovacao-sucesso');
});

test('painel do coordenador mostra a participação ativa e a visita pendente', async ({ page }) => {
  await entrarComoCoordenador(page);
  await page.goto(`/painel?estudo=${cenario.estudoId}`);
  await expect(page.getByRole('heading', { name: 'Painel de indicadores' })).toBeVisible();

  await conferirIndicador(page, 'Candidatos cadastrados', '1');
  await conferirIndicador(page, 'Participantes incluídos', '1');
  await conferirIndicador(page, 'Ativos', '1');
  await conferirIndicador(page, 'Retirados', '0');
  await conferirIndicador(page, 'Visitas realizadas', '0');
  await conferirIndicador(page, 'Visitas pendentes', '1');
  await capturar(page, '06-rf21-e2e-painel-antes-retirada');
});

test('coordenador conclui o pedido de retirada', async ({ page }) => {
  await entrarComoCoordenador(page);
  await abrirPedidos(page);

  await page.getByRole('button', { name: `Concluir a retirada de ${cenario.participanteNome}` }).click();
  await expect(page.getByRole('dialog')).toContainText('Concluir a retirada?');
  await expect(page.getByRole('dialog')).toContainText('Mudança de cidade');
  await capturar(page, '07-rf20-e2e-conclusao-dialogo');
  await page.getByRole('button', { name: 'Concluir retirada', exact: true }).click();

  await expect(page.getByRole('status')).toContainText(`Retirada de ${cenario.participanteNome} concluída.`);
  await expect(secaoRetirada(page)).toContainText('Nenhum pedido pendente');
  await capturar(page, '08-rf20-e2e-conclusao-sucesso');
});

test('painel depois da retirada preserva o total de incluídos e zera as visitas pendentes', async ({ page }) => {
  await entrarComoCoordenador(page);
  await page.goto(`/painel?estudo=${cenario.estudoId}`);
  await expect(page.getByRole('heading', { name: 'Painel de indicadores' })).toBeVisible();

  await conferirIndicador(page, 'Participantes incluídos', '1');
  await conferirIndicador(page, 'Ativos', '0');
  await conferirIndicador(page, 'Retirados', '1');
  await conferirIndicador(page, 'Visitas pendentes', '0');
  await capturar(page, '09-rf21-e2e-painel-apos-retirada');
});
