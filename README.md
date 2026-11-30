# Monitor de Dados

App Android que mostra o consumo de **dados móveis** onde dá para ver rápido:

- **Barra superior:** um ícone com o total (ex.: `35G` no ciclo ou `1,2G` hoje) e uma notificação fixa com hoje, ciclo, % do plano e dias até renovar.
- **Widget** na tela inicial, com o consumo de hoje, o do ciclo e uma barra do plano.
- **Bloco no centro de controle** (junto do Wi‑Fi e dos Dados móveis), por exemplo "1,20 GB hoje".
- No app: tamanho do plano, dia em que renova, **alertas em 80% e 100%** e lista dos apps que mais gastaram.

Os números vêm do mesmo registro que o Android usa em Configurações → Uso de dados (`NetworkStatsManager`). Funciona no Android 10 ou mais novo (Xiaomi/HyperOS, Samsung, Motorola...).

## Instalar

1. Abra a release [`latest`](../../releases/tag/latest) no celular (logado no GitHub) e baixe o `MonitorDados.apk`.
2. Instale e permita "instalar apps desconhecidos" para o navegador, se o celular pedir.
3. Abra o app → **Liberar acesso ao uso** → ative *Monitor de Dados*.
4. Aceite as notificações. Preencha o plano e o dia de renovação e toque em **Salvar**.

Cada push na `main` gera um APK novo pelo GitHub Actions. Ele instala por cima do anterior porque a assinatura é sempre a mesma.

### Xiaomi / HyperOS
- No app, toque em **Início automático** e ative o Monitor de Dados.
- Toque em **Bateria sem restrições** e permita.
- Se o número não aparecer na barra, ative os ícones de notificação nas configurações da barra de status.
- Widget: segure a tela inicial → Widgets → *Consumo de dados*.
- Bloco: abra o centro de controle → editar → arraste *Consumo de dados*.

## Observações
- Pode haver uma pequena diferença em relação ao contador da Xiaomi: o app usa 1 GB = 1024 MB, e o sistema às vezes demora alguns minutos para registrar o consumo.
- `keystore/debug.keystore` é uma chave só de testes (senha `android`). Para publicar na Play Store, gere uma chave própria e guarde-a fora do repositório.
