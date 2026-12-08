# Product Requirements Document (PRD) — MyOwnTracker

> **Versi Dokumen:** 1.1 (Multi-Space, 4-Tab Navigation & Clean TickTick UX)  
> **Tanggal:** 2026-12-07  
> **Status:** Ready for Development (Phase 1 — Offline-First Android MVP)  
> **Repository:** `ridchive/myowntracker`

---

## 1. Ringkasan Eksekutif & Visi Produk

**MyOwnTracker** adalah aplikasi Android pribadi (*offline-first*, distribusi `.apk`) yang mengorganisasi produktivitas ke dalam **Multi-Space** (ruang kerja terisolasi ala TickTick / Notion pages, mis. *Pribadi*, *Kerja*, *Kuliah*). Di dalam setiap Space, dua kebutuhan produktivitas utama berjalan dengan pemisahan ruang kerja yang tegas:

1. **Custom Habit & Target Tracker (Tab `Habits` Harian + Tab `Overview`):** Pelacak kebiasaan dan target jangka menengah–panjang yang fleksibel—mendukung satuan kustom (checklist, angka bebas, dan durasi `jam.menit`), mode frekuensi **`Daily (M T W T F S S)`** dengan hari libur (*greyed-out*) maupun target periodik (**`Weekly`**, **`Monthly`**, **`Total`**), **Target Berjalan (Running Pace Target)**, tampilan harian yang fokus, serta **Overview multi-skala** (`Pekan` editable; `Bulan`, `Semester`, `Tahun` heatmap simpel read-only tanpa scroll horizontal).
2. **TickTick-Style To-Do List & Notes (Tab `Tasks`):** Pengelola tugas harian yang lega dan tidak penuh sesak (Smart Lists termasuk `Notes`, Folder/List/Section, `Pinned` section, Tags, Subtasks inline yang bisa di-expand/collapse, Priority berwarna pada checkbox, Recurring Tasks, **Compact Quick Add Bar** berbasis ikon popover, **Convert to Note**, dan Swipe Actions), terpisah secara total dari modul Habit.

Keduanya dilengkapi **Interactive Home Screen Widgets (terpisah antara Habit Widget dan To-Do Widget, dan setiap widget dapat di-pin ke 1 Space tertentu)** agar pengguna dapat mencentang maupun menginput progres langsung dari layar utama HP melalui **mini dialog overlay** tanpa harus membuka aplikasi penuh.

---

## 2. Roadmap Bertahap (Phased Scope)

| Phase | Fokus Utama | Status |
| :--- | :--- | :--- |
| **Phase 1 (MVP — Saat Ini)** | **Full Offline Native Android App (`.apk`)**: Arsitektur **Multi-Space** (CRUD, Archive, 7-day auto-purge Trash + Buang Langsung), 4-Tab UI (`Habits` Harian, `Overview`, `Tasks` ala TickTick + `Convert to Note`, `Settings`), Interactive Home Screen Widgets (Habit & To-Do terpisah, pin per Space + Mini Dialog), JSON Export/Import (Per Space & Semua Space). Skema DB **sync-ready** (UUID + timestamps + soft delete). *Tanpa local notification/reminder.* | **In Scope (Aktif)** |
| **Phase 2 (Future)** | **Cloud Sync & Web Dashboard**: Backend API + Cloud DB (mis. Supabase atau Laravel + MySQL), Autentikasi, Background Sync Queue (HP Android ↔ Laptop Web App), Conflict Resolution, Local Notification/Reminder, dan Focus/Pomodoro Timer terhubung ke Habit durasi. | *Out of Scope (Roadmap)* |
| **Phase 3 (Future)** | **Multi-Account & Ekspansi Platform**: Dukungan multi-akun/workspace kolaboratif, sharing opsional, dan opsi build ulang untuk iOS/Apple ecosystem jika dibutuhkan. | *Out of Scope (Roadmap)* |

---

## 3. Tech Stack & Arsitektur (Phase 1)

| Layer | Teknologi | Alasan Pemilihan |
| :--- | :--- | :--- |
| **Platform** | Native Android (Min SDK 26 / Android 8.0+, Target SDK 35) | Performa native, distribusi `.apk` langsung, integrasi Home Screen Widget terbaik tanpa bridge rumit. |
| **Bahasa** | Kotlin + Coroutines & Flow | Standar modern Android, reaktif untuk UI & perubahan database lokal. |
| **UI Framework** | Jetpack Compose + Material 3 | UI deklaratif, mudah dipecah per komponen & dibangun *frontend-first* dengan state mock. |
| **Home Screen Widget** | Jetpack Glance (`glance-appwidget`) | Cara resmi & modern membuat widget Android interaktif (checkbox langsung + trigger Transparent Dialog Activity). |
| **Database Lokal** | Room (SQLite) | Offline-first tangguh, query agregasi cepat untuk heatmap/pace & isolasi per `space_id`, mendukung migrasi skema. |
| **Dependency Injection** | Hilt (Dagger Hilt) | Memudahkan swap antara `Fake/MockRepository` (Layer UI) dan `RoomRepository` (Layer Data). |
| **Date & Time** | `java.time` (`LocalDate`, `YearMonth`, `IsoFields`) | Perhitungan kalender Senin–Minggu yang akurat tanpa bug timezone/DST. |
| **Serialization / Backup** | `kotlinx.serialization` (JSON) | Export & Import per Space maupun seluruh Space dalam 1 file `.json` yang bersih. |

### Prinsip Arsitektur (Clean Modular Offline-First)
```mermaid
flowchart TD
    UI["Compose UI Screens & Glance Widgets"] --> VM["ViewModels / StateHolders\n(Scoped by Active Space)"]
    VM --> Domain["Domain UseCases & Calculators\n(PaceCalculator, DurationParser, RecurrenceEngine)"]
    Domain --> Repo["Repository Interfaces\n(Space, Habit, Task, Backup)"]
    Repo -.->|"Layer 1: Frontend-First"| Mock["Fake / Mock Repositories\n(In-Memory Seed Data)"]
    Repo -->|"Layer 2: Real Data"| Room["Room Repositories & DAOs\n(SQLite Sync-Ready Schema)"]
```

---

## 4. Arsitektur Multi-Space, Navigasi & Struktur Layar

### 4.1 Konsep Multi-Space (Isolasi, Archive & 7-Day Trash)
- **Isolasi 100% per Space:** Setiap `Space` memiliki data `Habits`, `HabitLogs`, `TaskFolders`, `TaskLists`, `TaskSections`, `Tasks/Notes`, `Subtasks`, dan `Tags` sendiri (`space_id`). Pengaturan tampilan (Tema) dan Info Aplikasi di Tab `Settings` bersifat **global**.
- **Space Sidebar (TickTick-style Navigation Drawer):**
  - Dapat dibuka dari tombol menu (`☰`) / indikator Space di pojok kiri atas TopAppBar pada tab `Habits`, `Overview`, dan `Tasks`.
  - Menampilkan daftar Space aktif untuk berpindah Space, tombol **`+ Space Baru`**, aksi Edit (nama, ikon, warna, deskripsi), serta akses ke daftar **`Archived Spaces`** dan **`Trash Spaces`**.
  - Khusus di tab **`Tasks`**, bagian atas Sidebar memuat Space Switcher dan bagian bawah langsung memuat Smart Lists, Lists & Folders, Tags, Completed, dan Trash milik Space yang sedang aktif.
- **Aturan Minimum Space:** Minimal wajib tersisa **1 Space aktif** (Space aktif terakhir tidak dapat diarsipkan atau dibuang ke Trash).
- **Space Archive:** Space yang sudah tidak aktif sementara dapat di-**Archive** (`is_archived = true`, `archived_at`) dan dapat dipulihkan (*Unarchive*) kapan saja tanpa kehilangan data.
- **Space Trash (Auto-Purge 7 Hari + Buang Langsung):**
  - Space yang dihapus tidak langsung lenyap, melainkan masuk ke **Trash** (`is_trashed = true`, `trashed_at`).
  - Jika dibiarkan selama **7 hari** sejak `trashed_at`, sistem otomatis menghapusnya secara permanen (*auto-purge* dijalankan saat aplikasi dibuka / memuat daftar Space).
  - Di dalam daftar Trash Space, ditampilkan sisa hari sebelum terhapus otomatis beserta tombol **Restore** dan **Buang Langsung (Hapus Permanen)**.

### 4.2 Bottom Navigation Bar (4 Tab Terpisah)
Aplikasi memisahkan secara penuh alur harian, tinjauan jangka panjang, to-do list, dan pengaturan pada **4 tab Bottom Navigation Bar** (mempertahankan state tiap tab saat berpindah):

1. **`Habits` Tab (Harian)** — Fokus check-in & input habit hari ini (dengan strip 7 hari & navigasi tanggal ringan), Add/Edit/Remove habit, serta quick input dialog.
2. **`Overview` Tab** — Visualisasi & analisis multi-skala habit (`Pekan` editable; `Bulan`, `Semester`, `Tahun` heatmap simpel read-only) + Sub-tab **`Completed / Archived`**.
3. **`Tasks` Tab** — To-Do List & Notes ala TickTick (dengan Sidebar terintegrasi untuk Space Switcher, Smart Lists termasuk `Notes`, Folders, Lists, dan Tags).
4. **`Settings` Tab** — Tema global (Sistem/Terang/Gelap), Export/Import Backup JSON (Per Space & Semua Space), Referensi Aturan, Info Versi.

Selain layar utama, terdapat **2 Transparent Overlay Dialog Activities** (khusus dipanggil dari Home Screen Widget tanpa membuka full app):
- `HabitQuickInputDialogActivity` — Pop-up mini untuk mengisi angka atau durasi (`jam.menit`) dari Habit Widget.
- `TaskQuickAddDialogActivity` — Pop-up mini untuk menambah atau mengedit task dari To-Do Widget.

---

## 5. Spesifikasi Fungsional — Modul A: Habit & Target Tracker

### 5.1 Tipe Input & Satuan Kustom
Saat membuat atau mengedit Habit, pengguna memilih **Tipe Input**:

| Tipe Input (`input_type`) | Cara Input Harian | Penyimpanan Internal (`value`) | Contoh Kasus |
| :--- | :--- | :--- | :--- |
| **`CHECKLIST`** | Tap centang (Selesai = `1`, Belum = `0`). Maksimal 1x/hari. | `Int` (`0` atau `1`) | Tahajjud `3x / pekan` atau Olahraga `Daily (tanpa Rabu)` |
| **`NUMERIC`** | Input angka bulat atau desimal + satuan teks bebas (preset: `halaman`, `jam (desimal)`, `km`, `kali`, atau ketik sendiri). | `Double` (mis. `30.0`, `2.5`) | Baca Buku `100 halaman / bulan` |
| **`DURATION`** | Input durasi format `jam.menit` (mis. `2.30` = 2 jam 30 menit, `1.47` = 1 jam 47 menit). Penjumlahan berbasis menit (`2.30 + 1.47 = 4j 17m`). | `Int` total menit (`150 + 107 = 257` menit) | Produktif `10 jam / pekan` |

#### Aturan Parsing & Validasi `DURATION` (`jam.menit`)
- Pengguna dapat mengetik angka dengan pemisah titik `.` atau titik dua `:` (mis. `2.30` atau `2:30`), atau pakai input terpisah `Jam` & `Menit` di mini dialog agar nol kesalahan.
- Bagian kiri (`X`) = jam (`>= 0`); bagian kanan (`YY`) = menit (`00`–`59`). Validasi menolak menit `>= 60` (mis. `2.75` menampilkan pesan error: *"Menit harus antara 00–59"*).
- Semua akumulasi dilakukan dalam **satuan menit bulat** lalu diformat balik ke tampilan ramah baca: mis. `4j 17m`.

### 5.2 Frequency, Target, & Form Buat Habit yang Ringkas (Ala TickTick)
Agar form pembuatan/edit Habit terasa lega dan tidak penuh sesak, form disusun dalam **kartu ringkas**:
- **Nama, Ikon & Warna Aksen** (baris atas ringkas).
- **Card `Frequency` (1 Pemilih 4 Mode):**
  1. **`DAILY`** — Menampilkan 7 tombol bulat hari **`M T W T F S S`** (Senin–Minggu). Tap hari mana saja untuk **greyed-out (nonaktif/libur)**, mis. menonaktifkan `W` (Rabu) berarti habit berlaku setiap hari selain Rabu. Nilai `target_per_period` menjadi target per hari aktif (untuk `CHECKLIST` default `1`; untuk `NUMERIC`/`DURATION` mis. `10 halaman/hari` atau `0.30` jam/hari).
  2. **`WEEKLY`** — Dihitung per pekan **Senin–Minggu** tanpa perlu memilih hari aktif (mis. `10 jam / pekan` atau `3x / pekan`).
  3. **`MONTHLY`** — Dihitung per bulan kalender tanpa perlu memilih hari aktif (mis. `100 halaman / bulan`).
  4. **`TOTAL_ONLY`** — Target kumulatif total antara `start_date` s.d. `end_date` (mis. `1000 halaman` dalam 3 bulan).
- **Card `Goal & Schedule` (Baris key-value ringkas yang membuka picker/input saat di-tap):**
  - `Goal >` (Tipe Input, Satuan, Nilai Target + opsional Target Minimal Harian)
  - `Start Date >` (default hari ini atau Senin pekan berjalan)
  - `End Date / Goal Days >` (default `Forever` / Ongoing, atau pilih tanggal selesai untuk mode *Bounded* dengan live preview `Target Penuh`)
  - Catatan/Deskripsi (opsional).

### 5.3 Rumus Target Berjalan (Running Pace) & Progress Indicator

#### Perhitungan Target Penuh & Target Berjalan
- **`DAILY` (dengan `active_days` `M T W T F S S`):**
  $$\text{elapsed\_active\_days} = \text{jumlah hari pada } [\text{start\_date}, \min(\text{today}, \text{end\_date})] \text{ yang termasuk } \text{active\_days}$$
  $$\text{running\_target} = \text{elapsed\_active\_days} \times \text{target\_per\_period}$$
  *(Hari yang di-greyed-out tidak menambah tanggungan target; jika tetap dikerjakan pada hari libur, kontribusinya tetap dihitung ke `total_achieved` dan mendukung overflow `> 100%`.)*
- **`WEEKLY`:**
  $$\text{elapsed\_weeks} = \text{jumlah pekan Senin–Minggu dari pekan}(\text{start\_date}) \text{ sampai pekan}(\min(\text{today}, \text{end\_date}))$$
  $$\text{running\_target} = \text{elapsed\_weeks} \times \text{target\_per\_period}$$
- **`MONTHLY`:**
  $$\text{elapsed\_months} = \text{jumlah bulan dari bulan}(\text{start\_date}) \text{ sampai bulan}(\min(\text{today}, \text{end\_date}))$$
  $$\text{running\_target} = \text{elapsed\_months} \times \text{target\_per\_period}$$
- **`TOTAL_ONLY` (punya `end_date`):**
  $$\text{running\_target} = \text{full\_target} \times \frac{\text{elapsed\_days}}{\text{total\_days}}$$
- **Persentase Capaian Berjalan (`pace_percentage`):**
  $$\text{pace\_percentage} = \frac{\text{total\_achieved}}{\text{running\_target}} \times 100\%$$
  - **Boleh melebihi 100%** (overflow tidak di-cap).

#### Format Tampilan Progress Indicator
- Habit dengan `end_date`: `[ 57j 30m / 60j (95.8%) | 260j ]`
- Habit Ongoing (tanpa `end_date`): `[ 57j 30m / 60j (95.8%) ]`

#### Aturan Warna Indikator (Color Coding)
| Rentang Persentase | Status | Warna Teks & Progress Bar |
| :--- | :--- | :--- |
| **`>= 95%`** | On Track / Exceeding | **Hijau** (`#16A34A` / Material Green) |
| **`70% – 94.9%`** | Slightly Behind | **Kuning / Amber** (`#D97706` / Material Amber) |
| **`< 70%`** | Behind Target | **Merah** (`#DC2626` / Material Red) |

### 5.4 Tab `Habits` (Harian)
- **Header & Strip 7 Hari:** TopAppBar menampilkan tombol Space Sidebar (`☰`) + nama Space aktif; di bawahnya terdapat **strip tanggal 7 hari** (`Mon 7`, `Tue 8`, dst. dengan hari terpilih dilingkari) + navigasi ringan `< Hari Ini >` agar mudah melengkapi kemarin jika terlewat.
- **Daftar Habit Aktif Hari Terpilih:**
  - Kartu bersih berisi ikon/warna aksen, nama habit, progres hari terpilih, dan ringkasan pace.
  - Tap habit `CHECKLIST` langsung toggle selesai/belum; tap habit `NUMERIC`/`DURATION` membuka **`HabitQuickInputDialog`**.
  - Menu aksi (Edit / Arsip / Hapus) pada tiap kartu + **FAB `+`** untuk membuat habit baru.
- **Section Collapsible `"Tidak Dijadwalkan Hari Ini"`:** Khusus untuk habit mode `DAILY` yang hari terpilihnya sedang di-greyed-out (libur), habit tersebut diletakkan di bagian bawah yang ter-collapse secara default agar layar tetap bersih, namun tetap bisa dibuka dan diisi jika pengguna ternyata mengerjakannya.

### 5.5 Tab `Overview` (Multi-Zoom Simpel & Completed)
Tab `Overview` memiliki 2 sub-tab: **`Active (N)`** dan **`Completed (N)`**.

Di sub-tab **`Active`**, tersedia **Zoom Switcher**: `Pekan` | `Bulan` | `Semester` | `Tahun`:
1. **Mode `Pekan` (Editable — Default):**
   - Header navigasi pekan `< Pekan N (Sen–Min) >` + tombol cepat `Hari Ini`.
   - Kartu Habit menampilkan nama habit, tombol edit, progres pekan terpilih, 7 sel hari (`Mon`–`Sun`) yang **bisa di-tap** untuk toggle (`CHECKLIST`) atau buka `HabitQuickInputDialog` (`NUMERIC`/`DURATION`) termasuk mengisi hari lalu yang terlewat, serta baris `tercapai / target berjalan (%) | total target` di bagian bawah.
2. **Mode `Bulan` (Read-Only / Non-Interaktif — Heatmap Simpel):**
   - Hanya menampilkan heatmap secara bersih & minimalis (tanpa aksi tap/popup).
   - **Header kartu:** Kiri **`[ Judul Habit ]`** — Kanan **`[ Nama Bulan singkat, mis. "Sept" ]`**.
   - **Grid kalender:** Label hari Bahasa Inggris (**`Mon Tue Wed Thu Fri Sat Sun`**).
     - Tipe `CHECKLIST`: sel yang terisi tampil sebagai **kotak berwarna** (tanpa ikon ceklis `✓`), sel belum terisi tampil kosong/abu samar.
     - Tipe `NUMERIC` / `DURATION`: sel berwarna dengan tampilan angka/durasi singkatnya.
     - Hari libur (`Daily` greyed-out): ditandai kotak samar/arsir.
   - **Footer kartu (di bawah heatmap):** Baris `tercapai / target berjalan (%) | total target` dengan warna Hijau/Kuning/Merah.
3. **Mode `Semester` (6 Bulan) & `Tahun` (12 Bulan) — Read-Only / Non-Interaktif:**
   - Hanya menampilkan GitHub-style contribution heatmap secara bersih tanpa aksi tap/popup.
   - **Header kartu:** Kiri **`[ Judul Habit ]`** — Kanan **`[ Periode, mis. "Sem 1 2026" atau "2026" ]`**.
   - **Aturan Fit-Width Tahun:** Pada mode **`Tahun`**, seluruh 52–53 kolom pekan (Jan–Des) **harus muat terlihat semua sekaligus dalam lebar layar tanpa horizontal scroll** (ukuran sel otomatis menyesuaikan lebar layar).
   - **Footer kartu (di bawah heatmap):** Baris `tercapai / target berjalan (%) | total target` dengan warna indikator.

### 5.6 Sub-Tab `Completed / Archived` & Summary (di Tab `Overview`)
- Habit yang melewati `end_date` (atau diarsipkan manual) muncul pada sub-tab **`Completed`** di Tab `Overview`.
- Menampilkan **Summary Card** lengkap: periode (`start_date` – `end_date`), total tercapai vs target penuh + persentase akhir berwarna, jumlah hari aktif, rata-rata per pekan/bulan, pekan terbaik, mini heatmap keseluruhan, serta opsi **Reopen**, **Duplicate**, dan **Hapus**.

---

## 6. Spesifikasi Fungsional — Modul B: To-Do List & Notes ala TickTick

Modul `Tasks` berdiri sepenuhnya terpisah dari `Habits`, terisolasi dalam Space aktif, dan mengadopsi ergonomi bersih khas **TickTick**:

### 6.1 Sidebar Terintegrasi (Space Switcher + Smart Lists)
- **Bagian Atas Sidebar:** Space Switcher (daftar Space aktif, `+ Space Baru`, Archive & Trash Space).
- **Smart Lists (Milik Space Aktif):**
  - **Today:** Task jatuh tempo hari ini + section terpisah **Overdue** di bagian atas (tanggal merah).
  - **Next 7 Days:** Task 7 hari ke depan dikelompokkan per tanggal (`Hari Ini`, `Besok`, dst.).
  - **Inbox:** Task/Note yang belum dimasukkan ke List kustom mana pun.
  - **Notes:** Daftar seluruh item berstatus **Note** (`is_note = true`) lintas List dalam Space aktif.
  - **All:** Semua task/note aktif lintas List.
  - **Completed:** Riwayat task selesai (bisa di-uncheck untuk dikembalikan).
  - **Trash:** Task/Note terhapus sementara (*soft delete*), mendukung **Restore** dan **Empty Trash / Delete Permanently**.
- **Organisasi Kustom:**
  - **Folders** (expand/collapse), **Lists** (nama, warna, ikon), **Sections** (kartu pembatas collapsible di dalam List, mis. *Random*, *Backlog*), dan **Tags** (`#kerja`, `#penting`).

### 6.2 Tampilan Bersih, Pinned, Convert to Note & Inline Subtasks
- **Tampilan Kartu Section yang Lega:** Setiap Section (termasuk **`Pinned`** di paling atas jika ada item yang di-pin) tampil sebagai kartu rapi dengan judul + jumlah item + ikon collapse (`4 v`), tanpa elemen tombol `↑`/`↓` yang menumpuk di tiap baris.
- **Pin Task / Note (`is_pinned`):** Task maupun Note dapat di-pin agar selalu tampil di kartu **`Pinned`** paling atas pada daftar aktif.
- **Convert to Note (`is_note`):**
  - Tersedia dari menu **`••• More`** di Compact Quick Add Bar maupun dari menu di `TaskDetailSheet`.
  - Item Note tampil **tanpa checkbox** (memakai ikon dokumen/note + judul + preview isi & tanggal dibuat), dapat tinggal di List yang sama sekaligus muncul di Smart List **`Notes`**, dan dapat di-**`Convert to Task`** balik kapan saja.
- **Checkbox Berwarna Sesuai Priority (Signature TickTick):**
  - `HIGH` → Merah (`#EF4444`), `MEDIUM` → Kuning/Oranye (`#F59E0B`), `LOW` → Biru (`#3B82F6`), `NONE` → Abu-abu (`#9CA3AF`).
- **Inline Expandable Subtasks:** Baris task yang memiliki subtasks menampilkan indikator progres (`4/6`) dan ikon panah (`v`) untuk **expand/collapse subtasks langsung di list** tanpa harus masuk ke halaman detail.
- **Due Date & Recurring Task:**
  - `NONE`, `DAILY`, `WEEKLY` (pilih hari tertentu), `MONTHLY`, `YEARLY`, atau `CUSTOM`.
  - Mencentang recurring task menandai instance saat ini selesai dan otomatis membuat instance berikutnya.
- **Compact Quick Add Bar (`+` FAB — Ala TickTick):**
  - Tidak menumpuk semua chip sekaligus di layar. Hanya menampilkan input teks `"What would you like to do?"` di atas keyboard + **1 baris ikon kecil**:
    `[📅 Date]` `[🚩 Priority]` `[🏷️ Tag]` `[📥 List]` `[••• More]` + tombol **Kirim**.
  - Mengetuk ikon membuka **popover / sub-sheet ringan** khusus atribut tersebut:
    - `📅 Date`: shortcut (`Today`, `Tomorrow`, `Next Monday`), kalender bulanan `Mon–Sun`, dan baris `Repeat`.
    - `🚩 Priority`: floating dropdown (`High`, `Medium`, `Low`, `No Priority`).
    - `🏷️ Tag` & `📥 List`: picker ringkas.
    - `••• More`: opsi **`Convert to Note`** (langsung buat sebagai Note) & opsi tambahan.
- **Sort, Reorder & Swipe Actions:**
  - Sort by: Manual (Drag & Drop), Due Date, Priority, Title; toggle *Show / Hide Completed*.
  - Swipe kanan/kiri: Reschedule tanggal atau Move to Trash (+ Undo Snackbar).

---

## 7. Spesifikasi Fungsional — Modul C: Interactive Home Screen Widgets

Semua widget dibangun menggunakan **Jetpack Glance**, diperbarui otomatis setiap ada perubahan data di Room DB, **dipisah secara jelas antara Widget Habit dan Widget To-Do**, dan **setiap widget di-pin ke 1 Space tertentu saat dipasang** melalui Configuration Activity (sehingga pengguna bisa memasang widget Space *Kerja* dan Space *Pribadi* berdampingan di Home Screen).

### 7.1 Habit Widgets (Pin per Space)
| Varian Widget | Ukuran Rekomendasi | Fitur & Interaksi |
| :--- | :--- | :--- |
| **1. Habit Daily & Checklist Widget** | `4x2` / `4x3` (Resizable) | Menampilkan daftar habit aktif hari ini dari Space terpilih. Tap habit `CHECKLIST` → **langsung toggle centang** tanpa buka app. Tap habit `NUMERIC` / `DURATION` → memunculkan **`HabitQuickInputDialogActivity`** (dialog mini melayang di atas home screen). |
| **2. Habit Weekly Heatmap Widget** | `4x2` / `4x3` (Resizable) | Menampilkan nama habit dari Space terpilih, 7 kotak hari (`Mon–Sun`) pekan berjalan dengan status warna, dan badge persentase target berjalan `[95%]`. Tap hari/habit membuka dialog mini input/edit. |
| **3. Habit Pace / Target Berjalan Widget** | `2x2` / `4x2` (Resizable) | Fokus pada 1 atau beberapa habit pilihan dalam Space terpilih dengan tampilan `[ tercapai / target berjalan (%) \| total target ]` + progress bar berwarna Hijau/Kuning/Merah. |

### 7.2 To-Do List Widgets (Pin per Space, ala TickTick)
| Varian Widget | Ukuran Rekomendasi | Fitur & Interaksi |
| :--- | :--- | :--- |
| **1. TickTick-Style Task List Widget** | `4x2` / `4x4` (Resizable) | Dikonfigurasi untuk **1 Space tertentu** + sumber (`Today`, `Next 7 Days`, `Inbox`, `Notes`, atau `List tertentu`). Menampilkan checkbox berwarna sesuai Priority (**tap langsung centang**), badge tanggal/Overdue merah, tombol **`+`** di header → **`TaskQuickAddDialogActivity`**, dan tap teks task → edit cepat. |
| **2. Quick Add Task Shortcut Widget** | `1x1` | Dikonfigurasi ke 1 Space target; 1 tap langsung membuka **`TaskQuickAddDialogActivity`** untuk Space tersebut. |
| **3. Weekly Task Strip Widget** | `4x1` / `4x2` | Baris 7 hari (`Mon–Sun`) menampilkan jumlah task per hari pada Space terpilih. |

---

## 8. Spesifikasi Fungsional — Modul D: Settings & Backup Offline (Per Space & Semua Space)

- **Tema Tampilan (Global):** Sistem / Terang / Gelap.
- **Backup & Restore (JSON — Per Space & Semua Space):**
  - **Export Space Aktif:** Mengekspor seluruh data milik Space yang sedang aktif (Space metadata, Habits, HabitLogs, Folders, Lists, Sections, Tasks/Notes, Subtasks, Tags, TaskTags) ke `myowntracker-space-<slug>-YYYYMMDD-HHmm.json` via Android SAF (`ACTION_CREATE_DOCUMENT`).
  - **Export Semua Space:** Mengekspor seluruh Space beserta isinya ke `myowntracker-all-YYYYMMDD-HHmm.json`.
  - **Import JSON:** Memilih file `.json` via `ACTION_OPEN_DOCUMENT`, mendeteksi otomatis apakah file berisi **1 Space** atau **Semua Space**, memvalidasi versi skema, lalu menampilkan **Dialog Preview** jumlah data:
    - Jika file berisi **1 Space**, pengguna memilih mode: **`Buat sebagai Space Baru`** *(default aman, ID baru di-generate agar tidak pernah bentrok)* atau **`Timpa Space Aktif`**.
    - Jika file berisi **Semua Space**, pengguna mengonfirmasi restore seluruh Space secara transaksional di Room.
- **Info Threshold & Kalender:** Referensi aturan (Awal pekan: Senin–Minggu; Format durasi `jam.menit`; Threshold warna: Hijau `>=95%`, Kuning `70–94.9%`, Merah `<70%`; Retensi Trash Space: 7 hari).

---

## 9. Data Model & ERD (Sync-Ready Multi-Space Schema)

Seluruh entitas menggunakan **UUID String (`id`)**, **`created_at`**, **`updated_at`** (epoch millis UTC), dan **`deleted_at`** (nullable epoch millis untuk soft delete) agar siap di-upgrade ke Cloud Sync di Phase 2. Tanggal harian menggunakan string ISO-8601 (`YYYY-MM-DD`).

```mermaid
erDiagram
    SPACES ||--o{ HABITS : isolates
    SPACES ||--o{ TASK_FOLDERS : isolates
    SPACES ||--o{ TASK_LISTS : isolates
    SPACES ||--o{ TASKS : isolates
    SPACES ||--o{ TAGS : isolates
    HABITS ||--o{ HABIT_LOGS : has
    TASK_FOLDERS ||--o{ TASK_LISTS : groups
    TASK_LISTS ||--o{ TASK_SECTIONS : contains
    TASK_LISTS ||--o{ TASKS : contains
    TASK_SECTIONS ||--o{ TASKS : organizes
    TASKS ||--o{ SUBTASKS : has
    TASKS ||--o{ TASK_TAGS : tagged_with
    TAGS ||--o{ TASK_TAGS : applied_to

    SPACES {
        string id PK "UUID"
        string name
        string description
        string color_hex
        string icon_name
        int sort_order
        boolean is_archived
        long archived_at "nullable"
        boolean is_trashed
        long trashed_at "nullable (auto-purge 7d)"
        long created_at
        long updated_at
        long deleted_at "nullable"
    }

    HABITS {
        string id PK "UUID"
        string space_id FK
        string name
        string description
        string input_type "CHECKLIST | NUMERIC | DURATION"
        string unit_label "null | halaman | km | jam.menit"
        string period_type "DAILY | WEEKLY | MONTHLY | TOTAL_ONLY"
        string active_days "CSV 1..7 for DAILY (e.g. 1,2,4,5,6,7)"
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
        string space_id FK
        string name
        int sort_order
        boolean is_expanded
        long created_at
        long updated_at
        long deleted_at "nullable"
    }

    TASK_LISTS {
        string id PK "UUID"
        string space_id FK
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
        string space_id FK
        string list_id FK "nullable = Inbox"
        string section_id FK "nullable"
        string title
        string notes
        boolean is_note "Convert to Note flag"
        boolean is_pinned "Pinned section flag"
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
        string space_id FK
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
- `HABIT_LOGS` memiliki **Unique Index** pada `(habit_id, log_date)` untuk mencegah duplikasi log pada tanggal yang sama (*upsert*).
- `TAGS` memiliki **Unique Index** pada `(space_id, LOWER(name))` untuk item yang belum soft-deleted agar nama tag bisa sama di Space berbeda namun unik dalam 1 Space.

---

## 10. Repository Contracts (Kontrak UI ↔ Data untuk Frontend-First)

Semua ViewModel hanya bergantung pada interface berikut:

### `SpaceRepository`
- `observeActiveSpaces(): Flow<List<Space>>`
- `observeArchivedSpaces(): Flow<List<Space>>`
- `observeTrashedSpaces(): Flow<List<Space>>`
- `observeActiveSpaceId(): Flow<String>`
- `setActiveSpace(spaceId: String)`
- `upsertSpace(space: Space)`
- `archiveSpace(spaceId: String, archived: Boolean)` *(ditolak jika merupakan 1-satunya Space aktif)*
- `moveSpaceToTrash(spaceId: String)` *(ditolak jika merupakan 1-satunya Space aktif)*
- `restoreSpaceFromTrash(spaceId: String)`
- `permanentlyDeleteSpace(spaceId: String)` *(Buang Langsung)*
- `purgeExpiredTrashedSpaces(nowMillis: Long, retentionDays: Int = 7)`

### `HabitRepository`
- `observeActiveHabits(spaceId: String): Flow<List<Habit>>`
- `observeCompletedHabits(spaceId: String): Flow<List<Habit>>`
- `observeHabitLogs(habitIds: List<String>, startDate: LocalDate, endDate: LocalDate): Flow<List<HabitLog>>`
- `getHabitById(id: String): Habit?`
- `upsertHabit(habit: Habit)`
- `archiveHabit(id: String, archived: Boolean)`
- `softDeleteHabit(id: String)`
- `upsertHabitLog(habitId: String, date: LocalDate, value: Double, note: String?)`
- `deleteHabitLog(habitId: String, date: LocalDate)`

### `TaskRepository`
- `observeTasksBySmartList(spaceId: String, smartList: SmartListType, today: LocalDate): Flow<List<TaskWithDetails>>` *(termasuk `SmartListType.NOTES`)*
- `observeTasksByList(spaceId: String, listId: String): Flow<List<TaskWithDetails>>`
- `observeTasksByTag(spaceId: String, tagId: String): Flow<List<TaskWithDetails>>`
- `observeFoldersAndLists(spaceId: String): Flow<List<FolderWithLists>>`
- `observeSections(listId: String): Flow<List<TaskSection>>`
- `observeTags(spaceId: String): Flow<List<Tag>>`
- `getTaskWithDetails(taskId: String): TaskWithDetails?`
- `upsertTask(task: Task, tagIds: List<String>)`
- `toggleTaskCompletion(taskId: String, completed: Boolean)` *(menangani recurring generation)*
- `convertTaskNoteMode(taskId: String, isNote: Boolean)`
- `toggleTaskPin(taskId: String, pinned: Boolean)`
- `moveTaskToTrash(taskId: String)` / `restoreTaskFromTrash(taskId: String)` / `permanentlyDeleteTask(taskId: String)`
- `upsertSubtask(subtask: Subtask)` / `toggleSubtask(subtaskId: String, completed: Boolean)` / `deleteSubtask(subtaskId: String)`
- `reorderTasks(orderedIds: List<String>)`
- `upsertFolder(...)` / `upsertList(...)` / `upsertSection(...)` / `upsertTag(...)`

### `BackupRepository`
- `exportSpaceToJson(spaceId: String): String`
- `exportAllSpacesToJson(): String`
- `validateBackupJson(json: String): BackupPreview` *(mendeteksi `SINGLE_SPACE` vs `ALL_SPACES`)*
- `importFromJson(json: String, mode: ImportMode, targetSpaceId: String?)` *(`CREATE_NEW_SPACE` | `REPLACE_ACTIVE_SPACE` | `REPLACE_ALL_SPACES`)*

---

## 11. Edge Cases & Business Rules

1. **Minimal 1 Space Aktif:** Sistem mencegah aksi Archive atau Move to Trash apabila hanya tersisa 1 Space aktif. Jika Space yang sedang dibuka dipindah ke Archive/Trash (saat masih ada Space aktif lain), sistem otomatis mengalihkan `activeSpaceId` ke Space aktif pertama yang tersisa.
2. **Auto-Purge Trash Space 7 Hari:** Space dengan `is_trashed == true` dan `now - trashed_at >= 7 hari` otomatis dihapus permanen beserta seluruh data anaknya. Pengguna juga selalu dapat menekan **Buang Langsung** di daftar Trash.
3. **Over-achievement (> 100%):** Persentase tampil penuh (mis. `120%`), tidak di-cap di `100%`, progress bar penuh warna **Hijau**.
4. **Habit `DAILY` pada Hari Libur (Greyed-Out):** Hari libur tidak menambah `running_target`, habit dipindahkan ke section collapsible `"Tidak Dijadwalkan Hari Ini"` di Tab Harian, dan tetap bisa diisi secara opsional.
5. **Habit Baru Dimulai di Masa Depan:** Jika `start_date > today`, `running_target = 0`, persentase tampil `0%` tanpa error *division by zero*.
6. **Habit Lewat `end_date`:** Tidak lagi menambah `running_target` setelah `end_date`; otomatis tampil di sub-tab `Completed` di Tab `Overview`.
7. **Overview Read-Only Mode:** Mode `Bulan`, `Semester`, dan `Tahun` di Tab `Overview` bersifat murni read-only (non-interaktif); seluruh edit hari terlewat dilakukan via Tab `Habits` (Harian) atau Tab `Overview` mode `Pekan`.
8. **Input `0` pada Numeric/Duration:** Menghapus atau men-set nilai log ke `0` dianggap hari kosong (tidak aktif).
9. **Sinkronisasi Widget:** Setiap mutasi data pada `SpaceRepository`, `HabitRepository`, atau `TaskRepository` memanggil `WidgetUpdater.refreshHabitWidgets()` / `WidgetUpdater.refreshTaskWidgets()` secara non-blocking.

---

## 12. Kriteria Selesai Phase 1 (Definition of Done)

- [ ] Build debug & release `.apk` sukses tanpa error (`./gradlew assembleDebug` / `assembleRelease`).
- [ ] Aplikasi berjalan 100% offline tanpa izin internet wajib.
- [ ] Multi-Space berjalan penuh dengan isolasi data 100%, Space Sidebar ala TickTick, Archive, dan Trash (auto-purge 7 hari + Buang Langsung).
- [ ] Seluruh 4 mode Frequency Habit (`Daily M–S`, `Weekly`, `Monthly`, `Total`) dan 3 tipe input (`Checklist`, `Numeric`, `Duration jam.menit`) berfungsi akurat dengan unit test lolos pada `PaceCalculator` dan `DurationParser`.
- [ ] Tab `Habits` (Harian) dan Tab `Overview` (`Pekan` editable; `Bulan`/`Semester`/`Tahun` heatmap simpel read-only tanpa scroll horizontal di mode Tahun + `Completed`) berjalan mulus.
- [ ] Modul To-Do List terpisah di tab sendiri dengan seluruh fitur TickTick Phase 1 (Smart Lists termasuk `Notes`, Folders/Lists/Sections, `Pinned`, `Convert to Note`, Priority checkbox warna, inline expandable Subtasks, Recurring, Compact Quick Add Bar, Sort/Reorder, Swipe Actions).
- [ ] Semua varian Widget Habit & Widget To-Do dapat di-pin ke 1 Space di Home Screen Android, interaktif langsung (toggle + mini dialog), dan selalu sinkron dengan data aplikasi.
- [ ] Fitur Export & Import JSON (Per Space & Semua Space) berhasil memulihkan 100% data.
