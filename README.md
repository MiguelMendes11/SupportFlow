# SupportFlow

## Sobre o projeto

O SupportFlow é um aplicativo Android para gerenciamento de chamados de suporte. Com ele é possível cadastrar, listar, visualizar os detalhes e excluir chamados.

Cada chamado possui as seguintes informações:

- título;
- cliente;
- prioridade (Alta, Média, Baixa);
- status (Pendente, Em andamento, Concluído);
- descrição opcional.

O aplicativo guarda os dados localmente no dispositivo, sem depender de internet ou de serviços externos.

## Funcionalidades

- Listagem dos chamados em cartões, com prioridade e status em destaque;
- Cadastro de novo chamado por meio de formulário;
- Validação do formulário: título e cliente são obrigatórios, e o botão de salvar fica desabilitado enquanto estiverem vazios;
- Visualização dos detalhes do chamado;
- Exclusão do chamado com diálogo de confirmação;
- Persistência local dos dados com Room;
- Estados de interface de carregamento, conteúdo, lista vazia e erro (com opção de tentar novamente);
- Navegação entre as telas de lista, formulário e detalhes.

## Tecnologias utilizadas

- Kotlin 2.2.10;
- Android SDK (minSdk 24, compileSdk e targetSdk 37);
- Jetpack Compose (Compose BOM 2026.08.00);
- Material 3;
- Navigation 3 (1.2.0), com `kotlinx.serialization` para as chaves de navegação;
- ViewModel (`lifecycle-viewmodel`);
- StateFlow e Kotlin Coroutines;
- Room (2.8.5) com KSP;
- Lifecycle Runtime Compose (coleta de estado com `collectAsStateWithLifecycle`);

## Arquitetura e organização

A aplicação segue um fluxo simples entre camadas:

**UI (Compose) → ViewModel → Repository → Room/DAO**

- O tipo `ChamadosUiState` é uma interface selada com os estados `Loading`, `Content`, `Empty` e `Error`. A tela apenas renderiza o estado recebido, sem precisar saber de onde ele veio.
- O `ChamadosViewModel` expõe esse estado como `StateFlow`, observando o repositório de forma reativa: quando o banco muda, a lista é atualizada sozinha.
- A camada de dados se comunica com a interface do usuário pelo contrato `ChamadoRepository`, implementada por `ChamadoRepositoryImpl`, que conversa com o `ChamadoDao` do Room.
- A navegação é feita com Navigation 3, usando uma pilha de telas (`Lista`, `Formulario` e `Detalhe`) montada no `ChamadosNavGraph`.

Assim, a UI não acessa o banco diretamente: ela conversa com o ViewModel, que conversa com o repositório, que por fim acessa o Room.

## Como executar o projeto

1. Clone o repositório, selecione a branch `etapa-2-final` e abra a pasta que contém `settings.gradle.kts`.
2. Use o Android Studio Quail 3 (2026.1.3) ou outra versão com suporte ao AGP 9.3. Pelo SDK Manager, instale o Android SDK Platform 37 e o Android SDK Build-Tools 36.0.0. Instale também o Android SDK Platform-Tools para executar no dispositivo.
3. Em **Settings > Build, Execution, Deployment > Build Tools > Gradle**, selecione um JDK 25 como **Gradle JDK**. O JBR 25.0.2 do Quail 3 foi usado na verificação. Use o Gradle Wrapper do projeto e execute **Sync Project with Gradle Files**.
4. Na primeira sincronização, permita acesso a `services.gradle.org` e aos redirecionamentos da distribuição, ao Gradle Plugin Portal, ao Google Maven e ao Maven Central. O Wrapper baixa o Gradle e verifica o SHA-256 configurado.
5. Selecione a configuração **app** e um dispositivo com Android API 24 ou superior. Para usar um emulador, instale uma imagem pelo Device Manager. Clique em **Run**.

Não há necessidade de configurar API, arquivo `.env`, senha ou banco externo: o projeto usa persistência local.

Versões configuradas no projeto:

| Item | Valor |
| --- | --- |
| Gradle (wrapper) | 9.5.0 |
| Android Gradle Plugin | 9.3.3 |
| Kotlin e plugins Compose e Serialization | 2.2.10 |
| KSP | 2.2.10-2.0.2 |
| compileSdk / targetSdk | 37 |
| SDK Build-Tools | 36.0.0 |
| minSdk | 24 |
| JDK do Gradle Daemon (`gradle/gradle-daemon-jvm.properties`) | 25 (`toolchainVersion=25`, provisionamento via Foojay) |
| Compatibilidade Java do módulo `app` (`sourceCompatibility`/`targetCompatibility`) | 11 |

O módulo compila com compatibilidade Java 11 e o Gradle roda em JDK 25. No terminal, aponte `JAVA_HOME` para o JDK 25 e `ANDROID_HOME` para o SDK. O Android Studio pode gerar `local.properties` com o caminho local do SDK automaticamente. Esse arquivo fica fora do Git. Não é necessário editar as fontes nem instalar o Gradle separadamente.

No Windows, execute na raiz:

```powershell
.\gradlew.bat --version
.\gradlew.bat clean
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:assembleDebugAndroidTest
```

O APK debug fica em `app/build/outputs/apk/debug/app-debug.apk`.

Em Linux e macOS, use `sh gradlew` com as mesmas tarefas.

## Testes e demonstração

- Execute `:app:testDebugUnitTest` para validar a normalização da descrição.
- Com um AVD ou dispositivo de teste online, execute `.\gradlew.bat :app:connectedDebugAndroidTest`. Os testes cobrem estados de leitura, gravação, nova tentativa, bloqueio de duplicatas, persistência e serialização da pilha.
- Para demonstrar a restauração, abra um detalhe e envie o app ao segundo plano. Execute `adb shell am kill com.miguel.supportflow` e retorne pelo menu Recentes. A Navigation 3 codifica as chaves registradas em `configuracaoDaPilha` com `kotlinx.serialization`. O detalhe guarda o ID e recupera o registro do Room.
- Use chamados fictícios ao validar o Logcat. O banco local fica excluído das regras de backup e de transferência.

## Fluxo principal

1. Abrir o aplicativo;
2. Visualizar a lista de chamados;
3. Criar um novo chamado pelo botão "Novo chamado";
4. Preencher e salvar o formulário;
5. Ver o chamado recém-criado na lista;
6. Abrir o chamado para ver os detalhes;
7. Excluir o chamado, se desejado (com confirmação).

Os dados são armazenados localmente pelo Room e permanecem após reiniciar o aplicativo.

## Observações

- Não são necessárias chaves de API;
- O aplicativo funciona sem internet após a instalação;
- O banco do Room é criado localmente na primeira execução do aplicativo.
