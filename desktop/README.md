# Controle dos Pais para Windows
Versão independente v0.1.1 (Windows 10/11 x64, .NET Framework 4.8 e Microsoft Edge WebView2 Evergreen). Sem Electron, Node em produção ou serviço em segundo plano. O instalador por usuário oferece atalho na área de trabalho, menu Iniciar e desinstalação normal. O Android e seu pipeline não são alterados.

## Como funciona
A versão Windows usa C# + WinForms com o mecanismo WebView2 já presente na maioria dos computadores. Reutiliza o mesmo leitor JavaScript de regras da versão Android. O login original é apresentado dentro do aplicativo em um cartão centralizado, sem barra de rolagem externa; em janelas pequenas o cartão pode rolar internamente; após autenticar, o painel permanece em segundo plano. Os cartões são gerados a partir das regras reais, não de uma lista fixa. Somente regras elegíveis podem ser alteradas; preserva os vínculos e horários e confirma com nova leitura. A atualização é automática ao voltar ao aplicativo ou à rede. Não há persistência de senha pelo app nem acesso remoto ao roteador.

## Instalação
Baixe o instalador Setup.exe no GitHub Releases. O Windows pode exibir aviso de editor não verificado: esta versão de teste não tem certificado Authenticode. Não confunda a verificação SHA-256 com assinatura digital. O instalador inclui o instalador online do WebView2 da Microsoft, usado somente se necessário. Se o runtime não puder ser instalado, instale-o pela página oficial https://developer.microsoft.com/microsoft-edge/webview2/ e reabra. Use somente a rede doméstica. A sessão pode expirar por decisão do ZTE.

## Testes na rede real
Na versão alvo, com o computador na rede do ZTE F670L V9.0.11P3N10, entre na página original dentro do app, compare a lista e clique Atualizar. Use uma regra temporária de um dispositivo seu para verificar ligar/desligar e restaurar; não altere regras de terceiros para testar. Minimize/retorne, desconecte e reconecte a rede. O efeito físico e o login real dependem do teste nessa rede. Testes automatizados simulam documentos e respostas do leitor; não equivalem a validação física do roteador.

## Build
No Windows com SDK .NET e Inno Setup 6:
1. powershell -ExecutionPolicy Bypass -File desktop/installer/MakeIcon.ps1
2. Baixe o instalador oficial WebView2 para desktop/artifacts/MicrosoftEdgeWebview2Setup.exe e confira sua assinatura Microsoft.
3. dotnet build desktop/src/ControleDosPais.csproj -c Release -o desktop/artifacts/publish
4. ISCC.exe desktop/installer/ControleDosPais.iss
O workflow separado compila, roda os testes e publica uma pré-release desktop-v0.1.1, com SHA-256.
