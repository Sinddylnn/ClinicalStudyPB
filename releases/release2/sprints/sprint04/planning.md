# Planning Sprint 4

| Informação | Definição |
|---|---|
| Projeto | ClinicalStudyPB - Engenharia de Software II, UEPB, 2026.2 |
| Product Owner da Sprint | Sinddy Lorranny Nobrega Nascimento |
| Início planejado | 24/11/2026 |
| Término planejado | 07/12/2026, estendido pela professora para 10/12/2026 |
| Duração planejada | 2 semanas |
| Esforço planejado | 150 horas: 144 h de atividades dos PBIs + 6 h de reunião de acompanhamento |

O período planejado da Sprint 4 foi de 24/11 a 07/12/2026. Durante a sprint, a professora estendeu o prazo para 10/12/2026, data de entrega da Release 2. Os resultados finais estão documentados na [Review da Sprint](review.md).

As atividades, os responsáveis e as estimativas estão organizados nas tabelas a seguir, conforme o planejamento registrado no Azure DevOps.

A Sprint 4 fecha a Release 2. Web e aplicativo continuam usando a mesma API e os mesmos dados persistidos: um pedido feito no app aparece para o coordenador na web, e a resposta dele volta para o participante no app. As contagens do painel e do relatório saem dos registros reais do acompanhamento.

## Objetivo da Sprint

Entregar as ações do participante no aplicativo, com o tratamento desses pedidos pelo coordenador na web:

- confirmar presença em uma visita futura;
- pedir o reagendamento de uma visita;
- pedir a retirada voluntária de um estudo.

Também faz parte do objetivo entregar o painel de indicadores e o relatório simplificado em PDF por estudo, com as mesmas contagens.

Ao final da sprint, o sistema deve estar integrado e preparado para a apresentação da Release 2: web, aplicativo e backend com os mesmos dados, testes de componentes, de API e E2E web e mobile executados, cobertura do backend verificada, documentação atualizada, evidências organizadas e a tag `release2` criada.

## PBIs e critérios de aceite

| PBI | Escopo e resultado esperado | Horas |
|---|---|---:|
| **01 - Confirmação de presença e reagendamento** | RF19: como participante, confirmar presença em uma visita futura agendada ou pedir o reagendamento dela; como coordenador, aprovar ou recusar o pedido. A confirmação fica guardada com a data e a visita continua AGENDADA. O pedido fica PENDENTE e mantém a data atual até a resposta. Aprovar atualiza a mesma visita, sem criar outra, e recusar exige justificativa. O participante vê a resposta no app. | 29 |
| **02 - Retirada voluntária** | RF20: como participante, pedir a retirada voluntária de um estudo pelo app; como coordenador, concluir o pedido pela retirada já existente (RF16). O pedido fica PENDENTE, com data e hora, e não exige motivo. Não pode haver dois pedidos pendentes para a mesma participação. Ao concluir, o pedido passa a CONCLUÍDA e a retirada segue as regras do RF16. | 14 |
| **03 - Painel e relatório** | RF21 e RF22: como pesquisador ou coordenador, ver os indicadores de um estudo e gerar um relatório simplificado em PDF. O painel mostra candidatos cadastrados, incluídos (total histórico, ativos e retirados) e visitas realizadas e pendentes. O relatório usa as mesmas contagens, filtros e permissões do painel. | 20 |
| **04 - Integração e qualidade** | Ajustar as regras já entregues aos pedidos novos e revisar o contrato da API e o OpenAPI. Integrar os fluxos, corrigir os pontos levantados na Review da Sprint 3 e executar testes de componentes, de API e E2E web e mobile. Incluir o mobile no CI e verificar a cobertura do backend. Os fluxos das Releases 1 e 2 devem continuar funcionando. | 59 |
| **05 - Entrega da Release 2** | Organizar as evidências em `releases/release2/evidencias`, preparar o `releases/release2/README.md` e atualizar o README principal. Registrar os burndowns e as Reviews das Sprints 3 e 4 e os diagramas de sequência. Criar a tag `release2` e a GitHub Release. | 22 |
| **Total** | **5 PBIs e a reunião de acompanhamento.** | **144 + 6 = 150** |

Os PBIs 04 e 05 são itens habilitadores. Eles não representam diretamente um novo requisito funcional, mas são necessários para integrar, validar, documentar e entregar corretamente a Release 2.

### Regras detalhadas dos requisitos

- **RF19 (confirmar presença):**
  - o participante confirma só uma visita futura, ainda AGENDADA, de uma participação ATIVA;
  - a API guarda a confirmação e a data dela, e a situação continua AGENDADA;
  - confirmar presença não é registrar comparecimento: a visita só fica REALIZADA quando o coordenador registra pelo RF13;
  - se a data da visita mudar (reagendamento pela web no RF12 ou aprovação de um pedido), a confirmação é limpa para a pessoa confirmar de novo.
- **RF19 (pedir reagendamento):**
  - o participante informa a nova data e hora desejadas e um motivo opcional de até 500 caracteres;
  - o pedido fica PENDENTE e a visita mantém a data atual;
  - só pode haver um pedido pendente por visita futura agendada.
- **Resposta ao reagendamento (coordenador):**
  - o coordenador vinculado APROVA, registrando a nova data e hora, ou RECUSA, com justificativa;
  - aprovar atualiza a mesma visita, sem criar uma duplicada;
  - antes de responder, a API confere de novo o estado atual. Um pedido não pode ser aprovado se a visita já foi cancelada ou registrada;
  - a resposta fica visível no app.
- **RF20 (pedir retirada):**
  - o pedido fica PENDENTE, com data e hora e motivo opcional;
  - a API não aceita um segundo pedido pendente para a mesma participação, nem o pedido de quem já foi retirado.
- **Concluir a retirada (RF16):**
  - o coordenador conclui o pedido pela retirada que já existe, e o pedido passa a CONCLUÍDA;
  - não há recusa da retirada voluntária;
  - o coordenador continua podendo retirar diretamente, sem pedido, com motivo.
- **Efeitos da retirada:** além do que já acontecia (participação RETIRADA, visitas AGENDADA canceladas e histórico preservado), a retirada passa a cancelar os pedidos de reagendamento pendentes. A conta não é excluída, os outros estudos não são afetados e o participante continua vendo o estudo como "Retirado".
- **Impacto no RF07:** o encerramento do estudo passa a ser bloqueado também quando houver solicitação pendente, além da visita AGENDADA já bloqueada na Sprint 3.
- **RF21 (painel):**
  - a pessoa escolhe um estudo acessível a ela;
  - o painel mostra candidatos cadastrados, o total histórico de incluídos (contando quem saiu depois), os ativos e os retirados, as visitas realizadas e as pendentes;
  - pendente significa AGENDADA, mesmo com data passada; ausências e cancelamentos não entram nessa contagem.
- **RF22 (relatório):**
  - exportação em PDF por estudo, com identificação do estudo, estado, data de geração e as mesmas contagens do painel;
  - usa os mesmos filtros, permissões e regras de contagem do painel (D11);
  - a Planning decidiu gerar o PDF no backend, para que as contagens e as permissões fiquem num único lugar e a web só faça o download.
- **Permissões:**
  - o participante confirma presença e faz pedidos só nas próprias participações, e a API confere o vínculo além do perfil;
  - o coordenador vinculado responde aos pedidos, conclui as retiradas, vê o painel e gera o relatório;
  - o pesquisador responsável vê o painel e gera o relatório dos próprios estudos, só para leitura;
  - o administrador fica de fora.
- **Pedidos encerrados:** os pedidos concluídos, recusados ou cancelados continuam consultáveis.
- **Limites (D13):** as informações do participante continuam limitadas aos fluxos do RF19 e do RF20, sem novo questionário clínico. O app continua sem mostrar resultados, justificativas internas nem quem registrou.
- **Auditoria (D12):** continua fora do escopo, conforme combinado com a professora na Sprint 3.

## Tasks e responsáveis

As horas representam as estimativas definidas no planejamento da Sprint 4, não o tempo efetivamente gasto.

### Backend e Web 1

| Task no Azure | PBI | Responsável | Atividade | h |
|---|---|---|---|---:|
| 4055 (T100) | 01 | Georis | Modelar a confirmação de presença e as solicitações de reagendamento e de retirada, criar as migrações e atualizar o modelo de domínio do acompanhamento | 4 |
| 4056 (T101) | 01 | Georis | Implementar a confirmação de presença e o pedido de reagendamento nas rotas do participante | 5 |
| 4057 (T102) | 02 | Georis | Implementar o pedido de retirada voluntária e a conclusão do pedido pela retirada do RF16 | 5 |
| 4058 (T103) | 04 | Georis | Ajustar as regras já entregues: limpar a confirmação ao reagendar, cancelar os pedidos pendentes na retirada, bloquear o encerramento com solicitação pendente (RF07) e incluir `dataInclusao` em `/participante/estudos` | 4 |
| 4059 (T104) | 04 | Georis | Revisar o contrato da API e o OpenAPI do RF19 ao RF22, registrar as decisões e completar o Javadoc do backend | 5 |
| 4060 (T105) | 01 | Luiz | Implementar a resposta do coordenador ao reagendamento (aprovar com nova data ou recusar com justificativa) e a listagem dos pedidos do estudo | 5 |
| 4061 (T106) | 03 | Luiz | Implementar as contagens do painel de indicadores por estudo (RF21) | 5 |
| 4062 (T107) | 03 | Luiz | Implementar a geração do relatório simplificado em PDF (RF22), com as mesmas contagens e permissões do painel | 5 |
| 4063 (T108) | 04 | Luiz | Criar a migração com dados de demonstração (participação e visitas) para `participante@clinicalstudypb.test` | 3 |
| 4064 (T109) | 04 | Luiz | Testar as regras de confirmação, reagendamento, retirada voluntária, painel e relatório | 5 |
| 4065 (T110) | 01 | Suelle | Implementar na web os pedidos de reagendamento: lista dos pendentes, aprovação com nova data e recusa com justificativa | 6 |
| 4066 (T111) | 02 | Suelle | Implementar na web os pedidos de retirada voluntária e a conclusão pela retirada do RF16 | 4 |
| 4067 (T112) | 04 | Suelle | Mostrar a confirmação de presença na lista de visitas e no histórico, renomear o botão "Agendar visitas" para "Visitas" e padronizar a data e a hora no formato brasileiro | 4 |
| 4068 (T113) | 04 | Suelle | Testar componentes das telas de pedidos de reagendamento e de retirada | 3 |
| 4069 (T114) | 05 | Suelle | Produzir evidências e atualizar o guia de execução web dos fluxos de pedidos | 3 |
| 4070 (T115) | 04 | Suelle | Corrigir o teste instável de sessão expirada em `autenticacao.test.tsx` | 3 |

**Subtotal: 69 horas planejadas.**

### Web 2, Mobile e Qualidade

| Task no Azure | PBI | Responsável | Atividade | h |
|---|---|---|---|---:|
| 4071 (T116) | 03 | Sinddy | Implementar a tela do painel de indicadores (RF21), com a escolha do estudo | 6 |
| 4072 (T117) | 03 | Sinddy | Implementar a geração e o download do relatório em PDF (RF22) | 4 |
| 4073 (T118) | 04 | Sinddy | Testar componentes e validações do painel e do relatório | 3 |
| 4074 (T119) | 05 | Sinddy | Registrar evidências de sucesso e erro do RF21 e do RF22 | 2 |
| 4076 (T120) | 05 | Sinddy | Preparar o `releases/release2/README.md` e atualizar o README principal com a Release 2 | 3 |
| 4101 (T121) | 05 | Sinddy | Construir os diagramas de sequência dos pedidos do participante e do painel e relatório | 2 |
| 4075 (T122) | 05 | Sinddy | Organizar Azure, capacidade, tasks, burndown e Review da Sprint 4 (PO da Sprint) | 3 |
| 4077 (T123) | 01 | Horlan | Implementar a confirmação de presença no app (RF19) | 4 |
| 4078 (T124) | 01 | Horlan | Implementar o pedido de reagendamento no app e mostrar a resposta do coordenador (RF19) | 5 |
| 4079 (T125) | 02 | Horlan | Implementar a tela de detalhe do estudo, com a solicitação de retirada voluntária (RF20) | 5 |
| 4080 (T126) | 04 | Horlan | Mostrar "Incluída em" e "Próxima visita" no card do estudo | 2 |
| 4081 (T127) | 04 | Horlan | Testar componentes, unificar os testes repetidos de autenticação e login e ampliar o E2E com Maestro para confirmação, reagendamento e retirada | 4 |
| 4082 (T128) | 05 | Horlan | Atualizar a documentação de execução mobile e as evidências da Sprint 4 | 3 |
| 4083 (T129) | 04 | Gabriela | Testar a API de confirmação, reagendamento e retirada voluntária, incluindo acesso negado e dados de outro participante | 5 |
| 4084 (T130) | 04 | Gabriela | Testar a API do painel e do relatório (contagens e permissões) | 4 |
| 4085 (T131) | 04 | Gabriela | Ampliar o E2E web com Playwright para os pedidos de reagendamento e de retirada e o painel | 6 |
| 4086 (T132) | 04 | Gabriela | Incluir os testes do mobile no GitHub Actions | 3 |
| 4087 (T133) | 04 | Gabriela | Verificar a cobertura do backend e organizar os relatórios de testes e cobertura da Release 2 | 3 |
| 4088 (T134) | 04 | Gabriela | Executar o sistema em ambiente limpo e a regressão dos fluxos das Releases 1 e 2 | 2 |

**Subtotal: 69 horas planejadas.**

### Evidências coletivas da Sprint 4

| Task no Azure | PBI | Responsável | Atividade | h |
|---|---|---|---|---:|
| 4095 (T135) | 05 | Georis | Registrar as evidências da Sprint 4 em `releases/release2/evidencias/` e revisar a entrega antes da tag `release2` | 1 |
| 4096 (T135) | 05 | Luiz | Registrar as evidências da Sprint 4 em `releases/release2/evidencias/` e revisar a entrega antes da tag `release2` | 1 |
| 4097 (T135) | 05 | Suelle | Registrar as evidências da Sprint 4 em `releases/release2/evidencias/` e revisar a entrega antes da tag `release2` | 1 |
| 4098 (T135) | 05 | Sinddy | Registrar as evidências da Sprint 4 em `releases/release2/evidencias/` e revisar a entrega antes da tag `release2` | 1 |
| 4099 (T135) | 05 | Horlan | Registrar as evidências da Sprint 4 em `releases/release2/evidencias/` e revisar a entrega antes da tag `release2` | 1 |
| 4100 (T135) | 05 | Gabriela | Registrar as evidências da Sprint 4 em `releases/release2/evidencias/` e revisar a entrega antes da tag `release2` | 1 |

**Subtotal: 6 horas planejadas.**

### Reunião de acompanhamento

| Task no Azure | PBI | Responsável | Atividade | h |
|---|---|---|---|---:|
| 4089 (T136) | Reunião | Georis | Participar da reunião de acompanhamento da Sprint | 1 |
| 4090 (T136) | Reunião | Luiz | Participar da reunião de acompanhamento da Sprint | 1 |
| 4091 (T136) | Reunião | Suelle | Participar da reunião de acompanhamento da Sprint | 1 |
| 4092 (T136) | Reunião | Sinddy | Participar da reunião de acompanhamento da Sprint | 1 |
| 4093 (T136) | Reunião | Horlan | Participar da reunião de acompanhamento da Sprint | 1 |
| 4094 (T136) | Reunião | Gabriela | Participar da reunião de acompanhamento da Sprint | 1 |

**Subtotal: 6 horas planejadas.**

### Resumo do esforço planejado

| Grupo de atividades | Horas |
|---|---:|
| Backend e Web 1 | 69 |
| Web 2, Mobile e Qualidade | 69 |
| Evidências coletivas | 6 |
| Reunião de acompanhamento | 6 |
| **Total da Sprint 4** | **150** |

### Distribuição das horas

| Integrante | Tasks específicas | Evidências coletivas | Reunião | Total |
|---|---:|---:|---:|---:|
| Georis | 23 h | 1 h | 1 h | 25 h |
| Luiz | 23 h | 1 h | 1 h | 25 h |
| Suelle | 23 h | 1 h | 1 h | 25 h |
| Sinddy | 23 h | 1 h | 1 h | 25 h |
| Horlan | 23 h | 1 h | 1 h | 25 h |
| Gabriela | 23 h | 1 h | 1 h | 25 h |
| **Total** | **138 h** | **6 h** | **6 h** | **150 h** |

A Sprint 4 possui 150 horas planejadas, distribuídas igualmente entre os seis integrantes. A task de PO (T122) está incluída nas 23 horas específicas de Sinddy.

Essa distribuição representa as estimativas iniciais da Sprint, não as horas efetivamente trabalhadas.

## Dependências principais

- **Modelo dos pedidos:** a T100 estrutura os dados dos pedidos e precede as T101, T102, T103 e T105.
- **Pedidos no app:** as T123 e T124 dependem da T101. A T124 também depende da T105, para mostrar a resposta do coordenador.
- **Pedidos na web:** a T110 depende da T105. As T111 e T125 dependem da T102.
- **Confirmação na web:** a T112 depende das T101 e T103, que limpa a confirmação ao reagendar.
- **Painel e relatório:** a T116 depende da T106. A T117 depende da T107, que só começa depois da decisão sobre o lugar da geração do PDF.
- **Card do estudo:** a T126 depende da T103, que acrescenta `dataInclusao` em `/participante/estudos`. A próxima visita pode ser calculada no app com `/participante/visitas/proximas`.
- **Dados de demonstração:** a T108 pode começar de imediato e apoia os testes manuais do app, sem repetir o recrutamento a cada teste.
- **Itens independentes:** a T115, a T132 e a padronização de data e hora da T112 podem começar de imediato.
- **Testes:** a T131 parte do E2E web da Sprint 3 e depende das T110, T111 e T116 integradas. As T129 e T130 precisam dos fluxos integrados, e a T127 depende das T123 a T125.
- **Fechamento:** a T104, a T134 e as tasks de evidências e documentação (T114, T119, T120, T121, T128 e T135) fecham a sprint. A tag `release2` só é criada depois das T134 e T135.
- **Serviços simulados:** como na Sprint 3, web e mobile podem avançar com serviços simulados até a integração, para não esperar o backend.

## Critérios de conclusão

Uma tarefa será considerada concluída quando atender aos seguintes critérios:

- Os critérios de aceite foram atendidos e o comportamento pode ser demonstrado.
- O código foi revisado por outro integrante e integrado à branch principal.
- O pipeline do GitHub Actions foi aprovado.
- As validações e situações de erro foram testadas.
- Os dados foram persistidos corretamente, quando necessário.
- Os testes automatizados relacionados à funcionalidade foram executados.
- Não há regressões conhecidas nos requisitos já implementados.
- As evidências de sucesso e erro foram registradas e o README foi atualizado quando a task alterou um comportamento relevante.
- A cobertura do backend é compatível com o mínimo de 80% das linhas de negócio exigido para a Release 2.

A conclusão das tarefas deve ser registrada no Azure DevOps, mantendo o acompanhamento da Sprint atualizado.

## Demonstração prevista para a Review

| # | Demonstração | Responsável |
|---|---|---|
| 1 | Entrar no sistema com usuário fictício | Todos |
| 2 | Confirmar presença em uma visita futura pelo app, mostrando que a situação continua "Agendada" | Horlan |
| 3 | Pedir o reagendamento de uma visita pelo app e mostrar o bloqueio de um segundo pedido para a mesma visita | Horlan |
| 4 | Entrar na web como coordenador vinculado, aprovar um pedido de reagendamento e recusar outro com justificativa | Suelle |
| 5 | Mostrar no app a nova data da visita aprovada, a confirmação limpa e a resposta do pedido recusado | Horlan |
| 6 | Pedir a retirada voluntária pelo app, na tela de detalhe do estudo | Horlan |
| 7 | Concluir o pedido de retirada na web e mostrar as visitas e os pedidos cancelados e o histórico preservado | Suelle |
| 8 | Mostrar no app o estudo como "Retirado", com o histórico ainda disponível | Horlan |
| 9 | Mostrar que o encerramento do estudo é bloqueado com solicitação pendente | Georis |
| 10 | Exibir o painel de indicadores de um estudo como coordenador e como pesquisador | Sinddy |
| 11 | Gerar o relatório em PDF e conferir que as contagens são as mesmas do painel | Sinddy |
| 12 | Mostrar validações, mensagens de erro e acesso negado, cada um nas suas telas | Suelle, Sinddy e Horlan |
| 13 | Conferir a persistência dos dados | Luiz e Georis |
| 14 | Confirmar que os fluxos das Releases 1 e 2 continuam funcionando | Gabriela |
| 15 | Exibir o Swagger UI | Georis |
| 16 | Exibir a execução dos testes automatizados, os E2E web e mobile, a cobertura do backend e o pipeline do GitHub Actions | Gabriela |
| 17 | Exibir o burndown das Sprints 3 e 4 | Sinddy |
| 18 | Apresentar os diagramas de sequência dos pedidos do participante e do painel e relatório | Sinddy |
| 19 | Mostrar o README principal e o `releases/release2/README.md` com as evidências organizadas, e a versão identificada como `release2` | Sinddy |

A Sprint 4 fecha a Release 2. As evidências ficam em `releases/release2/evidencias/`, e a entrega é identificada pela tag `release2` e pela GitHub Release.

Os resultados da Sprint e o gráfico de acompanhamento estão disponíveis na [Review da Sprint 4](review.md).
