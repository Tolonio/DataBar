# Monitor de Dados

**See your mobile data usage at a glance — in the status bar, on a home-screen widget and in Quick Settings.**
Free, open source, no ads, and **no internet permission at all**.

**Veja o consumo de dados móveis sem abrir as configurações — na barra superior, num widget e no centro de controle.**
Grátis, código aberto, sem anúncios e **sem permissão de internet**.

[⬇️ Download APK](../../releases/tag/latest) · Android 10+ · Feito/tested on Xiaomi Redmi (HyperOS), works on any Android

---

## Por que / Why

Phones like Xiaomi (HyperOS) show only the *speed* in the status bar — the amount you've already used this month is buried in Settings → Data usage. This app puts that number where you can see it.

O HyperOS mostra só a *velocidade* na barra; o total gasto no mês fica escondido em Configurações → Uso de dados. Este app põe esse número à vista.

## Recursos / Features

| | |
|---|---|
| 🔢 **Barra superior** | Ícone com o total (`35G` no ciclo ou `1,2G` hoje) + notificação fixa com hoje, ciclo, % do plano e dias até renovar |
| 🧩 **Widget** | Hoje, ciclo e barra do plano na tela inicial |
| ⚡ **Bloco no centro de controle** | "1,20 GB hoje" ao lado do Wi‑Fi e dos Dados móveis |
| ⭕ **Tela principal** | Anel do plano, previsão para o fim do ciclo, gráfico dos últimos 7 dias e ranking de apps com ícone |
| 🔔 **Alertas** | Aviso em 80% e 100% do plano |
| 📅 **Ciclo do plano** | Escolha o tamanho do plano e o dia em que ele renova |

- **Status-bar counter**: a live icon with your cycle or daily total, plus an ongoing notification with details.
- **Home-screen widget** and **Quick Settings tile**.
- **Main screen**: plan ring, end-of-cycle forecast, 7-day chart, per-app ranking with icons.
- **80% / 100% alerts**, custom plan size and billing day.

## Privacidade / Privacy

O app lê os mesmos números que o Android já guarda (`NetworkStatsManager`) e **não tem permissão de internet**: nada sai do celular. Ele pede só o *Acesso ao uso* (para ler o consumo) e notificações.

The app reads the counters Android already keeps (`NetworkStatsManager`) and **does not request the INTERNET permission** — nothing leaves your phone. It only needs *Usage access* and notifications.

## Instalar / Install

1. Baixe o `MonitorDados.apk` da [release mais recente](../../releases/tag/latest) e instale.
2. Abra o app → **Liberar acesso ao uso** → ative *Monitor de Dados*.
3. Toque na ⚙️, informe o plano (GB) e o dia de renovação.

**Pelo PC (Windows):** com o celular no cabo e a depuração USB ligada, rode `instalar-no-celular.bat`. Ele instala o app e já libera as permissões.

### Ativar o modo desenvolvedor (para instalar pelo PC)

A opção vem escondida. Só precisa fazer uma vez:

1. **Configurações → Sobre o telefone.**
2. Toque **7 vezes seguidas** em **Versão do HyperOS** (Xiaomi) ou **Número da versão** (outras marcas; na Samsung fica em *Informações do software*). No fim aparece "Você agora é um desenvolvedor".
3. Abra **Opções do desenvolvedor**: no Xiaomi em *Configurações → Configurações adicionais*; nas outras marcas em *Configurações → Sistema*.
4. Ative **Depuração USB**. No Xiaomi, ative também **Instalar via USB**. Ele pode pedir que você esteja logado na conta Mi e com os dados móveis ligados.
5. Conecte o cabo e, quando o celular perguntar **"Permitir depuração USB?"**, marque *Sempre permitir* e toque em **Permitir**.

**Enabling developer mode (to install from a PC):** Settings → About phone → tap *OS version* / *Build number* 7 times → open *Developer options* (Xiaomi: Additional settings; others: System) → turn on **USB debugging** (Xiaomi: also **Install via USB**) → plug in the cable and allow the prompt.

### Xiaomi / HyperOS
Ative **Início automático** e deixe a bateria do app **Sem restrições** (há botões para isso nos ajustes do app); senão o sistema fecha o app e o número para de atualizar. Se o número não aparecer na barra, ative os ícones de notificação nas configurações da barra de status.

## Compilar / Build

Kotlin puro, sem bibliotecas além do Android SDK.

```bash
./gradlew assembleRelease
```

Cada push na `main` gera o APK pelo GitHub Actions e atualiza a release `latest`.
Every push to `main` builds the APK on GitHub Actions and updates the `latest` release.

> A pequena diferença em relação ao contador do sistema é normal: o app usa 1 GB = 1024 MB.

## Contribuir / Contributing

Issues e pull requests são bem-vindos — especialmente traduções e testes em outras marcas (Samsung, Motorola, Pixel).
Issues and PRs welcome — especially translations and testing on other brands.

## Licença / License

[MIT](LICENSE) © João Antônio Toledo Rodrigues
