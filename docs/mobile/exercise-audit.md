# Auditoria dos exercícios e das trocas

Feita em 2026-12-24, na versão 12.7.3. O catálogo passou de 324 para 291 exercícios.

## Como as trocas funcionam

Cada exercício tem em `exercise_catalog.json` o campo `targets`, com os músculos ou funções que ele treina; o primeiro é o principal. O app só sugere trocas entre exercícios com um alvo em comum, sem limite de quantidade. Vêm primeiro os que têm o mesmo alvo principal, movimento e região. O teste `Mo2ExerciseCatalogAuditTest` protege essas regras.

Exercícios unidos ficam em `mergedIds`, e nomes antigos em `aliases`. Plano, favoritos, cargas e registros que usam o ID ou nome antigo passam a apontar para o exercício que ficou, e a busca também encontra o nome antigo.

## Repetidos que foram unidos

| Ficou | Unidos |
| --- | --- |
| EX0035 Afundo lateral | EX0158 Passada lateral |
| EX0038 Cossack squat | EX0155 Cossack squat |
| EX0045 Farmer walk | EX0015 Farmer walk; EX0297 Farmer walk |
| EX0053 Rosca inversa com barra | EX0043 Rosca inversa |
| EX0059 Rosca inclinada com halteres | EX0060 Rosca no banco inclinado unilateral |
| EX0069 Rosca direta com halteres | EX0072 Rosca simultânea com halteres |
| EX0071 Rosca direta na polia | EX0070 Rosca no cabo com barra W |
| EX0103 Barra fixa supinada (chin-up) | EX0104 Chin-up |
| EX0105 Pulldown com braços retos (pullover na polia) | EX0108 Pullover na polia |
| EX0107 Pullover na máquina | EX0208 Pullover na máquina |
| EX0117 Puxada alta com triângulo | EX0121 Puxada frente pegada fechada; EX0122 Puxada frente pegada neutra |
| EX0118 Puxada alta unilateral no cabo | EX0106 Pulldown unilateral |
| EX0125 Remada baixa com barra reta | EX0127 Remada baixa pegada aberta |
| EX0132 Remada máquina articulada | EX0131 Remada máquina aberta |
| EX0141 Remada unilateral com halter | EX0140 Remada serrote |
| EX0149 Coice de glúteo na polia | EX0150 Extensão de quadril em pé na polia; EX0151 Glute kickback no cabo |
| EX0179 Push press | EX0090 Push press |
| EX0191 Face pull | EX0296 Face pull |
| EX0218 Peck deck (voador) | EX0220 Voador peitoral |
| EX0224 Supino reto na máquina | EX0221 Chest press horizontal |
| EX0234 Supino inclinado na máquina | EX0231 Chest press inclinado |
| EX0253 Good morning | EX0111 Good morning |
| EX0254 Kettlebell swing | EX0081 Kettlebell swing |
| EX0263 Agachamento goblet | EX0080 Goblet squat |
| EX0268 Cadeira extensora bilateral | EX0269 Cadeira extensora com pausa |
| EX0273 Agachamento hack | EX0275 Hack squat |
| EX0282 Afundo reverso | EX0153 Afundo reverso |
| EX0287 Step-up | EX0159 Step-up alto |
| EX0309 Flexão diamante | EX0239 Flexão diamante |
| EX0315 Tríceps barra reta na polia | EX0314 Tríceps barra V na polia |

## Nomes corrigidos

| ID | Antes | Agora |
| --- | --- | --- |
| EX0071 | Rosca no cabo com barra reta | Rosca direta na polia |
| EX0103 | Barra fixa supinada | Barra fixa supinada (chin-up) |
| EX0105 | Pulldown com braços retos | Pulldown com braços retos (pullover na polia) |
| EX0112 | Hiperextensão lombar | Extensão lombar no banco romano |
| EX0124 | Remada T-bar | Remada cavalinho com barra (T-bar) |
| EX0129 | Remada cavalinho | Remada cavalinho com apoio no peito |
| EX0133 | Remada sentado na máquina | Remada na máquina pegada neutra |
| EX0154 | Agachamento sumô | Agachamento sumô com halter |
| EX0192 | Remada alta para posterior de ombro | Remada para deltoide posterior na polia |
| EX0197 | Scaption raise | Elevação no plano escapular (scaption) |
| EX0218 | Peck deck | Peck deck (voador) |
| EX0226 | Chest press declinado | Supino declinado na máquina |
| EX0227 | Flexão declinada | Flexão declinada (pés elevados) |
| EX0241 | Flexão inclinada | Flexão inclinada (mãos elevadas) |
| EX0252 | Extensão lombar com foco em posterior | Extensão de quadril no banco romano |
| EX0267 | Agachamento sumô | Agachamento sumô com barra |
| EX0281 | Afundo parado | Afundo parado com halteres |
| EX0284 | Avanço caminhando | Passada caminhando |
| EX0285 | Passada | Afundo à frente |
| EX0286 | Split squat | Afundo parado com barra |
| EX0295 | Snatch grip shrug | Encolhimento com pegada aberta (snatch grip) |
| EX0308 | Coice unilateral na polia | Coice de tríceps unilateral na polia |
| EX0312 | Tríceps banco máquina | Mergulho na máquina |

## Mudança de grupo

| ID | Exercício | Antes | Agora |
| --- | --- | --- | --- |
| EX0093 | Afundo no TRX | Corpo todo/Funcional | Quadríceps |
| EX0094 | Agachamento no TRX | Corpo todo/Funcional | Quadríceps |
| EX0095 | Flexão no TRX | Corpo todo/Funcional | Peito |
| EX0096 | Pike no TRX | Corpo todo/Funcional | Abdômen/Core |
| EX0097 | Prancha no TRX | Corpo todo/Funcional | Abdômen/Core |
| EX0098 | Remada no TRX | Corpo todo/Funcional | Costas |
| EX0115 | Reverse hyper | Costas | Glúteos |
| EX0198 | Y-raise | Ombros | Trapézio |
| EX0209 | Pullover no cabo | Peito | Costas |
| EX0240 | Flexão fechada | Peito | Tríceps |
| EX0267 | Agachamento sumô com barra | Quadríceps | Glúteos |
| EX0298 | High pull | Trapézio | Corpo todo/Funcional |

## Exercícios por alvo

| Alvo | Exercícios |
| --- | --- |
| `abdominal_inferior` | L-sit; Abdominal canivete; Abdominal remador; Abdominal infra no solo; Dragon flag; Elevação de joelhos na paralela; Elevação de pernas na paralela; Elevação de pernas no banco; Elevação de pernas suspenso na barra; Reverse crunch; Pike no TRX |
| `adutores` | Adução com elástico; Adução de quadril na polia; Afundo lateral; Cadeira adutora; Copenhagen plank; Cossack squat |
| `biceps` | Rosca Zottman; Rosca Bayesian na polia; Rosca inclinada com halteres; Rosca Scott com barra W; Rosca Scott com halter; Rosca Scott na máquina; Rosca concentrada; Rosca spider; Rosca alternada; Rosca direta com barra W; Rosca direta com barra reta; Rosca direta com halteres; Rosca direta na polia; Rosca 21; Rosca alta no cabo bilateral; Rosca concentrada no cabo; Rosca unilateral na polia |
| `braquial_braquiorradial` | Rosca Zottman; Rosca inversa com barra; Rosca inversa no cabo; Rosca martelo com halteres; Rosca martelo cruzada; Rosca martelo na corda |
| `condicionamento_superior` | Battle rope; Medicine ball slam; Sled pull |
| `core_antiextensao` | Ab wheel rollout; Body saw; Dead bug; Hollow hold; Prancha com toque no ombro; Prancha frontal; Bird dog; Mountain climber; Dragon flag; Pike no TRX; Prancha no TRX |
| `corpo_pernas_empurrar` | Burpee; Wall ball; Clean and press; Thruster |
| `costas_remada` | Remada no TRX; Remada alta para dorsal na polia; Remada cavalinho com barra (T-bar); Remada baixa com barra reta; Remada baixa com triângulo; Remada baixa unilateral; Remada cavalinho com apoio no peito; Remada invertida; Remada máquina articulada; Remada na máquina pegada neutra; Remada Pendlay; Remada curvada com barra; Remada curvada supinada; Remada landmine unilateral; Remada no Smith; Remada no banco inclinado com halteres; Remada unilateral com halter |
| `deltoide_anterior` | Elevação frontal com anilha; Elevação frontal com barra; Elevação frontal com halteres; Elevação frontal na polia; Elevação frontal unilateral; Arnold press; Desenvolvimento com halteres; Desenvolvimento militar com barra; Desenvolvimento na máquina; Desenvolvimento no Smith; Desenvolvimento sentado com halteres; Desenvolvimento unilateral com halter; Landmine press; Push press |
| `deltoide_lateral` | Elevação lateral com elástico; Elevação lateral com halteres; Elevação lateral inclinada; Elevação lateral na máquina; Elevação lateral na polia; Elevação lateral sentado; Elevação lateral unilateral; Elevação no plano escapular (scaption); Remada alta com barra; Remada alta na polia |
| `deltoide_posterior` | Crucifixo inverso com halteres; Crucifixo inverso na polia; Crucifixo inverso no banco inclinado; Crucifixo inverso no peck deck; Face pull; Remada para deltoide posterior na polia |
| `dorsais` | Barra fixa assistida; Barra fixa com elástico; Barra fixa pegada neutra; Barra fixa pronada; Barra fixa supinada (chin-up); Pulldown com braços retos (pullover na polia); Pullover na máquina; Remada alta para dorsal na polia; Puxada alta com corda; Puxada alta com triângulo; Puxada alta unilateral no cabo; Puxada articulada na máquina; Puxada frente pegada aberta; Puxada frente pegada supinada; Pullover no cabo |
| `extensao_ombro` | Pulldown com braços retos (pullover na polia); Pullover na máquina; Pullover com halter; Pullover no cabo |
| `extensores_cervicais` | Extensão cervical com anilha |
| `extensores_punho` | Extensão de punho com barra; Extensão de punho com halteres; Wrist roller |
| `flexores_cervicais` | Flexão cervical com anilha |
| `flexores_laterais_cervicais` | Inclinação lateral cervical com resistência |
| `flexores_punho` | Rosca de punho com barra; Rosca de punho com halteres; Wrist roller |
| `gastrocnemio` | Panturrilha em pé na máquina; Panturrilha em pé no Smith; Panturrilha no hack; Panturrilha no leg press; Panturrilha unilateral com halter |
| `gluteo_composto` | Agachamento sumô com halter; Leg press pés altos; Levantamento terra sumô; Agachamento sumô com barra |
| `gluteo_maximo` | Reverse hyper; Coice de glúteo na máquina; Coice de glúteo na polia; Glúteo quatro apoios com caneleira; Elevação pélvica unilateral; Frog pump; Glute bridge com barra; Hip thrust com barra; Hip thrust na máquina; Hip thrust no Smith; Extensão de quadril no banco romano; Kettlebell swing; Pull-through no cabo |
| `gluteo_medio` | Abdução com elástico; Abdução de quadril na polia; Abdução lateral deitado; Cadeira abdutora; Caminhada lateral com miniband; Clamshell |
| `levantamento_terra` | Levantamento terra convencional; Rack pull; Levantamento terra sumô |
| `lombar` | Extensão lombar na máquina; Extensão lombar no banco romano; Levantamento terra convencional; Rack pull; Good morning |
| `obliquos` | Prancha com toque no ombro; Abdominal bicicleta; Landmine rotation; Pallof press; Prancha lateral; Rotação de tronco na máquina; Russian twist; Woodchop no cabo; Suitcase carry |
| `pegada` | Dead hang; Farmer walk; Hand gripper; Pinça com anilhas; Segurada isométrica na barra |
| `peitoral_inferior` | Crossover alto para baixo; Crucifixo declinado com halteres; Supino declinado na máquina; Mergulho nas paralelas com ênfase em peito; Supino declinado com barra; Supino declinado com halteres; Flexão inclinada (mãos elevadas) |
| `peitoral_medio` | Flexão no TRX; Crossover horizontal; Crucifixo no cabo; Crucifixo reto com halteres; Peck deck (voador); Squeeze press com halteres; Supino reto com barra; Supino reto com halteres; Supino reto na máquina; Supino reto no Smith; Flexão com apoio nos joelhos; Flexão com elástico; Flexão de braços tradicional; Flexão inclinada (mãos elevadas) |
| `peitoral_superior` | Crossover baixo para cima; Crucifixo inclinado com halteres; Crucifixo inclinado no cabo; Flexão declinada (pés elevados); Supino inclinado com barra; Supino inclinado com halteres; Supino inclinado na máquina; Supino inclinado no Smith |
| `posterior_joelho` | Cadeira flexora; Flexora com bola suíça; Flexora em pé; Flexora unilateral; Leg curl com slider; Mesa flexora; Nordic curl |
| `posterior_quadril` | Levantamento terra convencional; Reverse hyper; Extensão de quadril no banco romano; Good morning; Kettlebell swing; Levantamento terra romeno; Levantamento terra romeno unilateral; Pull-through no cabo; Stiff com barra; Stiff com halteres |
| `potencia_olimpica` | Clean; Clean and press; Power clean; Power snatch; Snatch; High pull |
| `potencia_pernas` | Box jump; Sled push; Wall ball; Thruster |
| `pronadores` | Pronação de antebraço com halter |
| `quadriceps` | Afundo no TRX; Agachamento no TRX; Agachamento sumô com halter; Leg press pés altos; Agachamento Zercher; Agachamento com calcanhar elevado; Agachamento frontal; Agachamento goblet; Agachamento landmine; Agachamento livre com barra; Agachamento no Smith; Agachamento sumô com barra; Cadeira extensora bilateral; Cadeira extensora unilateral; Sissy squat; Spanish squat; Agachamento hack; Belt squat; Leg press 45°; Leg press horizontal; Leg press vertical; Pendulum squat; Afundo no Smith; Afundo parado com halteres; Afundo reverso; Agachamento búlgaro; Passada caminhando; Afundo à frente; Afundo parado com barra; Step-up |
| `reto_abdominal` | Abdominal bicicleta; Abdominal canivete; Abdominal crunch na máquina; Abdominal crunch na polia; Abdominal crunch no solo; Abdominal remador; Abdominal supra no banco; Sit-up |
| `rotadores_externos` | Cuban press; Rotação externa com halter; Rotação externa no cabo |
| `rotadores_internos` | Rotação interna no cabo |
| `soleo` | Panturrilha no leg press com joelhos flexionados; Panturrilha sentada com halteres; Panturrilha sentada na máquina |
| `supinadores` | Supinação de antebraço com halter |
| `tibial_anterior` | Dorsiflexão com elástico; Elevação tibial na parede; Tibial raise na máquina |
| `trapezio_inferior` | Crucifixo inverso no banco inclinado; Face pull; Y-raise |
| `trapezio_superior` | Encolhimento com barra; Encolhimento com halteres; Encolhimento na máquina; Encolhimento no Smith; Encolhimento com pegada aberta (snatch grip); Remada alta com barra; Remada alta na polia |
| `triceps` | Flexão fechada; Extensão de tríceps acima da cabeça na corda; Extensão de tríceps acima da cabeça no cabo unilateral; Tríceps francês bilateral com halter; Tríceps francês com barra W; Tríceps francês unilateral com halter; Coice de tríceps com halter; Coice de tríceps no cabo; Coice de tríceps unilateral na polia; Flexão diamante; Mergulho nas paralelas com ênfase em tríceps; Mergulho no banco; Mergulho na máquina; Tríceps máquina; Tríceps barra reta na polia; Tríceps corda na polia; Tríceps pegada supinada na polia; Tríceps unilateral na polia; JM press; Supino fechado; Tate press; Tríceps testa com barra W; Tríceps testa com halteres; Tríceps testa no cabo |

## Sem troca automática

Não há outro exercício no catálogo para o mesmo músculo; a troca manual continua disponível: Pronação de antebraço com halter; Supinação de antebraço com halter; Rotação interna no cabo; Extensão cervical com anilha; Flexão cervical com anilha; Inclinação lateral cervical com resistência.
