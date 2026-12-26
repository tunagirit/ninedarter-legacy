# ninedarter legacy

Eski telefonlar ve tabletler için dart skor tutucu: **Android 1.1 – 4.4**. İnternet, hesap ve reklam yok; her şey cihazda kalır.
Android 5 ve üstü için asıl uygulama: [ninedarter](https://github.com/tunagirit/ninedarter)

- 101 / 301 / 501 / 701 / 1001 ve Cricket, 6 oyuncuya kadar, botlar
- Bitiş önerileri, geri alma, istatistik, geçmiş, rövanş
- Küçük ekran, büyük ekran, tablet, yan çevirme; dokunmatik, yön tuşları ve klavye
- Türkçe / İngilizce, koyu / açık görünüm, sesli skor (Android 1.6+)

A darts scorer for old phones and tablets, fully offline. Made by Renstek.

## Denendi / tried

Her değişiklikte Google'ın eski telefon öykünücülerinde: Android 1.1, 1.5, 1.6 (240×320), 2.1, 2.2 (1024×600 tablet, dik), 2.3, 3.2 (1280×800 tablet, yan), 4.0, 4.1 ve 4.4. Her birinde kurulum, bota karşı 501 ve Cricket, tuşlar ve dokunma, yazılan oyuncu adı, geri alma, uygulama kapatılınca süren maç, Türkçe ve açık görünüm denenir (`test/phone.sh`). Telefonu yan çevirme yalnız 4.4'te denenir.
Gerçek bir Android 2.3 telefonda da denendi, iyi çalışıyor.
Denenmedi: öteki sürümlerde gerçek telefon, Android 1.0 (öykünücüsü yok), ses ve titreşimin kendisi.

On every change, on the computer: the rules against the Rust version, and the pages with a stand-in for Android ([Pages.java](test/com/renstek/ninedarter/legacy/Pages.java)). Then on Google's emulators of the phones above: installing, 501 and Cricket against a bot, keys and touch, a typed name, undo, a match that goes on after the app was closed, Turkish and the light look; turning a phone sideways only on 4.4. Also tried on a real phone with Android 2.3, where it works well. Not tried: real phones with the other versions, Android 1.0 (no emulator), the sound and the vibration themselves.

Derleme / build: `./build.sh out.apk` (JDK 17, Android SDK). Kurallar `test/cases.txt` ile asıl uygulamanın Rust kurallarına karşı sınanır.
