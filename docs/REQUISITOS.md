# Requisitos e critérios de aceitação

O alvo é um app Android nativo para o painel doméstico do ZTE F670L, firmware `V9.0.11P3N10`. Cada linha descreve um resultado verificável. Os cenários estão em [Testes](TESTES.md).

## Acesso e atualização

| ID | Critério de aceitação |
| --- | --- |
| R01 | Sem sessão, apresentar o login original do roteador. Com dados válidos, abrir automaticamente Controle dos Pais e ler as regras. Com dados inválidos, permitir nova tentativa e impedir alterações. Salvar login apenas por ação explícita, criptografado pelo Android Keystore e vinculado ao Wi-Fi reconhecido. |
| R02 | Enquanto a sessão for válida, voltar ao app e atualizar sem novo login. Ao expirar durante leitura ou alteração, bloquear comandos, descartar a sessão e, se houver credencial salva vinculada ao Wi-Fi atual, tentar uma única reautenticação; caso contrário, pedir login. Após autenticar, reler a lista sem reenviar comandos anteriores. |
| R03 | Ao abrir, retornar ao primeiro plano ou tocar em **Atualizar**, iniciar nova leitura completa. Só a leitura válida mais recente pode atualizar a tela. Durante atualização ou falha, impedir alterações com dados antigos. |
| R04 | Exibir exatamente um card por regra cadastrada, inclusive com aparelho offline. Um aparelho conectado sem regra não gera card. Uma lista válida vazia mostra “Nenhuma regra cadastrada”. Falha de leitura não equivale a lista vazia. |
| R05 | Criar uma regra no painel e atualizar o app acrescenta exatamente um card com nome e estado correspondentes. |
| R06 | Renomear uma regra no painel e retornar ao app mostra o novo nome, sem duplicar o card ou mudar a contagem. |
| R07 | Excluir uma regra no painel e reabrir o app remove seu card. Uma ação iniciada sobre a regra excluída não pode atingir outra regra que ocupe sua posição. |
| R08 | Se o painel ficar inacessível, sinalizar indisponibilidade. Ao recuperar a rede doméstica e tocar em **Atualizar**, reler o estado real ou solicitar login se necessário. Nunca enfileirar escritas offline. |

## Estado e alteração

| ID | Critério de aceitação |
| --- | --- |
| R09 | Cada card apresenta nome, **Ligado** e **Desligado**, com a opção atual identificada por texto e cor. Ligado em vermelho significa regra habilitada, mesmo fora da faixa de aplicação. Desligado em verde significa regra desabilitada. Nenhum dos estados garante bloqueio ou acesso à internet naquele instante. |
| R10 | Usar o identificador real do roteador quando disponível. Revalidar o alvo antes da escrita. Sem correspondência inequívoca, inclusive após reordenação, exclusão ou colisão de nomes, impedir a operação e orientar a atualização. Sem ID, exigir método alternativo comprovado no firmware. |
| R11 | Em regra inativa, tocar em **Ligado** deve habilitar somente essa regra. Após confirmação, o card fica vermelho e indica Ligado. |
| R12 | Em regra ativa, tocar em **Desligado** deve desabilitar somente essa regra. Após confirmação, o card fica verde e indica Desligado. |
| R13 | Impedir comandos duplicados durante a operação. Manter a posição solicitada em cinza enquanto aguarda a confirmação, sem oscilar. Mostrar “Gravado” somente após nova leitura do roteador confirmar a identidade e o estado solicitado. Resposta de envio bem-sucedida, sozinha, é insuficiente. Em divergência, erro ou identidade perdida, informar que a alteração não foi confirmada e oferecer releitura. |
| R14 | Comparando antes e depois, somente a habilitação da regra alvo pode mudar. Preservar nome, vínculos, dias, horários, demais parâmetros, outras regras e configurações globais. Bloquear escrita se a preservação não puder ser assegurada. |
| R15 | A operação deve funcionar pela rede doméstica sem depender de internet externa, abertura de portas, acesso remoto ou troca de firmware. Validar em 2,4 GHz e 5 GHz quando ambas alcançarem o painel. |
| R16 | Na entrega, verificar acesso restrito ao repositório privado, assinatura do APK, instalação e ícone próprio no Android físico. Vincular os resultados reais ao build e firmware testados. |
