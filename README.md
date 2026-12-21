# Controle dos Pais

Aplicativo Android nativo planejado para administrar as regras de Controle dos Pais do ZTE F670L na rede doméstica. O alvo informado é o firmware `V9.0.11P3N10`, com painel local em `http://192.168.1.1/`.

## Escopo inicial

Após o login original do roteador, o aplicativo abrirá o painel de regras. A sessão será reutilizada enquanto válida, sem salvar a senha. Ao abrir, voltar ao primeiro plano ou tocar em **Atualizar**, o usuário verá a lista relida do roteador, com um card por regra cadastrada. A presença de um aparelho no Wi-Fi não cria um card.

Cada card permitirá ligar ou desligar a regra, preservando horários e demais configurações. Vermelho indica regra ativa e verde indica regra inativa. O horário determina quando a regra ativa se aplica. A confirmação de gravação dependerá de uma nova leitura.

Criar, renomear e excluir regras pelo app fica fora do escopo inicial. O app acompanhará essas mudanças feitas no painel local. Não haverá alteração de firmware nem exposição do roteador à internet.

## Estado atual

Etapa 4A. Aplicativo Android nativo em Java com WebView para o painel original e cards de leitura. O APK de teste não contém ações para gravar regras. A gravação observada no Chrome e o efeito do bloqueio no S10 são verificações distintas. A entrega final continua pendente.

## Teste no Android

Instale `build/Controle-dos-Pais-4A-teste.apk` em Android 9 ou superior. Use exclusivamente o Wi-Fi doméstico. O painel usa HTTP sem criptografia. Confira a rede antes de digitar a senha no formulário original. Não prossiga se aparecer um aviso de segurança.

Compare nomes, contagem e estados com o painel oficial ao entrar, tocar em Atualizar e voltar do segundo plano. Em seguida, teste sem Wi-Fi e reconecte para atualizar. Registre apenas o resultado e a versão do Android. Não envie senhas ou capturas.

## Compilação local

No PowerShell, execute `./build-test.ps1`. O script usa JDK 17, Android Platform 35 e Build Tools 35.0.0. Para outras instalações, passe os caminhos em `-Jdk`, `-Platform` (android.jar) e `-Tools`. A chave local de depuração serve exclusivamente para testes. O build verificado usa as ferramentas do SDK diretamente. A configuração Gradle alternativa não foi validada.

Para executar os testes de DOM isolados, use `npm.cmd install --prefix .tools/tests --ignore-scripts jsdom@28.1.0` e `node --test tests/painel.test.cjs`. As páginas fictícias ficam fora do APK.

## Limites da leitura

O leitor interpreta a estrutura observada no F670L V9.0.11P3N10. O sufixo da linha só associa os controles daquela leitura. Cinco amostras iguais reduzem a chance de exibir dados durante o carregamento, mas não provam que a lista está completa. A lista vazia depende da presença de “Criar Novo Item”. A sessão expirada é detectada na próxima consulta. O app solicita a limpeza dos cookies ao iniciar e ao finalizar normalmente. A persistência interna da WebView em caso de encerramento abrupto não foi verificada.

- [Investigação do painel](docs/INVESTIGACAO-ZTE.md)
- [Teste de gravação pelo Chrome](docs/VALIDACAO-ZTE.md)

- [Requisitos e critérios de aceitação](docs/REQUISITOS.md)
- [Plano, riscos e decisões pendentes](docs/PLANO.md)
- [Testes e restauração](docs/TESTES.md)
- [Orientações para agentes](AGENTS.md)
