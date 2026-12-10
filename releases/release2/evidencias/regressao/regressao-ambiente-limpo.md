# Regressão em ambiente limpo — Release 2

> Task: AB#4088 | Sprint 4

Regressão completa da Release 2 executada em 10/12/2026, a partir de um clone atualizado da `main`, com os contêineres derrubados e o banco recriado antes de começar. O objetivo é confirmar que o sistema inteiro continua funcionando depois de todas as PRs da sprint.

## 1. Ambiente

| Item | Situação |
| --- | --- |
| Código | `main` atualizada (commit exibido na evidência 01a) |
| Contêineres | `docker compose down -v` antes de subir: containers e volume do banco removidos, banco recriado do zero |
| Imagens | Build do backend reaproveitou o cache de camadas do Docker (a etapa de testes do Dockerfile já havia passado nas mesmas camadas) |
| Dependências | `npm ci` em `web` e `mobile` (instalação limpa a partir do lockfile) |

Evidências: `01a-ambiente-limpo-commit-e-down.png` e `01b-ambiente-limpo-containers.png`.

## 2. Resultados

| # | Verificação | Resultado | Evidência |
| --- | --- | --- | --- |
| 1 | Coleção Postman (Runner, 270 requisições) | 499 testes aprovados, 0 falhas, 1 min 47 s | `02-postman.png` |
| 2 | Web: testes unitários e de componentes (Vitest) | 53 arquivos, 822 testes aprovados; cobertura de linhas 99,53% | `03-web-testes.png` |
| 3 | Web: lint e build | Sem erros; os avisos do build são conhecidos e não afetam o resultado | `04-web-lint-build.png` |
| 4 | Mobile: testes (Jest) | 11 suítes e 124 testes aprovados; cobertura: instruções 84,55%, branches 73,95%, funções 87,79%, linhas 88,21% | `05-mobile-testes.png` |
| 5 | Web: E2E (Playwright, backend real) | 8 cenários aprovados em 1,1 min | `06-e2e-web.png` |

Todas as verificações passaram, sem falhas e sem repetições de testes isolados.

## 3. Observações

- **Banco limpo:** o `down -v` remove o volume, então o Postman e o E2E rodaram contra um banco novo. A coleção cria os próprios dados e conclui o fluxo de primeiro acesso (troca obrigatória de senha) sem depender de estado anterior.
- **Cache do Docker:** o build reaproveitou camadas em cache, por isso o tempo de build não representa uma construção do zero. O que foi recriado do zero foi o banco.
- **Testes de integração do backend (`*IT`) e cobertura (JaCoCo):** não foram repetidos localmente. A verificação está no CI da `main`, registrada em `roteiro-de-testes-backend.md` (cobertura de 98,6% das linhas, acima da meta de 80%).
- **Mobile, execução inicial:** na primeira execução, 5 testes estouraram o tempo limite padrão de 5 s porque a máquina estava sobrecarregada logo após a instalação das dependências. Nenhuma asserção falhou, apenas houve estouro de tempo limite. A execução registrada usou `--maxWorkers=2 --testTimeout=30000`; o CI do mobile passa com a configuração padrão.
- **Mobile, cobertura:** o arquivo de rota `app/alterar-senha.tsx` aparece com 0% porque só reexporta o componente `AlterarSenhaScreen`; a tela em si é coberta pelos testes (68,62% das linhas do componente).
- **Maestro (fluxos de ponta a ponta do mobile):** não foi executado, pois exige emulador Android. Fica fora desta regressão.
- **E2E:** o perfil `web` do Docker Compose não foi usado, porque a imagem dele não habilita a API real do painel (`VITE_PAINEL_API`). O Playwright sobe o próprio servidor com as variáveis corretas.

## 4. Conclusão

A regressão da Release 2 em ambiente limpo foi concluída com sucesso: nenhuma falha em Postman, web, mobile ou E2E.
