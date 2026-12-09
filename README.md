# Treino

App Android pessoal para **musculação e corrida**, com os treinos do relógio (Redmi Watch 6 Lite) importados pelo **Health Connect** via Mi Fitness.

## Instalar no celular

1. Abra a página de [Releases](../../releases/latest) no celular e baixe o arquivo `treino-v1.0.X.apk`.
2. Toque no arquivo baixado. Na primeira vez o Android pede para permitir instalar apps desta fonte (navegador ou gerenciador de arquivos): permita.
3. Para atualizar, baixe o APK mais novo e instale por cima. Os dados são mantidos.

## Ligar o relógio

1. No **Mi Fitness**: Perfil > Dados de terceiros (ou Configurações > Health Connect) e ative o envio para o Health Connect.
2. No **Treino**: Treinar > ⚙ Ajustes > *Conectar ao Health Connect* e conceda todas as permissões.
3. Grave corridas e treinos de força pelo relógio normalmente. Quando o relógio sincronizar com o Mi Fitness, o app importa ao ser aberto (ou em Corridas > *Importar do relógio*).

## O que tem nesta versão

**Musculação**
- Fichas de treino (A/B/C...) com séries, repetições-alvo e descanso por exercício
- Registro rápido de séries: kg, reps e um toque para marcar como feita
- Carga e repetições do último treino ao lado de cada série (e já sugeridas nos campos)
- Cronômetro de descanso automático, com notificação e vibração também com a tela bloqueada
- Biblioteca com ~80 exercícios em português, busca e filtro por músculo, e exercícios personalizados
- Recordes por exercício (maior carga, 1RM estimado) e gráfico de evolução da carga
- Frequência cardíaca e calorias do relógio no treino, quando houver um treino de força gravado no mesmo horário

**Corrida**
- Importação das corridas do relógio: distância, tempo, ritmo, FC média/máxima, calorias, gráfico de FC e desenho do percurso
- Lançamento manual (esteira ou sem relógio)
- Km por semana e resumo do mês

**Geral**
- Histórico único com calendário: academia e corrida juntas, totais por semana
- Funciona offline; dados ficam no celular
- Backup/restauração em JSON e exportação CSV

## Desenvolvimento

Kotlin, Jetpack Compose, Room e Health Connect (`androidx.health.connect:connect-client`). O GitHub Actions gera o APK a cada push na `main` e publica uma release.

```bash
./gradlew assembleDebug
```
