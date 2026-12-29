# Design System — Mo² LOG

## Direção visual

- Temas claro, escuro e seguir o sistema. Escuro é o padrão para quem já usava o app.
- Verde como cor padrão de ação e progresso; azul para corrida. A pessoa pode trocar a cor de destaque (`ui/Mo2Accent.kt`); com Ciano, Celeste ou Azul, a corrida fica verde. Avisos e erros têm cores próprias, que não mudam com o destaque nem com o papel de parede.
- Superfícies em camadas, sem borda, com listas agrupadas e cantos grandes no estilo Material You.
- Be Vietnam Pro em títulos e números de destaque; Roboto no restante.
- Interface orientada à execução: o usuário deve saber rapidamente o que fazer hoje, o que falta na semana e como está evoluindo.

## Componentes base

- `MetricCard`
- `ProgressBar`
- `SessionList`
- `GoalCard`
- `LoadingState`
- `EmptyState`
- `SectionHeader`

## Estados obrigatórios

Toda tela principal deve prever:

- loading;
- erro;
- vazio;
- sucesso após ação;
- feedback visual para ação em andamento.

## Padrão de copy

A linguagem deve ser direta, orientada à ação e ao treino híbrido.

## Regras do app Android

- Cores sempre por função, em `ui/Mo2Palette.kt` e `Mo2Colors`. Não escrever cores fixas nas telas.
- Contraste mínimo de 4,5:1 em texto normal e 3:1 em texto grande e ícones, nos dois temas.
- Área de toque mínima de 48dp e texto a partir de 13sp.
- Uma ação principal por tela; exclusões pedem confirmação ou oferecem desfazer.
- Formulários e detalhes abrem em `Mo2Sheet` (`ui/Mo2Sheet.kt`): ícone tonal, título curto, uma ação principal no rodapé.
- Números usam `Mo2StepperField`, datas usam o calendário do painel e esforço usa `Mo2EffortPicker`. Texto livre só quando não há outra forma.
- Cada tela abre com um cartão tonal de destaque; explicações ficam em uma frase, e o restante atrás de um toque.
- A bateria do fone (`ui/Mo2EarbudBatteryView.kt`) nunca cobre uma função: nas abas a página ganha espaço no fim, na corrida ativa ela tem lugar próprio e, com o teclado aberto, sai da tela.
