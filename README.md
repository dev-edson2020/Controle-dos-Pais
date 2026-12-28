# Controle dos Pais

Aplicativo Android nativo planejado para administrar as regras de Controle dos Pais do ZTE F670L na rede doméstica. O alvo informado é o firmware `V9.0.11P3N10`, com painel local em `http://192.168.1.1/`.

## Escopo inicial

Após o login original do roteador, o aplicativo abrirá o painel de regras. A sessão será reutilizada enquanto válida, com opção de lembrar o login criptografado neste celular. Ao abrir, voltar ao primeiro plano ou tocar em **Atualizar**, o usuário verá a lista relida do roteador, com um card por regra cadastrada. A presença de um aparelho no Wi-Fi não cria um card.

Cada card de bloqueio elegível permite ligar ou desligar a regra, preservando horários e demais configurações. Vermelho indica regra ativa e verde indica regra inativa. O horário determina quando a regra ativa se aplica. A confirmação de gravação dependerá de uma nova leitura.

Criar, renomear e excluir regras pelo app fica fora do escopo inicial. O app acompanhará essas mudanças feitas no painel local. Não haverá alteração de firmware nem exposição do roteador à internet.

## Estado atual

Versão de teste 0.4.14. O interruptor Neon altera regras de bloqueio de internet pelo formulário oficial em segundo plano. Filtros de sites, vínculos repetidos e regras sem identificação segura permanecem somente para leitura. O app confirma a alteração após consultar a lista novamente. Se o painel demorar ou não confirmar a alteração, o app busca o estado novamente sem repetir o envio. A função Atualizar permanece como alternativa. O toggle fica na posição solicitada, em cinza, enquanto o roteador confirma; só volta ao estado real na leitura final ou em falha.

Ao voltar ao app, a última lista confirmada fica visível, somente para consulta, até a releitura automática. Sem Wi-Fi, as chaves continuam desabilitadas. A consulta de versões públicas no GitHub é independente do painel; o aviso abre a página de downloads e não instala nada sozinho.

## Teste no Android

Instale `build/Controle-dos-Pais-v0.4.14-teste.apk` em Android 9 ou superior. Use exclusivamente o Wi-Fi doméstico. O painel usa HTTP sem criptografia. Confira a rede antes de digitar a senha no formulário original. Não prossiga se aparecer um aviso de segurança.

Esta revisão mantém a WebView durante a exibição dos cards, ao minimizar e ao atualizar. A releitura passa por Inicio e aguarda a área de dispositivos WLAN antes de reabrir os controles parentais. Sair encerra a sessão local do app. O encerramento no servidor não foi verificado. O processo pode ser encerrado pelo Android em segundo plano.

**Lembrar login (0.4.14):** preencha os dois campos no Wi-Fi de casa e toque em **Entrar e salvar login**. Na primeira vez, conceda localização precisa apenas se desejar usar reconhecimento da rede Wi-Fi; depois toque novamente nesse botão. O login é salvo apenas após abrir o painel autenticado. Os dados ficam criptografados com AES-GCM e uma chave Android Keystore, vinculados à identidade da rede (SSID/BSSID). O login automático é tentado uma vez por sessão expirada, somente nessa rede e com o formulário vazio; uma falha permite entrar manualmente. Se trocar de rede ou de ponto de acesso, salve novamente nela. O painel usa HTTP local; o vínculo com o Wi-Fi é uma proteção adicional, não autentica criptograficamente o roteador. **Esquecer login** apaga a credencial do aplicativo. Nenhuma senha é incluída no APK, no GitHub ou em logs.

Usar preenchimento do Android habilita o preenchimento automático do Android no formulário original. Apenas a preferência é salva pelo app. A compatibilidade com HTTP local e a política de sincronização dependem do gerenciador escolhido. Mantenha a opção desligada se não puder confirmar o uso de um provedor exclusivamente local. Esquecer login desativa a opção e encerra a sessão local. Para apagar uma senha já salva no gerenciador, remova a entrada nele.

Compare nomes, contagem e estados com o painel oficial ao entrar, tocar em Atualizar e voltar do segundo plano. Em seguida, teste sem Wi-Fi e reconecte para atualizar. Registre apenas o resultado e a versão do Android. Não envie senhas ou capturas.

## Compilação local

No PowerShell, execute `./build-test.ps1`. O script usa JDK 17, Android Platform 35 e Build Tools 35.0.0. Para outras instalações, passe os caminhos em `-Jdk`, `-Platform` (android.jar) e `-Tools`. A chave local de depuração serve exclusivamente para testes. O build verificado usa as ferramentas do SDK diretamente. A configuração Gradle alternativa não foi validada.

Para executar os testes de DOM isolados, use `npm.cmd install --prefix .tools/tests --ignore-scripts jsdom@28.1.0` e `node --test tests/painel.test.cjs`. As páginas fictícias ficam fora do APK. Para testar a lógica de sessão com JDK 17, execute `javac -d build/session app/src/main/java/br/local/controlepais/Session.java tests/SessionTest.java` e `java -cp build/session br.local.controlepais.SessionTest`.

## Limites da leitura

O leitor interpreta a estrutura observada no F670L V9.0.11P3N10. O sufixo da linha só associa os controles daquela leitura. Cinco amostras iguais reduzem a chance de exibir dados durante o carregamento, mas não provam que a lista está completa. A lista vazia depende da presença de “Criar Novo Item”. A sessão expirada é detectada na próxima consulta. A limpeza dos cookies ocorre ao usar Sair ou Esquecer login. Esquecer login também remove a credencial criptografada e a chave do aplicativo. A criação da tela e o retorno ao app preservam a sessão disponível na WebView. A tela de entrada usa um único cartão com os campos originais do ZTE. O botão Formulário original remove o tema sem recarregar a página. O leitor comum não lê os campos; somente a ação explícita de salvar ou preencher o login autorizado manuseia os dados temporariamente e usa o envio original. Ao voltar ao app, preserva-se a sessão válida e a tela de login já aberta. Se o roteador encerrar a sessão ou o Android encerrar o processo, o app tenta autenticar novamente se houver login salvo para a rede autorizada. Não tenta estender a sessão do firmware.

- [Investigação do painel](docs/INVESTIGACAO-ZTE.md)
- [Teste de gravação pelo Chrome](docs/VALIDACAO-ZTE.md)

- [Requisitos e critérios de aceitação](docs/REQUISITOS.md)
- [Plano, riscos e decisões pendentes](docs/PLANO.md)
- [Testes e restauração](docs/TESTES.md)
- [Orientações para agentes](AGENTS.md)
