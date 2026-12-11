# Review Sprint 4

| Informação | Definição |
|---|---|
| Projeto | ClinicalStudyPB - Engenharia de Software II, UEPB, 2026.2 |
| Product Owner da Sprint | Sinddy Lorranny Nobrega Nascimento |
| Período planejado | 24/11/2026 a 07/12/2026, estendido pela professora para 10/12/2026 |
| Situação | Concluída em 10/12/2026, com a entrega da Release 2 |
| Release | Release 2 |

## Resumo da Sprint

A Sprint 4 teve como objetivo concluir os requisitos RF19 a RF22 e fechar a Release 2.

No aplicativo, o participante passou a agir sobre a própria participação:

- confirmar presença em uma visita futura;
- pedir o reagendamento de uma visita;
- pedir a retirada voluntária de um estudo.

Na web, o coordenador passou a responder a esses pedidos, e o pesquisador e o coordenador ganharam o painel de indicadores e o relatório simplificado em PDF por estudo.

A sprint manteve o cronograma com prazo por task e dependências explícitas, adotado na Sprint 3. Web e mobile avançaram com serviços simulados enquanto os endpoints eram construídos e passaram para a API real assim que cada um ficou pronto. A professora estendeu o prazo de entrega de 07/12 para 10/12/2026, e a equipe usou os dias a mais para concluir a integração, a revisão das evidências e a documentação da Release 2.

## O que foi entregue

### Backend

- Modelo de dados e migrações da confirmação de presença e das solicitações de reagendamento e de retirada.
- Confirmação de presença e pedido de reagendamento nas rotas do participante (RF19).
- Resposta do coordenador ao reagendamento, com aprovação com nova data ou recusa com justificativa, e listagem dos pedidos do estudo (RF19).
- Pedido de retirada voluntária e conclusão pela retirada do RF16 (RF20).
- Regras ajustadas: aprovar um reagendamento limpa a confirmação, a retirada cancela os pedidos pendentes e o encerramento do estudo fica bloqueado com solicitação pendente (RF07).
- `dataInclusao` e `dataRetirada` na consulta dos estudos do participante.
- Contagens do painel de indicadores (RF21) e relatório em PDF gerado com PDFBox (RF22), com as mesmas contagens e permissões.
- Migração V13 com dados de demonstração para a conta `participante@clinicalstudypb.test`.
- Contrato da API, OpenAPI e Javadoc revisados.

### Web

- Tela de pedidos do estudo, com aprovação e recusa dos reagendamentos e conclusão das retiradas voluntárias.
- Confirmação de presença na lista de visitas e no histórico.
- Botão "Agendar visitas" renomeado para "Gerenciar visitas" e o de salvar para "Salvar visita"; formato de data e hora verificado, com orientação no guia sobre os campos nativos do navegador.
- Correção do teste instável de sessão expirada.
- Painel de indicadores com escolha do estudo (RF21) e download do relatório em PDF (RF22).
- Testes de componentes das telas novas, evidências com a API real e guia de execução web atualizado.

### Mobile

- Confirmação de presença e pedido de reagendamento, com a resposta do coordenador (RF19).
- Tela de detalhe do estudo, com o pedido de retirada voluntária (RF20).
- Card do estudo com "Incluída em", "Próxima visita" e data de saída.
- Testes repetidos unificados e E2E com Maestro ampliado para confirmação, reagendamento e retirada.
- Testes do mobile no GitHub Actions.
- Guia de execução mobile e evidências da Sprint 4.

### Documentação

- Diagramas de sequência dos pedidos do participante e do painel e relatório.
- Casos de uso do acompanhamento e do participante marcados como implementados.
- Evidências da web, do mobile e do backend (Spring, JaCoCo, Swagger e Postman) em `releases/release2/evidencias/`.
- Tabela de testes da Release 2 atualizada.
- Relatório da regressão em ambiente limpo da Release 2.
- README da Release 2 e README principal atualizados.
- Planning e Review da Sprint 4.

## Validação e qualidade

- **Backend:**
  - **1.073 testes** automatizados aprovados na regressão da Release 2 (950 da suíte padrão e 123 de integração), sem falhas nem erros.
  - Cobertura de **98,58% das linhas** e **98,42% nas classes de serviço**, acima da meta de 80% (JaCoCo).
  - 41 cenários no Swagger e coleção do Postman das Releases 1 e 2 com **270 requisições, 499 testes e 0 falhas**.
- **Web:** 822 testes aprovados em 53 arquivos, com **99,53%** de cobertura de linhas, e 8 cenários E2E com Playwright: os 3 de agendamento e registro de visitas da Sprint 3 e 5 novos, de pedidos do participante e do painel.
- **Mobile:** 124 testes aprovados em 11 suítes, com **88,21%** de cobertura de linhas, e 4 fluxos E2E com Maestro (login, confirmação de presença, reagendamento e retirada).
- **GitHub Actions:** jobs de backend, web e mobile executados em todo pull request.
- **Regressão em ambiente limpo:** em 10/12, com todas as PRs da sprint na `main`, a coleção do Postman, os testes da web e do mobile e o E2E da web foram executados de novo com o banco recriado do zero, todos sem falhas. [Relatório da regressão](../../evidencias/regressao/regressao-ambiente-limpo.md)

O detalhamento por teste e os links para as evidências estão na [tabela de testes da Release 2](../../evidencias/tabela-de-testes.md).

## Melhorias incorporadas durante a Sprint

Além do escopo planejado, a equipe incorporou ajustes que reforçaram a segurança e a experiência de uso:

- **Troca de senha:** troca da própria senha na web e no app e troca obrigatória no primeiro acesso das contas criadas pelo administrador (complemento do RF01 e do RF02).
- **Vínculos da conta:** aviso de nome divergente na inclusão, sem bloquear, e bloqueio da troca de e-mail de participante com participação (complemento do RF01 e do RF11).
- **Data de retirada no app:** a consulta do participante passou a trazer a data de saída, mostrada no card e no detalhe do estudo.
- **Ordem dos estudos no app:** o estudo incluído mais recentemente aparece primeiro.
- **Perfil no app:** a opção "Minhas solicitações", que não tinha ação, foi removida. Os pedidos continuam acompanhados na aba Visitas e no detalhe do estudo.
- **Evidências com a API real:** o painel, o relatório, a troca de senha e o aviso de nome foram registrados com o backend local, além dos serviços simulados.
- **Postman com primeiro acesso:** a coleção passou a tratar a troca obrigatória de senha sem mudar o total de requisições e testes.

## Escopo combinado

- **Auditoria (D12):** continua fora do escopo, por acordo com a professora.
- **Campos de data e hora da web:** as datas exibidas seguem o formato brasileiro. Os campos de preenchimento são nativos do navegador e seguem o idioma configurado nele, como foi combinado e registrado no guia de execução web.

## Pendências registradas no fechamento

- **Painel no Docker:** o `docker-compose.yml` ainda não define `VITE_PAINEL_API: real`. Ao subir a web pelo Docker, o painel e o relatório ficam simulados; o README explica como usar a API real.

## Fechamento da Sprint

A Sprint 4 foi encerrada em 10/12/2026, com a entrega da Release 2.
O Azure DevOps registrou 0 horas de trabalho restante, indicando a conclusão do esforço planejado de 150 horas.

## Burndown da Sprint

![Burndown da Sprint 4 no Azure, de 24 de novembro a 10 de dezembro de 2026](burndown-chart-sprint4.png)

*O gráfico registra a evolução do trabalho restante no Azure DevOps.*

### Legenda

- **Eixo X (linha do tempo):** período de execução da Sprint 4, de 24/11 a 10/12/2026. O gráfico mostra apenas dias úteis.
- **Eixo Y (volume de trabalho):** quantidade de trabalho restante, medida em horas.
- **Área azul (Remaining):** representa o volume real de trabalho pendente ao longo da Sprint.
- **Linha cinza (Ideal Trend):** representa a redução esperada do trabalho durante o período.
- **Indicadores de resumo:**
  - **Completed 0%:** como nas sprints anteriores, o Completed pode aparecer como 0% mesmo com o trabalho concluído, porque as horas foram decrementadas manualmente nas tasks.
  - **Average burndown 10:** média de horas reduzidas por dia de trabalho, segundo o Azure.
  - **Items not estimated 0:** todas as tasks da Sprint tinham estimativa de horas.
  - **Total Scope Increase -150:** indicador de variação de escopo do Azure. Esse valor não representa, por si só, aumento ou remoção de funcionalidades.

### Avaliação

1. **Comportamento geral:** o trabalho restante começou em 150 horas em 24/11 e ficou pouco acima da linha ideal só nos dois primeiros dias. A partir de 27/11, a área azul passou para baixo da linha ideal e ficou abaixo dela até o fim da Sprint.
2. **Ritmo:** a maior queda aconteceu entre 27/11 e 02/12, quando o backend dos pedidos, do painel e do relatório foi entregue e web e mobile passaram para a API real. Na primeira semana de dezembro, o trabalho restante caiu de cerca de 48 para cerca de 23 horas, com os testes, as evidências e os ajustes da Review da Sprint 3.
3. **Reta final:** com a extensão do prazo para 10/12, as últimas horas foram usadas na revisão das evidências, no README da Release 2 e na regressão dos fluxos. As últimas 4 horas, dos testes do backend, do README e da revisão das evidências, foram concluídas em 09/12, e o trabalho restante chegou a zero antes do prazo final.
4. **Comparação com a Sprint 3:** o cronograma com prazo por task e dependências explícitas foi mantido, e o trabalho restante ficou abaixo da linha ideal por mais tempo do que na Sprint 3.
