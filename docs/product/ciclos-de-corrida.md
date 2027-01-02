# Ciclos de corrida

Regras do gerador (`Mo2CyclePlanner`), da semana (`Mo2WeekArranger`) das várias provas (`Mo2SeasonPlanner`, `Mo2TuneUps`) e de como os ciclos são guardados (`Mo2CycleStore`). Tudo roda no aparelho, sem internet e sem IA: os mesmos dados geram sempre o mesmo ciclo.

## Distâncias

| Prova | Maior longão | Semana cheia | Redução final | Recuperação depois | Mínimo de semanas |
| --- | --- | --- | --- | --- | --- |
| 5 km | 9 km | 30 km | 7 dias | 1 semana | 6 |
| 10 km | 13 km | 36 km | 10 dias | 1 semana | 8 |
| 13 km | 15 km | 38 km | 10 dias | 1 semana | 8 |
| 21,1 km | 19 km | 44 km | 14 dias | 2 semanas | 10 |
| 42,2 km | 30 km | 58 km | 21 dias | 3 semanas | 16 |

Distâncias no meio ficam em proporção. O mínimo de semanas cresce quando a maior corrida recente é curta.

## Aumento

- O longão sobe no máximo 10%, e nunca mais de 2 km, sobre o maior das últimas 4 semanas.
- A cada 4 semanas, contando da redução para trás, uma é leve, com cerca de 75%.
- Quem corre pouco por semana começa com menos dias, em vez de somar corridas curtas demais.
- Prova a menos de 14 dias do começo é recusada. Prazo menor que o mínimo vira aviso com alternativas.

## Treinos

- Todos os ritmos saem do tempo atual em 5 km. O ritmo de prova usa o mais lento entre a meta e a previsão.
- Um treino forte por semana. O segundo só entra com 5 dias ou mais, 32 km ou mais na semana e longe do longão, do outro forte e da musculação.
- Base: limiar contínuo, subidas e tiros de 400 m. Depois, conforme a prova: tiros curtos e de 1.000 m para 5 km; 1.000 m e limiar para 10 km; limiar, 1.000 m e ritmo de prova até a meia; ritmo de prova e limiar para a maratona.
- A partir de 17 km de prova, os longões da fase específica terminam em ritmo de prova.
- Nos 3 dias antes da prova só há corrida leve, e a véspera é livre.

## Musculação em volta da corrida

1. Pernas nunca no dia de uma corrida, nem dos 3 dias antes até 2 dias depois da prova. A véspera, o dia da prova e o dia seguinte não têm musculação.
2. No dia seguinte ao de pernas, só descanso ou corrida leve, quando couber.
3. Treino forte e longão em dias sem musculação, quando couber.
4. No mesmo dia, a musculação vem antes da corrida.
5. Entre as opções que cumprem as regras, vence a que muda menos dias.

O dia salvo no plano de musculação não é alterado: ele vira a preferência. Sem um dia livre, pernas ficam fora daquela semana, com aviso.

## Várias provas

- **Principal:** cada uma tem a sua preparação, que começa na segunda-feira depois da prova anterior e parte da maior corrida e da maior semana dos 30 dias anteriores. A primeira precisa de 14 dias; entre duas principais, no mínimo 7.
- **Curta antes de longa:** a base da primeira já cresce pensando na segunda, dentro do aumento seguro. A redução continua sendo a da prova mais próxima.
- **Preparo:** substitui o treino forte da semana. A véspera e os dias de descanso (1 até 16 km, 3 até 30 km, 6 acima disso) ficam sem corrida; treino forte a menos de 3 dias vira leve; longão em dia de descanso anda até 3 dias, para não encostar no seguinte, e o treino forte dessa semana sai, deixando o dia livre para pernas; sem um dia assim, o longão sai. Se um longão saiu, os seguintes encurtam para o aumento seguro. Nas 3 semanas seguintes, as corridas leves encurtam quando a semana passaria de 130% da média das duas anteriores.
- **Preparo a menos de 7 dias de uma principal:** corrida em ritmo leve, e não conta para a previsão.
- **Pernas** evitam os 3 dias antes e os 2 dias depois de uma prova de preparo, quando houver outro dia livre. Elas também ficam longe da prova principal que passou, mesmo com o plano já na seguinte.
- **Plano em andamento:** as provas de preparo podem entrar, mudar e sair. O que elas tiram fica guardado e volta. Corridas feitas ou de dias passados nunca mudam.
- **Data da principal:** em um ciclo criado no app, os treinos são refeitos a partir da segunda-feira seguinte. Em plano de fora, ou com a prova perto demais, o plano inteiro anda junto com a data, como antes.

## Ciclo que aprende

- **Teste de 5 km:** no lugar do treino forte de uma semana leve, a 21 dias ou mais da prova principal, 14 de uma prova de preparo e 35 do teste anterior. Sem resultado recente, o primeiro entra logo depois da recuperação. Precisa de uma corrida de 6 km ou mais antes. O ajuste de distância e ritmo do plano não mexe nele.
- **Resultado:** a pessoa confirma o tempo só dos 5 km, que fica no registro da corrida (`five_km_seconds`) e vale como esforço máximo na previsão.
- **Ritmos novos:** um teste ou prova depois do dia em que os ritmos foram decididos, com diferença de 1,5% ou mais no tempo de 5 km, gera uma oferta. Aceita, cada etapa futura passa para o mesmo tipo de ritmo novo, aqui e nos ciclos guardados, e o ajuste manual de velocidade volta a zero.
- **Semanas perdidas:** duas semanas inteiras seguidas, ou mais, com menos da metade dos quilômetros do plano geram a oferta de refazer o ciclo para a mesma prova, a partir do dia. O ponto de partida cai 10% por semana perdida, até 40%.
- Ritmos novos e recálculo valem só em ciclos criados no app; em plano de fora, o teste atualiza a previsão e o ritmo de prova dos longões.

## Dados

- `running_cycle_next`: preparações guardadas até a prova atual passar; as seguintes ficam em `later`.
- `running_cycle_current`: pedido que gerou o plano atual.
- `running_cycle_tune_ups`: provas de preparo do plano atual e os treinos que elas tiraram.
- `running_cycle_tests`: testes marcados pela pessoa e o treino que cada um tirou.
- `running_previous_race_day`: última prova principal, para a musculação da semana seguinte.
- `running_cycle_archive`: últimos 6 ciclos que saíram do plano.
- `strength_follow_runs`: liga a musculação em volta da corrida.
- `strength_week_days`: semanas com dias decididos ao mudar uma corrida de data.
