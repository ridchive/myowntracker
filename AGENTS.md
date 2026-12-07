# AGENTS.md — MyOwnTracker AI Coding Workflow

> Panduan eksekusi untuk AI coding agent (ala **NgodingPakeAI**).  
> **Source of Truth:** [`docs/PRD.md`](docs/PRD.md) & [`docs/TASKS.md`](docs/TASKS.md).

---

## 1. Main Execution Loop (One Task Per Loop)

Jangan pernah memborong seluruh backlog dalam satu kali eksekusi — itu menurunkan kualitas kode. Kerjakan **SATU task pada satu waktu** mengikuti urutan di [`docs/TASKS.md`](docs/TASKS.md):

1. **Baca PRD terlebih dahulu** ([`docs/PRD.md`](docs/PRD.md)) di awal sesi untuk memahami arsitektur, rumus domain, dan kontrak data.
2. **Cari task `[ ]` berikutnya** secara berurutan di [`docs/TASKS.md`](docs/TASKS.md).
3. **Checkpoint Gate:** Jika task berikutnya melewati batas **⛔ CHECKPOINT** (pindah Layer atau pindah Phase), **JANGAN mulai task tersebut**. Laporkan ringkasan layer yang baru selesai, minta pengguna memverifikasi, dan **berhenti menunggu pengguna mengatakan `"lanjut"` / `"continue"`**.
4. **Tandai task sedang dikerjakan:** Ubah status task di [`docs/TASKS.md`](docs/TASKS.md) dari `[ ]` menjadi `[~]`.
5. **Kerjakan HANYA scope task tersebut sampai tuntas:**
   - Pelajari kode & konvensi yang sudah ada sebelum menulis kode baru.
   - Jangan menambah library atau fitur di luar spesifikasi PRD.
   - Jalankan kompilasi / unit test terkait (`./gradlew testDebugUnitTest` atau `./gradlew assembleDebug`) sebelum menutup task.
6. **Tandai selesai:** Ubah status di [`docs/TASKS.md`](docs/TASKS.md) menjadi `[x]` (atau `[!] alasan` jika terblokir), lalu lanjut ke task berikutnya sampai mencapai Checkpoint berikutnya.

---

## 2. Prinsip Frontend-First (Layer Order)

- **Layer 0 (Foundation):** Bangun project scaffold, domain models, pure calculators + unit tests, dan `Fake*Repository` dengan seed data realistis.
- **Layer 1 (UI-First):** Bangun seluruh layar Compose menggunakan `Fake*Repository`. **Jangan** implementasikan Room DAO atau Glance Widget pada Layer 1.
- **Layer 2 (Local Data):** Bangun Room SQLite schema *sync-ready*, DAOs, real repositories, JSON Backup/Restore, lalu tukar binding DI dari `Fake*Repository` → `Room*Repository`.
- **Layer 3 (Widgets & Release):** Bangun seluruh Jetpack Glance Widgets (Habit & To-Do terpisah) beserta Transparent Overlay Dialog Activities, lalu verifikasi build `.apk`.

---

## 3. Hard Rules — Jangan Dilanggar

1. **Pemisahan Modul:** Tab `Habits` dan Tab `Tasks` (To-Do ala TickTick) harus **100% terpisah** di UI maupun di Home Screen Widgets.
2. **Durasi `jam.menit`:** Selalu simpan nilai `DURATION` secara internal sebagai **total menit bulat** (`2.30` = `150`, `1.47` = `107`, total = `257` = `4j 17m`). Validasi menit harus `00–59`. Jangan pernah menjumlahkan `jam.menit` sebagai float desimal!
3. **Aturan Kalender & Threshold:**
   - Awal pekan selalu **Senin – Minggu**.
   - Tanggal harian disimpan sebagai string ISO-8601 (`YYYY-MM-DD`).
   - Warna indikator Target Berjalan: **Hijau `>= 95%`**, **Kuning `70% – 94.9%`**, **Merah `< 70%`**.
   - Persentase capaian **boleh melebihi 100%** (overflow tidak di-cap).
4. **Sync-Ready Schema:** Semua tabel Room wajib memiliki `id` (UUID String), `created_at`, `updated_at`, dan `deleted_at` (soft delete). Jangan gunakan auto-increment integer ID.
5. **Phase 1 Boundaries:**
   - **100% Offline** — jangan tambahkan izin `INTERNET` atau SDK cloud di Phase 1.
   - **Tanpa Local Notification / Reminder** di Phase 1.
   - Input angka/durasi dari Habit Widget dan tambah/edit cepat dari To-Do Widget wajib memakai **Transparent Mini Dialog Activity** di atas home screen, bukan membuka full app.
6. **Widget Auto-Refresh:** Setiap mutasi pada `RoomHabitRepository` / `RoomTaskRepository` wajib memicu `WidgetUpdater` agar Home Screen Widget selalu sinkron.
