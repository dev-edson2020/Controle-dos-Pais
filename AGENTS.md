# Orientações para agentes

- Confirme que a raiz de trabalho é `Controle dos Pais` antes de editar. Leia o README e os documentos em `docs/`. Preserve o trabalho existente.
- Respeite o escopo explicitamente autorizado de investigação, implementação, testes e entrega; não acesse o roteador sem autorização específica.
- Separe dados fornecidos pelo cliente, hipóteses e observações verificadas na versão alvo. Não invente endpoints, campos, identificadores, fluxos de login ou respostas. Registre lacunas no plano.
- Use apenas o painel local. Não modifique o firmware, habilite acesso remoto ou envie dados do roteador a terceiros.
- Não armazene credenciais em texto aberto, código, logs, capturas, relatórios ou repositório. Na opção voluntária Entrar e salvar login, persista apenas credencial criptografada com Android Keystore e vinculada à rede doméstica; descarte dados temporários após autenticação ou falha. Use dados fictícios nas simulações e preserve Esquecer login. Não introduza armazenamento de cookies ou tokens.
- Obtenha os cards das regras cadastradas. Nunca fixe nomes, aparelhos ou contagens. Não use posição, nome visível ou dispositivo conectado como prova de identidade. Bloqueie escritas em caso de dúvida.
- Antes de escrever, confira o alvo e preserve os demais campos. Não repita automaticamente uma escrita incerta. Exiba “Gravado” somente após releitura que confirme o estado da mesma regra.
- Em testes reais, defina a restauração antes de alterar qualquer regra e confira o resultado ao final. Não sobrescreva mudanças de terceiros.
- Declare o que foi executado, o ambiente, o resultado observado e as pendências. Não apresente simulação como validação real nem declare sucesso sem evidência.
