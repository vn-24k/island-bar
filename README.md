# IslandBar

Barra permanente de atalhos na cortina de notificações do Android, pensada para ser clonada dentro do **Island (Perfil de Trabalho)**.

## Recursos
- **Notificação permanente (Foreground Service):** no Android 12, não pode ser dispensada deslizando para o lado.
- **Até 10 atalhos diretos:** 5 na visualização recolhida e até 10 em duas linhas na visualização expandida, com ícones reais e nomes.
- **Isolamento do Island:** instalado dentro do perfil de trabalho, enxerga e abre diretamente os apps do Island sem depender de atalhos externos.
- **Auto-restauração e boot:** sobe automaticamente ao reiniciar ou desbloquear o perfil de trabalho (`BOOT_COMPLETED`, `USER_UNLOCKED`) e se reagenda caso o app seja fechado nos Recentes.
- **Zero internet e zero anúncios:** não declara permissão `INTERNET`.

## Como instalar no Island
1. Instale `IslandBar-v1.0.apk` no celular.
2. Abra o **Island** → aba **Mainland** → selecione **IslandBar** → toque em **+** para clonar para dentro do Island.
3. Abra a versão do **IslandBar com ícone de maleta**.
4. Marque os apps do Island que quer na barra (até 10).
5. Toque em **Liberar bateria** e confirme **Sem restrições**.
6. Se quiser, pode desinstalar a cópia pessoal e manter só a do Island.
