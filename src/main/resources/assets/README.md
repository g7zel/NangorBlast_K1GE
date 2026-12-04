# Assets GUI

Nama file harus sama persis (Linux case-sensitive). `GuiView` memuat otomatis
dari classpath `/assets/`.

| File | Dipakai untuk |
|------|----------------|
| `homescreen.png` | Layar awal; teks S/Q sudah ada di gambar |
| `game_over.png` | Layar saat kalah; teks R/Q sudah ada di gambar |
| `player Sprite.png`, `player Sprite-1.png` | Player `@` (animasi 2 frame) |
| `player_red.png` | Player saat terkena hit/invulnerable 1,5 detik |
| `enemy_patrol.png` | Patrol Enemy `E` |
| `enemy_chase.png` | Chase Enemy `C` |
| `hatcling.png` | Hatchling `H` (nama file saat ini; `hatchling.png` juga didukung) |
| `mantis_normal.png` | Boss `B` saat tidak rentan |
| `mantis_vulnerable.png` | Boss `B` saat rentan |
| `tile_wall.png` | Dinding `#` |
| `tile_floor.png` | Lantai `.` |
| `tile_block.png` | Destructible Block `D` |
| `tile_ice.png` | Ice Tile `I` |
| `tile_exit_closed.png` | Pintu `X` saat belum terbuka |
| `tile_exit_open.png` | Pintu `X` saat semua musuh + boss kalah |
| `bomb_natural.png` | Normal Bomb `1` |
| `bomb_pumped.png` | Pumped Bomb `2` |
| `bomb_remote.png` | Remote Bomb `3` |
| `explosion.png` | Area ledakan `*` |
| `powerup_bomb.png` | BOMB_UP `+` (tambah kapasitas bomb) |
| `powerup_fire.png` | FIRE_UP `f` (tambah jangkauan ledakan) |
| `powerup_speed.png` | SPEED_UP `s` |
| `powerup_remote.png` | Remote Detonator `r` |
| `powerup_heart.png` | HEART `h` |
| `fx_telegraph.png` | Warning serangan boss `!` |
| `fx_scythe.png` | Area Scythe Swipe / Wall Crawl `~` |
| `fx_slam.png` | Area Jump Slam `^` |
| `ui_heart.png` | Ikon nyawa di HUD |
| `ui_clock.png` | Ikon waktu di HUD |

Catatan:
- Ganti/ubah isi file dengan nama yang sama; tidak perlu mengubah kode.
- Ukuran bebas; GUI menskalakan ke tile dengan nearest-neighbor (cocok untuk pixel art).
- Jika file tidak ada, GUI memakai placeholder kotak warna + huruf.
