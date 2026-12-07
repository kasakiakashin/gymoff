# GymOff

Diário de treino de academia **100% offline** para Android. Monte suas fichas (A, B, C…), registre carga e repetições série a série e acompanhe a evolução — sem conta, sem anúncios, sem internet na academia.

**[⬇ Baixar o APK (última versão)](https://github.com/kasakiakashin/gymoff/releases/latest)**

| Treino | Exercícios | Calendário |
|---|---|---|
| ![](docs/treino.png) | ![](docs/exercicios.png) | ![](docs/calendario.png) |

## Como usar

1. **Treinar** → *Criar Minha Primeira Ficha* (ou *+ Nova ficha* no topo) → *Adicionar exercício*. Busque pelo nome que você usa na academia ("voadora", "puxada frontal", "leg 45"…), veja a animação e toque em *Adicionar à ficha*.
2. Toque na setinha do card para ver os exercícios da ficha, editar, reordenar ou excluir. Para treinar, toque em *Iniciar Treino*. Ajuste kg/reps com os botões − / + e toque em ✓ ao terminar cada série. O descanso começa sozinho (funciona com a tela apagada, com vibração e som).
3. Toque em **Finalizar** para ver tempo, volume e recordes. O treino aparece no **Calendário**.

Na próxima vez, as séries já vêm preenchidas com o que você fez da última vez (*Último: 10 kg × 8*). Quando bater o topo da faixa de repetições em todas as séries, o app avisa: **"Meta batida! Hora de subir a carga hoje"**.

## Recursos

- **Catálogo com ~760 exercícios** em português, com fotos e animação da execução; busca com apelidos (Voadora = Peck Deck = Fly) e filtros por músculo e equipamento.
- **Exercícios personalizados** com suas próprias fotos (câmera ou galeria).
- **Máquina ocupada**: troca o exercício só no treino de hoje por outro do mesmo grupo muscular; a ficha original não muda.
- **Aquecimento**: séries marcadas como aquecimento não contam para recordes.
- **Timer de descanso** em notificação, com *+15s* e *Pular*.
- **Calendário** com sequência de semanas, treinos por mês e detalhes de cada dia.
- **Backup**: exportar/importar JSON e exportar planilha CSV (abre direto no Excel/Google Planilhas). Fica em *Calendário → ⚙*.
- **Imagens offline**: baixadas em segundo plano (opção "somente Wi-Fi"); depois disso tudo funciona sem internet.

## Instalação

Baixe o `app-debug.apk` na [página de releases](https://github.com/kasakiakashin/gymoff/releases/latest) e abra no celular (permita "instalar apps de fontes desconhecidas"). Requer Android 8.0 ou superior.

## Compilar

Requer JDK 17 e Android SDK 35.

```bash
./gradlew assembleDebug
# APK em app/build/outputs/apk/debug/app-debug.apk
```

## Tecnologia

Kotlin · Jetpack Compose (Material 3) · Navigation Compose · MVVM + Repository com StateFlow · Room · Coil · kotlinx.serialization · Foreground Service para o timer.

Dados dos exercícios e imagens: [free-exercise-db](https://github.com/yuhonas/free-exercise-db) (licença Unlicense / domínio público), com tradução e apelidos em PT-BR.
