# Roteiro de testes

Os códigos remetem aos [critérios de aceitação](REQUISITOS.md).

## Revisão 4A 0.4.1

Na máquina de desenvolvimento passaram 10 testes com DOM simulado e 13 verificações Java de sessão e privacidade. A verificação de assinatura e alinhamento passou. O certificado coincide com o da 0.4.0. A revisão visual foi feita com nomes fictícios em uma prévia separada. Os testes de política de captura não exercitam o sistema de janelas do Android.

No S10, sem alterar regras, ainda é necessário verificar os casos abaixo.

1. Instalar sobre a 4A anterior. Abrir o login no Wi-Fi de casa. Confirmar o bloqueio de captura antes de digitar qualquer dado. Se optar pelo preenchimento local, verificar que o envio continua manual.
2. Conferir nomes, selos e contagem. Testar captura apenas nos cards, sem compartilhar o resultado. Atualizar e minimizar por um intervalo curto. Voltar e verificar a releitura sem novo pedido de login com sessão válida.
3. Desconectar o Wi-Fi, atualizar e confirmar o aviso sem cards antigos. Reconectar, atualizar e comparar com o painel.
4. Aguardar expiração real e atualizar. Verificar o retorno ao formulário protegido sem recarga repetida. Confirmar Sair e Esquecer login, inclusive a preferência desmarcada após esquecer.
5. Anotar apenas sintomas, versão do Android e etapa. Não encaminhar credenciais ou capturas. O efeito físico do bloqueio no S10 continua pendente e está fora desta revisão de leitura.

## Testes automatizados com simulação

Usar dados fictícios e uma fonte simulada de regras, sem rede real. Registrar a sequência de leituras e escritas para verificar também a ausência de comandos indevidos.

| Caso | Preparação e ação | Resultado esperado |
| --- | --- | --- |
| S1 · R01–R02 | Simular login rejeitado, aceito, retorno com sessão válida e expiração na leitura e no envio. | Só abrir o painel autenticado. Reutilizar sessão válida. Na expiração, exigir login e nova leitura sem repetir a escrita. |
| S2 · R03–R07 | Fornecer listas sucessivas ao abrir, atualizar, voltar e reabrir. Incluir criação, renomeação, reordenação, exclusão, regra com aparelho offline e cliente sem regra. | Comparar o conjunto de cards com cada lista. Nenhuma duplicação ou dependência da quantidade, ordem ou presença no Wi-Fi. |
| S3 · R03–R04, R08 | Entregar respostas fora de ordem, lista vazia válida, leitura incompleta, queda e reconexão. | Ignorar resposta antiga. Distinguir vazio de falha. Bloquear ações desatualizadas. Recuperar a lista sem escrita pendente. |
| S4 · R07, R10 | Simular nomes iguais com IDs distintos, depois ID ambíguo, alvo removido ou substituído antes do envio. | Com identidade comprovada, atingir apenas o ID selecionado. Nos casos incertos, registrar zero escritas. |
| S5 · R09, R11–R14 | Alternar nos dois sentidos, com toques repetidos e horários dentro e fora da faixa. Comparar todos os campos antes e depois. | Uma escrita por mudança, seguida de leitura. Apenas habilitação do alvo muda. Cor e texto refletem habilitação independentemente da hora. |
| S6 · R13–R14 | Simular envio aceito seguido de leitura divergente, expirada ou indisponível. Simular também mudança concorrente em campo que seria sobrescrito. | Sem “Gravado” nos resultados incertos. Sem reenvio automático. Bloquear operação que perderia alterações concorrentes. |

## Testes reais no Android e no roteador

Somente em fase autorizada, com Android físico e painel original como referência. Confirmar versão do firmware, versão do Android, build, banda, horário e janela de teste. Evitar outras edições durante a execução. Se o painel invalidar sessões simultâneas, fazer comparações sequenciais e registrar novo login.

1. **Preparação.** Selecionar uma regra autorizada de baixo impacto. Conferir estado inicial, nome, vínculos, horários, dias e demais opções do alvo e das outras regras, além do controle global. Manter referência temporária local para restauração, sem segredos. Confirmar acesso ao painel para desfazer mudanças mesmo se o app falhar.
2. **Login e sessão (R01–R03).** Verificar uma rejeição controlada se não houver risco de bloqueio da conta. Autenticar corretamente, conferir abertura automática e comparar a lista. Alternar entre apps e atualizar com sessão válida. Aguardar expiração ou invalidar a sessão pelo método confirmado no painel. Verificar novo login, releitura e ausência de reenvio. Conferir que a senha não ficou salva.
3. **Lista dinâmica (R04–R07, R10).** Comparar cards e regras, incluindo se possível aparelho offline e cliente sem regra. Com autorização, criar uma regra temporária inativa no painel e tocar em Atualizar. Conferir um card adicional. Renomeá-la e voltar ao app. Conferir novo nome e mesma contagem. Excluir apenas a temporária e reabrir. Conferir ausência do card e integridade das regras originais.
4. **Ativação e desativação (R09–R14).** Começar pela opção oposta ao estado inicial. Após cada comando, verificar a ordem de envio, releitura e confirmação com evidência sem dados sensíveis. Conferir no painel original o estado, os horários e todas as outras regras. Executar o sentido inverso. Ligado deve aparecer em vermelho e Desligado em verde. Fora do horário, conferir que uma regra habilitada continua vermelha. Não usar navegação na internet como prova de gravação.
5. **Reconexão (R02, R08, R15).** Desconectar o telefone do Wi-Fi, atualizar e conferir aviso e comandos bloqueados. Reconectar à rede doméstica e atualizar. Conferir leitura ou novo login, sem alterações automáticas. Repetir nas duas bandas disponíveis. Verificar funcionamento local com dados móveis desligados e sem acesso externo quando houver ambiente apropriado, sem interromper a internet da casa.
6. **Entrega (R16).** Conferir visibilidade privada do repositório, assinatura do APK, instalação, ícone e abertura no aparelho. Registrar a versão efetivamente validada.

### Restauração obrigatória, inclusive após falha

Ao terminar cada teste de escrita ou em caso de interrupção, reler o painel original antes de agir. Se a identidade estiver confirmada e não houver edição concorrente, restaurar o estado inicial da regra testada e remover eventual regra temporária criada no teste. Usar o painel original se necessário. Reler e comparar a lista completa com a referência inicial, incluindo horários, vínculos e controle global.

Se faltar acesso, houver dúvida sobre o alvo ou surgir divergência inesperada, interromper escritas, avisar o responsável e registrar a restauração como pendente. Não aprovar o teste sem confirmação da restauração.

### Evidência

Para cada caso, registrar ambiente, resultado esperado e observado, diferenças antes e depois, restauração e situação (aprovado, falhou, bloqueado ou não executado). Usar referências anônimas. Não guardar senhas, tokens, cookies, tráfego bruto ou identificadores pessoais. Relatar separadamente simulações e execução real.
