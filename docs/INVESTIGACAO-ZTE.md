# ZTE F670L — investigação de leitura

O rodapé do painel autenticado no Chrome confirmou F670L e firmware `V9.0.11P3N10`. A aba já estava em Controles dos Pais. A inspeção se limitou à interface visível. Nenhuma opção foi alterada, criada, excluída ou aplicada.

## Navegação e lista

Reabri a seção por **Abrir Menu → Internet → Controles dos Pais**. O link `parentCtrl` fica diretamente em Internet, no mesmo nível de Segurança. O título tem ID `ParentCtrlBar`.

Em `ParentCtrl_container`, cada linha visível `topLine_ParentCtrl:n` contém o título expansível `instName_ParentCtrl:n`, duas opções de habilitação e um controle de exclusão. “Criar Novo Item” fica separado. Para montar os cards, enumerar as linhas de regras carregadas e ler o título de cada uma. A lista de clientes Wi-Fi não é necessária.

O sufixo numérico associou os controles de cada linha na tela atual. Não foi possível confirmar um identificador persistente do roteador. O sufixo pode ser apenas uma posição. Nome, ordem e vínculo com aparelho são insuficientes para autorizar escrita. Até comprovar a identidade, manter a edição bloqueada.

## Habilitação e política

| Controle da linha | Interpretação |
| --- | --- |
| `Enable1:ParentCtrl:n` selecionado | Ligado. Mapeamento pelo rótulo, sem exemplo ativo observado. |
| `Enable0:ParentCtrl:n` selecionado | Desligado. Observado nas quatro linhas antes e depois de expandir e recolher uma delas. |

Ler a propriedade `checked` do par. Se nenhuma ou ambas estiverem selecionadas, tratar o estado como indeterminado. A contagem observada não é fixa.

O clique no título expandiu a edição na própria página. Outro clique recolheu os detalhes. Na regra inspecionada apareceram Nome, vínculo em campos segmentados, Política de Tempo com Dias e Duração, seletores de hora e minuto de início e fim, indicação “Dia todo”, Ação, Cancelar e Aplicar.

O seletor Ação ofereceu “Banir Acesso à Internet”, “URL Lista Negra” e “URL Lista Branca”. A habilitação isolada não informa se a internet está bloqueada agora. A ação pode limitar apenas URLs e a aplicação depende dos dias e horários. As cores vermelho e verde são convenções previstas para o app.

## Releitura e limitações

O retorno pelo menu exibiu novamente a lista e os estados. Esse é um ponto candidato à conferência. Não ficou demonstrado que a navegação busca dados novos no equipamento. Recolher e expandir uma linha tampouco comprova persistência.

Não foram acionados os rádios, Aplicar ou Cancelar. A presença de Aplicar por regra não prova que o rádio espera esse botão. Não se verificaram protocolo de integração, abrangência da escrita, resposta, tempo de persistência ou tratamento de erro.

## Recomendação provisória e testes pendentes

Priorizar uma prova de leitura com **WebView** e cards nativos. O menu oficial e a estrutura repetida oferecem pontos observáveis para navegação e leitura. Não há evidência suficiente para recomendar integração direta. O comportamento no Chrome não garante compatibilidade no Android.

1. Verificar login original, expiração e descarte da sessão sem persistir segredos no Android. O login não foi acompanhado nesta etapa.
2. Confirmar leitura completa, lista vazia, eventual paginação e atualização sem cache ao abrir, retornar e atualizar. Comparar com uma mudança externa autorizada.
3. Com regra temporária autorizada, verificar identidade após renomeação, mudança de ordem, exclusão, recriação e nova sessão. Testar também um exemplo ativo fora do horário.
4. Em teste de escrita separado e autorizado, determinar se o rádio grava imediatamente ou exige Aplicar. Confirmar o alcance da alteração, preservar vínculos, horários, ação e demais regras, testar os dois sentidos e restaurar o estado inicial conforme [TESTES.md](TESTES.md).
5. Confirmar por leitura independente a mesma regra e o estado persistido antes de exibir “Gravado”. Testar queda e expiração após envio sem repetição automática.
