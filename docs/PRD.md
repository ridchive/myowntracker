# Product Requirements Document (PRD) — MyOwnTracker

> **Versi Dokumen:** 1.0  
> **Tanggal:** 2026-12-06  
> **Status:** Ready for Development (Phase 1 — Offline-First Android MVP)  
> **Repository:** `ridchive/myowntracker`

---

## 1. Ringkasan Eksekutif & Visi Produk

**MyOwnTracker** adalah aplikasi Android pribadi (*offline-first*, distribusi `.apk`) yang menggabungkan dua kebutuhan produktivitas utama dalam satu aplikasi dengan pemisahan ruang kerja yang tegas:

1. **Custom Habit & Target Tracker:** Pelacak kebiasaan dan target jangka menengah–panjang yang sangat fleksibel—mendukung satuan kustom (checklist, angka bebas, dan durasi `jam.menit`), target periodik (per pekan/bulan), **Target Berjalan (Running Pace Target)**, visualisasi multi-skala (Pekan, Bulan, Semester, Tahun), serta kemudahan mengisi/mengedit hari yang terlewat.
2. **TickTick-Style To-Do List:** Pengelola tugas harian yang lengkap (Smart Lists, Folder/List/Section, Tags, Subtasks, Priority berwarna pada checkbox, Recurring Tasks, Quick Add, dan Swipe Actions), terpisah secara total dari modul Habit.

Keduanya dilengkapi **Interactive Home Screen Widgets (terpisah antara Habit Widget dan To-Do Widget)** agar pengguna dapat mencentang maupun menginput progres langsung dari layar utama HP melalui **mini dialog overlay** tanpa harus membuka aplikasi penuh.

---

## 2. Roadmap Bertahap (Phased Scope)

| Phase | Fokus Utama | Status |
| :--- | :--- | :--- |
| **Phase 1 (MVP — Saat Ini)** | **Full Offline Native Android App (`.apk`)**: Modul Habit/Target Tracker penuh, Modul To-Do List ala TickTick penuh (tab terpisah), Interactive Home Screen Widgets (Habit & To-Do terpisah + Mini Dialog), JSON Export/Import Backup. Skema DB didesain **sync-ready** (UUID + timestamps + soft delete). *Tanpa local notification/reminder.* | **In Scope (Aktif)** |
| **Phase 2 (Future)** | **Cloud Sync & Web Dashboard**: Backend API + Cloud DB (mis. Supabase atau Laravel + MySQL), Autentikasi, Background Sync Queue (HP Android ↔ Laptop Web App), Conflict Resolution, Local Notification/Reminder, dan Focus/Pomodoro Timer terhubung ke Habit durasi. | *Out of Scope (Roadmap)* |
| **Phase 3 (Future)** | **Multi-Account & Ekspansi Platform**: Dukungan multi-akun/workspace, kolaborasi/sharing opsional, dan opsi build ulang untuk iOS/Apple ecosystem jika dibutuhkan. | *Out of Scope (Roadmap)* |

---

## 3. Tech Stack & Arsitektur (Phase 1)

| Layer | Teknologi | Alasan Pemilihan |
| :--- | :--- | :--- |
| **Platform** | Native Android (Min SDK 26 / Android 8.0+, Target SDK 35) | Performa native, distribusi `.apk` langsung, integrasi Home Screen Widget terbaik tanpa bridge rumit. |
| **Bahasa** | Kotlin + Coroutines & Flow | Standar modern Android, reaktif untuk UI & perubahan database lokal. |
| **UI Framework** | Jetpack Compose + Material 3 | UI deklaratif, mudah dipecah per komponen & dibangun *frontend-first* dengan state mock. |
| **Home Screen Widget** | Jetpack Glance (`glance-appwidget`) | Cara resmi & modern membuat widget Android interaktif (checkbox langsung + trigger Transparent Dialog Activity). |
| **Database Lokal** | Room (SQLite) | Offline-first tangguh, query agregasi cepat untuk heatmap/pace, mendukung migrasi skema. |
| **Dependency Injection** | Hilt (Dagger Hilt) | Memudahkan swap antara `Fake/MockRepository` (Layer UI) dan `RoomRepository` (Layer Data). |
| **Date & Time** | `java.time` (`LocalDate`, `YearMonth`, `IsoFields`) | Perhitungan kalender Senin–Minggu yang akurat tanpa bug timezone/DST. |
| **Serialization / Backup** | `kotlinx.serialization` (JSON) | Export & Import seluruh data offline dalam 1 file `.json` yang bersih. |

### Prinsip Arsitektur (Clean Modular Offline-First)
```mermaid
flowchart TD
    UI["Compose UI Screens & Glance Widgets"] --> VM["ViewModels / StateHolders"]
    VM --> Domain["Domain UseCases & Calculators\n(PaceCalculator, DurationParser, RecurrenceEngine)"]
    Domain --> Repo["Repository Interfaces\n(Contract Layer)"]
    Repo -.->|"Layer 1: Frontend-First"| Mock["Fake / Mock Repositories\n(In-Memory Seed Data)"]
    Repo -->|"Layer 2: Real Data"| Room["Room Repositories & DAOs\n(SQLite Sync-Ready Schema)"]
```

---

## 4. Navigasi & Struktur Layar

Aplikasi memisahkan secara penuh modul **Habits** dan **Tasks** pada **Bottom Navigation Bar**:

1. **`Habits` Tab** — Habit & Target Tracker (Active Overview: Pekan / Bulan / Semester / Tahun + Sub-tab `Completed / Archived`).
2. **`Tasks` Tab** — To-Do List ala TickTick (dengan Navigation Drawer di sisi kiri untuk Smart Lists, Folders, Lists, dan Tags).
3. **`Settings` Tab** — Tema (Light/Dark/System), Export/Import Backup JSON, Preferensi Aplikasi, Info Versi.

Selain layar utama, terdapat **2 Transparent Overlay Dialog Activities** (khusus dipanggil dari Home Screen Widget tanpa membuka full app):
- `HabitQuickInputDialogActivity` — Pop-up mini untuk mengisi angka atau durasi (`jam.menit`) dari Habit Widget.
- `TaskQuickAddDialogActivity` — Pop-up mini untuk menambah atau mengedit task dari To-Do Widget.

---

## 5. Spesifikasi Fungsional — Modul A: Habit & Target Tracker

### 5.1 Tipe Input & Satuan Kustom
Saat membuat atau mengedit Habit, pengguna memilih **Tipe Input**:

| Tipe Input (`input_type`) | Cara Input Harian | Penyimpanan Internal (`value`) | Contoh Kasus |
| :--- | :--- | :--- | :--- |
| **`CHECKLIST`** | Tap centang (Selesai = `1`, Belum = `0`). Maksimal 1x/hari. | `Int` (`0` atau `1`) | Tahajjud `3x / pekan` |
| **`NUMERIC`** | Input angka bulat atau desimal + satuan teks bebas (preset: `halaman`, `jam (desimal)`, `km`, `kali`, atau ketik sendiri). | `Double` (mis. `30.0`, `2.5`) | Baca Buku `300 halaman / bulan` |
| **`DURATION`** | Input durasi format `jam.menit` (mis. `2.30` = 2 jam 30 menit, `1.47` = 1 jam 47 menit). Penjumlahan berbasis menit (`2.30 + 1.47 = 4j 17m`). | `Int` total menit (`150 + 107 = 257` menit) | Produktif `10 jam / pekan` |

#### Aturan Parsing & Validasi `DURATION` (`jam.menit`)
- Pengguna dapat mengetik angka dengan pemisah titik `.` atau titik dua `:` (mis. `2.30` atau `2:30`), atau pakai input terpisah `Jam` & `Menit` di mini dialog agar nol kesalahan.
- Jika input format `X.YY`:
  - Bagian kiri (`X`) = jam (`>= 0`).
  - Bagian kanan (`YY`) = menit (`00`–`59`). Jika pengguna mengetik `2.5` pada mode `jam.menit`, sistem menyediakan helper jelas atau memisahkan field `[ Jam ] : [ Menit ]` sebagai input utama + quick-parse `2.30` → `2j 30m` (validasi menolak menit `>= 60`, mis. `2.75` menampilkan pesan error: *"Menit harus antara 00–59"*).
- Semua akumulasi (harian, mingguan, bulanan, total) dilakukan dalam **satuan menit bulat** lalu diformat balik ke tampilan ramah baca: mis. `4j 17m` atau `4.17j`.

### 5.2 Target, Periode, & Durasi Habit
Setiap Habit memiliki konfigurasi fleksibel:
- **Nama Habit**, **Ikon / Warna Aksen** (opsional), dan **Catatan/Deskripsi**.
- **Tanggal Mulai (`start_date`)**: Wajib diisi (default: hari ini atau Senin pekan berjalan).
- **Tanggal Selesai (`end_date`)**: Opsional.
  - Jika **diisi** (mis. 6 bulan / 26 pekan): Habit bersifat *bounded* dan memiliki **Target Penuh (`full_target`)**. Setelah melewati `end_date`, habit otomatis pindah ke tab **Completed** (tetap bisa dilihat summary-nya).
  - Jika **kosong (`null`)**: Habit bersifat **Ongoing** (berjalan terus menerus tanpa batas akhir), tetap bisa diarsipkan manual ke tab **Completed/Archived**.
- **Periode Target (`period_type`)**:
  - `WEEKLY` — Dihitung per pekan **Senin – Minggu** (mis. `10 jam / pekan`, `3x / pekan`).
  - `MONTHLY` — Dihitung per bulan kalender (mis. `300 halaman / bulan`).
  - `TOTAL_ONLY` — Hanya punya target total keseluruhan antara `start_date` s.d. `end_date` (mis. `1000 halaman` dalam 3 bulan).
- **Nilai Target per Periode (`target_per_period`)**: Misal `10` (jam = `600` menit) atau `3` (kali).
- **Target Minimal Harian (`daily_min_target`) — Opsional**:
  - Jika diisi (mis. `10 halaman/hari` atau `1j 0m/hari`), hari tersebut ditandai hijau penuh di kalender/heatmap jika `log_hari >= daily_min_target`.
  - Jika dikosongkan, setiap hari dengan `log_hari > 0` dianggap ada aktivitas (intensitas warna heatmap mengikuti proporsi relatif terhadap rata-rata harian).

### 5.3 Rumus Target Berjalan (Running Pace) & Progress Indicator

#### Perhitungan Target Penuh & Target Berjalan
Contoh kasus: Habit **"Produktif"**, target `10 jam/pekan`, mulai Senin Pekan 1 selama 26 pekan.
- **Target per pekan:** `10 jam` (`600 menit`)
- **Total Target Penuh (`full_target`):** `26 pekan × 10 jam = 260 jam`
- **Target Berjalan (`running_target`)** saat berada di **Pekan ke-N** (dihitung inklusif dari pekan `start_date` s.d. pekan `today`, di-clamp maksimal sampai total periode `end_date`):
  - Untuk `WEEKLY`:
    $$\text{elapsed\_weeks} = \text{jumlah pekan Senin–Minggu dari pekan}(\text{start\_date}) \text{ sampai pekan}(\min(\text{today}, \text{end\_date}))$$
    $$\text{running\_target} = \text{elapsed\_weeks} \times \text{target\_per\_period}$$
    *(Contoh: di Pekan ke-6, `elapsed_weeks = 6` → `running_target = 60 jam`.)*
  - Untuk `MONTHLY`:
    $$\text{elapsed\_months} = \text{jumlah bulan dari bulan}(\text{start\_date}) \text{ sampai bulan}(\min(\text{today}, \text{end\_date}))$$
    $$\text{running\_target} = \text{elapsed\_months} \times \text{target\_per\_period}$$
  - Untuk `TOTAL_ONLY` (punya `end_date`):
    $$\text{running\_target} = \text{full\_target} \times \frac{\text{elapsed\_days}}{\text{total\_days}}$$
- **Persentase Capaian Berjalan (`pace_percentage`):**
  $$\text{pace\_percentage} = \frac{\text{total\_achieved}}{\text{running\_target}} \times 100\%$$
  - **Boleh melebihi 100%** (overflow didukung penuh, misal `66j / 60j (110%)`).

#### Format Tampilan Progress Indicator
- Habit dengan `end_date`:
  ```text
  [ 57j 30m / 60j (95.8%) | 260j ]
  ```
- Habit Ongoing (tanpa `end_date`):
  ```text
  [ 57j 30m / 60j (95.8%) ]
  ```

#### Aturan Warna Indikator (Color Coding)
| Rentang Persentase | Status | Warna Teks & Progress Bar |
| :--- | :--- | :--- |
| **`>= 95%`** | On Track / Exceeding | **Hijau** (`#16A34A` / Material Green) |
| **`70% – 94.9%`** | Slightly Behind | **Kuning / Amber** (`#D97706` / Material Amber) |
| **`< 70%`** | Behind Target | **Merah** (`#DC2626` / Material Red) |

### 5.4 Multi-Zoom Overview & Edit Hari Terlewat
Di halaman utama tab `Habits`, pengguna memiliki **Segmented Control / Zoom Switcher**:
`Pekan` | `Bulan` | `Semester` | `Tahun`

1. **Mode `Pekan` (Weekly Matrix — Default):**
   - Header navigasi pekan: `<` **`Pekan 6 (9 Feb – 15 Feb 2026)`** `>` + tombol cepat `Hari Ini` + bisa swipe/scroll memilih pekan mana saja (masa lalu, pekan ini, atau mendatang).
   - Setiap kartu Habit menampilkan:
     - Nama habit & badge progress indikator `[ tercapai / target berjalan (%) | total target ]` dengan warna Hijau/Kuning/Merah.
     - Progres khusus pekan terpilih (mis. `Pekan ini: 7j 15m / 10j`).
     - **7 sel hari (Sen, Sel, Rab, Kam, Jum, Sab, Min)** lengkap dengan tanggal kecil dan isi singkatnya (`✓` atau `2.30` atau `30`).
     - **Tap sel hari mana saja** (termasuk hari lalu yang terlewat):
       - Jika `CHECKLIST`: langsung toggle centang/batal.
       - Jika `NUMERIC` atau `DURATION`: langsung buka **Quick Input Dialog** untuk mengisi, menambah, atau mengubah nilai hari tersebut.
2. **Mode `Bulan` (Monthly Calendar / Heatmap):**
   - Navigasi per bulan (`< Feb 2026 >`).
   - Menampilkan kalender bulanan/heatmap per Habit dengan gradasi intensitas warna.
   - Tap tanggal mana saja langsung membuka quick toggle / quick input dialog untuk mengisi/mengedit hari yang terlewat.
3. **Mode `Semester` (6 Bulan Heatmap) & `Tahun` (Yearly Heatmap):**
   - Navigasi per semester (`Sem 1 2026: Jan–Jun` / `Sem 2 2026: Jul–Des`) atau per tahun (`2026`).
   - Menampilkan **GitHub-style contribution heatmap** per Habit beserta ringkasan akumulasi periode & persentase.
   - Tap sel tanggal pada heatmap membuka popup ringkas detail tanggal tersebut dengan tombol **Edit**.

### 5.5 Tab Completed / Archived & Summary
- Habit yang melewati `end_date` (atau diarsipkan manual) muncul pada sub-tab **`Completed`**.
- Menampilkan **Summary Card** lengkap:
  - Periode (`start_date` – `end_date`)
  - Total Tercapai vs Target Penuh + Persentase Akhir (dengan warna Hijau/Kuning/Merah)
  - Jumlah hari aktif, rata-rata per pekan/bulan, pekan terbaik, dan mini heatmap keseluruhan.
  - Opsi *Reopen / Duplicate* atau *Hapus*.

---

## 6. Spesifikasi Fungsional — Modul B: To-Do List ala TickTick

Modul `Tasks` berdiri sepenuhnya terpisah dari `Habits`, mengadopsi ergonomika khas **TickTick**:

### 6.1 Navigation Drawer & Smart Lists
- **Smart Lists (Pinned di atas Drawer):**
  - **Today:** Task jatuh tempo hari ini + section terpisah **Overdue** di bagian atas (dengan warna tanggal merah).
  - **Next 7 Days:** Task 7 hari ke depan dikelompokkan per tanggal (`Hari Ini`, `Besok`, `Rab 10 Des`, dst.).
  - **Inbox:** Task yang belum dimasukkan ke List kustom mana pun.
  - **All:** Semua task aktif lintas List.
  - **Completed:** Riwayat task selesai (bisa di-uncheck untuk dikembalikan).
  - **Trash:** Task terhapus sementara (*soft delete*), mendukung **Restore** dan **Empty Trash / Delete Permanently**.
- **Organisasi Kustom:**
  - **Folders:** Wadah opsional untuk mengelompokkan beberapa Lists (bisa expand/collapse).
  - **Lists:** Daftar kustom dengan nama, warna, dan ikon.
  - **Sections (di dalam List):** Pembatas kategori di dalam satu List (mis. *Backlog*, *In Progress*).
  - **Tags:** Label bebas (`#kerja`, `#penting`) yang dapat dipasang lebih dari satu pada sebuah task; Drawer menampilkan daftar Tags untuk filter cepat.

### 6.2 Detail & Interaksi Task
- **Checkbox Berwarna Sesuai Priority (Signature TickTick):**
  - `HIGH` → Lingkaran **Merah** (`#EF4444`)
  - `MEDIUM` → Lingkaran **Kuning/Oranye** (`#F59E0B`)
  - `LOW` → Lingkaran **Biru** (`#3B82F6`)
  - `NONE` → Lingkaran **Abu-abu** (`#9CA3AF`)
- **Title & Notes/Description:** Judul ringkas + area catatan detail (multiline).
- **Subtasks:** Checklist bertingkat di dalam task, menampilkan indikator progres pada baris task (mis. `☑ 2/5`).
- **Due Date & Recurring Task:**
  - Tanggal jatuh tempo (`due_date`) opsional.
  - Pengulangan (`recurrence_rule`): `NONE`, `DAILY`, `WEEKLY` (pilih hari tertentu mis. Sen & Kam), `MONTHLY` (tanggal tetap), `YEARLY`, atau `CUSTOM` (setiap N hari/pekan/bulan).
  - *Behavior saat Recurring Task dicentang:* Task saat ini ditandai selesai (masuk histori `Completed`), dan sistem otomatis membuat/memajukan instance berikutnya sesuai jadwal ulang.
- **Quick Add Bottom Sheet (`+` FAB):**
  - Field input judul task langsung fokus + baris chip cepat: `[Tanggal]` `[Prioritas]` `[List]` `[Tag]` `[Ulangi]`.
- **Sort, Filter, Reorder & Swipe Actions:**
  - Sort by: Manual (Drag & Drop), Due Date, Priority, Title.
  - Toggle: *Show / Hide Completed* di dalam setiap view.
  - Swipe kiri/kanan pada item task: Aksi cepat untuk **Reschedule (Tanggal)** atau **Move to Trash**.

---

## 7. Spesifikasi Fungsional — Modul C: Interactive Home Screen Widgets

Semua widget dibangun menggunakan **Jetpack Glance**, diperbarui otomatis setiap ada perubahan data di Room DB, dan **dipisah secara jelas antara Widget Habit dan Widget To-Do**.

### 7.1 Habit Widgets
| Varian Widget | Ukuran Rekomendasi | Fitur & Interaksi |
| :--- | :--- | :--- |
| **1. Habit Daily & Checklist Widget** | `4x2` / `4x3` (Resizable) | Menampilkan daftar habit aktif hari ini + status hari ini. Tap habit `CHECKLIST` → **langsung toggle centang** tanpa buka app. Tap habit `NUMERIC` / `DURATION` → memunculkan **`HabitQuickInputDialogActivity`** (dialog mini melayang di atas home screen). |
| **2. Habit Weekly Heatmap Widget** | `4x2` / `4x3` (Resizable) | Menampilkan nama habit, 7 kotak hari (**Sen–Min**) pekan berjalan dengan status warna, dan badge persentase target berjalan `[95%]`. Tap hari/habit membuka dialog mini input/edit. |
| **3. Habit Pace / Target Berjalan Widget** | `2x2` / `4x2` (Resizable) | Fokus pada 1 atau beberapa habit pilihan dengan tampilan `[ tercapai / target berjalan (%) \| total target ]` + progress bar berwarna Hijau/Kuning/Merah. |

### 7.2 To-Do List Widgets (ala TickTick)
| Varian Widget | Ukuran Rekomendasi | Fitur & Interaksi |
| :--- | :--- | :--- |
| **1. TickTick-Style Task List Widget** | `4x2` / `4x4` (Resizable) | Dapat dikonfigurasi saat pemasangan untuk menampilkan: `Today`, `Next 7 Days`, `Inbox`, atau `List tertentu`. Menampilkan checkbox berwarna sesuai Priority (**tap langsung centang**), badge tanggal jatuh tempo (merah jika Overdue), dan tombol **`+`** di header untuk memunculkan **`TaskQuickAddDialogActivity`** (dialog mini tambah task). Tap teks task membuka dialog mini edit/detail. |
| **2. Quick Add Task Shortcut Widget** | `1x1` | Ikon `+` ringkas untuk langsung membuka **`TaskQuickAddDialogActivity`** dalam 1 tap. |
| **3. Weekly Task Strip Widget** | `4x1` / `4x2` | Baris 7 hari (`Sen–Min`) yang menampilkan jumlah task per hari di pekan berjalan; tap hari membuka daftar task hari tersebut. |

---

## 8. Spesifikasi Fungsional — Modul D: Settings & Backup Offline

- **Tema Tampilan:** System Default / Light / Dark.
- **Backup & Restore (JSON):**
  - **Export Data:** Mengekspor seluruh tabel (Habits, HabitLogs, Folders, TaskLists, TaskSections, Tasks, Subtasks, Tags, TaskTags) ke 1 file `myowntracker-backup-YYYYMMDD-HHmm.json` melalui Android Storage Access Framework (`ACTION_CREATE_DOCUMENT`).
  - **Import Data:** Memilih file `.json` melalui `ACTION_OPEN_DOCUMENT`, memvalidasi versi skema, menampilkan preview jumlah data sebelum menimpa/merge, lalu restore secara transaksional di Room.
- **Info Threshold & Kalender:** Menampilkan konfigurasi standar (Awal pekan: Senin–Minggu; Threshold warna: Hijau `>=95%`, Kuning `70–94.9%`, Merah `<70%`).

---

## 9. Data Model & ERD (Sync-Ready Schema)

Seluruh entitas menggunakan **UUID String (`id`)**, **`created_at`**, **`updated_at`** (epoch millis UTC), dan **`deleted_at`** (nullable epoch millis untuk soft delete) agar siap di-upgrade ke Cloud Sync di Phase 2 tanpa merombak struktur lokal. Tanggal harian menggunakan string ISO-8601 (`YYYY-MM-DD`) agar kebal terhadap perubahan timezone.

```mermaid
erDiagram
    HABITS ||--o{ HABIT_LOGS : has
    TASK_FOLDERS ||--o{ TASK_LISTS : groups
    TASK_LISTS ||--o{ TASK_SECTIONS : contains
    TASK_LISTS ||--o{ TASKS : contains
    TASK_SECTIONS ||--o{ TASKS : organizes
    TASKS ||--o{ SUBTASKS : has
    TASKS ||--o{ TASK_TAGS : tagged_with
    TAGS ||--o{ TASK_TAGS : applied_to

    HABITS {
        string id PK "UUID"
        string name
        string description
        string input_type "CHECKLIST | NUMERIC | DURATION"
        string unit_label "null | halaman | km | jam.menit"
        string period_type "WEEKLY | MONTHLY | TOTAL_ONLY"
        double target_per_period "minutes for DURATION"
        double daily_min_target "nullable"
        string start_date "YYYY-MM-DD"
        string end_date "YYYY-MM-DD nullable"
        string color_hex
        string icon_name
        int sort_order
        boolean is_archived
        long created_at
        long updated_at
        long deleted_at "nullable"
    }

    HABIT_LOGS {
        string id PK "UUID"
        string habit_id FK
        string log_date "YYYY-MM-DD"
        double value "1/0 or numeric or total_minutes"
        string note "nullable"
        long created_at
        long updated_at
        long deleted_at "nullable"
    }

    TASK_FOLDERS {
        string id PK "UUID"
        string name
        int sort_order
        boolean is_expanded
        long created_at
        long updated_at
        long deleted_at "nullable"
    }

    TASK_LISTS {
        string id PK "UUID"
        string folder_id FK "nullable"
        string name
        string color_hex
        string icon_name
        int sort_order
        long created_at
        long updated_at
        long deleted_at "nullable"
    }

    TASK_SECTIONS {
        string id PK "UUID"
        string list_id FK
        string name
        int sort_order
        long created_at
        long updated_at
        long deleted_at "nullable"
    }

    TASKS {
        string id PK "UUID"
        string list_id FK "nullable = Inbox"
        string section_id FK "nullable"
        string title
        string notes
        string priority "NONE | LOW | MEDIUM | HIGH"
        string due_date "YYYY-MM-DD nullable"
        string recurrence_rule "JSON/RRULE nullable"
        boolean is_completed
        long completed_at "nullable"
        boolean is_trashed
        long trashed_at "nullable"
        int sort_order
        long created_at
        long updated_at
        long deleted_at "nullable"
    }

    SUBTASKS {
        string id PK "UUID"
        string task_id FK
        string title
        boolean is_completed
        int sort_order
        long created_at
        long updated_at
        long deleted_at "nullable"
    }

    TAGS {
        string id PK "UUID"
        string name
        string color_hex
        long created_at
        long updated_at
        long deleted_at "nullable"
    }

    TASK_TAGS {
        string task_id PK,FK
        string tag_id PK,FK
        long created_at
    }
```

### Constraint Penting Database
- `HABIT_LOGS` memiliki **Unique Index** pada `(habit_id, log_date)` untuk mencegah duplikasi log pada tanggal yang sama (input ulang pada hari yang sama melakukan *upsert*).
- `TAGS` memiliki **Unique Index** pada `LOWER(name)` (case-insensitive) untuk item yang belum soft-deleted.

---

## 10. Repository Contracts (Kontrak UI ↔ Data untuk Frontend-First)

Agar Layer UI bisa dibangun terlebih dahulu dengan **Mock/Stub Data** sebelum Room DB dihubungkan (workflow NgodingPakeAI), semua ViewModel hanya bergantung pada interface berikut:

### `HabitRepository`
- `observeActiveHabits(): Flow<List<Habit>>`
- `observeCompletedHabits(): Flow<List<Habit>>`
- `observeHabitLogs(habitIds: List<String>, startDate: LocalDate, endDate: LocalDate): Flow<List<HabitLog>>`
- `getHabitById(id: String): Habit?`
- `upsertHabit(habit: Habit)`
- `archiveHabit(id: String, archived: Boolean)`
- `softDeleteHabit(id: String)`
- `upsertHabitLog(habitId: String, date: LocalDate, value: Double, note: String?)`
- `deleteHabitLog(habitId: String, date: LocalDate)`

### `TaskRepository`
- `observeTasksBySmartList(smartList: SmartListType, today: LocalDate): Flow<List<TaskWithDetails>>`
- `observeTasksByList(listId: String): Flow<List<TaskWithDetails>>`
- `observeTasksByTag(tagId: String): Flow<List<TaskWithDetails>>`
- `observeFoldersAndLists(): Flow<List<FolderWithLists>>`
- `observeSections(listId: String): Flow<List<TaskSection>>`
- `observeTags(): Flow<List<Tag>>`
- `getTaskWithDetails(taskId: String): TaskWithDetails?`
- `upsertTask(task: Task, tagIds: List<String>)`
- `toggleTaskCompletion(taskId: String, completed: Boolean)` *(menangani recurring generation)*
- `moveTaskToTrash(taskId: String)` / `restoreTaskFromTrash(taskId: String)` / `permanentlyDeleteTask(taskId: String)`
- `upsertSubtask(subtask: Subtask)` / `toggleSubtask(subtaskId: String, completed: Boolean)` / `deleteSubtask(subtaskId: String)`
- `reorderTasks(orderedIds: List<String>)`
- `upsertFolder(...)` / `upsertList(...)` / `upsertSection(...)` / `upsertTag(...)`

### `BackupRepository`
- `exportAllToJson(): String`
- `validateBackupJson(json: String): BackupPreview`
- `importFromJson(json: String, mode: ImportMode)`

---

## 11. Edge Cases & Business Rules

1. **Over-achievement (> 100%):** Jika target berjalan `60 jam` dan pengguna sudah mencapai `72 jam`, persentase tampil **`120%`** (tidak di-cap di `100%`), progress bar penuh dengan warna **Hijau**.
2. **Habit Baru Dimulai di Masa Depan:** Jika `start_date > today`, `running_target = 0`, persentase tampil `0%` (atau label *Belum dimulai*) tanpa error *division by zero*.
3. **Habit Lewat `end_date`:** Tidak lagi menambah `running_target` setelah `end_date`; otomatis tampil di sub-tab `Completed` dengan `running_target == full_target`.
4. **Edit Hari Lalu di Pekan Sebelumnya:** Perubahan nilai di hari yang kelewat (misal 3 minggu lalu) langsung memicu re-kalkulasi total capaian, persentase target berjalan, heatmap, dan sinkronisasi tampilan widget.
5. **Input `0` pada Numeric/Duration:** Menghapus atau men-set nilai log ke `0` dianggap hari kosong (tidak aktif).
6. **Sinkronisasi Widget:** Setiap mutasi data pada `HabitRepository` atau `TaskRepository` memanggil `WidgetUpdater.refreshHabitWidgets()` / `WidgetUpdater.refreshTaskWidgets()` secara non-blocking.

---

## 12. Kriteria Selesai Phase 1 (Definition of Done)

- [ ] Build debug & release `.apk` sukses tanpa error (`./gradlew assembleDebug` / `assembleRelease`).
- [ ] Aplikasi berjalan 100% offline tanpa izin internet wajib.
- [ ] Seluruh 3 tipe input Habit (`Checklist`, `Numeric`, `Duration jam.menit`) berfungsi akurat dengan unit test lolos pada `PaceCalculator` dan `DurationParser`.
- [ ] Tampilan multi-zoom (`Pekan`, `Bulan`, `Semester`, `Tahun`) + edit hari kelewat berjalan mulus.
- [ ] Modul To-Do List terpisah di tab sendiri dengan seluruh fitur TickTick Phase 1 (Smart Lists, Folders/Lists/Sections, Tags, Priority checkbox warna, Subtasks, Recurring, Quick Add, Sort/Reorder, Swipe Actions).
- [ ] Semua varian Widget Habit & Widget To-Do dapat dipasang di Home Screen Android, interaktif langsung (toggle + mini dialog), dan selalu sinkron dengan data aplikasi.
- [ ] Fitur Export & Import JSON berhasil memulihkan 100% data di perangkat bersih.
