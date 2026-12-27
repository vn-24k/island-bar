# Island Acesso 2

[Baixar o APK](https://github.com/vn-24k/island-bar/releases/download/acesso-v2.0.0/Island-Acesso-2.0.apk) · [Verificações no Android](https://github.com/vn-24k/island-bar/actions/workflows/build-apk.yml)

O **Island Acesso 2** pode ser instalado ao lado do primeiro Island Acesso. O perfil pessoal lista os aplicativos de trabalho visíveis. Se aberto dentro de um perfil de trabalho, exibe os próprios apps desse perfil. O botão **Atualizar** limpa a busca e refaz a consulta.

Se a lista vier vazia, **Usar Shizuku** solicita uma autorização separada no aparelho. Ela dá ao app privilégios elevados pelo Shizuku. O serviço usa esses privilégios para identificar perfis gerenciados, listar atividades com atalho e abrir a atividade escolhida. A consulta pelo Shizuku pode apresentar o identificador de um pacote quando o nome e o ícone não estiverem disponíveis. Para revogar a autorização, use o gerenciador do Shizuku.

O botão **Abrir Island** procura o gerenciador instalado no perfil atual. Se não existir um atalho disponível, apresenta alternativas. O app não ativa perfis pausados, não desbloqueia o aparelho e não remove ou descongela pacotes. Nenhum acesso à internet é solicitado.

A compilação usa JDK 17, Android SDK 34 e Gradle 8.5. Execute `gradle :acesso:testDebugUnitTest :acesso:assembleRelease`. Esta distribuição de teste usa uma chave de depuração criada no ambiente de compilação. A versão 2 tem identificador próprio para não exigir a remoção de versões assinadas com outras chaves.

## IslandBar original

Para recuperar a barra, abra **IslandBar** no perfil de trabalho e verifique se as notificações estão permitidas. Se estiver pausada, toque em **Ativar barra**. Mantenha o Island e os aplicativos originais instalados.
