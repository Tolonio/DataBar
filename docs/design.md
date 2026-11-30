# Monitor de Dados — design

**Por quê:** o HyperOS mostra só a velocidade na barra, e o total gasto fica escondido em Configurações → Uso de dados. A ideia é ver o consumo em um relance.

**O que faz:** número na barra superior (notificação fixa com ícone desenhado), widget na tela inicial e bloco no centro de controle. Tudo lê `NetworkStatsManager.querySummaryForDevice(TYPE_MOBILE)`, que é a mesma fonte das configurações e já inclui hotspot e apps excluídos.

**Decisões:**
- Kotlin nativo, sem bibliotecas além do SDK; minSdk 29 (dispensa ler o ID do chip); target 35.
- Serviço em primeiro plano (`specialUse`) atualiza a cada 60 s e quando a tela liga. O bloco atualiza ao abrir a cortina; o widget recebe as atualizações do serviço.
- Ciclo pelo dia de renovação configurável; alertas uma vez por ciclo em 80% e 100%.
- Sem Android SDK no ambiente de desenvolvimento: o build roda no GitHub Actions, que publica o APK na release `latest`.

**Fora do escopo:** bloquear apps e consumo de Wi‑Fi.
