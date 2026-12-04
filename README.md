# Nangor Blast

Game Bomberman berbasis CLI (Java) untuk Tugas Besar IF2010 Pemrograman Berorientasi Objek 2026/2027.
**Kelompok D** - map **White Glacier** (boss Mantis, Ice Tile).

## Kebutuhan
- JDK 17 atau lebih baru
- Apache Maven 3.9+
- GNU Make

## Kompilasi dan menjalankan
```bash
make build     # compile
make test      # unit test
make run       # build jar lalu jalankan game (CLI)
make gui       # jalankan GUI placeholder (Swing)
make clean     # hapus hasil build
```
Alternatif tanpa Make: `mvn package && java -jar target/nangor-blast.jar`.
GUI placeholder: `java -jar target/nangor-blast.jar --gui`. Sprite dibaca otomatis dari `src/main/resources/assets/` (daftar nama di folder itu).

Untuk testing, `make run-slow` / `make gui-slow` memperlambat gerak musuh menjadi 0.5x. Nilai bisa diatur lewat properti `-Dnangor.enemySpeedMultiplier=0.25`.
`make run-easy` / `make gui-easy` memberi nyawa tak terbatas, mempercepat fuse bomb 2x, memperlambat Hatchling (0.25x kecepatan asli), dan membatasi maksimal 2 Hatchling aktif, sementara Boss Mantis tetap ada. Untuk mematikan boss, tambahkan `-Dnangor.disableBoss=true`; untuk menghilangkan Hatchling, `-Dnangor.maxHatchlings=0`.
Fuse bisa diatur lewat `-Dnangor.fuseScale=3.0` (3x lebih cepat; default 1.0 sesuai spek).

## Struktur repo
| Path | Isi |
|------|-----|
| `src/main/java/nangorblast` | Kode program (core, model, controller, view, ...) |
| `src/test/java` | Unit test |
| `config/maps` | Layout map yang dimuat program |
| `doc` | Dokumen PDF (buklet, class diagram, log activity) |
| `spec` | Spesifikasi tugas besar |

## Pembagian tugas
| Anggota | NIM | Fitur | Branch |
|---------|-----|-------|--------|
| Jason Samuel | 18223091 | F05 Enemy & Boss Mantis | `feature/f05-mantis` |
| Tristan Anthony Wijaya | 18225045 | F00 Inisialisasi, F06 Power-Up, F07 Map | `feature/f00-map-init`, `feature/f06-powerup`, `feature/f07-ice` |
| Fayza Kamilia | 18225097 | F01 Player, F08 Score, F09 Game Flow | `feature/f01-player`, `feature/f01-controller`, `feature/f08-score`, `feature/f09-game-flow` |
| Omerio Orlando Manalu | 18225117 | F02 Bomb, F03 Explosion, F04 Block | `feature/f02-bomb`, `feature/f03-explosion`, `feature/f04-block` |

## Kontrol
| Tombol | Aksi |
|--------|------|
| `WASD` / panah | Gerak |
| `B` | Pasang bomb jenis yang dipilih |
| `1` / `2` / `3` | Pilih Normal / Pumped / Remote Bomb |
| `Q` | Detonate seluruh Remote Bomb |
| `P` | Pause / lanjut |
| `R` | Restart (saat pause atau game selesai) |
| `M` | Kembali ke menu (saat pause atau game selesai) |

## Status fitur
| Kode | Fitur | Status |
|------|-------|--------|
| F00 | Inisialisasi & validasi map | Selesai |
| F01 | Player | Selesai |
| F02 | Bomb (Normal, Pumped, Remote) | Selesai |
| F03 | Explosion | Selesai |
| F04 | Block | Selesai |
| F05 | Enemy & Boss Mantis | Selesai |
| F06 | Power-Up | Selesai |
| F07 | Map White Glacier (Ice Tile) | Selesai |
| F08 | Score | Selesai |
| F09 | Game flow (menu, pause, win/lose) | Selesai |
| B01-B05 | Bonus | Belum dipilih |

## Perilaku musuh
Kecepatan dan pola patroli ditentukan bebas sesuai spek, dengan nilai yang dipakai saat ini:

- **Normal Enemy (5 per map):** kecepatan dasar `0.4` (bergerak satu tile setiap 1250 ms) dan diam 4 detik di awal ronde. Tiga bertipe **Patrol** (berjalan lurus dan berbalik saat terhalang) dan dua bertipe **Chase** (spawn di sisi jauh; mengejar player bila jarak Manhattan ≤ 3 tile, kembali ke posisi home bila player menjauh).
- **Hatchling:** dipanggil Mantis lewat serangan Spiderling; kecepatan `0.4` (satu tile setiap 1250 ms) dan tidak memberi score. Fase 1 memanggil 3 Hatchling, fase 2 memanggil 4. Hatchling tidak menghilang sendiri dan harus dikalahkan.
- **Boss Mantis:** 8 HP, cooldown 5 detik, warning 1 detik sebelum serangan, rentan 4 detik setelah Scythe Swipe atau Jump Slam. Pumped Bomb memberi 2 damage, jenis lain 1 damage, dan hanya saat rentan. Mantis baru memulai serangan jika jarak Manhattan ke player ≤ 5 tile.
- **Syarat menang:** seluruh Normal Enemy **dan Hatchling** serta Boss harus dikalahkan, lalu player mencapai pintu keluar `X`.

Layout map mengikuti spek F07.3.4 White Glacier (14×10).

Alur kerja Git ada di [CONTRIBUTING.md](CONTRIBUTING.md).
