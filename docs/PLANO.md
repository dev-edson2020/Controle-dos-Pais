# Plano de desenvolvimento

## Fases e condições de avanço

1. **Planejamento atual.** Revisar escopo, critérios e condições de teste. Nenhum acesso ao equipamento nesta etapa.
2. **Investigação de leitura autorizada.** Confirmar modelo e versão no painel local. Observar login, sessão e listagem. Registrar apenas comportamentos e estruturas sanitizadas, sem valores privados.
3. **Investigação de escrita controlada.** Com regra de teste autorizada e restauração definida, observar uma alteração pelo painel original, reler, restaurar e comparar. Interromper se houver risco para outras regras.
4. **Decisão técnica.** Documentar evidências, limitações e escolha por operação. Se a identidade ou a preservação forem incertas, limitar o protótipo futuro à leitura até resolver a lacuna.
5. **Implementação futura.** Construir painel nativo, login, atualização e tratamento de falhas. Validar com simulações antes de liberar comandos de alteração.
6. **Validação e entrega.** Executar o roteiro real, confirmar restauração e registrar pendências. Preparar repositório privado, APK assinado, ícone e evidências da versão validada.

## O que descobrir no firmware

| Área | Evidência necessária antes da escolha |
| --- | --- |
| Login original | Como o formulário é apresentado, se depende de scripts, desafios ou redirecionamentos, quais permissões a conta possui e como distinguir falha de autenticação de falta de acesso. |
| Sessão | Como o painel mantém e invalida a sessão, sinaliza expiração e protege operações. Verificar se é possível impedir persistência de senha e material de sessão, inclusive após fechar o processo. |
| Lista | Onde o painel obtém as regras, como termina o carregamento, se existe paginação e como distinguir lista vazia, erro e retorno ao login. Verificar a separação entre regras e clientes conectados. |
| Identidade | Há identificador único e estável após renomear, reordenar e autenticar novamente? Pode ser reutilizado após exclusão? Como validar o alvo no momento da escrita? |
| Estado | Qual informação indica habilitação individual? Como se distingue de horário em vigor, controle global e situação do aparelho? |
| Escrita | O painel altera um campo, uma regra inteira ou a lista completa? Exige aplicação adicional? Como preserva campos ocultos e detecta edições concorrentes? |
| Confirmação | Como obter leitura nova sem cache, quanto demora a aplicação e como reconhecer rejeição, resposta incompleta ou sessão expirada? |

## Escolha da integração

- **WebView** é candidata se o login ou a navegação dependerem do painel original e for possível obter dados confiáveis para os cards nativos. Verificar compatibilidade dos scripts, limites de navegação local, isolamento da sessão e persistência automática de dados.
- **Integração direta** é candidata se o fluxo observado permitir reproduzir fielmente o login original, a sessão, a leitura e a alteração com preservação dos campos. Confirmar com o cliente se o formulário original precisa aparecer visualmente.
- Avaliar uma combinação somente se a transição de sessão for comprovada e puder ocorrer sem persistência. Não escolher uma abordagem com base apenas no modelo do equipamento.

## Riscos e respostas

- **HTTP local e rede errada.** Planejar comunicação restrita ao destino doméstico e definir como reconhecer a rede e o equipamento antes do login. O endereço isolado não identifica a casa.
- **Painel alterado por outra pessoa.** Revalidar dados antes de gravar. Se uma escrita integral puder sobrescrever mudanças concorrentes sem proteção, bloqueá-la.
- **Queda após envio.** Tratar o resultado como incerto e reconciliar por leitura. Não repetir automaticamente.
- **Variação de firmware.** Suspender alterações se a estrutura observada deixar de ser reconhecida. Revalidar a versão.

## Dúvidas para revisão antes da investigação

1. O login precisa exibir a página original ou pode usar uma tela nativa com a mesma autenticação?
2. Qual aparelho e versão do Android serão usados? Qual a versão mínima desejada?
3. As duas bandas alcançam o mesmo painel? Há rede de convidados ou isolamento? Como reconhecer a rede doméstica?
4. A conta disponível permite administrar regras? O painel aceita sessões simultâneas para comparação?
5. Pode-se criar, renomear e excluir uma regra temporária sem impacto? Qual alvo e janela estão autorizados para testar a alternância e restaurar o estado?
6. A sessão pode terminar ao encerrar o processo do Android, mantendo-se apenas em memória?
