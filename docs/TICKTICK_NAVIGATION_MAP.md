# Peta & Navigasi Aplikasi TickTick (Referensi UX)

> Dokumen ini memetakan **arsitektur navigasi, struktur menu, dan alur interaksi utama yang dipakai oleh TickTick** (khususnya aplikasi mobile Android), sekaligus **pemetaannya ke MyOwnTracker** agar konsisten dengan batas Phase 1 & Roadmap Phase 2.

---

## 1. Peta Navigasi Utama TickTick (Top-Level Architecture)

```mermaid
flowchart TD
    App(["TickTick App Shell"]) --> BottomBar["Bottom Navigation Bar\n(Dapat dikustomisasi di Settings)"]

    BottomBar -->|"Tab 1"| TasksTab["Tasks Tab\n(Pusat To-Do & Organisasi)"]
    BottomBar -->|"Tab 2"| CalendarTab["Calendar Tab\n(Day / 3-Day / Week / Month / Schedule)"]
    BottomBar -->|"Tab 3"| MatrixTab["Eisenhower Matrix\n(4 Kuadran Urgent/Important)"]
    BottomBar -->|"Tab 4"| FocusTab["Focus / Pomodoro\n(Timer & Stopwatch + White Noise)"]
    BottomBar -->|"Tab 5"| HabitTab["Habit Tab\n(Habit Check-in Terpisah)"]
    BottomBar -->|"Tab 6"| SearchOrSettings["Search / Settings"]

    %% Tasks Tab internals
    TasksTab -->|"Swipe Kanan / Tombol ☰"| Drawer["Left Navigation Drawer"]
    TasksTab -->|"Top Bar Actions"| ViewOpts["View Mode (List / Kanban)\nSort & Group\nShow/Hide Completed"]
    TasksTab -->|"FAB (+)"| QuickAdd["Quick Add Sheet\n(Smart Date Parsing + Chips)"]
    TasksTab -->|"Tap Task"| TaskDetail["Task Detail Page\n(Subtasks, Notes, Priority, Tags, Repeat, Focus)"]
```

---

## 2. Struktur Left Navigation Drawer (Di Dalam Tab `Tasks`)

TickTick menggunakan **Left Navigation Drawer** sebagai tulang punggung navigasi daftar tugas:

```text
Left Navigation Drawer (TickTick)
├── Header Profil & Quick Icons
│   ├── Avatar / Sync Status
│   ├── Search (Pencarian Global)
│   ├── Notifications / Activity
│   └── Settings (Gear Icon)
│
├── Smart Lists (Pinned di Atas)
│   ├── Today           → Task hari ini + section Overdue di atas
│   ├── Tomorrow        → Task besok
│   ├── Next 7 Days     → Grouping per hari (7 hari ke depan)
│   ├── Inbox           → Task tanpa list (tampungan cepat)
│   └── (Opsional) All / Assigned to Me / Summary
│
├── Custom Lists & Folders
│   ├── + Add List / + Add Folder
│   ├── Folder (Expand / Collapse)
│   │   ├── List A (Warna + Ikon + Badge Jumlah)
│   │   └── List B
│   └── Lists tanpa Folder
│
├── Tags & Filters
│   ├── Tags (#kerja, #pribadi, dll. + warna)
│   └── Custom Filters (Filter kombinasi tanggal/priority/tag)
│
└── Smart Lists Bawah
    ├── Completed       → Histori task selesai
    ├── Trash           → Soft-deleted (Restore / Empty Trash)
    └── Manage Lists & Tags
```

---

## 3. Alur Interaksi Khas TickTick (Signature UX)

1. **Priority Checkbox Berwarna:**
   - Lingkaran checkbox langsung menunjukkan level prioritas tanpa perlu badge teks tambahan:
     - **High** = Merah
     - **Medium** = Kuning / Oranye
     - **Low** = Biru
     - **None** = Abu-abu
2. **Quick Add Bottom Sheet (`+` FAB):**
   - Menjaga konteks view aktif (jika dibuka di `Today`, default tanggal = Hari Ini; jika dibuka di `List Kerja`, default masuk `List Kerja`).
   - Baris chip cepat di bawah input judul: `Date`, `Priority`, `List`, `Tags`, `Repeat`.
3. **List Hierarchy (Folder → List → Section → Task → Subtask):**
   - Di dalam sebuah `List`, user dapat membuat `Section` (mis. *Backlog*, *In Progress*, *Review*) untuk mengelompokkan task.
   - Setiap `Task` dapat memiliki `Subtasks` (checklist bertingkat) dengan indikator progres `x/y` di baris utama.
4. **Swipe Gestures pada Baris Task:**
   - Swipe kanan/kiri untuk aksi cepat (Reschedule tanggal, Pindah List, atau Hapus ke Trash dengan Undo Snackbar).
5. **View & Sort Controls (Top Bar `⋮`):**
   - Sort by: Manual (Drag & Drop), Due Date, Priority, Title.
   - Toggle: Show / Hide Completed.
   - Opsi tampilan: List View vs Kanban Board (per Section).
6. **Recurring Tasks:**
   - Saat task berulang dicentang selesai, instance tersebut masuk ke `Completed` dan instance berikutnya otomatis dibuat sesuai aturan (`Daily`, `Weekly` hari tertentu, `Monthly`, `Yearly`, `Custom`).

---

## 4. Pemetaan Fitur TickTick → MyOwnTracker

| Area TickTick | Status di MyOwnTracker (Phase 1) | Keterangan |
| :--- | :--- | :--- |
| **Bottom Navigation** (`Habits` terpisah dari `Tasks`) | **Diadopsi (Ketat)** | MyOwnTracker memisahkan `Habits`, `Tasks`, dan `Settings` di Bottom Bar. |
| **Left Navigation Drawer** (Smart Lists, Folders, Lists, Tags, Completed, Trash) | **Diadopsi Penuh** | Diimplementasikan di `TasksDrawerContent.kt`. |
| **Today (Overdue + Hari Ini) & Next 7 Days** | **Diadopsi Penuh** | Grouping & highlight Overdue merah sesuai TickTick. |
| **Sections dalam List** | **Diadopsi Penuh** | Bisa buat Section di Custom List dan assign task ke Section. |
| **Priority Checkbox Berwarna** | **Diadopsi Penuh** | `HIGH` merah, `MEDIUM` kuning, `LOW` biru, `NONE` abu-abu. |
| **Quick Add Sheet & Task Detail + Subtasks** | **Diadopsi Penuh** | `TaskQuickAddSheet.kt` & `TaskDetailSheet.kt`. |
| **Recurring Task Auto-Next** | **Diadopsi Penuh** | Didukung oleh `RecurrenceEngine.kt`. |
| **Sort, Manual Reorder, Swipe Actions** | **Diadopsi Penuh** | Swipe reschedule besok & swipe trash + Undo Snackbar. |
| **Home Screen Widgets + Mini Dialog** | **Phase 1 — Layer 3** | Akan dibangun di Layer 3 (terpisah antara Habit Widget & To-Do Widget). |
| **Calendar View, Kanban, Eisenhower Matrix** | *Belum di Phase 1* | Fokus Phase 1 pada List View + Smart Lists. |
| **Focus / Pomodoro Timer** | *Roadmap Phase 2* | Direncanakan terhubung ke Habit durasi di Phase 2. |
| **Cloud Sync & Reminders** | *Roadmap Phase 2* | Phase 1 100% offline & tanpa notifikasi lokal. |
