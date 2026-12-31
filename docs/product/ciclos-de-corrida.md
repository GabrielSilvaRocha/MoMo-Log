# Ciclos de corrida

Regras do gerador (`Mo2CyclePlanner`), da semana (`Mo2WeekArranger`) e de como os ciclos são guardados (`Mo2CycleStore`). Tudo roda no aparelho, sem internet e sem IA: os mesmos dados geram sempre o mesmo ciclo.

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

## Dados

- `running_cycle_next`: ciclo guardado até a prova atual passar.
- `running_cycle_archive`: últimos 6 ciclos que saíram do plano.
- `strength_follow_runs`: liga a musculação em volta da corrida.
- `strength_week_days`: semanas com dias decididos ao mudar uma corrida de data.
