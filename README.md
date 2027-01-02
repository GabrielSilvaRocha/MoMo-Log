# Mo² LOG

Mo² LOG é uma aplicação de treino híbrido para musculação e corrida.

## Estado atual

- Android nativo pessoal: v13.10.0.
- Dados no Google Drive de cada pessoa, com copia no celular para uso sem internet; sem PC ou backend.
- Musculacao, corrida guiada, catalogo, historico editavel, estatisticas, metas, coach e backup JSON ativos.
- Redesign do Figma consolidado no Android nativo e mantido na branch `main`.

## Proximas entregas

A ordem, os motivos e os problemas conhecidos estao em [`docs/product/roadmap.md`](docs/product/roadmap.md).

- App do Galaxy Watch: confirmar um treino e uma corrida reais pelo relogio.

## v8.1.2 - Android Offline Auto Login

Esta versao remove o erro failed to fetch no APK offline:

- APK cria sessao offline automaticamente quando abre view=offline-workout.
- Usuario nao precisa tocar em Demo Local nem fazer login online.
- Android versionCode atualizado para 812.

## v8.1.1 - Android WebView White Screen Fix

Esta versao corrige o APK Android que podia abrir em tela branca:

- WebView troca file:// por WebViewAssetLoader em https://appassets.androidplatform.net.
- AndroidX WebKit foi adicionado ao projeto Android.
- Build debug gera APK corrigido em mobile/android/app/build/outputs/apk/debug/app-debug.apk.
- Documento docs/product/android-emulator-validation.md descreve a validacao no emulador antes do celular.

## v8.1.0 - Android Offline Gym Mode

Esta versao prepara o uso na academia fora de casa, com PC desligado:

- Nova tela Academia offline registra series diretamente no armazenamento local do Android.
- Login permite entrar em modo offline quando a API nao esta disponivel.
- Frontend ganhou manifest, service worker e base relativa para PWA/APK WebView.
- Scaffold Android WebView carrega o build local em file:///android_asset/mo2log/index.html.
- Documento docs/product/android-offline-gym-mode.md explica os caminhos PWA, APK e cloud.

## v8.0.1 - Android Local Network Ready

Esta versao permite usar o app no navegador do Android pela mesma rede Wi-Fi do PC:

- Frontend troca automaticamente a API localhost pelo host aberto no navegador do celular.
- Backend em desenvolvimento aceita origens de rede local nas faixas 192.168.x.x, 10.x.x.x e 172.16-31.x.x.
- Documento docs/product/android-local-network.md traz o passo a passo para abrir no smartphone.

## v8.0.0 - Next Workout Ready

Esta versao deixa o Mo2 LOG pronto para abrir no proximo treino:

- Nova rota /api/v1/training-sessions/next-ready encontra a proxima sessao executavel dos proximos 14 dias.
- Tela de execucao mostra o proximo treino recomendado com checklist, aquecimento e botao de carregamento automatico.
- Registro de series, descanso automatico, sugestao de carga e troca de exercicio ficam no mesmo fluxo de uso.
- Documento docs/product/next-workout-ready.md descreve o roteiro pratico para usar no treino.

## v7.2.0 — Android Health Connect App Readiness

Esta versão prepara o app Android nativo:

- Mobile sync agora descreve app Kotlin, Jetpack Compose, WorkManager e permissões Health Connect.
- Nova rota /api/v1/mobile-sync/android-plan expõe módulos, dependências e payload esperado.
- Painel Deploy exibe grupos de permissões e janelas de sincronização mobile.
- Documentação docs/mobile/health-connect-android.md e scaffold mobile/android foram adicionados.

## v7.1.0 — Cloud Demo Readiness

Esta versão prepara a publicação pública do Mo² LOG:

- Rota /api/v1/ops/cloud-demo-readiness com stack recomendada, variáveis, smoke tests e rollback.
- Painel Deploy exibe cloud demo, domínios, serviços e endpoints de validação.
- Docker Compose de produção atualizado para fallback APP_VERSION 7.1.0.
- Documentação docs/deployment/cloud-demo.md e manifestos exemplo para Render e Vercel.

## v7.0.0 — Portfolio Release

Esta versão consolida as entregas planejadas até v7.0.0:

- Dashboard híbrido com score, foco semanal, recuperação e mix força/corrida.
- Rota de readiness para Health Connect / Samsung Health com estratégia de sincronização e mapeamento de dados.
- Painel Deploy ampliado com checklist de portfólio, roteiro de demo e screenshots-alvo.
- Documento docs/product/portfolio-demo.md com pacote de apresentação do projeto.

## v6.8.0 — Mobile Sync Readiness

Esta versão prepara a futura integração mobile:

- Contrato /api/v1/mobile-sync/readiness descreve plataformas, permissões e mapeamento de dados.
- Estratégia import-first prioriza Health Connect e mantém registro manual como fallback.
- Política de conflitos prevê revisão manual para evitar duplicidade de corridas.
- Painel Deploy passa a exibir o roteiro mobile.

## v6.7.0 — Hybrid Dashboard Evolution

Esta versão evolui o dashboard:

- Score híbrido combina consistência, força, corrida e volume semanal.
- Mix semanal separa força, corrida e recuperação planejadas/concluídas.
- Foco da semana orienta a próxima ação com base no estado atual.
- Métricas principais passam a destacar evolução híbrida em vez de apenas volume bruto.

## v6.6.0 — Running Plan Progression Preferences

Esta versão evolui o Running Coach:

- Objetivo de corrida salva treinos por semana, estilo de progressão e dia do treino longo.
- Gerador cria semanas com 2 a 5 sessões, respeitando dias disponíveis sempre que possível.
- Progressões conservadora, equilibrada e agressiva ajustam volume, tiros e ritmo.
- Tela Corridas permite configurar as preferências antes de gerar o plano.

## v6.5.0 — Race Distance Forecasts

Esta versão evolui a inteligência de corrida:

- Previsão de tempo para qualquer distância-alvo informada.
- Compatibilidade mantida com a previsão clássica de 5 km.
- Tela Inteligência permite alternar rapidamente entre 5 km, 10 km e meia maratona.
- Forecast usa pace recente e ajusta a projeção pela distância-alvo.

## v6.4.0 — Strength Load Progression

Esta versão evolui a execução de musculação:

- Sugestão de próxima carga por exercício com base no histórico de séries.
- Regras simples usando carga recente, RIR e RPE para aumentar, manter ou reduzir.
- Tela de execução exibe recomendação de carga junto do exercício planejado.
- API dedicada para consultar progressão de carga sem criar novas tabelas.

## v6.3.0 — Custom Workout Templates

Esta versão evolui o módulo Templates:

- Criação de templates personalizados a partir da biblioteca de exercícios.
- Configuração de séries, repetições, descanso e observações por exercício.
- Arquivamento de templates ativos sem remover histórico ou sessões já criadas.
- Tela Templates passa a centralizar criação, seleção e agendamento.

## v6.2.0 — Running Coach Auto Progression

Esta versão evolui a execução guiada do módulo Corridas:

- Etapas avançam automaticamente quando a distância ou o tempo chega a zero.
- Backend conclui o log da etapa, retorna a próxima etapa e encerra a sessão na etapa final.
- Painel da esteira permite concluir a etapa atual manualmente quando necessário.
- Running Coach passa a registrar a execução como fluxo contínuo, sem depender de cliques entre blocos.

## v6.1.1 — Running Coach Execution Hotfix

Esta versão corrigiu e melhorou a execução guiada do módulo Corridas:

- Timer de 5 segundos antes de iniciar a primeira etapa.
- Execução baseada em distância, com km regressivos quando a etapa possui distância planejada.
- Tempo restante recalculado automaticamente quando a velocidade da esteira muda.
- Botões `+` e `-` continuam ajustando a velocidade em 0,1 km/h.
- Pace exibido a partir da velocidade atual da esteira.
- Etapas de descanso continuam controladas por tempo.
- Teste operacional de versão estabilizado para não quebrar a cada release.

## Rodando localmente

```bash
docker compose down
docker compose up --build
```

Em outro terminal:

```bash
docker compose exec backend alembic upgrade head
docker compose exec backend python -m pytest -q -vv
```

Frontend:

```text
http://localhost:5173
```

Backend:

```text
http://localhost:8000/docs
```

## Login local

Use o botão **Entrar como Demo Local**. Não há senha demo versionada no repositório.

## v8.1.3 - Android APK sem cache legado

- Corrige o menu do shell Android para expor a entrada Academia offline.
- Desativa service worker no host interno do APK e remove caches legados do WebView.
- Regera o APK como versao 8.1.3 para evitar bundle preso em instalacoes antigas.


## v8.1.4 - Android Offline-Only APK

- APK Android fica restrito ao modo Academia offline.
- Menu online e rotas que dependem do backend ficam escondidos no WebView Android.
- Reduz o risco de failed to fetch durante treino fora de casa.


## v8.2.0 - App Android nativo pessoal

- Substitui o APK WebView por uma MainActivity Android nativa em Kotlin.
- Remove dependencia de backend, login, servidor local e conceitos online/offline no app mobile.
- Inclui programa A/B/C/D inicial, registro local de series, historico e exportacao via area de transferencia.
- Adiciona logo nativo ao app Android.


## v8.3.0 - App Android nativo completo

- Replica os principais modulos da versao web no Android nativo pessoal.
- Adiciona abas locais: Inicio, Treino, Corrida, Historico, Stats, Exercicios, Metas, Coach e Perfil.
- Mantem todos os dados no celular com SharedPreferences e exportacao JSON pela area de transferencia.
- Mantem programa A/B/C/D embutido e adiciona corrida de esteira, estatisticas, metas e relatorios locais.


## v8.4.0 - Catalogo nativo de exercicios

- Aba Exercicios ganha catalogo amplo de exercicios de academia.
- Cada exercicio inclui animacao nativa, descricao, alternativas e registro rapido.
- O app Android passa para versionCode 840 / versionName 8.4.0.

## v8.5.0 - Catalogo de exercicios com midia por link

- A aba Exercicios passa a usar o catalogo importado do pacote `catalogo_exercicios_musculacao_links_repo.zip`.
- O APK inclui 324 exercicios com grupo muscular, equipamento, nivel, musculos primarios/secundarios, cuidados tecnicos e alternativas.
- As animacoes de execucao ficam dentro do app e funcionam sem internet.
- Adiciona busca por nome, musculo ou equipamento e filtros por grupo muscular.
- O app Android passa para versionCode 850 / versionName 8.5.0.

## v8.6.0 - Interface Android mais bonita e intuitiva

- Remove do roadmap imediato as entregas de compartilhamento publico e camada social.
- Mantem a paleta verde/escura do Mo2 LOG, mas refina header, navegacao, cards, botoes e campos.
- Inicio passa a destacar resumo do dia, atalhos para Treino, Catalogo e Corrida, e o proximo treino.
- Aba Treino ganha cartao de contexto para orientar o registro durante a academia.
- Aba Exercicios ganha resumo da biblioteca antes da busca e dos filtros.
- O app Android passa para versionCode 860 / versionName 8.6.0.

## v8.7.0 - UX pessoal com favoritos e registro rapido

- Catalogo de exercicios permite adicionar/remover favoritos e filtrar apenas favoritos.
- Inicio mostra atalhos para exercicios favoritos quando houver favoritos salvos.
- Tela de treino lembra a ultima serie do exercicio selecionado.
- Registro rapido permite repetir a ultima serie ou salvar com +2,5 kg.
- Ao salvar uma serie dentro do treino, o app avanca automaticamente para o proximo exercicio.
- O app Android passa para versionCode 870 / versionName 8.7.0.

## v8.8.0 - Catalogo avancado

- Catalogo permite ocultar exercicios/midias problematicas sem apagar o exercicio do app.
- Filtro Ocultos permite revisar e restaurar itens ocultados.
- Alternativas podem ser marcadas como substituto preferido por exercicio.
- Detalhe do exercicio mostra um resumo da midia remota disponivel.
- Favoritos e ocultos convivem de forma segura: ocultar remove o item dos favoritos.
- O app Android passa para versionCode 880 / versionName 8.8.0.

## v8.9.0 - Redesign Android com menu inferior

- Navegacao principal passa a usar menu inferior fixo com Home, Treino, Corrida e Mais.
- Telas secundarias agora ficam organizadas dentro da central Mais: Exercicios, Historico, Stats, Metas, Coach e Perfil.
- Cabecalho de cada tela ganhou contexto curto para orientar o uso durante a academia.
- A paleta verde/escura atual foi mantida, com layout mais direto para uso no smartphone.
- O app Android passa para versionCode 890 / versionName 8.9.0.

## v8.9.1 - Area segura da navegacao Android

- Menu inferior passa a respeitar a barra de navegacao do Android via WindowInsets.
- Botoes Home, Treino, Corrida e Mais ficam acima dos botoes virtuais ou area de gestos do sistema.
- Conteudo superior tambem recebe margem segura para evitar sobreposicao com a status bar.
- O app Android passa para versionCode 891 / versionName 8.9.1.

## v9.0.0 - Treino premium

- Tela Treino ganha painel de sessao com progresso do exercicio atual, series do dia e botoes Anterior/Proximo.
- Registro de serie inicia automaticamente um timer de descanso com base no descanso planejado do exercicio.
- Timer permite iniciar manualmente, somar +30s e parar quando necessario.
- Painel de registro permite editar a ultima serie do exercicio e desfazer a ultima serie salva.
- Catalogo salva frames remotos em cache local para acelerar midias ja abertas.
- Aba Exercicios mostra quantos frames estao em cache e permite limpar o cache de imagens.
- O app Android passa para versionCode 900 / versionName 9.0.0.

## v9.1.0 - Midia de execucao no treino

- Aba Treino passa a mostrar a midia de execucao do exercicio selecionado.
- Exercicios planejados com nomes genericos usam aliases para encontrar a melhor correspondencia no catalogo.
- O painel de midia no Treino reaproveita o cache local de frames criado na v9.0.0.
- Botao Abrir no catalogo leva direto ao detalhe completo do exercicio sugerido.
- O app Android passa para versionCode 910 / versionName 9.1.0.

## v9.2.0 - Plano pessoal hibrido

- App passa a refletir a rotina noturna: musculacao primeiro e corrida depois.
- Segunda fica sem musculacao e dedicada ao treino forte de corrida para 5 km.
- Musculacao fica em 3 dias: terca Treino A, quinta Treino B pernas/core e sabado Treino C costas/biceps.
- Aba Corrida mostra a semana de 5 km com tiros, corrida leve, ritmo e longo leve.
- Home ganha card do plano semanal hibrido com atalhos para Treino e Corrida.
- O app Android passa para versionCode 920 / versionName 9.2.0.

## v9.3.0 - Corrida guiada 5 km

- Aba Corrida passa a abrir com o bloco Essa Semana e os 5 treinos do ciclo atual.
- Cada treino mostra checkbox de conclusao e botao Treino concluido para registrar treino feito sem o app.
- Botao Planejamento completo exibe todos os treinos das 6 semanas ate a meta de 5 km.
- Ao tocar no treino, o card expande com fases, distancias, velocidades e botao Iniciar.
- O treino ativo tem contagem inicial de 5 segundos, cronometro regressivo, km restantes ate a proxima fase e ajuste de velocidade por botoes -/+.
- Coach por voz avisa quando faltam 30 segundos para trocar de fase e informa a proxima distancia/velocidade.
- O app Android passa para versionCode 930 / versionName 9.3.0.

## v9.4.0 - Checklist de series e editor local

- Aba Treino troca o formulario antigo por uma lista de series com carga, repeticoes e checkbox de conclusao.
- O app nao muda de exercicio apos uma unica serie; so avanca quando todas as series planejadas do exercicio forem concluidas.
- Cronometro de descanso fica abaixo do exercicio atual e toca som de notificacao quando termina.
- Botao + adiciona nova serie e o gesto de deslizar da direita para a esquerda remove a serie com destaque vermelho durante o movimento.
- Botao Trocar por recomendado usa o catalogo para substituir o exercicio por alternativa sugerida.
- Ao concluir o treino, aparece popup com os exercicios feitos no dia e botao OK.
- Tela Plano permite editar treinos, exercicios e ajustes basicos da corrida direto no celular.
- O app Android passa para versionCode 940 / versionName 9.4.0.

## v9.5.0 - Historico avancado e troca animada

- Aba Historico ganha filtros por data inicial, data final, tipo e busca por treino/exercicio/observacao.
- Historico mostra metricas filtradas de series, volume, corridas, distancia, maior carga e dias registrados.
- Painel Evolucao por exercicio resume series, volume, melhor carga e variacao de carga por movimento.
- Listas de musculacao e corrida passam a respeitar os filtros aplicados.
- Botao Trocar por recomendado abre popup com alternativas para escolher antes de substituir.
- Popup de troca usa animacao suave de entrada para deixar o movimento menos brusco.
- O app Android passa para versionCode 950 / versionName 9.5.0.

## v9.6.0 - Backup pessoal JSON

- Perfil ganha painel de backup pessoal para copiar todos os dados locais em JSON.
- Backup inclui series, corridas, plano editado, favoritos, ocultos, substitutos, metas e ajustes.
- Importacao pode ser feita por JSON colado ou direto do clipboard.
- Importacao tambem aceita o formato antigo de exportacao basica.

## v9.7.0 - Resumo final completo

- Popup de conclusao de treino mostra series, exercicios feitos, volume total, RPE medio e melhor carga.
- Resumo inclui as corridas registradas no mesmo dia.
- Popup ganha botao Copiar para salvar o resumo no clipboard.
- O app Android passa para versionCode 970 / versionName 9.7.0.

## v9.8.0 - Ajustes inteligentes de carga, volume e ritmo

- Aba Treino ganha painel de ajuste inteligente com proxima carga e volume sugerido.
- Sugestao de carga usa historico recente, faixa de reps e RPE para subir, manter ou reduzir com cautela.
- Botoes Aplicar carga e Ajustar series atualizam apenas as series pendentes do exercicio atual.
- Aba Corrida ganha ajuste de ritmo com microalteracoes de velocidade e distancia conforme progresso.
- Stats passa a exibir Coach Inteligente com proximos ajustes de musculacao e corrida.
- Popup final de treino inclui as recomendacoes para o proximo ajuste.
- O app Android passa para versionCode 980 / versionName 9.8.0.

## v9.9.0 - Polimento de uso real na academia e esteira

- Aba Treino ganha Modo Academia com exercicio atual, proxima serie, descanso e proximo movimento.
- O app mantem a tela ativa enquanto a aba Treino estiver aberta.
- Modo Academia adiciona atalhos Carga e Descanso para reduzir toques durante o treino.
- Aba Corrida ganha Modo Esteira com distancia, duracao, inclinacao sugerida e velocidades por fase.
- Corrida ativa mostra a velocidade que deve estar configurada na esteira em tempo real.
- O app mantem a tela ativa durante corrida iniciada pelo app.
- O app Android passa para versionCode 990 / versionName 9.9.0.

## v10.0.0 - Versao pessoal madura

- Home ganha Cockpit V10 com missao do dia, progresso semanal e prontidao.
- Cockpit mostra series da semana contra meta e corridas concluidas na semana atual.
- Checklist de continuidade acompanha musculacao, corrida, backup diario e meta semanal.
- Botao Backup no Cockpit copia o JSON pessoal e marca o backup do dia como concluido.
- Atalho principal muda conforme o dia: treino, corrida ou coach.
- Linha de prontidao orienta cautela quando o RPE recente esta alto ou quando o dia ja foi completo.
- O app Android passa para versionCode 1000 / versionName 10.0.0.

## v10.1.0 - Check-in diario de prontidao

- Home ganha Check-in Rapido com estados Verde, Amarelo e Vermelho.
- Check-in do dia alimenta a linha de prontidao do Cockpit V10.
- Checklist de continuidade passa a acompanhar se o check-in diario foi feito.
- Coach e Insights passam a considerar a prontidao registrada no dia.
- Verde orienta seguir o plano com progressao controlada; Amarelo reduz ambicao; Vermelho prioriza recuperacao.
- O app Android passa para versionCode 1010 / versionName 10.1.0.

## v10.2.0 - Consolidacao visual Android

- Design system alinhado aos tokens do Figma, incluindo cores de corrida/alerta, raios, tipografia e estados de interacao.
- Cards padrao passam a usar a superficie correta e as barras do sistema seguem a paleta do aplicativo.
- Bottom navigation ganha icones Android nativos para Inicio, Treino, Corrida e Mais, com selecao, ripple e area de toque consistentes.
- Botao Voltar retorna de telas secundarias para Mais e das abas principais para Inicio; durante uma corrida ativa pede confirmacao antes de sair.
- Versao do aplicativo e versao do plano ficam independentes, evitando reposicionar o treino em atualizacoes apenas visuais.
- Documentacao Android e roteiro de validacao foram atualizados para o aplicativo Kotlin nativo atual.
- O app Android passa para versionCode 1020 / versionName 10.2.0.

## v10.3.0 - Historico avancado e recordes

- Historico ganha calendario mensal navegavel com marcadores de musculacao e corrida.
- Toque em um dia aplica o filtro exato; atalhos permitem alternar entre 30 dias, 90 dias e todo o historico.
- Filtros avancados validam datas e impedem intervalos invertidos.
- Painel de recordes calcula maior carga, e1RM estimado, corrida mais longa e melhor ritmo acima de 1 km.
- Ritmos fora da faixa plausivel sao ignorados para que registros de teste ou duracoes incompletas nao virem recordes.
- Grafico Android nativo compara volume de musculacao e distancia corrida nas ultimas oito semanas.
- Recordes usam todo o historico; resumo, grafico e atividades continuam reagindo aos filtros ativos.
- A estrutura dos dados pessoais permanece inalterada e compativel com os backups existentes.
- O app Android passa para versionCode 1030 / versionName 10.3.0.

## v10.4.0 - Corrida adaptativa e previsao de 5 km

- Corrida ganha previsao de 5 km com meta editavel, pace, velocidade, confianca e tendencia.
- A previsao usa corridas reais com ritmo plausivel e recorre ao bloco de ritmo do plano enquanto faltam amostras.
- Coach de ritmo passa a considerar consistencia semanal, RPE, prontidao e tendencia da previsao.
- Corridas marcadas manualmente e registros de teste com ritmo impossivel nao alteram a adaptacao automatica.
- Resumo semanal passa a somar a distancia realmente salva, em vez da distancia total planejada do treino.
- Comandos de voz ganham controle liga/desliga, teste, repeticao da instrucao e aviso opcional aos 10 segundos.
- Voz anuncia inicio, 30 segundos, 10 segundos, troca de etapa, velocidade ajustada, pausa, retomada e conclusao.
- Numeros de distancia e velocidade passam a ser pronunciados em portugues brasileiro.
- Meta e configuracoes de voz usam preferencias aditivas e continuam protegidas pelo backup JSON atual.
- O app Android passa para versionCode 1040 / versionName 10.4.0.

## v10.5.0 - Treino fluido e redesign da musculacao

- Aba Treino adota a hierarquia visual do Figma com cabecalho compacto, resumo da sessao, exercicio atual e lista de exercicios com estados claros.
- Marcar ou desmarcar uma serie cria ou remove o respectivo registro local sem perder carga e repeticoes digitadas.
- Alteracoes de carga e repeticoes feitas depois da conclusao atualizam imediatamente o historico e o volume considerado.
- Concluir uma serie preserva a posicao vertical da tela e concluir um exercicio seleciona o primeiro exercicio ainda pendente.
- Progresso da sessao passa a usar exercicios realmente concluidos, independentemente da ordem escolhida.
- Exercicios concluidos ficam verdes e a lista pode ser reordenada ao segurar um item por tres segundos e arrasta-lo.
- Reordenacao migra os checklists salvos para que series, cargas e repeticoes continuem ligadas ao exercicio correto.
- Timer de descanso usa texto branco, controles de menos/mais 30 segundos e notificacao sonora em dois tons ao finalizar.
- Campos de series recebem cabecalhos fixos, checkbox nativa, estados responsivos e acoes sem quebra de texto.
- O app Android passa para versionCode 1050 / versionName 10.5.0.

## v10.6.0 - Exercicio atual sem redundancia

- Aba Treino passa a concentrar GIF, descricao de execucao, cuidados tecnicos, grupo muscular, equipamento e nivel diretamente no bloco Exercicio Atual.
- O antigo painel Detalhe do Exercicio foi removido do fluxo da tela para evitar repeticao de informacoes e rolagem desnecessaria.
- Atalhos de equipamento indisponivel e abertura no catalogo permanecem acessiveis no proprio contexto do exercicio atual.
- Quando o exercicio ainda nao tem midia vinculada ao catalogo, o app mostra um aviso compacto sem bloquear o registro das series.
- O app Android passa para versionCode 1060 / versionName 10.6.0.

## v10.7.0 - Corrida semanal e etapas editaveis

- Aba Corrida melhora o bloco Essa Semana com checkbox visual por treino, status Rodando/Feito/Pendente e resumo de etapas.
- Tela de corrida ativa passa a mostrar o avanco da etapa atual com percentual, distancia feita e distancia total da etapa.
- Historico de corrida mostra duracao estimada e observacao de cada etapa ao expandir o treino intervalado.
- Edicao de etapa passa a permitir alterar nome, distancia, velocidade e observacao, nao apenas velocidade.
- Ao editar uma etapa, o app recalcula distancia total, duracao, velocidade media, pace e quantidade de etapas do registro.
- O app Android passa para versionCode 1070 / versionName 10.7.0.

## v10.8.0 - Dashboard inicial inteligente

- Home ganha Central Pessoal com leitura de semana, tarefas do dia, saude dos dados locais e ultima atividade.
- Acoes rapidas passam a expor treino, corrida, historico e backup diretamente na tela inicial.
- Proximo passo do dia considera check-in, musculacao planejada, corrida planejada, backup e registros ja feitos.
- O app Android prepara a transicao para a serie 11 com foco em uso pessoal offline.

## v10.9.0 - Historico consolidado

- Historico ganha cabecalho V11 com resumo filtrado de treinos, volume e distancia corrida.
- Filtros ativos ficam explicitos para reduzir risco de interpretar dados incompletos como historico total.
- Atalhos de atividades e backup ficam no topo do Historico sem remover calendario, recordes, graficos ou edicao.
- Registros locais continuam editaveis e excluiveis no proprio aparelho.

## v11.0.0 - Estavel pessoal offline

- Mo2 Log passa para uma versao estavel pessoal com Home, Treino, Corrida, Historico e Backup integrados para uso offline.
- Cockpit e Home usam rotulos V11, mantendo dados locais existentes e sem migracao destrutiva.
- Central Pessoal destaca o que fazer agora, ultima atividade registrada e status de backup.
- Historico V11 reforca revisao, edicao e exportacao local antes de treinos futuros.
- O app Android passa para versionCode 1100 / versionName 11.0.0.

## v11.1.0 - Restauracao segura e estabilidade local

- A abertura normaliza aba, treino, exercicio e corrida selecionados para impedir indices invalidos depois de atualizacoes ou backups antigos.
- Sessoes de corrida vinculadas a um plano inexistente sao encerradas com seguranca sem afetar o historico ja salvo.
- Backup passa ao esquema `personal_backup_v2`, preservando explicitamente os tipos de `String`, `Boolean`, `Int`, `Long`, `Float` e conjuntos.
- Importacao valida origem, esquema e colecoes antes de gravar, mostra uma previa com totais e exige confirmacao.
- O app cria uma copia automatica dos dados atuais antes da importacao e permite desfazer a ultima restauracao pelo Perfil.
- Backups `personal_backup_v1` e formatos legados continuam aceitos com conversao compativel de tipos.
- O app Android passa para versionCode 1110 / versionName 11.1.0.

## v11.2.0 - Progressao e volume muscular

- Central de Evolucao compara series e volume dos ultimos sete dias com a semana anterior.
- Estatisticas mostram volume acumulado por grupo muscular nos ultimos 28 dias e sinalizam concentracoes.
- Progressao do exercicio atual combina carga sugerida, volume e justificativa usando o historico local.

## v11.3.0 - Corrida adaptativa consolidada

- Coach de corrida combina desempenho valido, RPE, prontidao e previsao de 5 km para ajustar ritmo e distancia.
- Corridas manuais ou registros sem pace plausivel nao distorcem a adaptacao automatica.
- Previsao e proxima decisao de corrida passam a aparecer tambem no Coach integrado.

## v11.4.0 - Reagendamento e recuperacao

- Cada corrida recebe uma data efetiva calculada a partir do inicio do ciclo.
- Treinos podem ser reagendados, devolvidos ao plano original ou recuperados hoje.
- A selecao automatica do treino do dia respeita datas personalizadas e pendencias.

## v11.5.0 - Catalogo preparado para o treino

- Catalogo mostra quantidade e tamanho do cache de midia.
- Acao Preparar treino baixa antecipadamente as midias dos exercicios do plano atual.
- Limpeza de cache permanece disponivel sem afetar historico, plano ou favoritos.

## v11.6.0 - Integridade local

- Perfil verifica colecoes JSON, quantidade de registros, idade do backup e tamanho do cache.
- Status Integro, Atencao ou Revisar orienta quando criar um novo backup.
- Backup tipado e reversao segura da v11.1 continuam preservados.

## v11.7.0 - Relatorio pessoal comparativo

- Relatorio V12 reune consistencia, series, volume, corrida e previsao de 5 km.
- Comparacao semanal pode ser copiada para o clipboard sem servidor ou conta externa.

## v11.8.0 - Acessibilidade e desempenho

- Perfil oferece texto ampliado e movimento reduzido em pop-ups.
- Calculos de evolucao usam janelas locais limitadas e cache de grupo muscular por exercicio.
- Catalogo renderiza 30 resultados por vez e permite carregar mais sem perder busca ou filtros.

## v11.9.0 - Testes automatizados

- Motor `Mo2ProgressEngine` separa tendencia, consistencia, integridade e equilibrio de volume da interface Android.
- Suite JUnit cobre crescimento, nova linha de base, limites de consistencia, backup antigo e concentracao muscular.

## v12.0.0 - Experiencia pessoal integrada

- Home, Treino, Corrida, Historico, Estatisticas, Coach, Catalogo e Perfil compartilham a identidade V12.
- Central de Evolucao integra musculacao e corrida sem remover os fluxos anteriores.
- Aplicativo continua pessoal, local-first e funcional sem PC ou backend; internet segue opcional para baixar midias.
- O app Android passa para versionCode 1200 / versionName 12.0.0.

## v12.0.1 - Dashboard semanal mais direto

- Remove o header global das telas Inicio, Corrida e Mais, preservando o titulo contextual de cada area.
- Dashboard Semanal passa a exibir volume acumulado e progresso ate a meta semanal configurada.
- Indicadores de musculacao e corrida sao organizados em duas linhas para manter a leitura confortavel no celular.
- O app Android passa para versionCode 1201 / versionName 12.0.1.

## v12.1.0 - Treino fluido e cargas reais

- Pop-up de troca de exercicio recebe rolagem vertical, filtros em grade e botoes sem quebra de texto.
- Fim do descanso usa a mesma voz da corrida e solicita reducao temporaria da midia externa durante o aviso.
- Reordenacao de exercicios inicia apos um segundo; Ajuste Inteligente fica logo abaixo do Exercicio Atual.
- Carga igual a zero aparece como campo vazio durante a edicao.
- Cada exercicio pode manter sua propria lista de pesos disponiveis, incluindo valores decimais como 17,5 kg.
- Sugestoes de carga respeitam a lista configurada e escolhem a menor opcao quando duas estiverem igualmente proximas.
- Exercicios compostos por `ou` sao separados, com migracao dos planos personalizados e das series planejadas.
- O app Android passa para versionCode 1210 / versionName 12.1.0.

## v12.2.0 - Home visual, entrega parcial 1

- Inicio passa a usar o titulo `Essa Semana` em Be Vietnam Pro Regular 400, sem subtitulo redundante.
- Dashboard semanal ganha dois aneis de progresso para os 3 treinos de musculacao e os 5 treinos de corrida.
- Series, volume, distancia e tempo total de atividade ocupam uma grade visual sem rotulos ou divisorias.
- Indicadores usam icones semanticos e mantem a paleta verde, azul, amarelo e turquesa aprovada na revisao visual.
- Tempo de atividade soma corridas e musculacao; novas sessoes de musculacao passam a salvar a duracao localmente.
- Calculo semanal deixa de incluir registros antigos do mesmo ano fora da semana atual.
- O app Android passa para versionCode 1220 / versionName 12.2.0.

## v12.3.0 - Agenda visual da semana

- Inicio recebe um carrossel quadrado com os sete dias, imagens proprias e o treino planejado em cada slide.
- O carrossel abre diretamente a musculacao ou a corrida correspondente e preserva o ultimo dia visualizado.
- Navegacao aceita gesto horizontal, seta, indicadores de pagina e movimento reduzido configurado no Perfil.
- Dashboard passa a exibir o titulo interno aprovado sem comprometer os aneis e indicadores semanais.
- As sete imagens ficam embarcadas no APK para a agenda funcionar sem conexao.
- O app Android passa para versionCode 1230 / versionName 12.3.0.

## v12.3.1 - Agenda semanal interativa

- Home remove os cards redundantes `MO2 LOG V12` e `HOJE`.
- Agenda antiga em lista passa a usar sete dias selecionaveis com datas da semana atual.
- Indicadores independentes mostram musculacao e corrida pendentes ou concluidas em cada dia.
- Dia selecionado exibe status, resumo e botoes contextuais para abrir treino, corrida ou recuperacao.
- Dias hibridos distinguem progresso parcial de dia totalmente concluido.
- Android usa versionCode 1231 e versionName 12.3.1.

## v12.4.0 - Planejamento pessoal editavel

- Home abre o carrossel no dia atual e alterna musculacao/corrida no mesmo quadro a cada cinco segundos.
- Atividades concluidas recebem borda verde no carrossel.
- Treinos de musculacao e planejamento de corrida passam a aceitar edicao de dias, sessoes e etapas.
- Catalogo aceita titulo, descricao e GIFs personalizados, preservados somente no aparelho.
- Alertas falados da corrida usam foco de audio transitivo para reduzir a midia externa durante a instrucao.
- O app Android passa para versionCode 1240 / versionName 12.4.0.

## v12.4.1 - Home essencial

- Saudacao da Home muda entre `Bom dia`, `Boa tarde` e `Boa noite`, com emoji correspondente ao horario local.
- Carrossel, Dashboard e Agenda recebem proporcoes, margens e hierarquia visual mais consistentes.
- Acoes rapidas, Cockpit, check-in, checklist, metricas repetidas e insights redundantes saem da Home.
- Agenda destaca `Planejamento completo` como acao principal e mantem atalhos contextuais para treino, corrida e coach.
- Navegacao inferior usa indicador verde discreto sem fundo elevado no item selecionado.
- O app Android passa para versionCode 1241 / versionName 12.4.1.

## v12.4.2 - Agenda fiel ao plano

- O primeiro bloco da Home mostra somente dias com musculacao ou corrida realmente planejadas.
- Dias sem atividade deixam de criar cards artificiais de descanso ou mobilidade.
- A Home abre no treino do dia, avanca para o proximo dia planejado quando hoje esta livre e permanece no ultimo treino depois do fim da agenda semanal.
- Cada treino de musculacao recebe um card persistente e editavel no editor do plano; treinos antigos sao migrados automaticamente.
- Corridas continuam identificadas e ilustradas automaticamente, sem configuracao adicional.
- O app Android passa para versionCode 1242 / versionName 12.4.2.

## v12.4.3 - Iconografia de corrida unificada

- Dashboard, Agenda semanal e navegacao inferior passam a usar a mesma silhueta oficial de corrida.
- O desenho manual antigo e removido da navegacao e dos cards de atividade.
- Um componente reutilizavel centraliza escala, antialiasing e aplicacao das cores ativa, inativa e de corrida.
- O app Android passa para versionCode 1243 / versionName 12.4.3.

## v12.4.4 - Substituicoes auditadas e Smith identificado

- Alternativos automaticos passam a preservar grupo muscular e uma equivalencia de movimento, regiao ou configuracao explicita.
- Supino reto com halteres passa a ser a primeira troca do supino reto com barra.
- Exercicios ja planejados no mesmo dia deixam de aparecer como opcoes de troca.
- A pagina de Exercicios permite editar manualmente ate 12 alternativos por exercicio.
- `Agachamento guiado` passa a se chamar `Agachamento no Smith` no plano, com migracao local sem alterar historico, series ou cargas.
- O Agachamento no Smith recebe um GIF animado empacotado no APK e disponivel offline.
- O app Android passa para versionCode 1244 / versionName 12.4.4.

## Roadmap futuro - Soundcore Sport X20

- Uma proxima fase debug podera solicitar `BLUETOOTH_SCAN` para procurar um endpoint BLE separado.
- A busca depende de autorizacao explicita e continuara sem escrita GATT, APIs ocultas ou comandos proprietarios.
- Excecao autorizada em 26/12/2026: o pedido de leitura do estado pelo canal RFCOMM da Soundcore, sem alterar configuracoes do fone.
- A interface final exibira somente baterias confirmadas; valores nao expostos permanecerao como `Indisponivel`.

## v12.4.5 - Biblioteca de exercicios redesenhada

- A aba Exercicios recebe uma navegacao propria, busca compacta e filtros rapidos sem repetir o cabecalho global.
- GIF, favoritos, edicao, execucao, cuidados, musculos e alternativas passam a seguir uma hierarquia unica e mais legivel.
- Acoes tecnicas de cache, preparo de midia e exercicios ocultos ficam no menu de opcoes.
- O exercicio pode ser adicionado a qualquer treino e uma serie pode ser registrada sem sair da biblioteca.
- Filtros de pernas agrupam os principais grupos inferiores e as descricoes tecnicas redundantes sao convertidas em passos de execucao.
- O app Android passa para versionCode 1245 / versionName 12.4.5.

## v12.4.6 - Troca de exercicio responsiva

- O ranking de substituicoes sai da thread visual e mostra retorno imediato enquanto prepara as opcoes.
- Catalogo, exercicios planejados, equipamentos indisponiveis e preferencias sao avaliados uma unica vez por solicitacao.
- Os filtros do pop-up reutilizam o resultado calculado, sem novas varreduras do catalogo.
- Vinculos entre os nomes do treino e o catalogo recebem cache invalidado ao editar, ocultar ou restaurar dados.
- A troca preserva a posicao vertical da aba Treino.
- O app Android passa para versionCode 1246 / versionName 12.4.6.

## v12.4.7 - Treino focado e responsivo

- A aba Treino usa uma hierarquia unica para plano, progresso da sessao, exercicio atual e fila de exercicios.
- GIFs respeitam a proporcao real da midia e determinam sua propria altura, sem recorte vertical.
- Series ficam compactas e preservam edicao, conclusao, desmarcacao, adicao e exclusao por gesto.
- Descanso, orientacao tecnica e ajuste inteligente permanecem junto do exercicio em uso.
- Troca de exercicio e pesos disponiveis usam paineis inferiores rolaveis com acao principal fixa.
- Resumo pos-treino adota a mesma hierarquia e continua distinguindo exercicios completos, parciais e pulados.
- O app Android passa para versionCode 1247 / versionName 12.4.7.

## v12.4.8 - Plano hibrido para a prova de 5 km

- Integra o ciclo de 27/07/2026 a 16/08/2026 com tres semanas, datas explicitas e IDs exclusivos.
- Musculacao passa para terca, quarta e sexta; quarta concentra pernas e core sem corrida.
- Corrida usa segunda, terca, quinta e sexta, com domingo reservado somente para a prova.
- Todas as etapas exibem distancia, velocidade, pace derivado, orientacao e proxima etapa.
- A prova registra exatamente 5,00 km, sem incluir aquecimento no historico.
- Semana da prova aplica deload temporario sem alterar o plano-base salvo.
- A tela Plano oferece aplicacao confirmada do preset e preserva historico, favoritos, metas e backups.
- Backups v1, v2 e legados continuam importaveis; dados incompletos nao quebram o resumo e o desfazer restaura a copia anterior integralmente.
- Home mostra prova, dias restantes e proxima sessao; depois de 16/08 o ciclo fica concluido.
- O app Android passa para versionCode 1248 / versionName 12.4.8.

## v12.5.0 - Exercicios, plano e treino conectados

- A biblioteca de Exercicios passa a ser a fonte unica de identidade, titulo, descricao e GIF.
- O Plano referencia cada exercicio por ID estavel e mantem somente a prescricao de series, repeticoes, descanso e notas.
- O Treino consome diretamente a programacao do Plano e resolve a midia e os dados atuais na biblioteca.
- Planos existentes sao migrados pelo ID ou nome normalizado sem apagar exercicios pessoais nao reconhecidos.
- Adicao, troca pelo catalogo e substituicao recomendada preservam o vinculo entre as tres abas.
- Android usa versionCode 1250 e versionName 12.5.0.

## v12.5.1 - Trocas do treino por identidade

- A troca recomendada usa os IDs do catalogo gravados no Plano para identificar o exercicio atual e os ja programados.
- Supino inclinado com halteres deixa de bloquear incorretamente o Supino reto com halteres como alternativa ao supino com barra.
- Comparacao por nomes e aliases permanece apenas como compatibilidade para planos legados ainda nao vinculados.
- Android usa versionCode 1251 e versionName 12.5.1.

## v12.5.2 - Recomendacoes no editor do plano

- O exercicio selecionado no Plano recebe as acoes `Trocar pelo catalogo` e `Troca recomendada` lado a lado.
- A troca recomendada reutiliza alternativas automaticas, personalizadas e preferidas definidas na aba Exercicios.
- Exercicios que ja pertencem ao mesmo treino nao aparecem novamente no seletor.
- A substituicao preserva series, repeticoes, descanso e notas da programacao atual.
- Android usa versionCode 1252 e versionName 12.5.2.

## v12.5.3 - Proxima prova integrada a Home

- O card da prova adota a mesma superficie escura, borda e acentos verdes dos demais componentes da Home.
- O azul fica reservado ao icone de corrida e a data, preservando a identidade da modalidade sem dominar o bloco.
- Contagem regressiva, meta e pace recebem uma hierarquia mais clara e deixam de usar minicards internos.
- Uma barra mostra o progresso entre o inicio do ciclo e a prova, seguida pelo proximo treino programado.
- Android usa versionCode 1253 e versionName 12.5.3.

## v12.5.4 - Mais e perfil reorganizados

- A aba Mais troca a grade de cards redundantes por listas agrupadas de planejamento, acompanhamento, biblioteca e conta.
- Evolucao substitui o rotulo Stats e todas as subtelas recebem uma barra compacta com voltar e titulo.
- Perfil e dados concentra resumo local, backup, importacao, cache, acessibilidade, voz e diagnostico sem repetir atalhos do menu.
- Operacoes de dados e preferencias usam folhas inferiores com alvos de toque maiores e movimento reduzido respeitado.
- A exclusao do historico recebe uma confirmacao destrutiva clara e preserva plano, metas e favoritos.
- Android usa versionCode 1254 e versionName 12.5.4.

## v12.5.5 - Editor de plano reorganizado

- Plano passa a separar Visao geral, Musculacao e Corrida em modos persistentes e compactos.
- Visao geral combina progresso do ciclo, agenda da semana e configuracao do preset sem cards redundantes.
- Musculacao organiza treinos em abas, lista exercicios reordenavel e edicao em folhas inferiores.
- Corrida organiza semanas, sessoes e etapas reordenaveis com resumos de distancia, tempo e ritmo.
- Troca recomendada exige selecao e confirmacao antes de alterar o exercicio.
- Edicao, duplicacao, remocao, catalogo e persistencia existentes permanecem conectados a Treino e Home.
- Android usa versionCode 1255 e versionName 12.5.5.

## v12.5.6 - Metas de prova conectadas

- A aba Metas passa a ser o centro da meta principal de corrida, com data, distancia e tempo alvo.
- Home e Corrida leem a mesma referencia e deixam de depender de textos fixos para data, distancia, contagem e pace.
- Alterar a data da prova reposiciona as datas relativas do ciclo sem apagar historico ou sessoes concluidas.
- O planejamento conectado mostra a relacao entre sessoes de corrida, treinos de musculacao e a meta ativa.
- Metas semanais de series, volume e peso corporal continuam disponiveis em uma secao secundaria.
- Android usa versionCode 1256 e versionName 12.5.6.

## v12.5.7 - Importacao de backup por arquivo

- Importar backup agora abre o seletor nativo de arquivos do Android.
- O fluxo aceita arquivos JSON exportados pelo Mo2 LOG e limita a leitura a 8 MB.
- Validacao de schema, resumo, confirmacao, copia de seguranca e desfazer continuam ativos.
- O clipboard permanece disponivel para exportar o backup, mas deixa de ser necessario para importar.
- Android usa versionCode 1257 e versionName 12.5.7.

## v12.5.8 - Ciclos de corrida com mais de 12 semanas

- O plano de corrida aceita ciclos de ate 52 semanas (antes, 12).
- Sessoes das semanas 13 em diante gravadas como semana 12 recuperam a semana correta pela data, sem reimportar o plano.
- Android usa versionCode 1258 e versionName 12.5.8.

## v12.5.9 - Indicadores da prova atual

- Textos, projecao, pace, tendencia e confianca da corrida seguem a distancia da prova configurada, e nao mais 5 km fixos.
- O cartao da proxima prova na Home, o descanso da vespera e o encerramento do ciclo valem para qualquer plano com prova.
- As metas e os registros salvos nao mudam.
- Android usa versionCode 1259 e versionName 12.5.9.

## v12.5.10 - Descanso na vespera da prova

- A musculacao que cair na vespera da prova configurada vira descanso total na semana, na missao do dia e na meta semanal.
- O plano salvo nao muda; se a data da prova mudar, o descanso acompanha.
- Android usa versionCode 1260 e versionName 12.5.10.

## v13.10.0 - Ciclo que aprende

- Testes de 5 km entram no ciclo, no lugar de um treino forte; no plano de fora do app, em Metas > Teste de 5 km.
- Depois de um teste ou prova, o app oferece refazer os ritmos dos treinos que ainda vem. Distancias, datas e metas nao mudam.
- Depois de duas semanas ou mais com menos da metade do plano, oferece refazer o ciclo ate a mesma prova, com comparacao.
- A quilometragem volta aos poucos depois de uma prova de preparo.
- Android usa versionCode 13100 (o anterior era 1390) e versionName 13.10.0 no celular; o relogio segue na 13.3.3.

## v13.9.0 - Varias provas no mesmo ciclo

- Um ciclo pode ter varias provas: cada principal ganha preparacao, reducao e recuperacao proprias, partindo do que a anterior deixou.
- Prova de preparo entra no lugar do treino forte da semana. Tambem vale para o ciclo em andamento, em Metas > Provas de preparo, com comparacao antes de salvar.
- Mudar a data da prova de um ciclo criado no app refaz so os treinos futuros, com comparacao. Planos de fora do app continuam sendo reposicionados.
- Corrige a falha ao montar um ciclo curto logo depois de uma maratona.
- Android usa versionCode 1390 e versionName 13.9.0 no celular; o relogio segue na 13.3.3.

## v13.8.1 - Pernas no dia certo

- Um treino de costas com "deltoide posterior" no foco deixa de ser tratado como treino de pernas; antes ele tomava o dia sem corrida e empurrava pernas para o sabado.
- O dia seguinte a prova e livre de musculacao, e pernas so voltam dois dias depois dela.
- Corrida progressiva conta como treino forte ao montar a semana.
- Android usa versionCode 1381 e versionName 13.8.1 no celular; o relogio segue na 13.3.3.

## v13.8.0 - Ciclos de corrida criados no app

- O app cria ciclos de corrida para uma prova de 5 a 42,2 km: data, distancia, tempo alvo, dias de corrida e ponto de partida. As regras estao em `docs/product/ciclos-de-corrida.md` e rodam no aparelho.
- Antes de salvar ha uma previa com a semana modelo e todas as semanas. Prazo curto vira aviso, com outra distancia ou data que cabe.
- Com uma prova pela frente, o ciclo novo fica guardado e comeca na segunda-feira depois dela. O plano que sai fica em Metas > Ciclos anteriores.
- A musculacao pode seguir a corrida: pernas nunca no dia de uma corrida e, no mesmo dia, musculacao antes. Mudar uma corrida de data mostra e ajusta a musculacao da semana.
- O ciclo em andamento recebe a oferta da semana nova, com previa e Desfazer. So os dias mudam.
- A previsao aceita corridas de ate 45 km e e mais conservadora acima da meia maratona. O tempo alvo vai ate 8 horas.
- Android usa versionCode 1380 e versionName 13.8.0 no celular; o relogio segue na 13.3.3.

## v13.7.3 - Ultima vez dentro de cada serie

- No Treino, a carga e as repeticoes da ultima vez aparecem embaixo dos valores de hoje, em cada serie, no lugar da linha "Ultima".
- Na volta de uma pausa, o aviso e uma faixa curta: "Volta leve apos 5 semanas".
- Todo exercicio do plano tem pelo menos 3 series, tambem nos treinos ja salvos e na volta de uma pausa. Semana leve, semana da prova e check-in continuam reduzindo.
- O historico nao muda.
- Android usa versionCode 1373 e versionName 13.7.3 no celular; o relogio segue na 13.3.3.

## v13.7.2 - Historico mais rapido

- O Historico abre mais rapido: os registros sao lidos uma vez, e nao a cada painel, e a conferencia das datas ficou leve.
- Salvar no Drive ocupa menos a tela: o arquivo so e montado quando ha algo para enviar.
- A lista de Exercicios filtra mais rapido.
- Nenhum dado nem regra muda.
- Android usa versionCode 1372 e versionName 13.7.2 no celular; o relogio segue na 13.3.3.

## v13.7.1 - Troca de telas sem travar

- Trocar de tela deixa de travar: as corridas, as series e os treinos salvos sao lidos uma vez por mudanca, e nao dezenas de vezes por tela.
- As fotos do Inicio abrem fora da tela e ficam prontas; antes todas eram abertas de novo a cada visita.
- O envio ao relogio espera o fim da transicao.
- Nenhum dado nem regra muda.
- Android usa versionCode 1371 e versionName 13.7.1 no celular; o relogio segue na 13.3.3.

## v13.7.0 - Telas principais reorganizadas

- Treino abre com as series a vista: a pergunta do dia virou uma linha ("Hoje estou"), a imagem ficou mais baixa e o progresso e as semanas leves desceram.
- Com o descanso correndo, o tempo e os botoes ficam presos acima do menu em qualquer ponto da pagina.
- Exercicios abre pela lista, com imagens e busca enquanto a pessoa digita. O detalhe tem a propria tela, com uma lista so de alternativas.
- A previsao da prova saiu dos Ajustes da corrida e ganhou a propria tela.
- O botao voltar do celular fecha tambem o detalhe do exercicio antes de sair da aba.
- Cada treino aparece com o mesmo nome em todas as telas. Os registros antigos continuam gravados como estavam.
- Android usa versionCode 1370 e versionName 13.7.0 no celular; o relogio segue na 13.3.3.

## v13.6.0 - Um visual so

- Trocar exercicio, Pesos disponiveis, Opcoes de dados, Acessibilidade, Avisos de voz e os filtros de exercicios usam o mesmo painel das outras telas. Pesos disponiveis mostra o que esta marcado.
- Toda confirmacao tem o mesmo formato: apagar fica em vermelho cheio e cancelar so com contorno, em qualquer cor de destaque.
- Avisos do proprio app no lugar dos toasts; os que so repetiam o que a tela ja mostra sairam. Excluir treino, exercicio, sessao, etapa, serie ou corrida oferece Desfazer.
- A marca da barra inferior usa a cor cheia, os menus se destacam do fundo e as acoes de corrida usam a cor da corrida tambem no destaque verde.
- O fundo das animacoes fica mais suave no tema escuro, e os textos deixam de usar termos tecnicos.
- Cerca de 1.250 linhas de telas que nada mais abria foram removidas.
- Android usa versionCode 1360 e versionName 13.6.0 no celular; o relogio segue na 13.3.3.

## v13.5.0 - Telas mais fluidas

- A tela fica onde estava depois de cada toque, em todas as abas. Voltar de uma tela interna tambem recupera a posicao, e o registro do Historico abre no lugar.
- Trocar de aba desliza a pagina no sentido da barra, e a marca corre ate a nova aba. Telas internas entram pela direita e voltam pela esquerda. Tocar na aba atual volta ao comeco dela.
- Concluir uma serie anima a linha e o visto, com vibracao leve. O fim do descanso e o fim do treino vibram, mesmo com a tela apagada (nova permissao VIBRATE, sem pedido ao usuario).
- O botao voltar do celular fecha a tela interna da Corrida antes de sair da aba.
- Botoes mudam de forma ao toque e os paineis fecham descendo. Com movimento reduzido, nada disso se move.
- Android usa versionCode 1350 e versionName 13.5.0 no celular; o relogio segue na 13.3.3.

## v13.4.8 - Sugestao de semanas leves

- O app sugere semanas leves de musculacao nas semanas em que a corrida ja diminui mais de 10%. Quando duas ficam a mais de 4 semanas uma da outra, sugere tambem uma no meio.
- A sugestao aparece em Treino e em Metas. "Marcar semanas" confirma todas de uma vez, e "Agora nao" esconde a sugestao.
- Nada e marcado sem o toque. Em Metas > Semanas leves da para mudar a escolha.
- Android usa versionCode 1348 e versionName 13.4.8 no celular; o relogio segue na 13.3.3.

## v13.4.7 - Ritmo de prova nos longoes

- Depois de um teste ou prova com esforco 9 ou 10, a aba Corrida oferece terminar alguns longoes em ritmo de prova. Nada muda sem o toque em "Incluir nos longoes".
- O trecho comeca com 2 km e cresce 1 km por longao, ate 5 km. A distancia total nao muda. Longoes de descanso e as duas ultimas semanas ficam leves.
- O ritmo e o da meta. Se o teste mostrar menos que isso, vale o ritmo do teste.
- A escolha pode ser desfeita em Ajustes da corrida. O plano salvo nao muda.
- Quem segue uma corrida encurtada pela volta ou pelo check-in nao recebe mais sugestao de aliviar o plano por isso, e ela continua com a distancia feita depois de concluida.
- Treinos com repeticoes nao encurtam na volta, porque cada repeticao tem tempo certo.
- Android usa versionCode 1347 e versionName 13.4.7 no celular; o relogio segue na 13.3.3.

## v13.4.6 - Volta depois de uma pausa

- Depois de 3 semanas sem um exercicio, ele volta com carga cerca de 10% menor e uma serie a menos. Depois de 6 semanas, cerca de 20% menor. As repeticoes recomecam no minimo da faixa.
- Quando faltaram corridas, as desta semana ficam no maximo 10% acima da maior corrida dos ultimos 30 dias, e nunca abaixo de metade do plano. O ritmo nao muda.
- A corrida encurtada explica o motivo na descricao. O plano salvo e a prova nao mudam, e as proximas semanas voltam conforme a pessoa corre.
- Android usa versionCode 1346 e versionName 13.4.6 no celular; o relogio segue na 13.3.3.

## v13.4.5 - Saltos grandes de carga

- Quando o proximo peso e mais de 10% maior, o app pede ate 3 repeticoes alem da faixa antes de subir. Depois sobe so a primeira serie, e mais uma a cada treino que for bem.
- Se a primeira serie pesada ficar abaixo da faixa, todas voltam ao peso anterior.
- O app nao sugere mais uma serie extra quando sobram repeticoes. A folga vira repeticao ou carga.
- No meio do exercicio, a sugestao continua baseada no treino anterior.
- Trocar o treino reduzido pelo completo recalcula as repeticoes das series abertas. O que foi digitado fica.
- Android usa versionCode 1345 e versionName 13.4.5 no celular; o relogio segue na 13.3.3.

## v13.4.4 - Meta de repeticoes

- As repeticoes de cada serie ja vem preenchidas pela ultima vez, e nao mais pelo minimo da faixa. Com pelo menos duas de sobra, o app pede uma a mais, ate o topo da faixa.
- Com carga maior, a meta recomeca no minimo da faixa. Em dia de treino reduzido, tambem.
- A tela do exercicio mostra a ultima vez e a meta de hoje, uma embaixo da outra.
- Aplicar a carga sugerida tambem ajusta as repeticoes das series abertas.
- Android usa versionCode 1344 e versionName 13.4.4 no celular; o relogio segue na 13.3.3.

## v13.4.3 - Previsao da prova

- A previsao da prova usa so testes, provas e treinos fortes completos das ultimas 8 semanas. Corrida leve deixa de contar como esforco maximo.
- O resultado vira uma faixa, com a corrida que serviu de base e a data dela. Sem treino forte recente, o app diz que ainda nao ha previsao.
- Registros com etapas puladas, marcados a mao ou com numeros impossiveis ficam fora da previsao e continuam no historico.
- Ajustes da corrida e o Coach mostram o tempo de um teste de 5 km que equivale a meta da prova.
- O selo do treino diz Qualidade em blocos, subidas e aceleracoes, que apareciam como Leve.
- Android usa versionCode 1343 e versionName 13.4.3 no celular; o relogio segue na 13.3.3.

## v13.4.2 - Intervalados com pausas

- Treinos escritos como um bloco so, como "4 x 5 min; recuperacao 2 min leve", viram etapas separadas: cada tiro, bloco, subida ou aceleracao e cada recuperacao. A voz e o relogio avisam cada troca.
- A duracao de cada repeticao e a da pausa vem do texto do plano. Sem pausa escrita, o app usa um trote curto. As pausas somam distancia, entao o total do treino sobe um pouco.
- O plano salvo so muda se a pessoa editar uma corrida. A prova nao e separada.
- O painel de etapas agrupa as repeticoes tambem quando o nome tem acento e mostra a orientacao de cada uma.
- Android usa versionCode 1342 e versionName 13.4.2 no celular; o relogio segue na 13.3.3.

## v13.4.1 - Ajuste de ritmo da corrida

- A sugestao de ritmo da corrida sai uma vez por semana, pela ultima semana completa. Cada corrida e comparada com o proprio treino planejado, entao um longao lento nao conta mais como piora.
- O ritmo so sobe 0,1 km/h depois de uma semana cumprida no ritmo e com folga, com o esforco anotado, e no maximo a cada duas semanas. Nas duas semanas antes da prova nao sobe.
- O plano so alivia com duas ou mais corridas bem mais pesadas, lentas ou curtas que o planejado. Faltar nao muda o ritmo, e o check-in alivia so o dia.
- Aplicar vale uma vez por semana. O ajuste do ciclo nao muda mais a distancia nem o ritmo da prova.
- Android usa versionCode 1341 e versionName 13.4.1 no celular; o relogio segue na 13.3.3.

## v13.4.0 - Cores de destaque

- Perfil e dados > Aparencia ganhou Cor de destaque, com 20 cores nos temas claro e escuro: Verde (padrao), as demais do espectro e Grafite.
- Fundos, botoes, barras, menus e avisos do Android acompanham a cor. Avisos e erros nao mudam. Com Ciano, Celeste ou Azul, a corrida passa para o verde para nao se confundir com a musculacao.
- Escolher uma cor desliga as cores do papel de parede. A escolha acompanha a conta Google.
- Quem nao mexer continua no verde.
- Android usa versionCode 1340 e versionName 13.4.0 no celular; o relogio segue na 13.3.3.

## v13.3.4 - Barras animadas e tela na vertical

- O app fica sempre na vertical, em todas as telas. Girar o celular nao refaz mais a tela nem fecha paineis abertos.
- Barras e aneis de progresso enchem aos poucos ao aparecer, e a onda corre ao longo do traco. Registrar uma serie leva a barra do ponto anterior ao novo, sem recomecar.
- Na corrida guiada o anel avanca de forma continua; com a corrida pausada a onda se achata e para.
- A animacao para com a tela apagada ou a barra fora da area visivel. "Movimento reduzido" e a opcao do Android de remover animacoes deixam as barras paradas.
- Marcar uma serie nao faz mais a pagina piscar no topo.
- Android usa versionCode 1334 e versionName 13.3.4 no celular; o relogio segue na 13.3.3.

## v13.3.3 - Corrida no relogio

- Corrida no relogio: prepara, conta cinco segundos, mostra o tempo da etapa, a velocidade e o ritmo, avisa a troca de etapa com vibracao, ajusta a velocidade, pausa, passa de etapa e encerra.
- O celular conduz e salva a corrida. Entre um envio e outro o relogio conta pelos horarios recebidos, entao segue certo com o celular longe.
- Com o app do celular fechado, o Android pode recusar o servico do treino; ele liga por um alarme exato cinco segundos depois.
- Em "Hoje", a distancia da corrida saiu do nome, que aparecia cortado. O fim do descanso vibra mesmo se o celular avisar primeiro.
- O relogio desconta a diferenca de hora entre os dois aparelhos e pergunta de tempos em tempos se o celular segue por perto. O botao voltar leva a "Hoje", e nomes compridos usam duas linhas.
- Uma corrida iniciada no relogio aparece na tela aberta do celular, e "Iniciar treino" nao recomeca uma corrida em andamento.
- Android usa versionCode 1333 e versionName 13.3.3, no celular e no relogio.

## v13.3.2 - Musculacao no relogio

- Novo app para o Galaxy Watch, em `mobile/android/wear`: abre o treino do dia, ajusta carga e repeticoes, marca series, conta o descanso com vibracao, pergunta quantas ainda dava e conclui o treino.
- O relogio e so um controle. O celular registra pelas mesmas regras, e a tela do relogio muda quando ele confirma. Um toque repetido nao cria outra serie.
- Com o celular longe, os botoes param; o descanso ja iniciado continua e vibra no fim.
- A corrida no relogio fica para a proxima versao.
- Android usa versionCode 1332 e versionName 13.3.2, no celular e no relogio.

## v13.3.1 - Treino sem depender da tela

- O treino em andamento saiu da tela principal: series, descanso, corrida guiada e voz seguem com a tela apagada ou o app fechado em recentes. E a base do app para o Galaxy Watch 4.
- A musculacao passa a ter a notificacao fixa que a corrida ja tinha, com o descanso ou a proxima serie. Ela sai ao concluir o treino ou apos 30 minutos sem marcar nada.
- Se o Android encerrar o app no meio de uma corrida, ela volta pausada no ponto em que parou, sem contar o tempo fechado.
- Android usa versionCode 1331 e versionName 13.3.1.

## v13.3.0 - Corridas importadas e plano de prova

- Corrida > Importar corridas le o Conexao Saude do Android 14 ou mais novo: distancia, tempo e horario das corridas do Strava, Samsung Health, Google Health e outros. Le os 30 dias anteriores a conexao.
- A busca acontece ao abrir o app e pelo botao Buscar corridas. A corrida e ligada ao treino planejado do mesmo dia quando tem pelo menos metade da distancia; em Historico > Trocar treino ligado da para corrigir.
- A mesma corrida gravada por dois apps, ou ja feita pelo guia da esteira, conta uma vez. O Strava tem preferencia. Um treino so marcado como feito recebe os numeros reais, e uma corrida excluida nao volta.
- A corrida guiada mantem tempo e voz com a tela bloqueada, com uma notificacao enquanto dura.
- Corrida > Plano da prova traz aquecimento, ritmo por quilometro e tempo acumulado para a meta.
- Na virada do ano, treinos e corridas da mesma semana continuam contando juntos.
- Android usa versionCode 1330 e versionName 13.3.0.

## v13.2.0 - Semanas leves, semana da prova e check-in

- Na semana da prova, qualquer plano cai para 2 series por exercicio, com carga cerca de 10% menor. A semana sao os 6 dias anteriores e o dia da prova, pela data em Metas.
- Metas > Semanas leves marca as semanas em que a musculacao diminui. A lista mostra os quilometros de corrida e avisa quando a corrida da semana ja e mais leve. Se a data da prova mudar, as marcas acompanham.
- O check-in volta a aparecer em Treino e Corrida e ajusta o treino do dia: Cansado tira uma serie e deixa a corrida 5% mais lenta; Esgotado deixa 2 series com carga 20% menor e a corrida 40% menor e 10% mais lenta. A prova nunca muda.
- O app mostra o que mudou e permite fazer o treino completo com um toque. O plano salvo nao muda.
- Series feitas em dia reduzido nao contam para a sugestao de carga dos treinos normais.
- As regras de musculacao presas ao plano de 5 km de agosto de 2026 foram trocadas por esta.
- Android usa versionCode 1320 e versionName 13.2.0.

## v13.1.0 - Carga que progride

- Ao concluir a ultima serie de um exercicio, o app pergunta quantas repeticoes ainda dava, com um toque. Fechar sem responder nao grava esforco.
- A sugestao de carga usa essa resposta: sobe quando as repeticoes foram cumpridas com 2 de folga, mantem dentro da faixa e reduz quando faltaram repeticoes ou nao sobrou nenhuma.
- O RPE 8 que as versoes antigas gravavam sozinhas deixa de contar na sugestao e no RPE medio. Os registros salvos nao mudam.
- Com pesos cadastrados, a sugestao usa o proximo peso existente.
- Com o celular deitado, a barra do sistema nao cobre mais a lateral do app.
- O GitHub compila e testa o Android a cada envio.
- Girar o celular durante a sincronizacao com o Drive nao fecha mais o app.
- Carga e repeticoes digitadas em series abertas nao somem ao concluir outra serie.
- Android usa versionCode 1310 e versionName 13.1.0.

## v13.0.0 - Conta Google e dados no Drive

- Cada pessoa entra com a propria conta Google; plano e historico ficam no Drive dela, com copia no celular para uso sem internet.

## v12.9.4 - Animacoes exatas nos exercicios aproximados

- As 8 animacoes aproximadas foram trocadas por versoes proprias, com o exercicio e o aparelho corretos, no mesmo visual das demais.
- Afeta: aducao com elastico, hand gripper, agachamento no TRX, panturrilha no leg press com joelhos flexionados, agachamento com calcanhar elevado, leg press horizontal, tibial na maquina e encolhimento com pegada aberta.
- A exclamacao some desses exercicios. Android usa versionCode 1294 e versionName 12.9.4.

## v12.9.3 - Pop-up da bateria do fone

- Com o Sport X20 conectado, um pop-up na parte inferior mostra a bateria do lado esquerdo, do direito e do estojo, em degraus de 20%. Sem o fone, ele nao aparece.
- Nas abas fica acima do menu, com o conteudo esmaecendo atras e espaco extra no fim da pagina. Na corrida ativa fica acima dos botoes; com letra grande ou tela estreita, abaixo deles.
- Le ao conectar e a cada 5 minutos com o app aberto; tocar no pop-up atualiza na hora. Se a leitura falhar, tenta de novo em 30 segundos e, apos tres falhas, o pop-up some.
- Fica amarelo quando algum lado chega a 20% ou menos e sai da tela enquanto o teclado esta aberto.
- O unico comando enviado ao fone continua sendo o pedido de leitura do estado. As leituras ficam so na memoria.
- Android usa versionCode 1293 e versionName 12.9.3.

## v12.9.2 - Icone M² na pista

- Icone do app trocado: M² dentro de uma pista de corrida que abre na curva para o 2, em verde e azul sobre fundo escuro. O anterior lembrava o logo de outra marca.
- Vale para o icone colorido e para a versao de uma cor dos icones tematicos do Android.
- Android usa versionCode 1292 e versionName 12.9.2.

## v12.9.1 - Bateria do Sport X20 no diagnostico

- O diagnostico Soundcore le a bateria do Sport X20 pelo canal proprio do fone: lado esquerdo, direito e estojo, em degraus de 20%.
- O unico comando enviado ao fone e o pedido de leitura do estado; nenhuma configuracao e alterada.
- O relatorio copiado oculta o numero de serie do fone. A leitura ainda nao foi confirmada no aparelho real.
- Android usa versionCode 1291 e versionName 12.9.1.

## v12.9.0 - Ajuste fino das telas em Material You

- 47 telas e paineis reformulados no estilo Material You, com menos texto, a partir da revisao feita letra por letra.
- Formularios agora abrem em um painel de baixo padrao, com calendario proprio, botoes de mais e menos e ritmo calculado na hora.
- Corrida, Plano, Metas, Historico, Evolucao, Coach e Exercicios ganharam cartoes de destaque, numeros em blocos e graficos menores.
- Registros, regras de treino e formato do backup nao mudam.
- Android usa versionCode 1290 e versionName 12.9.0.

## v12.8.0 - Novos icones do app e das telas

- Icone novo do app: raias de uma pista de corrida formam a letra m, com recorte adaptavel e versao de uma cor para os icones tematicos do Android.
- Icones das telas trocados por um conjunto cheio em dois tons (Solar Icons, CC BY 4.0), que segue as cores dos temas claro e escuro. A corrida usa um tenis com linhas de velocidade, desenho proprio.
- Setas, mais, x e confirmacao seguem em traco simples.
- Perfil e dados > Midias e historico > Creditos inclui a fonte dos icones.
- Android usa versionCode 1280 e versionName 12.8.0.

## v12.7.3 - Auditoria dos exercicios e das trocas

- Auditoria do catalogo: 33 exercicios repetidos foram unidos (324 para 291), com nomes, musculos, equipamentos, niveis e instrucoes corrigidos.
- As trocas so sugerem exercicios que trabalham o mesmo musculo, sem limite de quantidade, comecando pelos mais parecidos.
- Plano, historico, recordes, cargas e favoritos de exercicios unidos ou renomeados seguem no exercicio que ficou.
- Android usa versionCode 1273 e versionName 12.7.3.

## v12.7.2 - Aviso nas animacoes aproximadas

- O Agachamento no Smith agora usa uma animacao no mesmo visual dos outros exercicios.
- As 9 animacoes aproximadas mostram uma exclamacao no canto inferior direito; tocar nela, na animacao grande, explica a diferenca.
- Android usa versionCode 1272 e versionName 12.7.2.

## v12.7.1 - Miniaturas ao trocar exercicio

- Ao trocar ou escolher um exercicio, cada linha mostra a animacao em miniatura, no painel do Treino e nas listas do Plano.
- Com movimento reduzido ligado, a miniatura fica parada.
- Android usa versionCode 1271 e versionName 12.7.1.

## v12.7.0 - Animacoes dentro do app

- Os 324 exercicios do catalogo agora usam animacoes guardadas no app, sem internet, no estilo boneco 3D com o musculo destacado.
- Cada associacao entre exercicio e animacao foi conferida; fontes, licencas e as aproximacoes estao em `docs/mobile/exercise-animations.md`.
- `Panturrilha sentado` agora encontra a animacao da panturrilha sentada na maquina.
- Perfil e dados > Midias e historico ganhou os creditos das animacoes.
- Android usa versionCode 1270 e versionName 12.7.0.

## v12.6.1 - Arrastar para excluir serie

- No Treino, arrastar uma serie para a esquerda agora remove a serie. O fundo fica vermelho e a lixeira aparece a direita; soltar antes da metade do caminho cancela, e o aviso com Desfazer continua.
- O gesto antigo nao funcionava porque os campos de kg, reps e o botao de concluir retinham o toque. O menu no numero da serie continua disponivel.
- Android usa versionCode 1262 e versionName 12.6.1.

## v12.6.0 - Novo visual com temas claro e escuro

- Visual novo em todas as telas, inspirado no Material You, com temas claro, escuro e seguir o sistema em Perfil e dados.
- Quem ja usa o app continua no escuro. A escolha fica so no aparelho, fora do backup, e trocar o tema nao interrompe treino, corrida nem descanso.
- Opcao de usar as cores do papel de parede no Android 12 ou mais novo, desligada por padrao.
- Treino mostra as series antes do descanso, permite desfazer a exclusao de uma serie e avisa antes de concluir com exercicios faltando.
- Corrida ativa tem Pausar como acao principal; o Historico ficou com um resumo unico e lista com "Mostrar mais".
- Os atalhos do plano de 5 km sairam da tela de Plano. Regras de treino, calculos, plano salvo e formato do backup nao mudam.
- Android usa versionCode 1261 e versionName 12.6.0.
