# LiveDeck (Fabric, Minecraft 26.3)

Panel TikTok LIVE di dalam game: chat, top like, request lagu, pemutar MP3/WAV.

## Cara jadikan .jar (gratis, lewat GitHub)
1. Buat repository baru di https://github.com/new
2. Upload SEMUA isi folder ini, termasuk folder `.github` (di komputer folder ini bisa tersembunyi).
   Jika `.github` tidak ikut: Add file > Create new file, beri nama `.github/workflows/build.yml`,
   lalu tempel isi file build.yml.
3. Buka tab Actions, tunggu proses "build" selesai.
4. Buka hasil build, unduh `livedeck-jar`, ekstrak. Pakai `livedeck-1.0.0.jar`.
5. Kalau build merah, salin pesan error-nya dan kirim ke Claude.

## Pasang
- Java Edition 26.3, Fabric Loader 0.20+, Fabric API (26.3).
- Taruh jar di folder `mods`.

## Pakai
- Shift kanan: buka menu (bisa diganti di Controls).
- Musik: taruh file .mp3/.wav di `config/livedeck/music`, lalu klik Muat.
- TikTok: jalankan aplikasi TikFinity di PC yang sama, sambungkan ke akun LIVE kamu.
  Mod otomatis terhubung ke ws://localhost:21213/.
- Request: penonton ketik `!req judul` (atau `req judul`). Lagu diputar otomatis jika
  semua kata cocok dengan nama file.
