# Validação de gravação no ZTE F670L

Teste de 21/12/2026 no painel oficial, firmware V9.0.11P3N10, pela aba autenticada do Chrome. Horários conforme o roteador. Persistência observada na interface e restauração conferida. Efeito no aparelho pendente de relato.

## Isolamento e referência inicial

O responsável autorizou o teste no próprio S10. Havia uma única entrada correspondente no seletor de dispositivos associados. O vínculo selecionado era distinto dos quatro existentes. Foi usada somente a regra TESTE-S10, com ação “Banir Acesso à Internet” na segunda-feira, das 16h11 às 16h15. Nenhuma regra original foi usada para testar gravação.

Antes do teste, as quatro regras estavam desligadas, com todos os dias selecionados, das 00h00 às 23h59 e ação “Banir Acesso à Internet”.

## Procedimento e resultados

Após cada operação, saí pelo menu para Inicio, aguardei a lista WLAN e voltei por Internet → Controles dos Pais. A leitura abaixo é a da tela reaberta.

| Operação na temporária | Resultado após voltar pelo menu |
| --- | --- |
| Criar desligada com Aplicar | Presente e desligada, com a janela definida |
| Selecionar Ligado sem Aplicar | Voltou desligada |
| Selecionar Ligado e clicar em Aplicar | Permaneceu ligada às 16h12 |
| Selecionar Desligado sem Aplicar | Voltou ligada |
| Selecionar Desligado e clicar em Aplicar | Permaneceu desligada às 16h13 |
| Excluir somente TESTE-S10 | Temporária ausente, quatro originais presentes |

A primeira tentativa de navegação após aplicar a desativação não concluiu a saída. Repeti apenas a navegação e confirmei o estado sem reenviar a gravação.

## Interpretação e limites

Nos dois sentidos, apenas selecionar mudou o formulário, sem persistência observável. Aplicar foi necessário para manter a mudança após navegar. A comparação sustenta esse fluxo no painel, mas não demonstra quais requisições ocorreram, ausência de cache, momento exato da escrita ou persistência após reinício.

Em todas as releituras em que a temporária existia, o título manteve o ID de interface instName_ParentCtrl:4. O sufixo pode indicar posição. Não comprova identidade permanente nem segurança para escrita automatizada.

## Efeito no S10

Foi solicitada a conferência de navegação pelo Wi-Fi, com dados móveis desligados, durante a janela ativa e após desativação. Sem confirmação do responsável, interrupção e retorno permanecem inconclusivos. O estado exibido no painel não mede conectividade.

## Restauração

Após a exclusão e nova navegação, conferi os quatro nomes originais, todos desligados, todos os dias, 00h00 a 23h59 e a mesma ação inicial. Nenhuma divergência nesses campos. A comparação não abrange campos internos do firmware.
