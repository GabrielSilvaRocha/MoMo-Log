# Roadmap do Mo² LOG

Revisado em 26/12/2026, na versão 13.0.0. Este é o único lugar com as próximas entregas; o que já foi publicado, versão por versão, está no [README](../../README.md).

**Meta que ordena as prioridades:** prova de 13 km em 27/03/2027, em 80 minutos. Primeiro vem o que melhora o treino até lá; depois, o que o ciclo seguinte precisa.

## O que já funciona

Conferido no código da `main` (78b10c6). "Em uso real" quer dizer confirmado no celular ou com a conta do Gabriel.

| Área | Entregue | Confirmação |
| --- | --- | --- |
| Musculação | Editor de treinos por dia, séries com carga e repetições, descanso, resumo, arrastar para excluir | Em uso real |
| Exercícios | 291 exercícios com animação local; trocas pelo mesmo músculo | Emulador e testes automáticos |
| Corrida | Plano de até 52 semanas, etapas guiadas por voz na esteira, previsão pela distância da prova, descanso na véspera | Em uso real; o descanso na véspera só será visto em 26/03 |
| Acompanhamento | Histórico editável, recordes, gráfico de 8 semanas, evolução, metas e coach | Em uso real, com a ressalva da carga abaixo |
| Visual | Material You, temas claro, escuro e do sistema, ícones novos | Em uso real na vertical |
| Dados | Login Google, cópia no Drive, uso sem internet, backup em arquivo | Drive em uso real; restauração conferida no emulador, com 689 itens iguais |
| Fone Sport X20 | Bateria dos dois lados e do estojo | Leitura confirmada no fone; falta ver o pop-up com ele conectado |

## Problemas encontrados nesta revisão

1. **A sugestão de carga quase nunca manda subir.** Toda série marcada no treino é gravada com RPE 8 e RIR 2 fixos (`completePlannedSet`, em `MainActivity.kt`), e a regra só sobe a carga com RPE médio de até 7,5 (`strengthAdjustmentFor`). Só escapa quem corrige o RPE no histórico ou registra a série pelo catálogo.
2. **A semana leve e o check-in não mudam a musculação do plano atual.** `effectiveStrengthPlan` só age em treinos cujo id começa com `5k-2026-08-16-strength-`. Os treinos do plano de 13 km usam `13k-2027-strength-`, então a semana da prova viria com o volume normal. Apenas a véspera já vira descanso.
3. **Corridas na rua não chegam ao app, e a corrida guiada depende da tela ligada.** O app calcula os quilômetros pela velocidade da esteira. Uma corrida gravada no Strava precisa ser digitada. Na esteira, sem serviço em segundo plano, os avisos de voz podem atrasar ou parar com o celular bloqueado.
4. **Não há próximo ciclo.** Depois da prova, a aba Corrida mostra "Ciclo concluído" e só leva ao histórico. Mudar a distância da prova também não refaz os treinos.
5. **Com o celular deitado, a barra do sistema cobre a borda direita.** `applySystemBarInsets` só trata topo e base.
6. **O GitHub não testa o Android.** As verificações automáticas cobrem apenas a web e o servidor, que não são o produto em uso.

## Próximas entregas

As datas são sugestões, contadas de trás para a frente a partir da prova.

### 13.1.0 - Carga que progride (até 10/01)

- Registrar o esforço real com um toque por exercício, sem gravar RPE 8 quando nada foi informado.
- Refazer a sugestão de carga com esse dado e ignorar o RPE 8 automático dos registros antigos.
- Rodar os testes e a compilação do Android no GitHub a cada envio.
- Corrigir a tela deitada.

Pronto quando: fechar as repetições com folga gera sugestão de subir, e o histórico antigo não muda.

### 13.2.0 - Semanas leves e semana da prova (até 31/01)

- Aplicar redução de séries e esforço na semana da prova a qualquer plano, conforme a data configurada.
- Permitir marcar semanas leves no ciclo, com a musculação acompanhando.
- Fazer o check-in amarelo ou vermelho ajustar o treino do dia, mostrando o que mudou e permitindo desfazer.

Pronto quando: a semana de 22/03 aparece reduzida no app, sem alterar o plano salvo.

### 13.3.0 - Corridas sincronizadas e preparo da prova (até 28/02)

O Gabriel grava as corridas de rua no Strava (26/12/2026). Por isso o app importa a corrida pronta, em vez de ter GPS próprio.

- Ler corridas do Health Connect (Conexão Saúde), a central de dados de saúde do Android. Uma única integração recebe do Strava, do Google Health e do Samsung Health.
- Sincronizar ao abrir o app e por um botão em Corrida.
- Ligar a corrida importada ao treino planejado do dia, com opção de corrigir, e usá-la no histórico, na previsão e no coach.
- Não duplicar: a mesma corrida pode vir de dois apps ou já ter sido feita na esteira pelo Mo² LOG.
- Manter tempo e voz da esteira funcionando com a tela bloqueada.
- Plano de prova: aquecimento e ritmo-alvo por quilômetro para os 80 minutos, para consultar antes da largada.
- Atualizar a política de privacidade antes de publicar, porque o app passará a ler dados de saúde.

Pronto quando: uma corrida real do Strava aparecer no treino certo, uma vez só, com distância e tempo iguais.

Limites conhecidos, segundo as páginas de cada serviço em 26/12/2026:

- O [Strava](https://support.strava.com/pt-BR/articles/15401554-conexao-saude-e-strava) envia tempo, distância e calorias, só de atividades com GPS. Batimentos não constam na lista.
- O [Samsung Health](https://developer.samsung.com/health/health-connect-faq.html) envia exercícios e batimentos. O [Google Health](https://support.google.com/googlehealth/answer/14506680?hl=en) envia exercícios, distância e velocidade.
- A ligação direta com o Strava fica de fora: desde junho de 2026 ela [exige assinatura do desenvolvedor e atende até 10 pessoas](https://communityhub.strava.com/insider-journal-9/an-update-to-our-developer-program-13428) no nível padrão.

### 13.4.0 - Próximo ciclo (até 21/03)

- Criar um ciclo a partir da tela de conclusão: data, distância, dias por semana e ponto de partida pelo histórico.
- Aceitar um ciclo sem prova.
- Resumo do ciclo encerrado: planejado e feito, evolução de carga e de ritmo.
- Retirar as regras presas ao plano de 5 km de agosto de 2026.

Pronto quando: for possível começar outro ciclo sem importar arquivo e sem perder registros.

## Depois da prova

- **Comparações mensais e metas de longo prazo.** Hoje há comparação de 7 dias, volume de 28 dias e gráfico de 8 semanas.
- **Versão para outras pessoas.** Gerar uma versão final, já que a atual é de teste, e resolver a verificação de desenvolvedor do Android. Sobe na lista se o app for compartilhado antes.
- **Dividir o `MainActivity.kt`**, com mais de 15 mil linhas, aos poucos e junto das entregas que mexerem em cada tela.

## Testes que faltam no aparelho

- Pop-up da bateria com o fone conectado.
- Instalação do APK em outro celular e login nele.
- Reordenar etapas de corrida.
- Importar um backup até o fim.

## Fora do plano por enquanto

- **GPS próprio:** desnecessário, porque as corridas de rua são gravadas no Strava.
- **Web e servidor:** parados desde julho e sem uso pelo Android. Só recebem conserto se as verificações falharem.
- **Aviso "Qual versão manter?" desnecessário com dois celulares na mesma conta:** adiado pelo Gabriel em 26/12/2026; volta se incomodar.
- **Busca Bluetooth ampliada do Sport X20:** desnecessária, porque a bateria já é lida pelo canal do próprio fone.

## O que mudou em relação ao roadmap anterior

| Previsto antes | Situação |
| --- | --- |
| 12.5.11 - Busca Bluetooth do Sport X20 | Resolvido por outro caminho nas versões 12.9.1 e 12.9.3 |
| 12.6.0 - Periodização e semanas leves | Não feito; agora é a 13.2.0 |
| 12.7.0 - Modo prova, aquecimento e ritmo | Não feito; a 13.3.0 traz aquecimento e plano de ritmo. O acompanhamento ao vivo na rua fica com o Strava |
| 12.8.0 - Comparações mensais e metas longas | Não feito; ficou para depois da prova |
| 13.0.0 - Consolidação offline | Trocada pelo login Google com dados no Drive, que mantém o uso sem internet |

As versões 12.6.0 a 13.0.0 foram publicadas com outro conteúdo: redesign, animações, auditoria dos exercícios, ícones, bateria do fone e Drive.
