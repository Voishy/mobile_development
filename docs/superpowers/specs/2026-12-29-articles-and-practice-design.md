# Rancangan: artikel utuh dan latihan biasa

2026-12-29. Disetujui Nabiel. Rencana kerja: `docs/superpowers/plans/2026-12-29-articles-and-practice.md`. Gambarnya tidak ada di repo ini.

## Alasan
Fitur 2023 dipertahankan gagasannya, bukan ditafsir ulang. Artikel harus terasa seperti artikel. Sekarang artikel berupa daftar kalimat, dan Latihan memotongnya di kalimat kelima.

## Yang dibuat
1. **Artikel.** Delapan bacaan baru, sekitar 80 kata (A1) sampai 250 kata (B2), dalam paragraf, dengan lama baca. Dua per level. Ditulis Claude, diperiksa Nabiel. Tidak disebut artikel 2023, karena teks aslinya sudah tidak ada.
2. **Kata sulit.** 5 sampai 10 per artikel, bergaris titik-titik. Ketuk: popup kecil berisi arti Indonesia, satu penjelasan pendek, dan Dengar.
3. **Latih per kalimat.** Tetap di artikel. Kalimat aktif disorot, dan suara direkam per kalimat. Pengguna bisa berhenti dan melanjutkan. Artikel selesai kalau semua kalimatnya pernah dinilai, seperti sekarang.
4. **Museum Voishy.** Satu artikel khusus dengan pidato 2023 tanpa perubahan dan cerita singkatnya. Interaktif seperti artikel lain. Pidatonya hanya muncul di sini.
5. **Latihan biasa.** Kalimat sehari-hari per tema dengan tombol "Kalimat lain", tidak lagi dari artikel. 53 kalimat yang sekarang ada dipakai di sini.
6. **US / UK / AUS.** Pilihan nuansa di Latihan biasa, awalnya US. Kosakata dan situasinya berbeda, misalnya elevator dan lift. Hanya kata yang ada di kamus model. Contoh memakai suara negara itu kalau terpasang; kalau tidak, suara Inggris yang ada. Aplikasi menulis bahwa skor beta memakai pengucapan Amerika.

## Tidak sekarang (backlog)
- Menilai aksen UK dan AUS: butuh pengucapan tambahan dan pemeriksaan model.
- Kata di luar kamus: arvo, brekkie, cuppa.
- Paragraf dan kata sulit untuk artikel dari server. Sementara itu artikel server tampil sebagai satu paragraf tanpa popup.

## Batas
- Satu rekaman paling lama 14 detik, satu kalimat paling banyak 30 kata.
- Kata yang tidak ditandai tidak pernah disebut benar. Skor selalu "beta". Tidak ada warna merah.
- TalkBack bisa membaca paragraf, membuka kata sulit, dan memilih kalimat.
- "Latih lagi" tetap menemukan kalimat, dari artikel atau Latihan biasa.

## Cara yang dipertimbangkan
| Cara | Akibat | |
|---|---|---|
| Artikel utuh, latihan di layar yang sama | Konteks tidak hilang; layar rekam berubah | **Dipilih Nabiel** |
| Tombol pindah Baca / Latihan | Satu tampilan tambahan untuk dirawat | Tidak |
| Tetap daftar kalimat | Tanpa kerja tambahan, tetapi bukan artikel | Tidak |

## Usulan Claude
- Dikerjakan sesudah Tugas 11, karena keduanya mengubah layar rekam, dan sebelum uji ponsel (13A). Dua PR: isi dan artikel, lalu Latihan biasa.
- Sekitar sepuluh kalimat khusus per negara, ditambah kalimat umum yang dipakai bersama.
- Bentuk penyimpanan paragraf dan kalimat latihan diserahkan ke pembuat rencana.
