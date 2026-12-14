# Luminus

<img src="app/src/main/res/drawable-nodpi/luminus_logo.png" alt="Logotipo do Luminus, uma varinha luminosa" width="96">

O Luminus é um aplicativo Android que mede a iluminação ambiente em lux com o sensor de luz do aparelho. O painel acompanha as mudanças em tempo real e sugere atividades adequadas à faixa de iluminação atual.

## Capturas

| Ambiente escuro | Iluminação baixa | Iluminação moderada | Iluminação intensa |
| --- | --- | --- | --- |
| <img src="docs/screenshots/ambiente-escuro.webp" alt="Painel do Luminus em ambiente escuro" width="180"> | <img src="docs/screenshots/iluminacao-baixa.webp" alt="Painel do Luminus com iluminação baixa" width="180"> | <img src="docs/screenshots/iluminacao-moderada.webp" alt="Painel do Luminus com iluminação moderada" width="180"> | <img src="docs/screenshots/iluminacao-intensa.webp" alt="Painel do Luminus com iluminação intensa" width="180"> |

## Recursos

- Medidor com escala logarítmica até 100.000 lux e classificação da iluminação.
- Gráfico dos últimos 60 segundos, com uma amostra por segundo durante a medição ativa, e estatísticas da sessão.
- Pausa para consultar a última leitura, o gráfico e as estatísticas. O gráfico mostra as pausas como interrupções na linha.
- Interface em português, temas claro e escuro e layout adaptado para paisagem e fontes ampliadas.

A leitura depende do sensor de luz do aparelho. O painel indica quando esse sensor está indisponível. As faixas são indicativas e o aplicativo dispensa permissões. O histórico fica em memória, sobrevive à rotação e à troca de tema e reinicia ao fechar a tela ou encerrar o processo.

## Executar

1. Clone este repositório e abra a pasta no Android Studio.
2. Instale a plataforma Android SDK 36.1 pelo SDK Manager e sincronize o Gradle. O projeto usa JDK 21 para o daemon, Gradle 9.4.1 e Android Gradle Plugin 9.2.1.
3. Execute a configuração `app` em um aparelho ou emulador com Android 8.1 (API 27) ou superior.
4. Cubra e descubra o sensor para observar a leitura. Em um emulador compatível, ajuste a iluminação em **Extended controls → Virtual sensors**.

## Testes

No Windows, a partir da raiz do projeto:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
.\gradlew.bat :app:connectedDebugAndroidTest
```

No macOS ou Linux, use `./gradlew` com as mesmas tarefas. A segunda linha exige um aparelho ou emulador conectado. O APK de depuração é gerado em `app/build/outputs/apk/debug/app-debug.apk`.

`LightSessionTest` cobre a lógica da sessão. `DashboardTest` verifica o painel no Android. Para uma verificação manual, varie a iluminação, confira o gráfico e as estatísticas, pause a medição e teste rotação, tema e fonte ampliada.

## Código

O projeto usa Java e layouts XML. `LightSensorMonitor` conecta o sensor ao painel, `LightSession` mantém as amostras e as estatísticas e as Views `LightMeterView` e `LightChartView` desenham o medidor e o gráfico. Veja a [documentação de design](DESIGN.md) para detalhes da interface.
