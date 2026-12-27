# IslandBar e Island Acesso

## Abrir apps quando a barra some

1. Instale [Island Acesso](https://github.com/vn-24k/island-bar/releases/download/acesso-v1.1.0/Island-Acesso-1.1.apk) **no perfil pessoal**. Mantenha a IslandBar e o perfil de trabalho instalados.
2. Abra **Island Acesso**. Selecione o app desejado ou procure pelo nome. A lista exclui o perfil pessoal e preserva o perfil de cada atalho.
3. Para recuperar a barra antiga, abra **IslandBar** pela lista. Se aparecer ativa sem notificação, pause e ative novamente. Confira também as permissões de notificação da IslandBar no perfil de trabalho.

Se o perfil estiver pausado ou bloqueado, use os controles do Android e volte para **Atualizar**. O botão **Abrir Island** procura o gerenciador no perfil pessoal e pode abrir os detalhes do aplicativo se o atalho não estiver disponível.

O Android controla quais perfis e aplicativos ficam visíveis. O acesso não descongela pacotes nem altera políticas do administrador. Funciona sem conexão à internet.

### Compilação e verificação

Com JDK 17, Android SDK 34 e Gradle 8.5, execute `gradle :app:assembleDebug :acesso:testDebugUnitTest :acesso:assembleDebug`. O módulo `acesso` tem identificador próprio e a distribuição de teste é assinada com a chave de depuração do ambiente de compilação. As melhorias de status e restauração no módulo original `app` exigem uma compilação com a chave original para atualizar a instalação existente.

Para testar no aparelho, confirme que a cópia de trabalho de um app abre mesmo com a barra pausada, que a pausa do perfil impede o acesso e que o retorno ao app atualiza a lista. O arquivo SHA256SUMS acompanha o APK na página da versão.

## IslandBar original


Barra de atalhos na cortina de notificações do Android, pensada para ser clonada dentro do **Island (Perfil de Trabalho)**.

## Recursos
- **Notificação permanente (Foreground Service):** no Android 12, não pode ser dispensada deslizando para o lado.
- **Até 10 atalhos diretos:** 5 na visualização recolhida e até 10 em duas linhas na visualização expandida, com ícones reais e nomes.
- **Isolamento do Island:** instalado dentro do perfil de trabalho, enxerga e abre diretamente os apps do Island sem depender de atalhos externos.
- **Auto-restauração e boot:** tenta iniciar ao reiniciar ou desbloquear o perfil de trabalho (`BOOT_COMPLETED`, `USER_UNLOCKED`) e se reagenda caso o app seja fechado nos Recentes.
- **Zero internet e zero anúncios:** não declara permissão `INTERNET`.

## Como instalar no Island
1. Instale `IslandBar-v1.0.apk` no celular.
2. Abra o **Island** → aba **Mainland** → selecione **IslandBar** → toque em **+** para clonar para dentro do Island.
3. Abra a versão do **IslandBar com ícone de maleta**.
4. Marque os apps do Island que quer na barra (até 10).
5. Toque em **Liberar bateria** e confirme **Sem restrições**.
6. Se quiser, pode desinstalar a cópia pessoal e manter só a do Island.
