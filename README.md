# yt-dlp Yakalayıcı (Android)

YouTube, Instagram, TikTok, X ve daha yüzlerce siteden **video, ses, fotoğraf ve altyazı** indiren Android uygulaması.
X tweetlerini de görsel ya da tweet çerçeveli video olarak indirip kopyalayabilir.

## Kurulum
[**Releases**](../../releases/latest) sayfasından en son `.apk` dosyasını telefona indirip aç.
"Bilinmeyen kaynaklardan yükleme" izni isterse ver. Uygulama yeni sürüm çıkınca kendisi haber verir.

## Kullanım
- Instagram / X / YouTube / TikTok'ta **Paylaş → yt-dlp ile indir**: panel alttan açılır.
- Ya da linki kopyalayıp uygulamayı aç: panodaki linki kendisi önerir.
- Sekmeler: 🎬 Video · 🎵 Ses · 🖼️ Fotoğraf · 💬 Altyazı · 𝕏 Tweet

## Nasıl derleniyor
`main` dalına her gönderimde GitHub Actions APK'yı derler ve yeni bir sürüm yayınlar.
İçinde [youtubedl-android](https://github.com/JunkFood02/youtubedl-android) (yt-dlp + ffmpeg) ve [gallery-dl](https://github.com/mikf/gallery-dl) kullanılır.
