# Task Breakdown — MyOwnTracker (NgodingPakeAI Workflow)

> **Source of Truth:** [PRD.md](./PRD.md) & [UI_UX_FLOW.md](./UI_UX_FLOW.md)  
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
- [x] **`p1/foundation/define-domain-models-and-contracts`** — Definisikan seluruh Domain Models (sync-ready: UUID, `createdAt`, `updatedAt`, `deletedAt`) dan interface Repository (`HabitRepository`, `TaskRepository`, `BackupRepository`) sesuai PRD v1.0.
  - **Done when:** Semua model & interface terkompilasi bersih tanpa ketergantungan ke Room.
- [x] **`p1/foundation/implement-core-calculators-and-tests`** — Implementasikan pure Kotlin logic + Unit Tests:
  1. `DurationParser` (`jam.menit` ↔ total menit, mis. `2.30` + `1.47` = `257m` = `4j 17m`, validasi menit `00–59`).
  2. `PaceCalculator` (hitungan pekan Senin–Minggu, `full_target`, `running_target`, `pace_percentage` dengan dukungan overflow `>100%`, mapping status warna `>=95%` / `70–94.9%` / `<70%`).
  3. `RecurrenceEngine` (menghitung tanggal berikutnya untuk Daily, Weekly specific days, Monthly, Yearly, Custom).
  - **Done when:** `./gradlew testDebugUnitTest` lulus 100%.
- [x] **`p1/foundation/build-mock-repositories-with-seed`** — Buat `FakeHabitRepository`, `FakeTaskRepository`, dan `FakeBackupRepository` berbasis `MutableStateFlow` lengkap dengan seed data realistis dan bind sementara via Hilt.
  - **Done when:** Semua flow UI bisa baca & mutasi data in-memory secara reaktif.

---

### Layer 1: Frontend / UI-First Awal (v1.0 Baseline — Selesai)

> **Catatan:** Layer 1 baseline (3-tab v1.0) sudah selesai dikerjakan dan diuji via APK debug. Berdasarkan review UI/UX pengguna, arsitektur ditingkatkan ke **v1.1 (Multi-Space, 4-Tab, Frequency `DAILY M–S`, Heatmap Simpel, & Clean TickTick Tasks)** pada **Layer 1.5** di bawah sebelum masuk ke Layer 2 (Room DB).

#### Feature: `navigation`, `habits-overview`, `habits-zoom-and-completed`, `tasks-core`, `tasks-detail-and-org`, `settings-ui`
- [x] **`p1/navigation/build-app-shell-bottom-bar`** — Baseline 3-tab Bottom Navigation Bar.
- [x] **`p1/habits-overview/build-habit-pace-indicator-component`** — Komponen reusable `HabitPaceBadge`.
- [x] **`p1/habits-overview/build-weekly-matrix-view`** — Layar matriks mingguan Habit.
- [x] **`p1/habits-overview/build-habit-quick-input-dialog`** — Dialog `HabitQuickInputDialog`.
- [x] **`p1/habits-overview/build-habit-create-edit-form`** — Form `HabitFormSheet` baseline.
- [x] **`p1/habits-zoom-and-completed/build-monthly-calendar-heatmap`** — Mode zoom `Bulan` baseline.
- [x] **`p1/habits-zoom-and-completed/build-semester-and-year-heatmap`** — Mode zoom `Semester` & `Tahun` baseline.
- [x] **`p1/habits-zoom-and-completed/build-completed-habits-summary-tab`** — Sub-tab `Completed / Archived` baseline.
- [x] **`p1/tasks-core/build-tasks-drawer-and-smart-lists`** — Drawer & Smart Lists TickTick baseline.
- [x] **`p1/tasks-core/build-task-list-views-and-priority-checkbox`** — Daftar task + Priority checkbox berwarna.
- [x] **`p1/tasks-core/build-task-quick-add-sheet`** — Sheet Quick Add baseline.
- [x] **`p1/tasks-core/build-task-sort-reorder-and-swipe`** — Sort, Reorder, & Swipe Actions + Undo.
- [x] **`p1/tasks-detail-and-org/build-task-detail-and-subtasks-screen`** — `TaskDetailSheet` + Subtasks CRUD.
- [x] **`p1/tasks-detail-and-org/build-list-sections-folders-tags-dialogs`** — `TaskOrgDialog` (Folder, List, Section, Tag).
- [x] **`p1/settings-ui/build-settings-and-backup-screen`** — `SettingsScreen` baseline.

---

### Layer 1.5: Refactor Multi-Space, 4-Tab UI & Clean TickTick UX (v1.1 — Mock Data)

> **Aturan Layer 1.5:** Tetap 100% Frontend-First menggunakan `Fake*Repository`. Jangan sentuh Room DAO atau Glance Widget dulu sebelum Checkpoint 1.5 disetujui.

#### Feature: `space-and-ux-upgrade`
- [x] **`p1/space/add-space-and-daily-frequency-domain`** — Tambah model `Space` (termasuk `isArchived`, `archivedAt`, `isTrashed`, `trashedAt` + logic auto-purge 7 hari), tambahkan `spaceId` pada seluruh entitas (`Habit`, `TaskFolder`, `TaskList`, `Task`, `Tag`), tambahkan `activeDays` (`M T W T F S S`) & `HabitPeriodType.DAILY` pada `Habit` beserta update `PaceCalculator` + unit tests, tambahkan `isNote` & `isPinned` pada `Task` dan `SmartListType.NOTES`, definisikan `SpaceRepository` + perbarui kontrak `HabitRepository`, `TaskRepository`, `BackupRepository` (Per Space & Semua Space), serta update `Fake*Repository` dengan seed 2 contoh Space (*Pribadi* & *Kerja*).
  - **Done when:** `./gradlew testDebugUnitTest` lulus 100% termasuk unit test `DAILY` dengan hari greyed-out dan auto-purge Space 7 hari.
- [x] **`p1/space/build-4tab-shell-and-space-sidebar`** — Perbarui `MyOwnTrackerAppShell` menjadi **4 tab Bottom Navigation** (`Habits`, `Overview`, `Tasks`, `Settings`), bangun **Space Sidebar (TickTick-style Navigation Drawer)** yang dapat diakses dari TopAppBar (`Habits`, `Overview`, `Tasks`), Dialog CRUD Space (nama, deskripsi, warna, ikon), serta layar/sheet **Archived Spaces** (Unarchive) dan **Trash Spaces** (sisa hari auto-purge 7 hari, Restore, dan **Buang Langsung** dengan konfirmasi; mencegah hapus/arsip Space aktif terakhir).
  - **Done when:** Pindah antar Space langsung mengisolasi data 100% dan manajemen Archive/Trash Space berjalan mulus.
- [x] **`p1/space/build-daily-habits-tab-and-clean-form`** — Bangun **Tab `Habits` (Harian)** dengan strip tanggal 7 hari (`Mon–Sun` + `< Hari Ini >`), daftar habit aktif hari terpilih, section collapsible **`"Tidak Dijadwalkan Hari Ini"`** untuk habit `DAILY` yang hari ini greyed-out, serta refactor **`HabitFormSheet`** ke layout kartu ringkas ala TickTick (Card `Frequency`: `DAILY M T W T F S S` / `WEEKLY` / `MONTHLY` / `TOTAL` + baris `Goal >`, `Start Date >`, `End Date / Forever >`).
  - **Done when:** Check-in harian cepat dalam 1–2 tap, hari libur `DAILY` tampil rapi ter-collapse, dan form buat habit tidak penuh sesak.
- [x] **`p1/space/build-simplified-overview-heatmaps`** — Bangun **Tab `Overview`** (`Active` & `Completed`): mode `Pekan` tetap **editable** (tap sel hari toggle/dialog); mode `Bulan`, `Semester`, dan `Tahun` dibuat **murni non-interaktif (read-only)** dengan layout heatmap simpel: header kiri `[ Judul ]` — kanan `[ Periode singkat, mis. "Sept" ]`, header bulan `Mon Tue Wed Thu Fri Sat Sun`, sel `CHECKLIST` hanya kotak warna/kosong **tanpa ikon `✓`** (sel `NUMERIC`/`DURATION` tetap boleh angka/durasi), hari libur `DAILY` arsir/samar, baris `tercapai / target | total target` **di bawah heatmap**, dan **Heatmap Tahun muat 100% dalam 1 layar tanpa horizontal scroll**.
  - **Done when:** Semua 4 mode zoom `Overview` tampil bersih sesuai spesifikasi dan Heatmap Tahun muat penuh tanpa scroll horizontal.
- [x] **`p1/space/upgrade-tasks-clean-ui-notes-and-space-backup`** — Upgrade Tab `Tasks` & Tab `Settings`:
  1. Refactor `TaskQuickAddSheet` menjadi **Compact Quick Add Bar** ala TickTick (input `"What would you like to do?"` + 1 baris ikon popover: `📅 Date`, `🚩 Priority`, `🏷️ Tag`, `📥 List`, `••• More` berisi `Convert to Note`).
  2. Tambah fitur **Convert to Note** / **Convert to Task** (item Note tanpa checkbox + Smart List `Notes`), **Pin Task/Note** (kartu `Pinned` di atas list), kartu Section collapsible yang lega, serta **Expand/Collapse Subtasks inline** (`4/6 v`) langsung di baris task (hilangkan tombol panah `↑↓` yang penuh).
  3. Integrasikan Space Switcher ke bagian atas Sidebar `Tasks`.
  4. Perbarui `SettingsScreen` untuk **Export Space Aktif**, **Export Semua Space**, dan **Import JSON** dengan pilihan *Buat sebagai Space Baru* (default) vs *Timpa Space Aktif*.
  - **Done when:** `./gradlew assembleDebug` sukses dan seluruh alur v1.1 dapat diuji klik-klik di APK debug.

> ### ⛔ CHECKPOINT 1.5 — Verifikasi Layer 1.5 (UI v1.1 Multi-Space & Clean TickTick UX Complete)
> **STOP DI SINI!** Laporkan ke pengguna: *"✅ Layer 1.5 (Multi-Space + Archive/7-day Trash, 4-Tab UI, Frequency Daily M–S, Heatmap Simpel Fit-Width, Clean TickTick Tasks + Notes/Pinned/Inline Subtasks, & Per-Space Backup UI) selesai dengan mock data — silakan build debug `.apk` dan verifikasi alurnya."*  
> **Tunggu pengguna mengatakan `"lanjut"` sebelum mulai Layer 2.**

---

### Layer 2: Local Data Persistence (Room SQLite Sync-Ready & Backup)

#### Feature: `database`
- [ ] **`p1/database/create-room-entities-and-database`** — Buat seluruh Room Entities (`SpaceEntity`, `HabitEntity` dengan `space_id` & `active_days`, `HabitLogEntity`, `TaskFolderEntity`, `TaskListEntity`, `TaskSectionEntity`, `TaskEntity` dengan `space_id`, `is_note`, `is_pinned`, `SubtaskEntity`, `TagEntity`, `TaskTagCrossRef`) dengan UUID, `created_at`, `updated_at`, `deleted_at`, Unique Index `(habit_id, log_date)` dan `(space_id, LOWER(name))`, serta `AppDatabase`.
  - **Done when:** Schema Room ter-generate bersih (`ksp` sukses) dan cocok 100% dengan ERD di [PRD Bagian 9](./PRD.md).
- [ ] **`p1/database/implement-space-and-habit-dao-and-repository`** — Implementasikan `SpaceDao` + `RoomSpaceRepository` (termasuk Archive, Trash, Restore, Buang Langsung, dan `purgeExpiredTrashedSpaces` 7 hari) serta `HabitDao` + `RoomHabitRepository` (query ter-scope `space_id`, rentang tanggal untuk Daily/Pekan/Bulan/Semester/Tahun, upsert log, archive, soft delete, dan trigger refresh widget).
  - **Done when:** Unit/DAO tests untuk Space & Habit lulus.
- [ ] **`p1/database/implement-task-dao-and-repository`** — Implementasikan `TaskDao` + `RoomTaskRepository` (ter-scope `space_id`; Smart Lists: Today+Overdue, Next 7 Days, Inbox, `Notes`, All, Completed, Trash; Folders/Lists/Sections/Tags; `is_note` & `is_pinned`; Subtasks; transaksi `toggleTaskCompletion` dengan `RecurrenceEngine`; manual reorder; restore/permanent delete).
  - **Done when:** Semua fitur TickTick berjalan persisten per Space dengan Room.
- [ ] **`p1/database/implement-json-backup-and-restore`** — Implementasikan `JsonBackupRepository` menggunakan `kotlinx.serialization` + Android SAF (`ACTION_CREATE_DOCUMENT` & `ACTION_OPEN_DOCUMENT`), mendukung **Export Space Aktif**, **Export Semua Space**, deteksi otomatis tipe file saat Import, validasi schema version, preview jumlah record, dan transaksi restore atomik di Room (termasuk regenerasi UUID saat `CREATE_NEW_SPACE`).
  - **Done when:** Export 1 Space → Import sebagai Space Baru maupun Full Export → Import memulihkan 100% data.
- [ ] **`p1/database/wire-hilt-room-and-theme-datastore`** — Ganti binding Hilt dari `Fake*Repository` ke `Room*Repository` dan simpan preferensi tema serta `activeSpaceId` terakhir menggunakan Jetpack DataStore Preferences.
  - **Done when:** Data & Space aktif tetap tersimpan saat aplikasi ditutup paksa & dibuka kembali; `Fake*Repository` tetap dipertahankan hanya untuk Compose Preview & Unit Tests.

> ### ⛔ CHECKPOINT 2 — Verifikasi Layer 2 (Full Offline Persistence & Per-Space Backup)
> **STOP DI SINI!** Laporkan ke pengguna: *"✅ Layer 2 (Room Database Sync-Ready Multi-Space + JSON Backup/Restore Per Space & Semua Space) selesai — semua data sekarang tersimpan permanen offline. Silakan test buat Space/habit/task, tutup app, dan coba export/import."*  
> **Tunggu pengguna mengatakan `"lanjut"` sebelum mulai Layer 3.**

---

### Layer 3: Interactive Home Screen Widgets (Jetpack Glance — Pin per Space) & Release APK

#### Feature: `widget-infra`
- [ ] **`p1/widget-infra/setup-glance-and-widget-updater`** — Setup Jetpack Glance dependencies, penyimpanan konfigurasi `space_id` per `appWidgetId`, `WidgetUpdater` (refresh otomatis semua Habit Widgets & Task Widgets tiap ada perubahan DB), serta tema warna Glance (Light/Dark + Hijau/Kuning/Merah + warna Priority).
  - **Done when:** Infrastruktur Glance terkompilasi dan `WidgetUpdater` terhubung di `RoomSpaceRepository`, `RoomHabitRepository`, & `RoomTaskRepository`.

#### Feature: `widget-habits`
- [ ] **`p1/widget-habits/build-habit-quick-input-overlay-activity`** — Buat `HabitQuickInputDialogActivity` (tema transparan / `Theme.Translucent`, `excludeFromRecents="true"`) yang dipanggil dari Habit Widget untuk input cepat `NUMERIC` / `DURATION (jam.menit)` tanpa membuka full app, langsung simpan ke Room dan refresh widget.
  - **Done when:** Activity tampil sebagai pop-up mini bersih di atas launcher home screen dan langsung memperbarui widget setelah disimpan.
- [ ] **`p1/widget-habits/build-habit-daily-checklist-widget`** — Buat **Habit Daily & Checklist Widget** (`4x2`/`4x3` resizable) + Configuration Activity (pilih **1 Target Space**): tap item `CHECKLIST` langsung toggle via Glance `ActionCallback`; tap item `NUMERIC`/`DURATION` membuka `HabitQuickInputDialogActivity`.
  - **Done when:** Widget bisa dipasang per Space di home screen, checklist toggle langsung berubah tanpa buka app, dan input angka via dialog mini bekerja.
- [ ] **`p1/widget-habits/build-habit-weekly-heatmap-widget`** — Buat **Habit Weekly Heatmap Widget** (`4x2`/`4x3`) + pilih Space: menampilkan daftar habit + 7 sel `Mon–Sun` pekan berjalan + badge target berjalan `[xx%]` berwarna; tap sel/habit membuka dialog mini input/edit.
  - **Done when:** Heatmap pekan berjalan & persentase tampil akurat sesuai Space yang di-pin.
- [ ] **`p1/widget-habits/build-habit-pace-progress-widget`** — Buat **Habit Pace / Target Berjalan Widget** (`2x2`/`4x2`) beserta Configuration Activity (pilih **1 Target Space** + 1 atau beberapa habit) menampilkan `[ tercapai / target berjalan (%) | total target ]` dengan progress bar berwarna.
  - **Done when:** User dapat memasang widget khusus untuk habit target pilihannya di Space tertentu.

#### Feature: `widget-tasks`
- [ ] **`p1/widget-tasks/build-task-quick-add-overlay-activity`** — Buat `TaskQuickAddDialogActivity` (transparan di atas home screen, bergaya Compact Quick Add) untuk tambah task/note baru atau edit cepat langsung ke Space milik widget tersebut.
  - **Done when:** Simpan dari dialog mini langsung menambahkan task ke Room pada Space yang benar dan memperbarui widget.
- [ ] **`p1/widget-tasks/build-ticktick-task-list-widget`** — Buat **TickTick-Style Task List Widget** (`4x2`/`4x4` resizable) + Configuration Activity (pilih **1 Target Space** + sumber: `Today`, `Next 7 Days`, `Inbox`, `Notes`, atau `List tertentu`), direct checkbox berwarna sesuai Priority, badge tanggal/Overdue merah, tombol `+` di header → `TaskQuickAddDialogActivity`, dan tap task → edit cepat.
  - **Done when:** Centang task & tambah task dari home screen terasa responsif ala TickTick dan dapat dipasang berdampingan untuk Space berbeda.
- [ ] **`p1/widget-tasks/build-task-quick-add-and-weekly-strip-widgets`** — Buat **Quick Add Task Shortcut Widget (`1x1`)** (pin ke 1 Space) dan **Weekly Task Strip Widget (`4x1`/`4x2`)** (jumlah task `Mon–Sun` pada Space terpilih).
  - **Done when:** Kedua widget tambahan muncul di picker Android dan berfungsi penuh.

#### Feature: `release-verification`
- [ ] **`p1/release-verification/verify-tests-and-build-release-apk`** — Jalankan seluruh unit tests, lint checks, verifikasi manifest (pastikan 0 izin internet di Phase 1, semua widget receiver & dialog activities terdaftar benar), dan build signed/unsigned release `.apk`.
  - **Done when:** `./gradlew testDebugUnitTest lint assembleDebug assembleRelease` sukses 100% dan file `.apk` siap di-install ke HP Android.

> ### ⛔ CHECKPOINT 3 — Phase 1 Complete!
> **STOP DI SINI!** Laporkan ke pengguna: *"✅ Phase 1 Selesai! File `.apk` offline-first Multi-Space dengan Habits, Overview, Tasks & Notes ala TickTick, JSON Backup Per Space, dan semua Interactive Widgets siap dicoba di HP."*

---

## PHASE 2 — Cloud Sync, Web Dashboard & Reminders *(Future Roadmap — Locked)*

- `p2/backend/design-sync-api-and-auth` — Setup backend API (Supabase atau Laravel + MySQL) dengan endpoint delta sync berbasis `updated_at` & UUID.
- `p2/android-sync/implement-workmanager-sync-queue` — Tambah `SyncState` lokal & `WorkManager` background sync (HP ↔ Cloud) dengan conflict resolution.
- `p2/web/build-web-dashboard` — Bangun Web App untuk akses & manajemen Multi-Space Habits + To-Do dari laptop.
- `p2/notifications/implement-local-reminders` — Tambah notifikasi lokal pengingat Habit & Due Date Task.
- `p2/focus/build-pomodoro-linked-to-duration-habits` — Focus/Pomodoro timer yang hasilnya bisa langsung dicatat ke habit `DURATION`.

---

## PHASE 3 — Multi-Account & Cross-Platform *(Future Roadmap — Locked)*

- `p3/accounts/multi-account-and-workspace-switcher` — Dukungan multi-akun & kolaborasi Space.
- `p3/ios/evaluate-ios-and-widgetkit` — Implementasi klien iOS & WidgetKit jika diperlukan di masa depan.
