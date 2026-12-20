# Planning Sprint 5

| Informação | Definição |
|---|---|
| Projeto | ClinicalStudyPB — Engenharia de Software II, UEPB, 2026.2 |
| Product Owner da Sprint | Horlan Silva de Lacerda |
| Release | Release 3 |
| Início planejado | 15/12/2026 |
| Término planejado | 11/02/2027 |
| Fechamento da release | 15/02/2027 |
| Review com a professora | 16/02/2027 |
| Esforço planejado | 177 h, sendo 171 h de atividades dos PBIs de escopo e 6 h de reunião de acompanhamento |

A Sprint 5 é a última sprint do ClinicalStudyPB e incorpora o trabalho originalmente previsto para a Sprint 6. O escopo funcional segue os requisitos RF23 a RF31 do documento **SPRINT 5 — Backlog**. O documento original do projeto orienta a entrega da Release 3 e a regressão das funcionalidades anteriores.

O acompanhamento será feito no Azure DevOps. O fechamento da release está previsto para 15/02, antes da Review com a professora.

## Objetivo da Sprint

Entregar o controle de acesso por vínculo com o estudo, a agenda sem sobreposição, a análise de reagendamentos com retorno ao participante e a retirada voluntária imediata pelo aplicativo. Completar o acompanhamento com avaliações numéricas versionadas, correções rastreáveis, filtros compartilhados entre painel e relatório e lista de espera.

Como melhorias da equipe, disponibilizar **Minhas solicitações** no Perfil do aplicativo e adequar a Home mobile e os pontos de entrada Web ao  [Figma do ClinicalStudyPB](https://www.figma.com/design/nnXClGVepRcLIGEJUBTRsd/Prot%C3%B3tipos-de-tela----Clinical-Study-PB?node-id=53-1699).

Ao final, a equipe deverá apresentar os fluxos integrados, demonstrar a preservação dos dados e a regressão das entregas anteriores e preparar a Release 3 com documentação, testes, cobertura e evidências.

## PBIs e critérios de aceite

| PBI no Azure | Escopo e resultado esperado | Horas |
|---|---|---:|
| **4709 — Acesso por estudo** | **RF31.** A mesma conta pode atuar como pesquisador em um estudo e participante em outro. A API verifica o papel no estudo solicitado e restringe as consultas do participante aos próprios dados. A credencial funciona na Web e no Mobile, e a migração preserva as contas e os vínculos existentes. | 27 |
| **4708 — Agenda sem conflitos e reagendamento** | **RF23 e RF24.** A duração da visita deve ser positiva e a agenda deve bloquear sobreposições do mesmo participante. Enquanto o pedido estiver pendente, vale o horário original. O pesquisador autorizado decide uma única vez. Na aprovação, a API verifica participação ativa e ausência de conflito. Na recusa, exige justificativa. O app mostra a decisão e o horário vigente. | 20 |
| **4707 — Retirada voluntária** | **RF25.** A confirmação no app efetiva a retirada e registra a data. O sistema cancela visitas futuras pendentes, encerra pedidos de reagendamento pendentes e bloqueia novos agendamentos para a participação retirada. Visitas anteriores e resultados permanecem disponíveis no histórico. | 14 |
| **4706 — Avaliações numéricas e histórico** | **RF26, RF27 e RF30.** Configurar avaliações com unidade, obrigatoriedade e limites inclusivos. Definições já utilizadas evoluem por nova versão. Cada resultado permanece associado à versão em que foi registrado. Correções exigem autorização e justificativa e guardam valor anterior, novo valor, autor e data. | 23 |
| **4705 — Painel e relatório** | **RF28.** Painel e relatório aplicam os mesmos filtros de período e situação e retornam os mesmos totais. As visitas usam a data agendada e as retiradas usam a data da retirada. Canceladas e pendentes aparecem separadamente, participantes retirados são identificados e visitas reagendadas são contadas uma única vez. | 11 |
| **4704 — Lista de espera** | **RF29.** Quando o estudo está lotado, o candidato elegível e com consentimento registrado pode entrar na fila. A inclusão segue a ordem de entrada e a API revalida elegibilidade, consentimento, estado de recrutamento e disponibilidade de vaga. O cadastro do candidato é preservado. | 8 |
| **4703 — Integração e qualidade** | Atualizar o OpenAPI, preparar dados fictícios, validar a integração entre API, Web e Mobile e executar testes automatizados e de regressão. Verificar o pipeline e a cobertura mínima de 80% das linhas do código de negócio do backend. | 23 |
| **4702 — Minhas solicitações (extra)** | Exibir no Perfil do app os pedidos de reagendamento e as retiradas do próprio participante, do mais recente ao mais antigo. A lista mostra tipo, estudo ou visita, data e situação, além de horário vigente ou justificativa da recusa quando aplicável. A retirada aparece como efetivada, com a data registrada. | 10 |
| **4701 — Adequação de interfaces ao Figma (extra)** | Adequar a Home mobile, seus atalhos e estados, com dados reais do participante. Na Web, conferir o destino após login, a navegação e os pontos de entrada de administrador, pesquisador e coordenador, respeitando as permissões por estudo. | 9 |
| **4700 — Entrega da Release 3** | Atualizar os READMEs e os diagramas afetados, consolidar instruções de execução, testes, cobertura, regressão e evidências. Registrar a versão recebida, a análise técnica e o plano de manutenção. Preparar a tag `release3` e a GitHub Release vinculada à versão demonstrada. | 26 |
| **Total dos PBIs de escopo** | **10 PBIs** | **171** |

Os PBIs 4703 e 4700 são habilitadores de integração, qualidade e entrega. O PBI 4699 registra as 6 h da reunião de acompanhamento, totalizando 177 h na Sprint.

### Regras detalhadas dos requisitos

- **Acesso por estudo (RF31).** A autorização considera o papel da conta no estudo de cada operação. O papel de pesquisador no Estudo A não concede acesso de pesquisador ao Estudo B. As consultas de participante são limitadas aos dados da própria participação.
- **Agenda e reagendamento (RF23 e RF24).** Horários adjacentes são válidos e visitas canceladas não bloqueiam a agenda. A aprovação preserva a identidade da visita e guarda o horário anterior no histórico. A decisão fica a cargo do pesquisador autorizado.
- **Retirada (RF25).** O participante efetiva a retirada ao confirmar a ação no app. O registro da retirada aciona os efeitos na agenda e nos pedidos, com preservação do histórico.
- **Avaliações e correções (RF26, RF27 e RF30).** O mínimo não pode superar o máximo. Campos obrigatórios e valores fora da faixa devem gerar validações claras. A consulta e a correção de resultados antigos usam a unidade e os limites da versão original.
- **Painel e relatório (RF28).** O mesmo recorte deve ser aplicado ao painel e ao relatório, inclusive quando há visitas canceladas, reagendadas ou participantes retirados.
- **Lista de espera (RF29).** A inclusão pela fila segue as condições de recrutamento e de vaga do RF11, além da revalidação de elegibilidade e consentimento.

## Tasks e responsáveis

As horas são estimativas de planejamento. Cada task apresenta o ID oficial do Azure seguido do código usado no documento da Sprint. A coluna **PBI** indica o ID oficial do item pai no Azure.

### Backend e Web 1

| Task no Azure | PBI | Responsável | Atividade | h |
|---|---|---|---|---:|
| 4711 (T137) | 4709 | Sonally | Modelar vínculos entre contas e estudos e preparar a migração. | 6 |
| 4712 (T138) | 4709 | Sonally | Implementar autorização por estudo e por participação própria na API. | 6 |
| 4727 (T139) | 4708 | Sonally | Validar duração e sobreposição de visitas no agendamento e no reagendamento. | 5 |
| 4728 (T140) | 4707 | Sonally | Efetivar a retirada voluntária e aplicar seus efeitos sobre visitas e pedidos. | 4 |
| 4729 (T141) | 4703 | Sonally | Atualizar o OpenAPI e revisar os contratos da API compartilhada. | 2 |
| 4774 (T176) | 4700 | Sonally | Revisar e atualizar os diagramas afetados pela Release 3. | 4 |
| 4730 (T142) | 4706 | José Araújo | Implementar avaliações numéricas e versionamento das definições. | 7 |
| 4731 (T143) | 4706 | José Araújo | Implementar correção autorizada dos resultados com justificativa e histórico. | 4 |
| 4732 (T144) | 4708 | José Araújo | Implementar a decisão única de reagendamento e preservar o histórico da visita. | 4 |
| 4733 (T145) | 4705 | José Araújo | Compartilhar filtros e agregações entre painel e relatório. | 4 |
| 4734 (T146) | 4704 | José Araújo | Implementar a fila, a ordem de inclusão e a revalidação das condições do candidato. | 4 |
| 4735 (T147) | 4702 | José Araújo | Disponibilizar a consulta unificada de Minhas solicitações para o participante autenticado. | 4 |
| 4736 (T148) | 4709 | Maria Eduarda | Adaptar usuários e vínculos por estudo na Web, incluindo seleção de estudo e estados de acesso. | 5 |
| 4737 (T149) | 4706 | Maria Eduarda | Implementar a configuração e a criação de versões de avaliações na Web. | 6 |
| 4738 (T150) | 4706 | Maria Eduarda | Adaptar o registro, a consulta e a correção de resultados na Web. | 6 |
| 4739 (T151) | 4704 | Maria Eduarda | Implementar entrada, listagem e inclusão pela lista de espera na Web. | 4 |
| 4740 (T152) | 4703 | Maria Eduarda | Testar os componentes Web de vínculos, avaliações e lista de espera. | 2 |

**Subtotal: 77 h.**

### Web 2, Mobile e Qualidade

| Task no Azure | PBI | Responsável | Atividade | h |
|---|---|---|---|---:|
| 4741 (T153) | 4708 | Horlan | Adaptar a agenda e a análise de reagendamentos na Web, com duração, conflitos e decisão pelo pesquisador. | 6 |
| 4742 (T154) | 4707 | Horlan | Exibir a retirada efetivada, seus efeitos e o histórico preservado na Web. | 4 |
| 4743 (T155) | 4705 | Horlan | Adaptar os filtros do painel e do relatório na Web. | 7 |
| 4744 (T156) | 4703 | Horlan | Testar componentes Web de agenda, retirada e filtros. | 3 |
| 4745 (T157) | 4701 | Horlan | Adequar a navegação e os pontos de entrada da Web ao Figma. | 3 |
| 4746 (T158) | 4700 | Horlan | Organizar prioridades, dependências, capacidade e roteiro da Review como PO. | 3 |
| 4773 (T175) | 4700 | Horlan | Elaborar o README da Release 3 e atualizar as referências no README principal. | 4 |
| 4747 (T159) | 4709 | Júlio Pedro | Validar a credencial compartilhada e o acesso por participação no Mobile. | 5 |
| 4748 (T160) | 4708 | Júlio Pedro | Exibir a pendência, a decisão, a justificativa da recusa e o horário vigente no Mobile. | 5 |
| 4749 (T161) | 4707 | Júlio Pedro | Atualizar o detalhe do estudo e a confirmação de retirada voluntária no Mobile. | 6 |
| 4750 (T162) | 4702 | Júlio Pedro | Restaurar o atalho do Perfil e implementar Minhas solicitações no Mobile. | 4 |
| 4751 (T163) | 4701 | Júlio Pedro | Adequar a Home do Mobile ao Figma com dados reais e estados de carregamento, vazio e erro. | 4 |
| 4752 (T164) | 4703 | Júlio Pedro | Atualizar os testes Jest e os fluxos Maestro de acesso, reagendamento e retirada. | 5 |
| 4753 (T165) | 4700 | Júlio Pedro | Atualizar as instruções de execução e registrar as evidências do Mobile. | 2 |
| 4754 (T166) | 4709 | João Gabriel | Testar papéis, credencial compartilhada e isolamento de dados por estudo pela API. | 5 |
| 4755 (T167) | 4703 | João Gabriel | Preparar dados fictícios e ampliar os testes de API e de regressão. | 6 |
| 4756 (T168) | 4703 | João Gabriel | Executar os testes E2E, verificar a CI e medir a cobertura do backend. | 5 |
| 4757 (T169) | 4702 | João Gabriel | Validar Minhas solicitações com a API real e cobrir o fluxo em Jest e Maestro. | 2 |
| 4758 (T170) | 4701 | João Gabriel | Validar a Home mobile e os pontos de entrada Web por perfil e registrar evidências. | 2 |
| 4759 (T171) | 4700 | João Gabriel | Consolidar relatórios de testes, evidências e documentação técnica e verificar a instalação limpa. | 4 |
| 4760 (T172) | 4700 | João Gabriel | Preparar a tag `release3` e a GitHub Release e conferir a versão demonstrada. | 3 |

**Subtotal: 88 h.**

### Evidências coletivas da Sprint 5

| Task no Azure | PBI | Responsável | Atividade | h |
|---|---|---|---|---:|
| 4761 (T173) | 4700 | Sonally | Revisar a Release 3, organizar as evidências e conferir a documentação final. | 1 |
| 4762 (T173) | 4700 | José Araújo | Revisar a Release 3, organizar as evidências e conferir a documentação final. | 1 |
| 4763 (T173) | 4700 | Maria Eduarda | Revisar a Release 3, organizar as evidências e conferir a documentação final. | 1 |
| 4764 (T173) | 4700 | Horlan | Revisar a Release 3, organizar as evidências e conferir a documentação final. | 1 |
| 4765 (T173) | 4700 | Júlio Pedro | Revisar a Release 3, organizar as evidências e conferir a documentação final. | 1 |
| 4766 (T173) | 4700 | João Gabriel | Revisar a Release 3, organizar as evidências e conferir a documentação final. | 1 |

**Subtotal: 6 h.**

### Reunião de acompanhamento

| Task no Azure | PBI | Responsável | Atividade | h |
|---|---|---|---|---:|
| 4767 (T174) | 4699 | Sonally | Participar da reunião de acompanhamento da Sprint. | 1 |
| 4768 (T174) | 4699 | José Araújo | Participar da reunião de acompanhamento da Sprint. | 1 |
| 4769 (T174) | 4699 | Maria Eduarda | Participar da reunião de acompanhamento da Sprint. | 1 |
| 4770 (T174) | 4699 | Horlan | Participar da reunião de acompanhamento da Sprint. | 1 |
| 4771 (T174) | 4699 | Júlio Pedro | Participar da reunião de acompanhamento da Sprint. | 1 |
| 4772 (T174) | 4699 | João Gabriel | Participar da reunião de acompanhamento da Sprint. | 1 |

**Subtotal: 6 h.**

### Resumo do esforço planejado

| Grupo de atividades | Horas |
|---|---:|
| Backend e Web 1 | 77 |
| Web 2, Mobile e Qualidade | 88 |
| Evidências coletivas | 6 |
| Reunião de acompanhamento | 6 |
| **Total da Sprint 5** | **177** |

### Distribuição das horas

| Integrante | Tasks específicas dos PBIs principais | Tasks dos PBIs extras | Evidências coletivas | Reunião | Total |
|---|---:|---:|---:|---:|---:|
| Sonally | 27 h | 0 h | 1 h | 1 h | 29 h |
| José Araújo | 23 h | 4 h | 1 h | 1 h | 29 h |
| Maria Eduarda | 23 h | 0 h | 1 h | 1 h | 25 h |
| Horlan | 27 h | 3 h | 1 h | 1 h | 32 h |
| Júlio Pedro | 23 h | 8 h | 1 h | 1 h | 33 h |
| João Gabriel | 23 h | 4 h | 1 h | 1 h | 29 h |
| **Total** | **146 h** | **19 h** | **6 h** | **6 h** | **177 h** |

As atividades de PO de Horlan fazem parte da T158. O escopo principal, incluindo evidências e reunião, soma **158 h**. Os PBIs extras 4702 e 4701 somam **19 h**.

## Dependências principais

| Integrante | Dependências |
|---|---|
| Sonally | A modelagem e a migração de vínculos (**T137**) precedem a autorização da API (**T138**), que orienta as adaptações Web e Mobile e os testes de acesso. A validação de sobreposição (**T139**) precede a decisão de reagendamento (**T144**). A retirada na API (**T140**) alimenta os fluxos Web e Mobile (**T154** e **T161**). |
| José Araújo | O versionamento (**T142**) precede a correção auditável (**T143**). Os filtros e agregações (**T145**) consideram os efeitos da retirada e do reagendamento (**T140** e **T144**). A consulta de Minhas solicitações (**T147**) depende da autorização por estudo e dos estados registrados nos fluxos de reagendamento e retirada. |
| Maria Eduarda | Os vínculos na Web (**T148**) usam a autorização de **T138**. A configuração e o registro de avaliações (**T149** e **T150**) usam as regras de **T142** e **T143**. A lista de espera na Web (**T151**) usa as regras de **T146**. Os testes de componentes (**T152**) cobrem esses fluxos. |
| Horlan | A agenda e os reagendamentos na Web (**T153**) dependem de **T139** e **T144**. A retirada na Web (**T154**) usa **T140**, e o painel e o relatório (**T155**) usam **T145**. A validação dos acessos por perfil em **T157** depende do RF31. O README (**T175**) deve refletir as instruções, os diagramas e as evidências finais. |
| Júlio Pedro | O acesso no Mobile (**T159**) usa **T138**. Reagendamento e retirada (**T160** e **T161**) usam **T144** e **T140**. Minhas solicitações (**T162**) integra a consulta de **T147**. A Home (**T163**) pode avançar em paralelo e é validada com dados reais. Os testes e as evidências (**T164** e **T165**) acompanham a integração do app. |
| João Gabriel | Os testes de acesso (**T166**) dependem de **T137** e **T138**. A validação de Minhas solicitações (**T169**) depende de **T147** e **T162**. A validação das interfaces (**T170**) depende de **T157** e **T163** e dos fluxos de acesso. A preparação da publicação (**T172**) é concluída após os testes, a documentação e a revisão coletiva. |

Web e Mobile podem avançar com contratos combinados e serviços simulados durante a implementação da API. A validação final usa a API real. A documentação, os diagramas, as evidências e a revisão coletiva devem estar conferidos antes da publicação da release.

## Critérios de conclusão

- Os critérios de aceite foram atendidos e o fluxo pode ser demonstrado com dados fictícios, incluindo casos de sucesso e de erro ou validação.
- As permissões são aplicadas pela API e refletidas nas interfaces envolvidas. Os fluxos compartilhados estão integrados entre Web e Mobile.
- As migrações foram verificadas com registros existentes e preservam dados, vínculos e históricos.
- O código foi revisado, integrado à branch principal e aprovado no pipeline do GitHub Actions.
- Os testes automatizados aplicáveis e a regressão das entregas anteriores foram executados. A cobertura do backend atende ao mínimo de 80% das linhas do código de negócio.
- O OpenAPI, os READMEs, os diagramas e as evidências foram atualizados conforme o impacto da alteração.
- A conclusão das tasks foi registrada no Azure DevOps.

## Demonstração prevista para a Review

| # | Demonstração | Responsáveis |
|---|---|---|
| 1 | Usar a mesma credencial na Web e no app. Mostrar o papel de pesquisador no Estudo A, a participação no Estudo B e o bloqueio de acesso cruzado e a dados de terceiros. | Sonally, Maria Eduarda, Júlio Pedro e João Gabriel |
| 2 | Demonstrar duração positiva, bloqueio de sobreposição, aceitação de horários adjacentes e efeito de visita cancelada sobre a agenda. | Sonally e Horlan |
| 3 | Solicitar reagendamento no app. Mostrar o horário original durante a pendência, a aprovação e a recusa pela Web e o retorno da decisão no app. Conferir o histórico do horário anterior. | José Araújo, Horlan e Júlio Pedro |
| 4 | Confirmar a retirada no Mobile e verificar data, cancelamentos, encerramento de pedidos, bloqueio de novos agendamentos e histórico preservado. | Sonally, Horlan e Júlio Pedro |
| 5 | Configurar uma avaliação numérica, testar valor no limite e fora da faixa, publicar uma nova versão e corrigir um resultado anterior com justificativa e histórico. | José Araújo e Maria Eduarda |
| 6 | Aplicar os mesmos filtros no painel e no relatório e conferir datas, categorias e totais. | José Araújo e Horlan |
| 7 | Inserir candidato elegível e com consentimento na lista de espera e demonstrar a inclusão pela ordem de entrada após a liberação de vaga. | José Araújo e Maria Eduarda |
| 8 | Abrir **Perfil → Minhas solicitações** e mostrar pedidos de reagendamento, retiradas efetivadas, estado vazio e restrição aos registros da conta. | José Araújo, Júlio Pedro e João Gabriel |
| 9 | Demonstrar a Home mobile, seus atalhos e o estado vazio. Na Web, mostrar a navegação e as restrições dos pontos de entrada por perfil. | Horlan, Maria Eduarda, Júlio Pedro e João Gabriel |
| 10 | Apresentar OpenAPI, testes, regressão, cobertura, pipeline e evidências da Release 3. | Sonally e João Gabriel |
| 11 | Apresentar os READMEs, os diagramas revisados, o acompanhamento da Sprint e a versão associada à tag `release3`. | Horlan, Sonally e João Gabriel |

As evidências da Release 3 serão organizadas em [`releases/release3/evidencias/`](../../evidencias/). A documentação da entrega ficará no [README da Release 3](../../README.md).