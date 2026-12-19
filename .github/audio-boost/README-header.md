<!-- AUDIO-BOOST-README:START -->
> [!IMPORTANT]
> **O que é este repositório?** Este é um fork pessoal do [Jellyfin for Android TV](https://github.com/jellyfin/jellyfin-androidtv) com **Audio Boost**: um controle de amplificação de volume de **0 a +20 dB** durante a reprodução de filmes e séries, persistido entre episódios e reinícios do app.
>
> **Como usar:** durante o vídeo, abra os controles e selecione o ícone de alto-falante com “+”; o ajuste também fica em **Configurações → Reprodução → Avançado**. Em **0 dB** o comportamento original é mantido; acima disso o áudio é decodificado localmente para PCM e amplificado (passthrough Dolby/Atmos fica suspenso enquanto o boost estiver ativo).
>
> **Atualizações:** a cada release oficial, uma automação ([`.github/workflows/volume-boost-release.yml`](.github/workflows/volume-boost-release.yml)) reaplica as alterações do fork sobre a nova versão e publica um APK assinado em [Releases](https://github.com/otomay/jellyfin-androidtv-audioboost/releases). Para instalar/atualizar automaticamente, use o [Obtainium](https://github.com/ImranR98/Obtainium) com a URL `https://github.com/otomay/jellyfin-androidtv-audioboost`.
>
> **Assinatura:** o APK usa uma chave própria deste fork, diferente do app oficial. Se você já tem o Jellyfin oficial instalado, desinstale-o antes de instalar a primeira vez.
>
> **Aviso:** este fork não é afiliado nem endossado pelo projeto Jellyfin.

---
<!-- AUDIO-BOOST-README:END -->
