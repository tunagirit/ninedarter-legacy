# ninedarter legacy

Eski telefonlar ve tabletler için dart skor tutucu: **Android 1.1 – 4.4**. İnternet, hesap ve reklam yok; her şey cihazda kalır.
Android 5 ve üstü için asıl uygulama: [ninedarter](https://github.com/tunagirit/ninedarter)

- 101 / 301 / 501 / 701 / 1001 ve Cricket, 6 oyuncuya kadar, botlar
- Bitiş önerileri, geri alma, istatistik, geçmiş, rövanş
- Küçük ekran, büyük ekran, tablet, yan çevirme; dokunmatik, yön tuşları ve klavye
- Türkçe / İngilizce, koyu / açık görünüm, sesli skor (Android 1.6+)

A darts scorer for old phones and tablets, fully offline. Made by Renstek.

Derleme / build: `./build.sh out.apk` (JDK 17, Android SDK). Kurallar `test/cases.txt` ile asıl uygulamanın Rust kurallarına karşı sınanır.
