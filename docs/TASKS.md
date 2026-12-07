# Task Breakdown — MyOwnTracker (NgodingPakeAI Workflow)

> **Source of Truth:** [PRD.md](./PRD.md)  
> **Metodologi:** One task per loop • Phase → Layer (UI/Frontend-First dengan Mock → Local Data/Room → Widgets & Release) → Feature/Page → Atomic Task • Wajib berhenti di setiap **⛔ CHECKPOINT** untuk verifikasi pengguna sebelum lanjut ke layer berikutnya.

## Legenda Status
- `[ ]` **Todo** — Belum dikerjakan
- `[~]` **Doing** — Sedang dikerjakan (hanya boleh 1 task aktif dalam satu waktu!)
- `[x]` **Done** — Selesai & terverifikasi
- `[!]` **Blocked** — Tertahan (tulis alasannya di samping task)

---

## PHASE 1 — Full Offline Native Android App (`.apk`)

### Layer 0: Foundation, Domain Models & Contracts

#### Feature: `foundation`
- [x] **`p1/foundation/init-android-project`** — Inisialisasi project Native Android (Kotlin, Gradle Kotlin DSL, Jetpack Compose Material 3, Hilt, Room, Glance, Kotlinx Serialization, `java.time` desugaring jika perlu).
  - **Done when:** `./gradlew assembleDebug` sukses dan struktur package (`core`, `domain`, `data`, `ui`, `widget`) siap.
- [x] **`p1/foundation/setup-theme-and-tokens`** — Buat Material 3 Theme (Light/Dark/System) + Design Tokens warna status Habit (Hijau `>=95%`, Kuning `70–94.9%`, Merah `<70%`) dan warna Priority TickTick (`HIGH` merah, `MEDIUM` kuning, `LOW` biru, `NONE` abu-abu).
  - **Done when:** `Theme.kt`, `Color.kt`, dan `Type.kt` tersedia dan terpakai di `MainActivity`.
- [x] **`p1/foundation/define-domain-models-and-contracts`** — Definisikan seluruh Domain Models (sync-ready: UUID, `createdAt`, `updatedAt`, `deletedAt`) dan interface Repository (`HabitRepository`, `TaskRepository`, `BackupRepository`) sesuai [PRD Bagian 9 & 10](./PRD.md).
  - **Done when:** Semua model & interface terkompilasi bersih tanpa ketergantungan ke Room.
- [x] **`p1/foundation/implement-core-calculators-and-tests`** — Implementasikan pure Kotlin logic + Unit Tests:
  1. `DurationParser` (`jam.menit` ↔ total menit, mis. `2.30` + `1.47` = `257m` = `4j 17m`, validasi menit `00–59`).
  2. `PaceCalculator` (hitungan pekan Senin–Minggu, `full_target`, `running_target`, `pace_percentage` dengan dukungan overflow `>100%`, mapping status warna `>=95%` / `70–94.9%` / `<70%`).
  3. `RecurrenceEngine` (menghitung tanggal berikutnya untuk Daily, Weekly specific days, Monthly, Yearly, Custom).
  - **Done when:** `./gradlew testDebugUnitTest` lulus 100% mencakup seluruh edge case PRD Bagian 11.
- [x] **`p1/foundation/build-mock-repositories-with-seed`** — Buat `FakeHabitRepository`, `FakeTaskRepository`, dan `FakeBackupRepository` berbasis `MutableStateFlow` lengkap dengan seed data realistis (mis. *Tahajjud 3x/pekan*, *Produktif 10 jam/pekan selama 26 pekan*, *Baca Buku 300 halaman/bulan*, plus contoh Lists/Folders/Tasks/Subtasks ala TickTick) dan bind sementara via Hilt.
  - **Done when:** Semua flow UI bisa baca & mutasi data in-memory secara reaktif.

---

### Layer 1: Frontend / UI-First (Compose Screens — Backed by Mock Data)

> **Aturan Layer 1:** Fokus 100% pada UI, state management, interaksi pengguna, dan kelengkapan UX terhadap `Fake*Repository`. Jangan sentuh Room DAO atau Glance Widget dulu di layer ini.

#### Feature: `navigation`
- [ ] **`p1/navigation/build-app-shell-bottom-bar`** — Buat Bottom Navigation Bar dengan 3 tab yang sepenuhnya terpisah: **`Habits`** | **`Tasks`** | **`Settings`** beserta Compose Navigation Graph.
  - **Done when:** Pindah antar 3 tab lancar, state masing-masing tab terjaga, tanpa tab gabungan.

#### Feature: `habits-overview`
- [ ] **`p1/habits-overview/build-habit-pace-indicator-component`** — Buat komponen reusable `HabitPaceBadge` yang merender format `[ tercapai / target berjalan (xxx%) | total target ]` (atau tanpa `| total target` untuk ongoing) lengkap dengan warna teks & progress bar Hijau/Kuning/Merah dan dukungan overflow `>100%`.
  - **Done when:** Komponen tampil rapi di preview untuk ketiga warna, ongoing, bounded, dan kondisi `>100%`.
- [ ] **`p1/habits-overview/build-weekly-matrix-view`** — Buat layar utama tab `Habits` mode default **`Pekan`** (Weekly Matrix): header navigasi pekan (`< Pekan N (Sen–Min) >`, tombol `Hari Ini`, swipe/scroll pilih pekan bebas), daftar kartu habit dengan `HabitPaceBadge`, progres pekan terpilih, dan 7 sel hari (`Sen–Min`) yang bisa di-tap.
  - **Done when:** User dapat scroll ke pekan lalu/mendatang, tap sel hari `CHECKLIST` langsung toggle, dan melihat warna & angka berubah reaktif.
- [ ] **`p1/habits-overview/build-habit-quick-input-dialog`** — Buat `HabitQuickInputDialog` (Compose Dialog) yang muncul saat tap sel hari (termasuk hari kelewat) pada habit `NUMERIC` atau `DURATION`: input angka dengan satuan kustom, atau input `Jam : Menit` / parser `2.30` + validasi error menit `>=60`, tombol simpan, tambah, dan hapus log (`0`).
  - **Done when:** Mengisi/mengedit hari kelewat memperbarui total, `running_target` %, dan sel matriks seketika.
- [ ] **`p1/habits-overview/build-habit-create-edit-form`** — Buat layar/sheet Tambah & Edit Habit: Nama, Deskripsi, Warna/Ikon, Pilihan Tipe Input (`Checklist` | `Input Angka + Satuan Custom` | `Input Durasi Jam.Menit`), Periode (`Pekan` / `Bulan` / `Total`), Nilai Target, Opsi Target Minimal Harian, Start Date, dan Optional End Date (toggle Ongoing vs Bounded) + live preview kalkulasi `Target Penuh`.
  - **Done when:** User bisa membuat, mengedit, mengarsipkan, dan menghapus habit dengan validasi form lengkap.

#### Feature: `habits-zoom-and-completed`
- [ ] **`p1/habits-zoom-and-completed/build-monthly-calendar-heatmap`** — Implementasikan mode zoom **`Bulan`** di tab `Habits`: navigasi `< Bulan Tahun >`, kalender heatmap per habit dengan gradasi intensitas warna, tap tanggal mana saja untuk toggle/edit hari yang kelewat.
  - **Done when:** Switch dari `Pekan` ke `Bulan` mulus dan tap tanggal memanggil quick toggle / `HabitQuickInputDialog`.
- [ ] **`p1/habits-zoom-and-completed/build-semester-and-year-heatmap`** — Implementasikan mode zoom **`Semester`** (6 bulan: Sem 1 / Sem 2) dan **`Tahun`** dengan GitHub-style contribution heatmap per habit, ringkasan capaian periode, dan tap sel tanggal untuk popup detail + tombol edit.
  - **Done when:** Segmented control `Pekan | Bulan | Semester | Tahun` bekerja penuh tanpa lag.
- [ ] **`p1/habits-zoom-and-completed/build-completed-habits-summary-tab`** — Buat sub-tab **`Completed / Archived`** di dalam tab `Habits` menampilkan kartu summary lengkap (rentang tanggal, total tercapai vs target penuh, % akhir berwarna, rata-rata/pekan, pekan terbaik, mini heatmap, aksi Reopen/Duplicate/Delete).
  - **Done when:** Habit yang melewati `end_date` atau diarsipkan muncul di tab `Completed` dengan summary akurat.

#### Feature: `tasks-core`
- [ ] **`p1/tasks-core/build-tasks-drawer-and-smart-lists`** — Buat struktur layar tab `Tasks` dengan Navigation Drawer khas TickTick: Smart Lists (**Today**, **Next 7 Days**, **Inbox**, **All**, **Completed**, **Trash**) + section **Folders & Lists** (expand/collapse) + section **Tags** + tombol kelola Folder/List/Tag.
  - **Done when:** Drawer membuka mulus, badge jumlah task tampil di setiap item, dan pemilihan view mengganti daftar task.
- [ ] **`p1/tasks-core/build-task-list-views-and-priority-checkbox`** — Buat tampilan list task untuk semua Smart Lists (termasuk section **Overdue** merah di `Today`, grouping per tanggal di `Next 7 Days`, serta tombol Restore/Empty di `Trash`) dengan **checkbox lingkaran berwarna sesuai Priority** (Merah/Kuning/Biru/Abu-abu), badge subtask (`2/5`), badge tag, dan tanggal jatuh tempo.
  - **Done when:** Tap checkbox langsung mencentang task (dan pada recurring task terlihat instance berikutnya muncul), Overdue terpisah jelas.
- [ ] **`p1/tasks-core/build-task-quick-add-sheet`** — Buat FAB `+` dan **Quick Add Bottom Sheet** ala TickTick: autofocus judul task + chip cepat untuk `Due Date`, `Priority`, `List`, `Tags`, dan `Recurring`.
  - **Done when:** Menambah task baru dari view mana saja (default mewarisi tanggal/list view aktif) terasa cepat dalam 2–3 tap.
- [ ] **`p1/tasks-core/build-task-sort-reorder-and-swipe`** — Implementasikan menu Sort (`Manual`, `Due Date`, `Priority`, `Title`), toggle `Show/Hide Completed`, **Drag-and-Drop manual reorder**, dan **Swipe Actions** (geser untuk Reschedule Date atau Move to Trash + Undo Snackbar).
  - **Done when:** Semua aksi sort, toggle completed, drag reorder, dan swipe bekerja mulus tanpa konflik gestur.

#### Feature: `tasks-detail-and-org`
- [ ] **`p1/tasks-detail-and-org/build-task-detail-and-subtasks-screen`** — Buat layar/sheet Detail Task: edit judul, catatan multiline, pilih List & Section, Due Date & Recurring Rule picker (Daily/Weekly hari tertentu/Monthly/Yearly/Custom), Priority picker, multi-Tag picker, serta **Subtasks CRUD** (tambah, centang, edit, hapus).
  - **Done when:** Semua properti task & subtask dapat diubah dan langsung tercermin di list.
- [ ] **`p1/tasks-detail-and-org/build-list-sections-folders-tags-dialogs`** — Buat dialog manajemen untuk membuat/edit/hapus **Folders**, **Lists** (nama, warna, ikon), **Sections** di dalam List (header section collapsible + tambah task per section), dan **Tags**.
  - **Done when:** Struktur Folder → List → Section dan Tag bekerja utuh ala TickTick.

#### Feature: `settings-ui`
- [ ] **`p1/settings-ui/build-settings-and-backup-screen`** — Buat layar tab `Settings`: pilihan Tema (`System` / `Light` / `Dark`), section Backup & Restore (`Export JSON` & `Import JSON` dengan dialog preview konfirmasi), serta ringkasan aturan aplikasi (Senin–Minggu, threshold warna `>=95%`).
  - **Done when:** Ganti tema langsung berefek ke seluruh UI dan alur tombol Export/Import tersambung ke `BackupRepository`.

> ### ⛔ CHECKPOINT 1 — Verifikasi Layer 1 (Frontend/UI Complete dengan Mock Data)
> **STOP DI SINI!** Laporkan ke pengguna: *"✅ Layer 1 (Seluruh UI Habits, Tasks ala TickTick, dan Settings) selesai dengan mock data — silakan build debug `.apk` dan klik-klik alurnya terlebih dahulu."*  
> **Tunggu pengguna mengatakan `"lanjut"` sebelum mulai Layer 2.**

---

### Layer 2: Local Data Persistence (Room SQLite Sync-Ready & Backup)

#### Feature: `database`
- [ ] **`p1/database/create-room-entities-and-database`** — Buat seluruh Room Entities (`HabitEntity`, `HabitLogEntity`, `TaskFolderEntity`, `TaskListEntity`, `TaskSectionEntity`, `TaskEntity`, `SubtaskEntity`, `TagEntity`, `TaskTagCrossRef`) dengan UUID, `created_at`, `updated_at`, `deleted_at`, Unique Index `(habit_id, log_date)`, serta `AppDatabase`.
  - **Done when:** Schema Room ter-generate bersih (`ksp` sukses) dan cocok 100% dengan ERD di [PRD Bagian 9](./PRD.md).
- [ ] **`p1/database/implement-habit-dao-and-repository`** — Implementasikan `HabitDao` + `RoomHabitRepository` (termasuk query rentang tanggal untuk Pekan/Bulan/Semester/Tahun, upsert log, soft delete, archive, dan trigger refresh widget).
  - **Done when:** Instrumentation/unit test DAO & repository untuk Habit lulus.
- [ ] **`p1/database/implement-task-dao-and-repository`** — Implementasikan `TaskDao` + `RoomTaskRepository` (Smart Lists queries: Today+Overdue, Next 7 Days, Inbox, All, Completed, Trash; Folders/Lists/Sections/Tags; Subtasks; transaksi `toggleTaskCompletion` yang mengintegrasikan `RecurrenceEngine`; manual reorder; restore/permanent delete).
  - **Done when:** Semua fitur TickTick berjalan persisten dengan Room.
- [ ] **`p1/database/implement-json-backup-and-restore`** — Implementasikan `JsonBackupRepository` menggunakan `kotlinx.serialization` + Android SAF (`ACTION_CREATE_DOCUMENT` & `ACTION_OPEN_DOCUMENT`), validasi schema version, preview jumlah record, dan transaksi restore atomik di Room.
  - **Done when:** Export → hapus data → Import mengembalikan 100% Habits, Logs, Lists, Tasks, Subtasks, dan Tags.
- [ ] **`p1/database/wire-hilt-room-and-theme-datastore`** — Ganti binding Hilt dari `Fake*Repository` ke `Room*Repository` dan simpan preferensi tema menggunakan Jetpack DataStore Preferences.
  - **Done when:** Data tetap tersimpan saat aplikasi ditutup paksa & dibuka kembali; `Fake*Repository` tetap dipertahankan hanya untuk Compose Preview & Unit Tests.

> ### ⛔ CHECKPOINT 2 — Verifikasi Layer 2 (Full Offline Persistence & Backup)
> **STOP DI SINI!** Laporkan ke pengguna: *"✅ Layer 2 (Room Database Sync-Ready + JSON Backup/Restore) selesai — semua data sekarang tersimpan permanen offline. Silakan test buat habit/task, tutup app, dan coba export/import."*  
> **Tunggu pengguna mengatakan `"lanjut"` sebelum mulai Layer 3.**

---

### Layer 3: Interactive Home Screen Widgets (Jetpack Glance) & Release APK

#### Feature: `widget-infra`
- [ ] **`p1/widget-infra/setup-glance-and-widget-updater`** — Setup Jetpack Glance dependencies, `WidgetUpdater` (refresh otomatis semua Habit Widgets & Task Widgets tiap ada perubahan DB), serta tema warna Glance (Light/Dark + Hijau/Kuning/Merah + warna Priority).
  - **Done when:** Infrastruktur Glance terkompilasi dan `WidgetUpdater` terhubung di `RoomHabitRepository` & `RoomTaskRepository`.

#### Feature: `widget-habits`
- [ ] **`p1/widget-habits/build-habit-quick-input-overlay-activity`** — Buat `HabitQuickInputDialogActivity` (tema transparan / `Theme.Translucent`, `excludeFromRecents="true"`) yang dipanggil dari Habit Widget untuk input cepat `NUMERIC` / `DURATION (jam.menit)` tanpa membuka full app, langsung simpan ke Room dan refresh widget.
  - **Done when:** Activity tampil sebagai pop-up mini bersih di atas launcher home screen dan langsung memperbarui widget setelah disimpan.
- [ ] **`p1/widget-habits/build-habit-daily-checklist-widget`** — Buat **Habit Daily & Checklist Widget** (`4x2`/`4x3` resizable): tap item `CHECKLIST` langsung toggle via Glance `ActionCallback`; tap item `NUMERIC`/`DURATION` membuka `HabitQuickInputDialogActivity`.
  - **Done when:** Widget bisa dipasang di home screen, checklist toggle langsung berubah tanpa buka app, dan input angka via dialog mini bekerja.
- [ ] **`p1/widget-habits/build-habit-weekly-heatmap-widget`** — Buat **Habit Weekly Heatmap Widget** (`4x2`/`4x3`): menampilkan daftar habit + 7 sel `Sen–Min` pekan berjalan + badge target berjalan `[xx%]` berwarna; tap sel/habit membuka dialog mini input/edit.
  - **Done when:** Heatmap pekan berjalan & persentase tampil akurat dan tersinkron otomatis.
- [ ] **`p1/widget-habits/build-habit-pace-progress-widget`** — Buat **Habit Pace / Target Berjalan Widget** (`2x2`/`4x2`) beserta Configuration Activity (pilih 1 atau beberapa habit) menampilkan `[ tercapai / target berjalan (%) | total target ]` dengan progress bar berwarna.
  - **Done when:** User dapat memasang widget khusus untuk habit target pilihannya.

#### Feature: `widget-tasks`
- [ ] **`p1/widget-tasks/build-task-quick-add-overlay-activity`** — Buat `TaskQuickAddDialogActivity` (transparan di atas home screen) untuk tambah task baru atau edit cepat task (judul, due date, priority, list, tags) langsung dari To-Do Widget.
  - **Done when:** Simpan dari dialog mini langsung menambahkan task ke Room dan memperbarui widget.
- [ ] **`p1/widget-tasks/build-ticktick-task-list-widget`** — Buat **TickTick-Style Task List Widget** (`4x2`/`4x4` resizable) + Configuration Activity (pilih sumber: `Today`, `Next 7 Days`, `Inbox`, atau `List tertentu`), direct checkbox berwarna sesuai Priority, badge tanggal/Overdue merah, tombol `+` di header → `TaskQuickAddDialogActivity`, dan tap task → edit cepat.
  - **Done when:** Centang task & tambah task dari home screen terasa responsif ala TickTick dan terpisah penuh dari Habit Widget.
- [ ] **`p1/widget-tasks/build-task-quick-add-and-weekly-strip-widgets`** — Buat **Quick Add Task Shortcut Widget (`1x1`)** dan **Weekly Task Strip Widget (`4x1`/`4x2`)** (jumlah task Sen–Min).
  - **Done when:** Kedua widget tambahan muncul di picker Android dan berfungsi penuh.

#### Feature: `release-verification`
- [ ] **`p1/release-verification/verify-tests-and-build-release-apk`** — Jalankan seluruh unit tests, lint checks, verifikasi manifest (pastikan 0 izin internet di Phase 1, semua widget receiver & dialog activities terdaftar benar), dan build signed/unsigned release `.apk`.
  - **Done when:** `./gradlew testDebugUnitTest lint assembleDebug assembleRelease` sukses 100% dan file `.apk` siap di-install ke HP Android.

> ### ⛔ CHECKPOINT 3 — Phase 1 Complete!
> **STOP DI SINI!** Laporkan ke pengguna: *"✅ Phase 1 Selesai! File `.apk` offline-first dengan Habits, Tasks ala TickTick, JSON Backup, dan semua Interactive Widgets siap dicoba di HP."*

---

## PHASE 2 — Cloud Sync, Web Dashboard & Reminders *(Future Roadmap — Locked)*

- `p2/backend/design-sync-api-and-auth` — Setup backend API (Supabase atau Laravel + MySQL) dengan endpoint delta sync berbasis `updated_at` & UUID.
- `p2/android-sync/implement-workmanager-sync-queue` — Tambah `SyncState` lokal & `WorkManager` background sync (HP ↔ Cloud) dengan conflict resolution.
- `p2/web/build-web-dashboard` — Bangun Web App untuk akses & manajemen Habits + To-Do dari laptop.
- `p2/notifications/implement-local-reminders` — Tambah notifikasi lokal pengingat Habit & Due Date Task.
- `p2/focus/build-pomodoro-linked-to-duration-habits` — Focus/Pomodoro timer yang hasilnya bisa langsung dicatat ke habit `DURATION`.

---

## PHASE 3 — Multi-Account & Cross-Platform *(Future Roadmap — Locked)*

- `p3/accounts/multi-account-and-workspace-switcher` — Dukungan multi-akun & isolasi database lokal per akun.
- `p3/ios/evaluate-ios-and-widgetkit` — Implementasi klien iOS & WidgetKit jika diperlukan di masa depan.
