# MyOwnTracker — Peta Navigasi & Spesifikasi Halaman (Layer 1 UI/UX)

> **Versi Dokumen:** 1.1 (Multi-Space, 4-Tab Navigation & Clean TickTick UX)  
> **Sumber:** [PRD.md](./PRD.md) & Referensi UX TickTick  
> **Bahasa:** Bahasa Indonesia  
> **Gaya Dokumentasi:** Mengikuti struktur Poin 5 (Peta & Navigasi) dan Poin 6 (Spesifikasi Halaman berbasis tabel `Aspek | Spesifikasi`).

---

## 5. Peta aplikasi dan navigasi

### 5.1 Sitemap aplikasi utama (Space Sidebar + 4-Tab Bottom Navigation)

```text
MyOwnTrackerAppShell (Space Sidebar + Bottom Navigation Bar 4 Tab)
├─ Space Sidebar (TickTick-style Left Navigation Drawer — Global di Habits, Overview, Tasks)
│  ├─ Daftar Space Aktif (Pindah Space — Isolasi 100% Habits & Tasks)
│  ├─ + Space Baru / Edit Space (Nama, Warna, Ikon, Deskripsi)
│  ├─ Archived Spaces (Unarchive kapan saja)
│  ├─ Trash Spaces (Auto-purge 7 hari • Restore / Buang Langsung)
│  └─ (Khusus saat di Tab Tasks) Menu Navigasi Tasks milik Space Aktif:
│     ├─ Smart Lists: Today, Next 7 Days, Inbox, Notes, All
│     ├─ Lists & Folders (Expand/Collapse + Buat Folder/List)
│     ├─ Tags (Filter Tag + Buat Tag)
│     └─ Smart Lists Bawah: Completed, Trash
│
├─ [Tab 1] Habits Tab (Harian)
│  ├─ TopAppBar: [☰ Space Aktif] + judul
│  ├─ Strip Tanggal 7 Hari (Mon–Sun + navigasi ringan < Hari Ini >)
│  ├─ Daftar Habit Aktif Hari Terpilih (Toggle Checklist / Tap buka HabitQuickInputDialog)
│  ├─ Section Collapsible: "Tidak Dijadwalkan Hari Ini" (Habit Daily yang hari ini greyed-out)
│  ├─ FAB (+) → HabitFormSheet (Card Frequency DAILY M–S/WEEKLY/MONTHLY/TOTAL + Goal/Schedule)
│  └─ HabitQuickInputDialog (Input Numeric / Duration jam.menit + catatan)
│
├─ [Tab 2] Overview Tab (Analisis & Heatmap)
│  ├─ TopAppBar: [☰ Space Aktif] + "Overview"
│  ├─ Sub-tab Active (N)
│  │  ├─ Zoom Switcher: [ Pekan | Bulan | Semester | Tahun ]
│  │  ├─ Mode Pekan (Editable: 7 sel Mon–Sun bisa di-tap + pace di bawah)
│  │  ├─ Mode Bulan (Read-only simpel: [Judul] — [Sept], Mon–Sun, tanpa ikon ✓, pace di bawah)
│  │  ├─ Mode Semester (Read-only simpel: heatmap 6 bulan + pace di bawah)
│  │  └─ Mode Tahun (Read-only simpel: heatmap 1 tahun penuh fit-width tanpa scroll horizontal + pace di bawah)
│  └─ Sub-tab Completed (N)
│     └─ CompletedHabitSummaryCard (Stats + Mini Heatmap + Reopen / Duplicate / Delete)
│
├─ [Tab 3] Tasks Tab (TickTick-Style To-Do List & Notes)
│  ├─ TopAppBar: [☰ Space & Tasks Drawer] [Judul View Aktif] [⋮ Sort / Show Completed / + Section]
│  ├─ Daftar Section Cards (Collapsible):
│  │  ├─ Card "Pinned" (Task / Note yang di-pin)
│  │  ├─ Section Overdue & Hari Ini (di Today) / Grouping Tanggal (di Next 7 Days)
│  │  ├─ Section CustomList / Flat List (termasuk item Note tanpa checkbox & inline Subtasks 4/6 v)
│  │  └─ Mode Trash (Restore / Hapus Permanen / Kosongkan)
│  ├─ FAB (+) → Compact TaskQuickAddBar (Input judul + 1 baris ikon popover: Date, Priority, Tag, List, ••• Convert to Note)
│  ├─ TaskDetailSheet (Edit lengkap, Pin/Unpin, Convert to Note/Task, Recurring, Subtasks CRUD)
│  └─ TaskOrgDialog (Buat Folder / List / Section / Tag)
│
└─ [Tab 4] Settings Tab (Global)
   ├─ Tampilan & Tema (Sistem / Terang / Gelap)
   ├─ Backup & Restore Offline (JSON):
   │  ├─ Export Space Aktif (1 Space)
   │  ├─ Export Semua Space
   │  └─ Import JSON (Deteksi otomatis → Dialog Preview → Buat Space Baru / Timpa Space Aktif)
   ├─ Aturan Kalender, Indikator & Retensi Trash Space (7 Hari)
   └─ Tentang Aplikasi
```

### 5.2 Sitemap Home Screen Widgets & Overlay (Layer 3 — Pin per Space)

```text
Home Screen Launcher Android (Terpisah Modul • Setiap Widget Di-Pin ke 1 Space)
├─ Habit Widgets (Pilih Target Space saat pasang)
│  ├─ Habit Daily & Checklist Widget (4x2 / 4x3)
│  │  ├─ Tap CHECKLIST → Toggle langsung di widget
│  │  └─ Tap NUMERIC / DURATION → HabitQuickInputDialogActivity (Overlay Mini)
│  ├─ Habit Weekly Heatmap Widget (4x2 / 4x3)
│  └─ Habit Pace / Target Berjalan Widget (2x2 / 4x2)
└─ To-Do Widgets (Pilih Target Space + Sumber List saat pasang)
   ├─ TickTick-Style Task List Widget (4x2 / 4x4)
   │  ├─ Tap Checkbox → Toggle selesai langsung di widget
   │  ├─ Tap Tombol (+) → TaskQuickAddDialogActivity (Overlay Mini)
   │  └─ Tap Teks Task → TaskQuickAddDialogActivity (Mode Edit Cepat)
   ├─ Quick Add Task Shortcut Widget (1x1) → TaskQuickAddDialogActivity
   └─ Weekly Task Strip Widget (4x1 / 4x2)
```

### 5.3 Navigasi global

Navigasi utama aplikasi menggunakan **Bottom Navigation Bar 4 tab** (`Habits`, `Overview`, `Tasks`, `Settings`) yang menjaga state masing-masing tab (`saveState = true`, `restoreState = true`). Di sisi kiri terdapat **Space Sidebar (TickTick-style Navigation Drawer)** yang dapat dibuka dari TopAppBar tab `Habits`, `Overview`, dan `Tasks` untuk berpindah antar Space maupun mengelola Archive/Trash Space.

Saat pengguna berpindah Space, seluruh konten pada Tab `Habits`, Tab `Overview`, dan Tab `Tasks` langsung tersinkronisasi secara reaktif ke Space yang baru dipilih, sementara Tab `Settings` tetap bersifat global (dengan konteks Space aktif untuk aksi Export/Import per Space).

---

## 6. Spesifikasi halaman dan komponen UI

Status umum yang harus dipertimbangkan pada seluruh halaman: **data kosong (*empty state*)**, **validasi input tidak valid** (mis. format menit `>= 60` pada durasi `jam.menit` atau tanggal tidak valid), **perubahan data reaktif lintas tab & Space**, **tema terang/gelap**, serta **pencegahan penghapusan Space aktif terakhir**.

### 6.1 Shell & Navigasi Utama (`MyOwnTrackerAppShell`)

| Aspek | Spesifikasi |
|---|---|
| Tujuan | Menyediakan kerangka navigasi tingkat atas yang memisahkan `Habits` (Harian), `Overview`, `Tasks`, dan `Settings` serta menyambungkan konteks `activeSpaceId`. |
| Target | Seluruh pengguna. |
| Konten / section | `NavigationBar` 4 item (`Habits`, `Overview`, `Tasks`, `Settings`) dengan ikon aktif/nonaktif; `NavHost` di tengah; integrasi `ModalNavigationDrawer` (Space Sidebar). |
| Kontrol | Tap item Bottom Navigation Bar untuk berpindah tab; buka Space Sidebar dari TopAppBar. |
| Tujuan navigasi | `DailyHabitsScreen`, `HabitOverviewScreen`, `TasksScreen`, `SettingsScreen`. |
| Keadaan khusus | Tap berulang pada tab aktif tidak menumpuk back stack atau me-reset state. Saat aplikasi dibuka, `purgeExpiredTrashedSpaces` dijalankan otomatis untuk membersihkan Space yang sudah melewati 7 hari di Trash. |
| Aturan bisnis | Modul `Habits`/`Overview` dan `Tasks` tetap terpisah 100% di UI maupun Widgets. |
| Kriteria penerimaan | Perpindahan antar 4 tab mulus, state tiap tab terjaga, dan pindah Space langsung memperbarui isi tab aktif. |

### 6.2 Space Sidebar, CRUD Space, Archive & 7-Day Trash (`SpaceSidebarContent`)

| Aspek | Spesifikasi |
|---|---|
| Tujuan | Memungkinkan pengguna berpindah ruang kerja (Space), membuat/mengedit Space, serta mengelola Space yang diarsipkan atau berada di Trash. |
| Target | Pengguna yang memisahkan area hidup/proyek (mis. *Pribadi*, *Kerja*, *Kuliah*). |
| Konten / section | Daftar Space aktif (ikon, warna aksen, nama, indikator aktif, tombol opsi `⋮`); tombol **`+ Space Baru`**; menu/section **`Archived Spaces (N)`** dan **`Trash Spaces (N)`**. Khusus saat dibuka dari Tab `Tasks`, di bawah pemisah terdapat Smart Lists, Lists & Folders, Tags, Completed, dan Trash milik Space aktif. |
| Kontrol | Tap Space untuk pindah; tap `+ Space Baru` / `Edit` (dialog nama, deskripsi, warna, ikon); aksi **Archive / Unarchive**; aksi **Move to Trash**; di dalam Trash: tombol **Restore** dan **Buang Langsung (Hapus Permanen)** + label sisa hari (mis. *"Terhapus otomatis dalam 5 hari"*). |
| Tujuan navigasi | Memperbarui `activeSpaceId` pada layar aktif, membuka Dialog CRUD Space, atau membuka daftar Archive/Trash Space. |
| Keadaan khusus | Jika hanya tersisa **1 Space aktif**, tombol *Archive* dan *Move to Trash* dinonaktifkan dengan keterangan *"Minimal harus ada 1 Space aktif"*. Jika Space aktif saat ini diarsipkan/dibuang, sistem otomatis pindah ke Space aktif lain yang tersedia. |
| Aturan bisnis | Space yang masuk Trash bertahan tepat **7 hari** sejak `trashed_at` sebelum terhapus permanen otomatis; opsi **Buang Langsung** menghapus permanen seketika dengan dialog konfirmasi. |
| Kriteria penerimaan | Pengguna dapat membuat, mengedit, berpindah, mengarsipkan, membuang ke Trash, memulihkan, dan membuang permanen Space dengan isolasi data 100% terjaga. |

### 6.3 Tab `Habits` — Harian (`DailyHabitsScreen`)

| Aspek | Spesifikasi |
|---|---|
| Tujuan | Menyediakan layar check-in harian yang fokus, bersih, dan cepat untuk melengkapi habit pada hari ini maupun beberapa hari terakhir. |
| Target | Pengguna yang mencatat progres habit harian. |
| Konten / section | TopAppBar (`☰` + nama Space aktif); **strip tanggal 7 hari** (`Mon`–`Sun` dengan lingkaran sorotan pada tanggal terpilih + navigasi ringan `< Hari Ini >`); daftar kartu habit aktif hari terpilih (ikon, nama, status/nilai hari ini, ringkasan pace); section collapsible **`"Tidak Dijadwalkan Hari Ini"`** untuk habit `DAILY` yang hari terpilihnya sedang greyed-out; FAB `+`. |
| Kontrol | Pilih tanggal di strip 7 hari, geser pekan ringan, tap kartu/tombol habit (`CHECKLIST` toggle langsung; `NUMERIC`/`DURATION` buka `HabitQuickInputDialog`), menu Edit/Arsip/Hapus pada kartu, expand/collapse section hari libur, tap FAB `+`. |
| Tujuan navigasi | `HabitQuickInputDialog`, `HabitFormSheet`, Space Sidebar. |
| Keadaan khusus | Belum ada habit aktif di Space ini: tampilkan pesan kosong yang mengarahkan ke FAB `+`. Semua habit hari ini libur: tampilkan pesan santai + section collapsible tetap dapat dibuka. |
| Aturan bisnis | Mengisi habit `DAILY` pada hari yang di-greyed-out tetap diperbolehkan (menambah `total_achieved`, tidak menambah `running_target`). |
| Kriteria penerimaan | Pengguna dapat mencentang/menginput progres hari ini dalam 1–2 tap dan mudah mengecek/melengkapi hari kemarin lewat strip 7 hari. |

### 6.4 Tab `Overview` — Sub-Tab `Active` (`HabitOverviewScreen`)

| Aspek | Spesifikasi |
|---|---|
| Tujuan | Menampilkan tinjauan progres habit dalam 4 skala waktu dengan visualisasi heatmap yang simpel, rapi, dan mudah dipindai. |
| Target | Pengguna yang mengevaluasi konsistensi dan capaian target berjalan. |
| Konten / section | TopAppBar (`☰` + `"Overview"`); `TabRow` (`Active (N)` \| `Completed (N)`); `SingleChoiceSegmentedButtonRow` (`Pekan` \| `Bulan` \| `Semester` \| `Tahun`); bar navigasi periode (`< Periode >`); daftar kartu habit sesuai mode zoom. |
| Kontrol | **Mode `Pekan` (Editable):** geser pekan `<`/`>`, lompat ke `Hari Ini`, tap sel hari (`Mon`–`Sun`) untuk toggle atau buka `HabitQuickInputDialog`, tap ikon Edit habit. **Mode `Bulan`, `Semester`, `Tahun` (Read-Only):** hanya geser periode `<`/`>`; sel heatmap **murni non-interaktif** (tidak ada popup/dialog saat di-tap). |
| Tujuan navigasi | `HabitQuickInputDialog` & `HabitFormSheet` (khusus mode `Pekan`), sub-tab `Completed`. |
| Keadaan khusus | **Layout Simpel Bulan/Semester/Tahun:** Header kiri `[ Judul ]` — kanan `[ Periode singkat, mis. "Sept" / "Sem 1 2026" / "2026" ]`. Heatmap bulan memakai header Bahasa Inggris (`Mon Tue Wed Thu Fri Sat Sun`). Sel `CHECKLIST` hanya kotak warna/kosong **tanpa ikon `✓`**; sel `NUMERIC`/`DURATION` menampilkan angka/durasi singkatnya; hari libur `DAILY` tampil samar/arsir. Baris `tercapai / target berjalan (%) \| total target` diletakkan **di bawah heatmap**. **Heatmap Tahun** wajib muat seluruh 52–53 pekan dalam 1 layar (**tanpa horizontal scroll**). |
| Aturan bisnis | Awal pekan **Senin–Minggu**. Warna `HabitPaceBadge` di bawah heatmap: Hijau `>= 95%` (mendukung overflow `> 100%`), Kuning `70–94.9%`, Merah `< 70%`. |
| Kriteria penerimaan | Mode `Pekan` mudah diedit untuk hari terlewat; mode `Bulan`/`Semester`/`Tahun` tampil sangat bersih, non-interaktif, dan Heatmap Tahun terlihat penuh tanpa scroll horizontal. |

### 6.5 Tab `Overview` — Sub-Tab `Completed / Archived` (`CompletedHabitsSection`)

| Aspek | Spesifikasi |
|---|---|
| Tujuan | Menyajikan ringkasan hasil akhir habit yang telah melewati `end_date` atau diarsipkan manual pada Space aktif. |
| Target | Pengguna yang meninjau riwayat pencapaian target selesai. |
| Konten / section | Daftar `CompletedHabitSummaryCard` berisi: nama habit, rentang tanggal (`start_date` – `end_date`), total tercapai vs target penuh, persentase akhir berwarna, jumlah hari aktif, rata-rata per pekan/bulan, pekan terbaik, dan mini heatmap keseluruhan. |
| Kontrol | Tombol **Reopen** (kembalikan ke `Active`), **Duplicate**, dan **Delete**. |
| Tujuan navigasi | Sub-tab `Active` (jika di-reopen atau diduplikasi). |
| Keadaan khusus | Belum ada habit selesai/diarsipkan: tampilkan pesan kosong yang informatif. |
| Aturan bisnis | Habit yang melewati `end_date` tidak lagi menambah `running_target` dan otomatis berpindah ke `Completed`. |
| Kriteria penerimaan | Summary card menampilkan akurasi total capaian terhadap `full_target` dan ketiga aksi berfungsi reaktif. |

### 6.6 Dialog Input Cepat Habit (`HabitQuickInputDialog`)

| Aspek | Spesifikasi |
|---|---|
| Tujuan | Memungkinkan pengisian atau koreksi cepat nilai harian untuk habit bertipe `NUMERIC` atau `DURATION`. |
| Target | Pengguna yang mengetuk habit di Tab `Habits` (Harian) atau sel hari di Tab `Overview` mode `Pekan`. |
| Konten / section | Judul nama habit dan tanggal terpilih; field input nilai (`Durasi jam.menit` atau `Jumlah + satuan`); preview konversi menit real-time (`= Xj Ym (Z menit)`); quick-add chips; field catatan opsional. |
| Kontrol | Ketik nilai, ketik catatan, tombol **Simpan**, tombol **Hapus / Set 0**, tombol **Batal**. |
| Tujuan navigasi | Kembali ke layar pemanggil (`DailyHabitsScreen` atau `HabitOverviewScreen`). |
| Keadaan khusus | Menit `>= 60` pada mode `DURATION` atau angka negatif pada `NUMERIC` menampilkan error validasi. Input kosong atau `0` menghapus log hari tersebut. |
| Aturan bisnis | Nilai `DURATION` selalu dikonversi dan disimpan dalam **total menit bulat**. |
| Kriteria penerimaan | Menyimpan atau menghapus nilai langsung memperbarui progres harian, matriks pekan, heatmap, dan `HabitPaceBadge`. |

### 6.7 Form Tambah / Edit Habit (`HabitFormSheet` — Ringkas ala TickTick)

| Aspek | Spesifikasi |
|---|---|
| Tujuan | Membuat habit/target baru atau mengubah konfigurasi habit dengan tampilan kartu yang lega dan tidak penuh sesak. |
| Target | Pengguna yang mengetuk FAB `+` atau menu Edit habit. |
| Konten / section | Baris Nama, Ikon & Warna; **Card 1 (`Frequency`)** dengan tab `DAILY` (7 bulat `M T W T F S S` bisa di-tap untuk greyed-out) \| `WEEKLY` \| `MONTHLY` \| `TOTAL`; **Card 2 (`Goal & Schedule`)** berisi baris ringkas `Goal >` (Tipe Input, Satuan, Target & opsional Target Minimal Harian), `Start Date >`, `End Date / Forever >` + Live Preview `Target Penuh`; Deskripsi opsional. |
| Kontrol | Pilih tab Frequency, tap bulat hari `M–S` (di `DAILY`), tap baris `Goal`/`Start Date`/`End Date`, tombol **Simpan**; pada mode Edit tersedia tombol **Arsipkan/Aktifkan** dan **Hapus**. |
| Tujuan navigasi | Kembali ke layar pemanggil. |
| Keadaan khusus | Nama kosong, target `<= 0`, seluruh 7 hari `DAILY` di-greyed-out (minimal 1 hari aktif), atau `end_date < start_date`: tampilkan error validasi dan cegah simpan. |
| Aturan bisnis | Mode `DAILY` menyimpan `active_days` dan menghitung `running_target` hanya dari hari aktif; mode `WEEKLY`/`MONTHLY`/`TOTAL` menghitung target per periode tanpa ikatan hari tertentu. |
| Kriteria penerimaan | Membuat habit baru (baik harian `M–S` maupun kuota `10 jam/pekan` atau `100 halaman/bulan`) terasa ringkas, jelas, dan tidak penuh sesak. |

### 6.8 Tab `Tasks` — Layar Utama & Section Cards (`TasksScreen`)

| Aspek | Spesifikasi |
|---|---|
| Tujuan | Mengelola daftar tugas dan catatan (*Notes*) secara lega dan rapi ala TickTick dalam Space aktif. |
| Target | Pengguna yang merencanakan, menyaring, mem-pin, dan menyelesaikan tugas. |
| Konten / section | TopAppBar (`☰` Space & Tasks Drawer, judul view aktif, menu `⋮` Sort / Show Completed / `+ Tambah Section`, atau tombol `Kosongkan` di Trash); kartu section collapsible: **`Pinned`** (jika ada item di-pin), section **`Overdue`** & **`Hari Ini`** (di `Today`), grouping tanggal (di `Next 7 Days`), dan kartu per **`Section`** (di `CustomList`); FAB `+`. |
| Kontrol | Tap checkbox priority berwarna (Task), tap ikon `v` pada baris task untuk **expand/collapse Subtasks inline** (dan centang subtask langsung), tap baris task/note untuk detail, swipe kanan (Reschedule ke Besok), swipe kiri (Move to Trash + Snackbar `Urungkan`), drag reorder (saat Sort `Manual`), tap FAB `+`. |
| Tujuan navigasi | `Compact TaskQuickAddBar`, `TaskDetailSheet`, `TaskOrgDialog`, Space Sidebar. |
| Keadaan khusus | Item `Note` (`is_note = true`) tampil tanpa checkbox (memakai ikon dokumen + preview teks & tanggal dibuat) dan juga terkumpul di Smart List **`Notes`**. Di `Completed` dan `Trash`, FAB `+` disembunyikan; di `Trash`, baris menampilkan tombol **Restore** dan **Hapus Permanen**. |
| Aturan bisnis | Checkbox lingkaran/kotak membulat berwarna mengikuti Priority (`HIGH` merah, `MEDIUM` kuning, `LOW` biru, `NONE` abu-abu). Mencentang task berulang otomatis membuat instance berikutnya. |
| Kriteria penerimaan | Daftar task terlihat lega tanpa tombol panah yang penuh, `Pinned` tampil di atas, Note dan Task mudah dibedakan, serta Subtasks dapat di-expand langsung dari list. |

### 6.9 Compact Quick Add Bar (`TaskQuickAddBar` — Ala TickTick)

| Aspek | Spesifikasi |
|---|---|
| Tujuan | Mempercepat penambahan Task atau Note baru dalam 1–2 tap dengan tampilan minimalis tepat di atas keyboard. |
| Target | Pengguna yang mengetuk FAB `+` di tab `Tasks`. |
| Konten / section | Sheet/bar ringkas berisi input `"What would you like to do?"` + **1 baris ikon kecil**: `[📅 Date]`, `[🚩 Priority]`, `[🏷️ Tag]`, `[📥 List]`, `[••• More]`, dan tombol **Kirim**. |
| Kontrol | Ketik judul; tap ikon untuk membuka popover/sub-sheet ringan (`📅 Date`: shortcut *Today/Tomorrow/Next Monday* + kalender `Mon–Sun` + baris *Repeat*; `🚩 Priority`: floating menu 4 level prioritas; `🏷️ Tag` & `📥 List`: picker ringkas; `••• More`: opsi **`Convert to Note`**); tap **Kirim**. |
| Tujuan navigasi | Menutup bar dan langsung menampilkan Task/Note baru di `TasksScreen`. |
| Keadaan khusus | Judul kosong tidak memproses penyimpanan. Jika `Convert to Note` dipilih dari `••• More`, item langsung disimpan sebagai Note (`is_note = true`). |
| Aturan bisnis | Default tanggal, list, atau tag otomatis mewarisi konteks view aktif (dan `space_id` aktif). |
| Kriteria penerimaan | Tidak ada tumpukan chip berlebihan di layar saat menambah task; setiap atribut mudah diatur lewat 1 tap ikon. |

### 6.10 Sheet Detail Task / Note & Subtasks (`TaskDetailSheet`)

| Aspek | Spesifikasi |
|---|---|
| Tujuan | Menyediakan penyuntingan lengkap atas seluruh properti Task/Note beserta daftar Subtasks. |
| Target | Pengguna yang mengetuk salah satu baris Task atau Note di `TasksScreen`. |
| Konten / section | Header aksi (**Pin/Unpin**, menu `⋮` berisi **`Convert to Note`** / **`Convert to Task`** & **Pindah ke Trash**); field Judul; field Catatan/Isi multiline; baris properti (Due Date + Recurring, Priority, List & Section, Multi-Tag — khusus Note tetap mendukung List, Section, Tags, dan Pin); bagian **Subtasks CRUD** (untuk Task). |
| Kontrol | Ubah properti, Pin/Unpin, Convert to Note/Task, tambah/centang/hapus subtask, **Simpan**, **Pindah ke Trash**. |
| Tujuan navigasi | Kembali ke `TasksScreen`. |
| Keadaan khusus | Saat Task diubah menjadi Note, checkbox dan status selesai disembunyikan namun judul, catatan, list, dan tag tetap utuh; dapat dikembalikan ke Task kapan saja. |
| Aturan bisnis | Perubahan jumlah subtask selesai langsung memperbarui indikator `x/y` dan daftar inline subtask pada `TasksScreen`. |
| Kriteria penerimaan | Semua properti Task/Note, Pin, Convert to Note/Task, dan CRUD subtask tersimpan reaktif. |

### 6.11 Dialog Organisasi Tasks (`TaskOrgDialog`)

| Aspek | Spesifikasi |
|---|---|
| Tujuan | Membuat wadah pengelompokan tugas baru (`Folder`, `List`, `Section`, atau `Tag`) di dalam Space aktif. |
| Target | Pengguna yang mengetuk `+ Folder`, `+ List`, `+ Tag` di Sidebar, atau `+ Tambah Section` di menu overflow `CustomList`. |
| Konten / section | Judul sesuai tipe dialog; field Nama; pemilih Folder induk (khusus `List`); pemilih Warna aksen (khusus `List` dan `Tag`). |
| Kontrol | Isi nama, pilih warna/folder, tombol **Buat**, tombol **Batal**. |
| Tujuan navigasi | Kembali ke Sidebar atau `TasksScreen`. |
| Keadaan khusus | Nama kosong tidak diizinkan untuk disimpan. |
| Aturan bisnis | Nama Tag unik (*case-insensitive*) di dalam 1 Space (`space_id`). Section selalu terikat pada `list_id` yang aktif. |
| Kriteria penerimaan | Folder, List, Section, dan Tag baru langsung muncul pada Space yang sedang aktif. |

### 6.12 Tab `Settings` & Backup Offline (`SettingsScreen`)

| Aspek | Spesifikasi |
|---|---|
| Tujuan | Mengatur preferensi tampilan global, melakukan Export/Import data per Space maupun Semua Space secara offline, dan menampilkan referensi aturan sistem. |
| Target | Seluruh pengguna. |
| Konten / section | 4 kartu vertikal: (1) **Tampilan & Tema (Global)** (`Sistem` \| `Terang` \| `Gelap`); (2) **Backup & Restore Offline (JSON)** (tombol **`Export Space Aktif`**, tombol **`Export Semua Space`**, tombol **`Import JSON`**); (3) **Aturan Kalender, Indikator & Retensi Trash** (Senin–Minggu, `jam.menit`, threshold Hijau/Kuning/Merah, auto-purge Trash Space 7 hari); (4) **Tentang Aplikasi**. |
| Kontrol | Pilih tema; tekan Export Space Aktif / Export Semua Space (Android SAF `CreateDocument`); tekan Import JSON (Android SAF `OpenDocument`); pilih mode di Dialog Preview Import (`Buat sebagai Space Baru` default vs `Timpa Space Aktif` untuk file 1 Space, atau `Timpa Semua Space` untuk full backup). |
| Tujuan navigasi | System File Picker (SAF) dan `AlertDialog` Konfirmasi Import Backup. |
| Keadaan khusus | File JSON rusak atau versi skema tidak cocok menampilkan pesan error di `Snackbar` tanpa mengubah data. |
| Aturan bisnis | 100% offline tanpa izin internet. Mode `Buat sebagai Space Baru` menghasilkan UUID baru agar aman dan tidak pernah menimpa Space eksisting. |
| Kriteria penerimaan | Ganti tema langsung berefek global, Export menghasilkan JSON valid per Space maupun penuh, dan Import menampilkan preview serta opsi mode yang jelas. |

### 6.13 Overlay Home Screen Widgets (Layer 3 — Pin per Space)

| Aspek | Spesifikasi |
|---|---|
| Tujuan | Memungkinkan input progres Habit dan tambah/edit Task langsung dari Home Screen Android untuk Space yang di-pin tanpa membuka aplikasi penuh. |
| Target | Pengguna yang mengetuk item non-checklist di Habit Widget atau tombol `+`/item di To-Do Widget. |
| Konten / section | `HabitQuickInputDialogActivity` (mini dialog input angka/durasi `jam.menit` + catatan); `TaskQuickAddDialogActivity` (mini dialog tambah/edit task untuk Space milik widget tersebut). |
| Kontrol | Simpan, batal/tutup dialog; Configuration Activity saat memasang widget untuk memilih **1 Target Space** (dan List/Habit pilihan). |
| Tujuan navigasi | Kembali langsung ke Home Screen Launcher dan memicu refresh widget otomatis. |
| Keadaan khusus | Activity memakai tema transparan (`Theme.Translucent`) dan `excludeFromRecents="true"`. Jika Space yang di-pin dipindah ke Trash/dihapus, widget menampilkan status informatif untuk memilih ulang Space. |
| Aturan bisnis | Widget Habit dan Widget To-Do terpisah penuh dan masing-masing terikat ke 1 `space_id`. |
| Kriteria penerimaan | Pengguna dapat memasang widget dari Space berbeda berdampingan di Home Screen dan menginput progres langsung lewat mini dialog. |
