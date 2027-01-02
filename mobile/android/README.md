# Mo2 LOG Android nativo

Aplicativo pessoal em Kotlin e Android Views. Cada pessoa entra com a propria conta Google, e plano, historico, metas e preferencias ficam salvos no Drive dela. Nao ha servidor nem backend; o celular guarda uma copia para o treino funcionar sem internet.

## Funcionalidades

- Dashboard semanal e check-in de prontidao.
- Musculacao com series editaveis, descanso, midia, substituicoes e resumo.
- Corrida guiada por etapas com countdown, velocidade, pace e avisos de voz.
- Historico agrupado de treinos e edicao das etapas de corrida.
- Catalogo com 291 exercicios, busca, favoritos e alternativas.
- Estatisticas, metas, coach, editor de plano e backup JSON.

## Dados locais

O estado pessoal fica em `SharedPreferences`, no arquivo `mo2log_native`. Instalar uma nova versao com `adb install -r` preserva esses dados. Desinstalar o aplicativo ou limpar seu armazenamento pelo Android remove o historico local.

Use Perfil > Copiar backup JSON antes de uma limpeza ou troca de aparelho.

## Conta Google e Drive

- O codigo fica em `cloud/`. `Mo2CloudRules` decide o que sincroniza e quem vence; `Mo2CloudSync` executa; `Mo2DriveClient` fala com o Drive.
- O app pede so o escopo `drive.appdata`: um arquivo, `mo2log-dados.json`, na pasta oculta do proprio app.
- Salva 2 segundos depois de concluir treino ou corrida, 20 segundos depois de outras mudancas e ao sair do app. Sem internet, envia quando a conexao voltar com o app aberto ou na proxima abertura.
- Se o celular e o Drive mudaram ao mesmo tempo, o app pergunta qual versao manter e guarda a outra em Desfazer ultima importacao.
- O login depende de um cliente OAuth Android no Google Cloud com o pacote `br.com.mo2log.mobile` e o SHA-1 da chave que assina o APK. Assinar com outra chave quebra o login.
- No emulador, sem conta Google: `adb shell am start -n br.com.mo2log.mobile/.MainActivity --ez cloud_fake true` usa um Drive de mentira (`--ez cloud_offline true` simula falta de internet).

## Corridas do Conexao Saude

- `sync/Mo2HealthConnect` le as corridas pela API do proprio Android (14 ou mais novo), somente leitura. `Mo2RunImport` decide se cada uma e nova, atualiza um registro ou ja existe; as regras tem testes.
- A busca automatica espera o Drive responder, para nao criar conflito de versoes.
- O Strava envia so atividades com GPS. O caminho nele: Voce, Configuracoes, Gerenciar aplicativos e dispositivos, Conexao Saude.
- Para testar no emulador, grave sessoes com o Health Connect Toolbox do Google; o app nao pede permissao de escrita.

## Treino em andamento

O treino nao depende da tela. Tudo roda na thread principal, no processo do app:

- `Mo2TrainingData`: plano, catalogo, registros e contas, lidos das preferencias.
- `Mo2TrainingSession`: regras de series, descanso e corrida guiada. Nao usa telas do Android e tem testes com relogio simulado.
- `Mo2TrainingHost`: unica por processo; anda o cronometro a cada segundo, liga a voz e o servico e avisa a tela que estiver aberta. Chamar `refresh()` depois de mudar o treino.
- `Mo2TrainingService`: servico em primeiro plano com a notificacao fixa. A trava de energia so fica ligada enquanto uma corrida ou um descanso conta.

## Relogio

- `shared/java`: estado e toques trocados entre os dois apps, compilados em ambos. `Mo2WatchState` e sempre montado pelo celular; `Mo2WatchCommand` e um toque, com identificador, dia e treino.
- No celular, `Mo2WatchBridge` monta o estado e aplica os toques em `Mo2TrainingSession`; `Mo2WatchLink` envia pelo Data Layer e `Mo2WatchCommandService` recebe, mesmo com o app fechado.
- No relogio (`wear`), `WatchRules` decide a tela, `WatchActivity` desenha em uma grade de 225 unidades, `WatchCues` vibra no fim do descanso e nas trocas de etapa e `WorkoutNotice` cria o atalho no mostrador. O estado guardado serve so para redesenhar.
- Os dois apps precisam do mesmo applicationId e da mesma assinatura. Com chaves diferentes o relogio mostra "Celular fora de alcance".
- Se o Android recusar o servico com o app do celular fechado, as series sao salvas do mesmo jeito; so a voz do celular pode faltar.

## Build

Requisitos:

- Android Studio com JDK 17.
- Android SDK 35.
- `JAVA_HOME` apontando para o JBR do Android Studio.

No PowerShell:

```powershell
cd C:\Users\CDP\OneDrive\Documentos\Projeto\MoMo-Log\mobile\android
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug --console=plain
```

APK gerado:

```text
app\build\outputs\apk\debug\app-debug.apk
```

## Instalar sem apagar dados

```powershell
& 'C:\Users\CDP\AppData\Local\Android\Sdk\platform-tools\adb.exe' devices -l
& 'C:\Users\CDP\AppData\Local\Android\Sdk\platform-tools\adb.exe' install -r '.\app\build\outputs\apk\debug\app-debug.apk'
```

## Estrutura principal

```text
app/src/main/java/br/com/mo2log/mobile/
|-- MainActivity.kt
|-- bluetooth/
|   |-- AndroidBluetoothPlatform.kt
|   |-- SportX20BatteryState.kt
|   |-- SportX20Monitor.kt
|   `-- fontes, permissoes, locator e persistencia
|-- Mo2RunImport.kt
|-- Mo2TrainingData.kt, Mo2TrainingSession.kt, Mo2TrainingHost.kt, Mo2TrainingService.kt
|-- Mo2VoiceCoach.kt
|-- sync/Mo2HealthConnect.kt
`-- ui/
    |-- Mo2Components.kt
    |-- Mo2DesignTokens.kt
    |-- Mo2DragHandleView.kt
    |-- Mo2Drawables.kt
    |-- Mo2HistoryChartView.kt
    `-- Mo2NavIconView.kt
```

`MainActivity.kt` preserva a arquitetura atual de Views programaticas. Os arquivos em `ui/` concentram tokens, estados, componentes e icones nativos reutilizaveis.

## Soundcore Sport X20

A infraestrutura Bluetooth identifica o Sport X20 entre dispositivos ja pareados, acompanha a conexao e le a bateria pelo canal da Soundcore ao conectar e a cada 5 minutos com o app aberto. O Battery Service GATT padrao so e consultado se o fone nao anunciar esse canal; nesse caso o valor e combinado e nunca e copiado para os lados ou para o estojo.

No Android 12 ou superior, a consulta depende da permissao `BLUETOOTH_CONNECT`. O app nao abre o dialogo automaticamente e continua funcionando quando a permissao e recusada, o Bluetooth nao existe ou o fone nao esta pareado. O resultado aparece no pop-up de bateria na parte inferior do app.

Detalhes tecnicos, privacidade, limitacoes e roteiro de teste fisico: [`docs/mobile/soundcore-sport-x20-battery.md`](../../docs/mobile/soundcore-sport-x20-battery.md).

### Diagnostico em build debug

No APK `debug`, abra `Mais` e toque em `Diagnostico Soundcore`. A tela separada permite atualizar uma unica leitura, limpar somente o log temporario e copiar um relatorio anonimizado. Ela enumera GATT em modo somente leitura e nao faz scan, escrita, pareamento, polling ou controle do fone.

O manifesto da Activity fica em `app/src/debug`; builds `release` nao registram nem exibem essa ferramenta. O modelo para preencher os cenarios A-J esta em [`docs/mobile/soundcore-sport-x20-battery-discovery.md`](../../docs/mobile/soundcore-sport-x20-battery-discovery.md).

## Validacao

O roteiro de emulador, aparelho fisico, logcat e smoke test fica em [`docs/product/android-emulator-validation.md`](../../docs/product/android-emulator-validation.md).

## v10.2.0

- Consolida cores, tipografia, raios, cards e barras do sistema conforme a referencia do Figma.
- Substitui marcadores genericos do menu inferior por icones Android nativos e acessiveis.
- Mantem a navegacao acima da barra do sistema e melhora o comportamento do botao Voltar.
- Separa a versao do APK da versao do plano para preservar o ponto atual do treino em releases visuais.

## v10.3.0

- Historico inclui calendario mensal, filtros de 30/90 dias e selecao por dia.
- Recordes pessoais consolidam cargas, e1RM estimado, distancia e pace.
- Registros com pace impossivel sao sinalizados e nao entram nos recordes pessoais.
- Grafico nativo mostra oito semanas de volume de musculacao e corrida.
- Nenhuma migracao destrutiva e necessaria; backups anteriores continuam aceitos.

## v10.4.0

- Previsao de 5 km combina corridas validas, meta pessoal, confianca e tendencia recente.
- Sem amostras reais, o app mostra uma referencia inicial baseada no treino de ritmo da semana.
- Coach adaptativo usa RPE, prontidao, consistencia e evolucao prevista antes de sugerir alteracoes.
- Distancia semanal usa os quilometros registrados em cada corrida concluida.
- Voz pode ser desativada, testada ou repetida durante a corrida e inclui alertas em 30 e 10 segundos.
- Registros com duracao impossivel permanecem salvos, mas nao contaminam previsoes ou recomendacoes.

## v10.5.0

- Redesenha a aba Treino conforme a referencia do Figma sem remover registro, timer, GIFs, substituicoes ou coach.
- Checkboxes de series podem ser desmarcadas e mantem carga/repeticoes para uma nova conclusao.
- Edicoes posteriores a conclusao sincronizam o checklist e o log usado por historico, volume e estatisticas.
- Rolagem permanece no mesmo ponto depois de concluir uma serie.
- Progresso e proximo exercicio usam o primeiro item realmente pendente, inclusive quando o treino e feito fora de ordem.
- Exercicios concluidos ficam verdes e podem ser reordenados com gesto de segurar por tres segundos e arrastar.
- Descanso ganha `-30`, `+30`, timer branco e alerta sonoro confiavel ao finalizar.

## v10.6.0

- Move GIF, descricao, cuidados tecnicos e metadados do catalogo para o bloco Exercicio Atual.
- Remove o painel separado Detalhe do Exercicio da aba Treino para reduzir redundancia.
- Mantem atalhos de equipamento indisponivel, abertura no catalogo, troca de exercicio, registro de series e conclusao do treino.
- Exibe aviso compacto quando o exercicio planejado ainda nao tem midia vinculada no catalogo.

## v10.7.0

- Aba Corrida destaca o status semanal com checkbox preenchido, treino rodando e resumo das etapas.
- Corrida ativa mostra progresso da etapa atual com percentual e distancia feita.
- Historico de corrida exibe duracao e notas por etapa.
- Editor de etapa permite alterar nome, distancia, velocidade e observacao.
- Totais da corrida sao recalculados automaticamente depois da edicao das etapas.

## v10.8.0

- Home recebe Central Pessoal com resumo da semana, tarefas do dia, saude dos dados e ultima atividade.
- Acoes rapidas deixam Treino, Corrida, Historico e Backup acessiveis com um toque.
- Proximo passo do dia passa a considerar check-in, treino planejado, corrida, backup e registros ja salvos.

## v10.9.0

- Historico recebe cabecalho V11 com resumo dos filtros atuais.
- Filtros ativos ficam descritos em texto para evitar leitura errada de periodos parciais.
- Atalhos de atividades e backup ficam antes de calendario, recordes, graficos e lista editavel.

## v11.0.0

- Versao estavel pessoal offline com Home, Treino, Corrida, Historico e Backup integrados.
- Cockpit e Home usam identidade V11 sem apagar dados locais existentes.
- Central Pessoal mostra proximo passo, ultima atividade e status de backup.

## v11.1.0

- Normaliza navegacao e selecoes persistidas na abertura para evitar estados invalidos depois de atualizacoes.
- Backup `personal_backup_v2` preserva os tipos originais das preferencias locais.
- Importacao valida o arquivo e mostra a quantidade de series, treinos e corridas antes da confirmacao.
- Cria uma copia automatica antes de restaurar e oferece `Desfazer ultima importacao` no Perfil.
- Mantem compatibilidade com backups `personal_backup_v1` e formatos legados.

## v11.2.0 a v11.4.0

- Central de Evolucao compara semana atual e anterior, exibe volume muscular e progressao sugerida.
- Corrida adaptativa usa pace valido, RPE, prontidao e previsao de 5 km.
- Corridas podem ser reagendadas, restauradas para a data original ou recuperadas hoje.

## v11.5.0 a v11.7.0

- Catalogo mostra tamanho do cache e prepara antecipadamente as midias do treino atual.
- Perfil verifica integridade das colecoes, idade do backup e quantidade de registros.
- Relatorio pessoal compara musculacao e corrida e pode ser copiado localmente.

## v11.8.0 e v11.9.0

- Texto ampliado e movimento reduzido ficam disponiveis no Perfil.
- Catalogo usa carregamento progressivo de resultados para abrir com menos trabalho na interface.
- `Mo2ProgressEngine` adiciona logica testavel para tendencia, consistencia, integridade e equilibrio muscular.
- Suite JUnit passa a validar o motor de evolucao no build Android.

## v12.0.0

- Consolida Home, Treino, Corrida, Historico, Estatisticas, Coach, Catalogo e Perfil na experiencia V12.
- Mantem dados, plano em andamento, backup e funcionamento pessoal local-first.
- Android usa versionCode 1200 e versionName 12.0.0.

## v12.0.1

- Remove o header global de Inicio, Corrida e Mais sem alterar os demais fluxos.
- Dashboard Semanal mostra volume acumulado, meta de volume e progresso semanal.
- Indicadores ficam distribuidos em duas linhas para evitar textos comprimidos.
- Android usa versionCode 1201 e versionName 12.0.1.

## v12.1.0

- Modal de alternativas passa a ter rolagem funcional, filtros 2x2 e botoes estaveis.
- Alerta de descanso usa voz e foco de audio temporario para priorizar a notificacao sobre musica externa.
- Exercicios podem ser reordenados apos um segundo e o Ajuste Inteligente fica abaixo do Exercicio Atual.
- Carga zero fica vazia na edicao e pesos disponiveis podem ser personalizados por exercicio.
- Recomendacoes respeitam pesos inteiros ou decimais configurados localmente.
- Exercicios unidos por `ou` sao separados com migracao compativel dos planos e checklists existentes.
- Android usa versionCode 1210 e versionName 12.1.0.

## v12.2.0

- Home remove o header antigo e destaca `Essa Semana` com Be Vietnam Pro Regular.
- Dashboard semanal adota dois aneis de progresso para musculacao e corrida.
- Metricas de series, volume, distancia e tempo ativo ganham leitura visual compacta.
- Android usa versionCode 1220 e versionName 12.2.0.

## v12.3.0

- Home recebe carrossel quadrado com os sete treinos da semana e fotos locais.
- Carrossel abre o fluxo correspondente, inicia no dia atual e permite gesto lateral, seta e indicadores.
- Dashboard recebe titulo interno e preserva os indicadores semanais abaixo do carrossel.
- Estado do slide e preferencias de movimento reduzido sao respeitados localmente.
- Android usa versionCode 1230 e versionName 12.3.0.

## v12.3.1

- Remove os cards antigos `MO2 LOG V12` e `HOJE` da Home.
- Agenda semanal recebe seletor de dias, datas reais, progresso e detalhes animados.
- Musculacao e corrida possuem indicadores proprios e dias hibridos exibem estado parcial.
- Acoes da agenda abrem diretamente o plano de musculacao, corrida ou coach correspondente.
- Android usa versionCode 1231 e versionName 12.3.1.

## v12.4.0

- Home abre o carrossel no dia atual e alterna atividades hibridas no mesmo quadro a cada cinco segundos.
- Borda verde identifica a atividade concluida exibida no carrossel.
- Editor local permite criar, remover, editar e trocar os dias dos treinos de musculacao.
- Plano de corrida permite editar sessoes, semana, dia, ordem e conteudo de cada etapa.
- Catalogo permite personalizar titulo, descricao e links HTTPS de GIF ou frames por exercicio.
- Voz da corrida usa foco de audio transitivo para reduzir temporariamente outras midias.
- Android usa versionCode 1240 e versionName 12.4.0.

## v12.4.1

- Home mostra uma saudacao pessoal baseada no horario local, com emoji de manha, tarde ou noite.
- A tela inicial passa a concentrar somente carrossel semanal, Dashboard e Agenda da semana.
- Blocos redundantes deixam de ser renderizados sem apagar historico, configuracoes ou recursos das outras abas.
- Carrossel fica mais compacto; Dashboard e Agenda ganham grid, hierarquia e acoes refinadas.
- Navegacao inferior usa indicador verde leve e respeita os insets do sistema.
- Android usa versionCode 1241 e versionName 12.4.1.

## v12.4.2

- O carrossel da Home passa a ser montado diretamente dos planos atuais de musculacao e corrida.
- Dias vazios nao exibem descanso ou mobilidade inventados; a selecao inicial usa o proximo treino real ou o ultimo da semana.
- Cada plano de musculacao possui um card da Home obrigatorio, editavel por um seletor visual e salvo no backup local.
- Planos antigos recebem uma atribuicao estavel durante a migracao; novos planos ja nascem com um card.
- Treinos de corrida usam automaticamente a identidade visual de corrida.
- Android usa versionCode 1242 e versionName 12.4.2.

## v12.4.3

- A silhueta de corrida do Dashboard passa a ser o unico icone de corredor do aplicativo.
- Navegacao inferior e cards de corrida da Agenda deixam de usar desenhos manuais alternativos.
- O mesmo componente aplica escala e cor adequadas nos estados ativo, inativo, corrida isolada e treino hibrido.
- Android usa versionCode 1243 e versionName 12.4.3.

## v12.4.4

- O ranking de substituicoes exige o mesmo grupo muscular e equivalencia automatica por movimento, regiao ou alternativa explicita.
- Exercicios ja presentes no planejamento do dia sao excluidos antes do ranking, com preenchimento pelas proximas opcoes validas.
- O catalogo permite definir ate 12 alternativas manuais e restaurar o ranking automatico.
- `Agachamento guiado` e migrado para `Agachamento no Smith` sem alterar registros historicos.
- O GIF do Agachamento no Smith fica em `assets/exercise_media` e e reproduzido localmente pelo mesmo componente de midia.
- Android usa versionCode 1244 e versionName 12.4.4.

## v12.4.5

- A biblioteca de exercicios usa cabecalho, busca, filtros e acoes compactas proprias.
- O GIF animado pode ser pausado e retomado; a origem tecnica permanece oculta quando a midia carrega corretamente.
- Adicionar ao treino abre a escolha do plano e impede duplicatas no mesmo treino.
- Registrar serie abre um formulario com repeticoes, carga, RIR e RPE.
- Alternativas, favorito preferido, edicao manual, ocultacao e cache continuam disponiveis na nova hierarquia.
- Android usa versionCode 1245 e versionName 12.4.5.

## v12.4.6

- A preparacao das trocas de exercicio roda em uma fila de fundo com indicador de carregamento cancelavel.
- Cada solicitacao resolve o exercicio atual, as duplicatas do dia e o ranking apenas uma vez.
- A mudanca de motivo no pop-up filtra as oito opcoes ja preparadas e responde sem nova consulta ao catalogo.
- O cache de vinculos do treino reduz o custo dos renders seguintes e e limpo quando o catalogo muda.
- A aplicacao da alternativa mantem a rolagem atual da aba Treino.
- Android usa versionCode 1246 e versionName 12.4.6.

## v12.4.7

- Plano, sessao, exercicio atual e fila passam a formar uma hierarquia compacta sem progresso duplicado.
- O componente de midia usa a proporcao intrinseca do GIF ou dos frames e nao fixa a altura do card.
- Series deixam de repetir o estado pendente e continuam editaveis, desmarcaveis e removiveis por gesto.
- Cronometro de descanso, orientacao tecnica expansivel e ajuste inteligente ficam no contexto do exercicio atual.
- Troca de exercicio integra motivo, equipamento, alternativa preferida e selecao em um painel inferior.
- Pesos disponiveis usam uma grade selecionavel, campo personalizado e botao Salvar persistente.
- Android usa versionCode 1247 e versionName 12.4.7.

## v12.4.8

- Adiciona o preset pessoal `5k-2026-08-16-v1`, com inicio em 27/07 e prova em 16/08.
- O ciclo possui 13 corridas datadas, IDs exclusivos, pace derivado da velocidade e prova de 5,00 km.
- Musculacao usa Treino A na terca, Treino B de pernas na quarta e Treino C na sexta.
- Deload da semana da prova e check-in vermelho geram variacoes temporarias sem sobrescrever o plano-base.
- Home e Corrida usam a data real para semana, proxima sessao, contagem ate a prova e encerramento do ciclo.
- Aplicar o preset exige confirmacao quando ha plano personalizado e nao remove registros pessoais.
- A importacao aceita backups v1, v2 e legados, tolera registros incompletos e permite desfazer com restauracao integral.
- Android usa versionCode 1248 e versionName 12.4.8.

## v12.5.0

- Exercicios, Plano e Treino compartilham a mesma identidade de exercicio por ID do catalogo.
- Edicoes de titulo, descricao e GIF feitas na biblioteca passam a ser refletidas no plano e na sessao.
- O editor do plano escolhe e troca exercicios diretamente no catalogo, com busca e bloqueio de duplicatas.
- Series, repeticoes, descanso e notas continuam especificos de cada plano.
- Planos legados sao vinculados automaticamente; itens desconhecidos permanecem preservados para selecao manual.
- Android usa versionCode 1250 e versionName 12.5.0.

## v12.5.1

- A troca de exercicios na aba Treino usa IDs estaveis do Plano em vez de reconstruir duplicatas somente por aliases.
- Variacoes inclinada e reta com halteres passam a ser tratadas como exercicios distintos.
- Planos legados continuam usando a resolucao por nome quando ainda nao possuem ID de catalogo.
- Android usa versionCode 1251 e versionName 12.5.1.

## v12.5.2

- O editor do Plano permite escolher entre todo o catalogo ou apenas as alternativas recomendadas.
- O pop-up recomendado segue as regras automáticas e personalizadas da biblioteca de Exercicios.
- A alternativa preferida aparece primeiro e exercicios duplicados no mesmo treino sao removidos da lista.
- A troca altera somente a identidade do exercicio e mantem sua prescricao atual.
- Android usa versionCode 1252 e versionName 12.5.2.

## v12.5.3

- O card Proxima prova passa a seguir a superficie, borda, espacamentos e acento verde da Home.
- Data e icone mantem o azul da corrida como detalhe de categoria.
- Contagem, meta e pace deixam de ficar em cards internos e ganham leitura direta.
- O progresso do ciclo e o proximo treino ficam integrados ao mesmo fluxo visual.
- Android usa versionCode 1253 e versionName 12.5.3.

## v12.5.4

- Mais passa a usar secoes agrupadas com icones nativos, descricoes curtas e linhas de toque inteiras.
- Subtelas removem o header legado e usam uma app bar compacta com navegacao de retorno.
- Perfil e dados organiza resumo, backup, importacao, cache, acessibilidade, voz e integridade local.
- Folhas inferiores substituem paineis extensos para operacoes de dados e preferencias.
- Exclusao do historico exige confirmacao destrutiva e mantem planejamento e personalizacoes.
- Android usa versionCode 1254 e versionName 12.5.4.

## v12.5.5

- Editor de Plano usa modos separados para visao geral, musculacao e corrida.
- O resumo semanal combina os dois tipos de atividade e preserva o preset pessoal.
- Treinos, exercicios, sessoes e etapas ganharam listas compactas, reordenacao e folhas inferiores de edicao.
- Trocas recomendadas agora sao confirmadas antes de modificar o plano.
- Todas as alteracoes continuam usando os mesmos dados consumidos por Treino e Home.
- Android usa versionCode 1255 e versionName 12.5.5.

## v12.5.6

- Metas passa a concentrar data da prova, distancia objetivo e tempo alvo.
- Home e Corrida usam a mesma fonte de preferencias para contagem regressiva, distancia e pace.
- A troca da data desloca o ciclo de corrida e preserva historico, registros e sessoes concluidas.
- Metas de treino permanecem acessiveis como apoio de musculacao e volume semanal.
- Android usa versionCode 1256 e versionName 12.5.6.

## v12.5.7

- Importar backup usa o seletor nativo de arquivos e recebe um JSON do armazenamento do aparelho.
- Arquivos acima de 8 MB, vazios ou com schema invalido sao rejeitados antes da confirmacao.
- A copia de seguranca previa e a opcao de desfazer permanecem preservadas.
- Android usa versionCode 1257 e versionName 12.5.7.

## v12.5.8

- O plano de corrida aceita ciclos de ate 52 semanas (antes, 12).
- Sessoes das semanas 13 em diante gravadas como semana 12 recuperam a semana correta pela data, sem reimportar o plano.
- Android usa versionCode 1258 e versionName 12.5.8.

## v12.5.9

- Textos, projecao, pace, tendencia e confianca da corrida seguem a distancia da prova configurada, e nao mais 5 km fixos.
- O cartao da proxima prova na Home, o descanso da vespera e o encerramento do ciclo valem para qualquer plano com prova.
- As metas e os registros salvos nao mudam.
- Android usa versionCode 1259 e versionName 12.5.9.

## v12.5.10

- A musculacao que cair na vespera da prova configurada vira descanso total na semana, na missao do dia e na meta semanal.
- O plano salvo nao muda; se a data da prova mudar, o descanso acompanha.
- Android usa versionCode 1260 e versionName 12.5.10.

## v13.10.0

- Testes de 5 km entram no ciclo, no lugar de um treino forte; no plano de fora do app, em Metas > Teste de 5 km.
- Depois de um teste ou prova, o app oferece refazer os ritmos dos treinos que ainda vem. Distancias, datas e metas nao mudam.
- Depois de duas semanas ou mais com menos da metade do plano, oferece refazer o ciclo ate a mesma prova, com comparacao.
- A quilometragem volta aos poucos depois de uma prova de preparo.
- Android usa versionCode 13100 (o anterior era 1390) e versionName 13.10.0 no celular; o relogio segue na 13.3.3.

## v13.9.0

- Um ciclo pode ter varias provas: cada principal ganha preparacao, reducao e recuperacao proprias, partindo do que a anterior deixou.
- Prova de preparo entra no lugar do treino forte da semana. Tambem vale para o ciclo em andamento, em Metas > Provas de preparo, com comparacao antes de salvar.
- Mudar a data da prova de um ciclo criado no app refaz so os treinos futuros, com comparacao. Planos de fora do app continuam sendo reposicionados.
- Corrige a falha ao montar um ciclo curto logo depois de uma maratona.
- Android usa versionCode 1390 e versionName 13.9.0 no celular; o relogio segue na 13.3.3.

## v13.8.1

- Um treino de costas com "deltoide posterior" no foco deixa de ser tratado como treino de pernas; antes ele tomava o dia sem corrida e empurrava pernas para o sabado.
- O dia seguinte a prova e livre de musculacao, e pernas so voltam dois dias depois dela.
- Corrida progressiva conta como treino forte ao montar a semana.
- Android usa versionCode 1381 e versionName 13.8.1 no celular; o relogio segue na 13.3.3.

## v13.8.0

- O app cria ciclos de corrida para uma prova de 5 a 42,2 km: data, distancia, tempo alvo, dias de corrida e ponto de partida. As regras estao em `docs/product/ciclos-de-corrida.md` e rodam no aparelho.
- Antes de salvar ha uma previa com a semana modelo e todas as semanas. Prazo curto vira aviso, com outra distancia ou data que cabe.
- Com uma prova pela frente, o ciclo novo fica guardado e comeca na segunda-feira depois dela. O plano que sai fica em Metas > Ciclos anteriores.
- A musculacao pode seguir a corrida: pernas nunca no dia de uma corrida e, no mesmo dia, musculacao antes. Mudar uma corrida de data mostra e ajusta a musculacao da semana.
- O ciclo em andamento recebe a oferta da semana nova, com previa e Desfazer. So os dias mudam.
- A previsao aceita corridas de ate 45 km e e mais conservadora acima da meia maratona. O tempo alvo vai ate 8 horas.
- Android usa versionCode 1380 e versionName 13.8.0 no celular; o relogio segue na 13.3.3.

## v13.7.3

- No Treino, a carga e as repeticoes da ultima vez aparecem embaixo dos valores de hoje, em cada serie, no lugar da linha "Ultima".
- Na volta de uma pausa, o aviso e uma faixa curta: "Volta leve apos 5 semanas".
- Todo exercicio do plano tem pelo menos 3 series, tambem nos treinos ja salvos e na volta de uma pausa. Semana leve, semana da prova e check-in continuam reduzindo.
- O historico nao muda.
- Android usa versionCode 1373 e versionName 13.7.3 no celular; o relogio segue na 13.3.3.

## v13.7.2

- O Historico abre mais rapido: os registros sao lidos uma vez, e nao a cada painel, e a conferencia das datas ficou leve.
- Salvar no Drive ocupa menos a tela: o arquivo so e montado quando ha algo para enviar.
- A lista de Exercicios filtra mais rapido.
- Nenhum dado nem regra muda.
- Android usa versionCode 1372 e versionName 13.7.2 no celular; o relogio segue na 13.3.3.

## v13.7.1

- Trocar de tela deixa de travar: as corridas, as series e os treinos salvos sao lidos uma vez por mudanca, e nao dezenas de vezes por tela.
- As fotos do Inicio abrem fora da tela e ficam prontas; antes todas eram abertas de novo a cada visita.
- O envio ao relogio espera o fim da transicao.
- Nenhum dado nem regra muda.
- Android usa versionCode 1371 e versionName 13.7.1 no celular; o relogio segue na 13.3.3.

## v13.7.0

- Treino abre com as series a vista: a pergunta do dia virou uma linha ("Hoje estou"), a imagem ficou mais baixa e o progresso e as semanas leves desceram.
- Com o descanso correndo, o tempo e os botoes ficam presos acima do menu em qualquer ponto da pagina.
- Exercicios abre pela lista, com imagens e busca enquanto a pessoa digita. O detalhe tem a propria tela, com uma lista so de alternativas.
- A previsao da prova saiu dos Ajustes da corrida e ganhou a propria tela.
- O botao voltar do celular fecha tambem o detalhe do exercicio antes de sair da aba.
- Cada treino aparece com o mesmo nome em todas as telas. Os registros antigos continuam gravados como estavam.
- Android usa versionCode 1370 e versionName 13.7.0 no celular; o relogio segue na 13.3.3.

## v13.6.0

- Trocar exercicio, Pesos disponiveis, Opcoes de dados, Acessibilidade, Avisos de voz e os filtros de exercicios usam o mesmo painel das outras telas. Pesos disponiveis mostra o que esta marcado.
- Toda confirmacao tem o mesmo formato: apagar fica em vermelho cheio e cancelar so com contorno, em qualquer cor de destaque.
- Avisos do proprio app no lugar dos toasts; os que so repetiam o que a tela ja mostra sairam. Excluir treino, exercicio, sessao, etapa, serie ou corrida oferece Desfazer.
- A marca da barra inferior usa a cor cheia, os menus se destacam do fundo e as acoes de corrida usam a cor da corrida tambem no destaque verde.
- O fundo das animacoes fica mais suave no tema escuro, e os textos deixam de usar termos tecnicos.
- Cerca de 1.250 linhas de telas que nada mais abria foram removidas.
- Android usa versionCode 1360 e versionName 13.6.0 no celular; o relogio segue na 13.3.3.

## v13.5.0

- A tela fica onde estava depois de cada toque, em todas as abas. Voltar de uma tela interna tambem recupera a posicao, e o registro do Historico abre no lugar.
- Trocar de aba desliza a pagina no sentido da barra, e a marca corre ate a nova aba. Telas internas entram pela direita e voltam pela esquerda. Tocar na aba atual volta ao comeco dela.
- Concluir uma serie anima a linha e o visto, com vibracao leve. O fim do descanso e o fim do treino vibram, mesmo com a tela apagada (nova permissao VIBRATE, sem pedido ao usuario).
- O botao voltar do celular fecha a tela interna da Corrida antes de sair da aba.
- Botoes mudam de forma ao toque e os paineis fecham descendo. Com movimento reduzido, nada disso se move.
- Android usa versionCode 1350 e versionName 13.5.0 no celular; o relogio segue na 13.3.3.

## v13.4.8

- O app sugere semanas leves de musculacao nas semanas em que a corrida ja diminui mais de 10%. Quando duas ficam a mais de 4 semanas uma da outra, sugere tambem uma no meio.
- A sugestao aparece em Treino e em Metas. "Marcar semanas" confirma todas de uma vez, e "Agora nao" esconde a sugestao.
- Nada e marcado sem o toque. Em Metas > Semanas leves da para mudar a escolha.
- Android usa versionCode 1348 e versionName 13.4.8 no celular; o relogio segue na 13.3.3.

## v13.4.7

- Depois de um teste ou prova com esforco 9 ou 10, a aba Corrida oferece terminar alguns longoes em ritmo de prova. Nada muda sem o toque em "Incluir nos longoes".
- O trecho comeca com 2 km e cresce 1 km por longao, ate 5 km. A distancia total nao muda. Longoes de descanso e as duas ultimas semanas ficam leves.
- O ritmo e o da meta. Se o teste mostrar menos que isso, vale o ritmo do teste.
- A escolha pode ser desfeita em Ajustes da corrida. O plano salvo nao muda.
- Quem segue uma corrida encurtada pela volta ou pelo check-in nao recebe mais sugestao de aliviar o plano por isso, e ela continua com a distancia feita depois de concluida.
- Treinos com repeticoes nao encurtam na volta, porque cada repeticao tem tempo certo.
- Android usa versionCode 1347 e versionName 13.4.7 no celular; o relogio segue na 13.3.3.

## v13.4.6

- Depois de 3 semanas sem um exercicio, ele volta com carga cerca de 10% menor e uma serie a menos. Depois de 6 semanas, cerca de 20% menor. As repeticoes recomecam no minimo da faixa.
- Quando faltaram corridas, as desta semana ficam no maximo 10% acima da maior corrida dos ultimos 30 dias, e nunca abaixo de metade do plano. O ritmo nao muda.
- A corrida encurtada explica o motivo na descricao. O plano salvo e a prova nao mudam, e as proximas semanas voltam conforme a pessoa corre.
- Android usa versionCode 1346 e versionName 13.4.6 no celular; o relogio segue na 13.3.3.

## v13.4.5

- Quando o proximo peso e mais de 10% maior, o app pede ate 3 repeticoes alem da faixa antes de subir. Depois sobe so a primeira serie, e mais uma a cada treino que for bem.
- Se a primeira serie pesada ficar abaixo da faixa, todas voltam ao peso anterior.
- O app nao sugere mais uma serie extra quando sobram repeticoes. A folga vira repeticao ou carga.
- No meio do exercicio, a sugestao continua baseada no treino anterior.
- Trocar o treino reduzido pelo completo recalcula as repeticoes das series abertas. O que foi digitado fica.
- Android usa versionCode 1345 e versionName 13.4.5 no celular; o relogio segue na 13.3.3.

## v13.4.4

- As repeticoes de cada serie ja vem preenchidas pela ultima vez, e nao mais pelo minimo da faixa. Com pelo menos duas de sobra, o app pede uma a mais, ate o topo da faixa.
- Com carga maior, a meta recomeca no minimo da faixa. Em dia de treino reduzido, tambem.
- A tela do exercicio mostra a ultima vez e a meta de hoje, uma embaixo da outra.
- Aplicar a carga sugerida tambem ajusta as repeticoes das series abertas.
- Android usa versionCode 1344 e versionName 13.4.4 no celular; o relogio segue na 13.3.3.

## v13.4.3

- A previsao da prova usa so testes, provas e treinos fortes completos das ultimas 8 semanas. Corrida leve deixa de contar como esforco maximo.
- O resultado vira uma faixa, com a corrida que serviu de base e a data dela. Sem treino forte recente, o app diz que ainda nao ha previsao.
- Registros com etapas puladas, marcados a mao ou com numeros impossiveis ficam fora da previsao e continuam no historico.
- Ajustes da corrida e o Coach mostram o tempo de um teste de 5 km que equivale a meta da prova.
- O selo do treino diz Qualidade em blocos, subidas e aceleracoes, que apareciam como Leve.
- Android usa versionCode 1343 e versionName 13.4.3 no celular; o relogio segue na 13.3.3.

## v13.4.2

- Treinos escritos como um bloco so, como "4 x 5 min; recuperacao 2 min leve", viram etapas separadas: cada tiro, bloco, subida ou aceleracao e cada recuperacao. A voz e o relogio avisam cada troca.
- A duracao de cada repeticao e a da pausa vem do texto do plano. Sem pausa escrita, o app usa um trote curto. As pausas somam distancia, entao o total do treino sobe um pouco.
- O plano salvo so muda se a pessoa editar uma corrida. A prova nao e separada.
- O painel de etapas agrupa as repeticoes tambem quando o nome tem acento e mostra a orientacao de cada uma.
- Android usa versionCode 1342 e versionName 13.4.2 no celular; o relogio segue na 13.3.3.

## v13.4.1

- A sugestao de ritmo da corrida sai uma vez por semana, pela ultima semana completa. Cada corrida e comparada com o proprio treino planejado, entao um longao lento nao conta mais como piora.
- O ritmo so sobe 0,1 km/h depois de uma semana cumprida no ritmo e com folga, com o esforco anotado, e no maximo a cada duas semanas. Nas duas semanas antes da prova nao sobe.
- O plano so alivia com duas ou mais corridas bem mais pesadas, lentas ou curtas que o planejado. Faltar nao muda o ritmo, e o check-in alivia so o dia.
- Aplicar vale uma vez por semana. O ajuste do ciclo nao muda mais a distancia nem o ritmo da prova.
- Android usa versionCode 1341 e versionName 13.4.1 no celular; o relogio segue na 13.3.3.

## v13.4.0

- Perfil e dados > Aparencia ganhou Cor de destaque, com 20 cores nos temas claro e escuro: Verde (padrao), as demais do espectro e Grafite.
- Fundos, botoes, barras, menus e avisos do Android acompanham a cor. Avisos e erros nao mudam. Com Ciano, Celeste ou Azul, a corrida passa para o verde para nao se confundir com a musculacao.
- Escolher uma cor desliga as cores do papel de parede. A escolha acompanha a conta Google.
- Quem nao mexer continua no verde.
- Android usa versionCode 1340 e versionName 13.4.0 no celular; o relogio segue na 13.3.3.

## v13.3.4

- O app fica sempre na vertical, em todas as telas. Girar o celular nao refaz mais a tela nem fecha paineis abertos.
- Barras e aneis de progresso enchem aos poucos ao aparecer, e a onda corre ao longo do traco. Registrar uma serie leva a barra do ponto anterior ao novo, sem recomecar.
- Na corrida guiada o anel avanca de forma continua; com a corrida pausada a onda se achata e para.
- A animacao para com a tela apagada ou a barra fora da area visivel. "Movimento reduzido" e a opcao do Android de remover animacoes deixam as barras paradas.
- Marcar uma serie nao faz mais a pagina piscar no topo.
- Android usa versionCode 1334 e versionName 13.3.4 no celular; o relogio segue na 13.3.3.

## v13.3.3

- Corrida no relogio: prepara, conta cinco segundos, mostra o tempo da etapa, a velocidade e o ritmo, avisa a troca de etapa com vibracao, ajusta a velocidade, pausa, passa de etapa e encerra.
- O celular conduz e salva a corrida. Entre um envio e outro o relogio conta pelos horarios recebidos, entao segue certo com o celular longe.
- Com o app do celular fechado, o Android pode recusar o servico do treino; ele liga por um alarme exato cinco segundos depois.
- Em "Hoje", a distancia da corrida saiu do nome, que aparecia cortado. O fim do descanso vibra mesmo se o celular avisar primeiro.
- O relogio desconta a diferenca de hora entre os dois aparelhos e pergunta de tempos em tempos se o celular segue por perto. O botao voltar leva a "Hoje", e nomes compridos usam duas linhas.
- Uma corrida iniciada no relogio aparece na tela aberta do celular, e "Iniciar treino" nao recomeca uma corrida em andamento.
- Android usa versionCode 1333 e versionName 13.3.3, no celular e no relogio.

## v13.3.2

- Novo app para o Galaxy Watch, em `mobile/android/wear`: abre o treino do dia, ajusta carga e repeticoes, marca series, conta o descanso com vibracao, pergunta quantas ainda dava e conclui o treino.
- O relogio e so um controle. O celular registra pelas mesmas regras, e a tela do relogio muda quando ele confirma. Um toque repetido nao cria outra serie.
- Com o celular longe, os botoes param; o descanso ja iniciado continua e vibra no fim.
- A corrida no relogio fica para a proxima versao.
- Android usa versionCode 1332 e versionName 13.3.2, no celular e no relogio.

## v13.3.1

- O treino em andamento saiu da tela principal: series, descanso, corrida guiada e voz seguem com a tela apagada ou o app fechado em recentes. E a base do app para o Galaxy Watch 4.
- A musculacao passa a ter a notificacao fixa que a corrida ja tinha, com o descanso ou a proxima serie. Ela sai ao concluir o treino ou apos 30 minutos sem marcar nada.
- Se o Android encerrar o app no meio de uma corrida, ela volta pausada no ponto em que parou, sem contar o tempo fechado.
- Android usa versionCode 1331 e versionName 13.3.1.

## v13.3.0

- Corrida > Importar corridas le o Conexao Saude do Android 14 ou mais novo: distancia, tempo e horario das corridas do Strava, Samsung Health, Google Health e outros. Le os 30 dias anteriores a conexao.
- A busca acontece ao abrir o app e pelo botao Buscar corridas. A corrida e ligada ao treino planejado do mesmo dia quando tem pelo menos metade da distancia; em Historico > Trocar treino ligado da para corrigir.
- A mesma corrida gravada por dois apps, ou ja feita pelo guia da esteira, conta uma vez. O Strava tem preferencia. Um treino so marcado como feito recebe os numeros reais, e uma corrida excluida nao volta.
- A corrida guiada mantem tempo e voz com a tela bloqueada, com uma notificacao enquanto dura.
- Corrida > Plano da prova traz aquecimento, ritmo por quilometro e tempo acumulado para a meta.
- Na virada do ano, treinos e corridas da mesma semana continuam contando juntos.
- Android usa versionCode 1330 e versionName 13.3.0.

## v13.2.0

- Na semana da prova, qualquer plano cai para 2 series por exercicio, com carga cerca de 10% menor. A semana sao os 6 dias anteriores e o dia da prova, pela data em Metas.
- Metas > Semanas leves marca as semanas em que a musculacao diminui. A lista mostra os quilometros de corrida e avisa quando a corrida da semana ja e mais leve. Se a data da prova mudar, as marcas acompanham.
- O check-in volta a aparecer em Treino e Corrida e ajusta o treino do dia: Cansado tira uma serie e deixa a corrida 5% mais lenta; Esgotado deixa 2 series com carga 20% menor e a corrida 40% menor e 10% mais lenta. A prova nunca muda.
- O app mostra o que mudou e permite fazer o treino completo com um toque. O plano salvo nao muda.
- Series feitas em dia reduzido nao contam para a sugestao de carga dos treinos normais.
- As regras de musculacao presas ao plano de 5 km de agosto de 2026 foram trocadas por esta.
- Android usa versionCode 1320 e versionName 13.2.0.

## v13.1.0

- Ao concluir a ultima serie de um exercicio, o app pergunta quantas repeticoes ainda dava, com um toque. Fechar sem responder nao grava esforco.
- A sugestao de carga usa essa resposta: sobe quando as repeticoes foram cumpridas com 2 de folga, mantem dentro da faixa e reduz quando faltaram repeticoes ou nao sobrou nenhuma.
- O RPE 8 que as versoes antigas gravavam sozinhas deixa de contar na sugestao e no RPE medio. Os registros salvos nao mudam.
- Com pesos cadastrados, a sugestao usa o proximo peso existente.
- Com o celular deitado, a barra do sistema nao cobre mais a lateral do app.
- O GitHub compila e testa o Android a cada envio.
- Girar o celular durante a sincronizacao com o Drive nao fecha mais o app.
- Carga e repeticoes digitadas em series abertas nao somem ao concluir outra serie.
- Android usa versionCode 1310 e versionName 13.1.0.

## v13.0.0

- Login com o Google obrigatorio e dados salvos no Drive de cada pessoa.
- Quem entra pela primeira vez escolhe como montar o plano; o app nao comeca mais com o nome e o plano do Gabriel.
- Conta, situacao do salvamento e saida em Perfil e dados. Android usa versionCode 1300 e versionName 13.0.0.

## v12.9.4

- As 8 animacoes aproximadas foram trocadas por versoes proprias, com o exercicio e o aparelho corretos, no mesmo visual das demais.
- Afeta: aducao com elastico, hand gripper, agachamento no TRX, panturrilha no leg press com joelhos flexionados, agachamento com calcanhar elevado, leg press horizontal, tibial na maquina e encolhimento com pegada aberta.
- A exclamacao some desses exercicios. Android usa versionCode 1294 e versionName 12.9.4.

## v12.9.3

- Com o Sport X20 conectado, um pop-up na parte inferior mostra a bateria do lado esquerdo, do direito e do estojo, em degraus de 20%. Sem o fone, ele nao aparece.
- Nas abas fica acima do menu, com o conteudo esmaecendo atras e espaco extra no fim da pagina. Na corrida ativa fica acima dos botoes; com letra grande ou tela estreita, abaixo deles.
- Le ao conectar e a cada 5 minutos com o app aberto; tocar no pop-up atualiza na hora. Se a leitura falhar, tenta de novo em 30 segundos e, apos tres falhas, o pop-up some.
- Fica amarelo quando algum lado chega a 20% ou menos e sai da tela enquanto o teclado esta aberto.
- O unico comando enviado ao fone continua sendo o pedido de leitura do estado. As leituras ficam so na memoria.
- Android usa versionCode 1293 e versionName 12.9.3.

## v12.9.2

- Icone do app trocado: M² dentro de uma pista de corrida que abre na curva para o 2, em verde e azul sobre fundo escuro. O anterior lembrava o logo de outra marca.
- Vale para o icone colorido e para a versao de uma cor dos icones tematicos do Android.
- Android usa versionCode 1292 e versionName 12.9.2.

## v12.9.1

- O diagnostico Soundcore le a bateria do Sport X20 pelo canal proprio do fone: lado esquerdo, direito e estojo, em degraus de 20%.
- O unico comando enviado ao fone e o pedido de leitura do estado; nenhuma configuracao e alterada.
- O relatorio copiado oculta o numero de serie do fone. A leitura ainda nao foi confirmada no aparelho real.
- Android usa versionCode 1291 e versionName 12.9.1.

## v12.9.0

- 47 telas e paineis reformulados no estilo Material You, com menos texto, a partir da revisao feita letra por letra.
- Formularios agora abrem em um painel de baixo padrao, com calendario proprio, botoes de mais e menos e ritmo calculado na hora.
- Corrida, Plano, Metas, Historico, Evolucao, Coach e Exercicios ganharam cartoes de destaque, numeros em blocos e graficos menores.
- Registros, regras de treino e formato do backup nao mudam.
- Android usa versionCode 1290 e versionName 12.9.0.

## v12.8.0

- Icone novo do app: raias de uma pista de corrida formam a letra m, com recorte adaptavel e versao de uma cor para os icones tematicos do Android.
- Icones das telas trocados por um conjunto cheio em dois tons (Solar Icons, CC BY 4.0), que segue as cores dos temas claro e escuro. A corrida usa um tenis com linhas de velocidade, desenho proprio.
- Setas, mais, x e confirmacao seguem em traco simples.
- Perfil e dados > Midias e historico > Creditos inclui a fonte dos icones.
- Android usa versionCode 1280 e versionName 12.8.0.

## v12.7.3

- Auditoria do catalogo: 33 exercicios repetidos foram unidos (324 para 291), com nomes, musculos, equipamentos, niveis e instrucoes corrigidos.
- As trocas so sugerem exercicios que trabalham o mesmo musculo, sem limite de quantidade, comecando pelos mais parecidos.
- Plano, historico, recordes, cargas e favoritos de exercicios unidos ou renomeados seguem no exercicio que ficou.
- Android usa versionCode 1273 e versionName 12.7.3.

## v12.7.2

- O Agachamento no Smith agora usa uma animacao no mesmo visual dos outros exercicios.
- As 9 animacoes aproximadas mostram uma exclamacao no canto inferior direito; tocar nela, na animacao grande, explica a diferenca.
- Android usa versionCode 1272 e versionName 12.7.2.

## v12.7.1

- Ao trocar ou escolher um exercicio, cada linha mostra a animacao em miniatura, no painel do Treino e nas listas do Plano.
- Com movimento reduzido ligado, a miniatura fica parada.
- Android usa versionCode 1271 e versionName 12.7.1.

## v12.7.0

- Os 324 exercicios do catalogo agora usam animacoes guardadas no app, sem internet, no estilo boneco 3D com o musculo destacado.
- Cada associacao entre exercicio e animacao foi conferida; fontes, licencas e as aproximacoes estao em `docs/mobile/exercise-animations.md`.
- `Panturrilha sentado` agora encontra a animacao da panturrilha sentada na maquina.
- Perfil e dados > Midias e historico ganhou os creditos das animacoes.
- Android usa versionCode 1270 e versionName 12.7.0.

## v12.6.1

- No Treino, arrastar uma serie para a esquerda agora remove a serie. O fundo fica vermelho e a lixeira aparece a direita; soltar antes da metade do caminho cancela, e o aviso com Desfazer continua.
- O gesto antigo nao funcionava porque os campos de kg, reps e o botao de concluir retinham o toque. O menu no numero da serie continua disponivel.
- Android usa versionCode 1262 e versionName 12.6.1.

## v12.6.0

- Visual novo em todas as telas, inspirado no Material You, com temas claro, escuro e seguir o sistema em Perfil e dados.
- Quem ja usa o app continua no escuro. A escolha fica so no aparelho, fora do backup, e trocar o tema nao interrompe treino, corrida nem descanso.
- Opcao de usar as cores do papel de parede no Android 12 ou mais novo, desligada por padrao.
- Treino mostra as series antes do descanso, permite desfazer a exclusao de uma serie e avisa antes de concluir com exercicios faltando.
- Corrida ativa tem Pausar como acao principal; o Historico ficou com um resumo unico e lista com "Mostrar mais".
- Os atalhos do plano de 5 km sairam da tela de Plano. Regras de treino, calculos, plano salvo e formato do backup nao mudam.
- Android usa versionCode 1261 e versionName 12.6.0.
