# Nangor Blast — Green Garden (Map Type A)

Permainan berbasis Command Line Interface (CLI) — dilengkapi mode bonus **GUI 16-bit Retro Pixel Art (Java Swing)** — bertema Bomberman yang dikembangkan menggunakan bahasa pemrograman Java untuk memenuhi Tugas Besar **IF2010 Pemrograman Berorientasi Objek 2026**. Pemain mengendalikan **Deeper** untuk menjelajahi Nangor Falls, menghancurkan penghalang menggunakan bom, mengumpulkan Power-Up, mengalahkan seluruh Normal Enemy serta Boss Enemy (**Draco**), dan mencapai pintu keluar (**Exit**).

## Anggota Kelompok & Pembagian Tugas

| NIM | Nama | Domain | Detail Tugas |
|-----|------|--------|--------------|
| 18224105 | Kyan Saktya Diraya | Game Core, Input, Build | F00 (Inisialisasi & Restart), F08 (Score), F09 (Menu, State, Game Loop, Enemy Loop, Timer, Pause, Game Over), `InputHandler` (JLine), `EventBus<E>`, Concurrency (`ReentrantLock`), Logging SLF4J, Setup Build |
| 18225029 | Fakhri Athallah Dwi Andeo | Map, Block, Power-Up, Renderer | F04 (Block Hierarchy & Factory), F06 (Power-Up & Factory), F07 (Map Green Garden), `Grid<T>`, `MapLoader` & BFS `MapValidator`, CLI `Renderer`, HUD, `MainMenuView` & `HowToPlayView` |
| 18225039 | Obert Chandra | Player, Bomb, Explosion | F01 (`Player`, Pergerakan, Nyawa, Respawn BFS, Invulnerability), F02 (`Bomb`, `NormalBomb`, `PumpedBomb`, `RemoteBomb`, `BombFactory`, `BombManager`), F03 (`Explosion` & Chain Reaction) |
| 18225113 | Naufal Rasya | Enemy & Boss Draco | F05 (`Enemy`, `PatrolEnemy`, `ChaseEnemy`, `EnemyState`, `BossEnemy`, `BossPhase`, `Draco`, serta `AttackPattern`: `FireBreath`, `Bite`, `Swoop`, `WingGust`) |

## Daftar Fitur & Status Pengerjaan

| Kode | Fitur | PIC | Status |
|------|-------|-----|--------|
| F00 | Inisialisasi Permainan, Validasi Map (BFS), & Restart | Kyan, Fakhri | Done |
| F01 | Player (Pergerakan, Nyawa, Respawn, Invulnerability, Interaksi Bomb) | Obert | Done |
| F02 | Bomb (Normal Bomb, Pumped Bomb, Remote Bomb, Pemilihan & Detonasi) | Obert | Done |
| F03 | Explosion 4 Arah & Rantai Ledakan (Chain Reaction) | Obert | Done |
| F04 | Block (`IndestructibleBlock`, `DestructibleBlock`, `ReinforcedBlock`) | Fakhri | Done |
| F05 | Enemy (`PatrolEnemy`, `ChaseEnemy`, Boss `Draco` 2 Fase & 4 Pola Serangan) | Naufal | Done |
| F06 | Power-Up (5 Jenis Power-Up & Jaminan Minimal 1 Remote Detonator) | Fakhri | Done |
| F07 | Map Type A: Green Garden (14x10) | Fakhri | Done |
| F08 | Score Manager (+100 Normal Enemy, +500 Boss, Bonus Nyawa & Sisa Waktu saat WIN) | Kyan | Done |
| F09 | Game Flow (Menu Utama, How to Play, Playing, Pause/Resume, Win/Lose) | Kyan, Fakhri | Done |
| B01 | Bonus GUI 16-bit Retro Pixel Art (Java Swing, Google Fonts, Sprite Assets) | Tim | Done |
| B05 | Bonus 5 Design Pattern (Factory, Strategy, Observer, State, Command) | Tim | Done |

## Konsep OOP, Design Pattern, & SOLID

- **7 Konsep OOP Wajib:**
  1. **Inheritance:** `NormalBomb`/`PumpedBomb`/`RemoteBomb` $\to$ `Bomb`; `IndestructibleBlock`/`DestructibleBlock`/`ReinforcedBlock` $\to$ `Block`; `PatrolEnemy`/`ChaseEnemy`/`BossEnemy`/`Draco` $\to$ `Enemy`
  2. **Abstract Class & Interface:** `Block`, `Bomb`, `Enemy`, `BossEnemy`, `Entity`, `Damageable`, `PowerUpEffect`, `AttackPattern`, `GameEvent`
  3. **Polymorphism:** `bomb.getBaseDamage()`, `block.isDestructibleBy(type)`, `enemy.update(player, map)`, `attackPattern.execute(boss, player)`
  4. **Generics:** `Grid<T>`, `EventBus<E extends GameEvent>`
  5. **Exceptions:** `InvalidMapException`, `InvalidMenuInputException`
  6. **Collections:** `List`, `Set`, `Map`, `Queue`/`ArrayDeque` (BFS), `BlockingQueue` (input command)
  7. **Concurrency:** Multi-threading (`input-thread`, `game-loop-thread`, `enemy-loop-thread`, `timer-thread`) disinkronkan dengan `ReentrantLock`, `BlockingQueue`, dan `AtomicInteger`
- **Design Patterns:** State (`GameState`, `EnemyState`, `BossPhase`), Command (`Command` & `InputHandler`), Observer (`EventBus` & `ScoreManager`), Strategy (`AttackPattern`), Factory (`BlockFactory`, `PowerUpFactory`, `BombFactory`)
- **SOLID Principles:** Single Responsibility Principle (SRP), Open/Closed Principle (OCP), Liskov Substitution Principle (LSP), Interface Segregation Principle (ISP)

## Kebutuhan (Prerequisites)

- **Java JDK 17** atau lebih tinggi (`java -version`)
- **Apache Maven 3.8+** (`mvn -version`)
- **GNU Make** (opsional, untuk menjalankan target pada `Makefile`)

## Tahapan Kompilasi dan Cara Menjalankan Program

### 1. Menggunakan Maven (Direkomendasikan di Windows / Linux / macOS)

```bash
# Kompilasi dan bangun executable fat-JAR
mvn clean package

# Jalankan permainan di terminal interaktif (Mode CLI - default)
java -jar target/nangor-blast-1.0-SNAPSHOT.jar

# Jalankan permainan dalam Mode GUI 16-bit Swing (Bonus B01)
java -jar target/nangor-blast-1.0-SNAPSHOT.jar --gui

# Menjalankan seluruh unit & integration test
mvn test
```

Atau langsung melalui plugin `exec`:

```bash
# Mode CLI
mvn compile exec:java -Dexec.mainClass="com.nangorblast.Main"

# Mode GUI (Maven exec)
mvn compile exec:exec -Dexec.executable='${java.home}/bin/java' -Dexec.args="-cp %classpath com.nangorblast.Main --gui"
```

### 2. Menggunakan Makefile

```bash
make build    # Kompilasi program
make test     # Jalankan seluruh unit test JUnit 5
make package  # Bangun executable JAR
make run      # Jalankan permainan (Mode CLI)
make run-gui  # Jalankan permainan (Mode GUI Swing)
make clean    # Bersihkan direktori target/
```

> **Catatan Logging:** Seluruh log terstruktur SLF4J (beserta timestamp dan nama thread) ditulis secara otomatis ke file `nangor-blast.log` agar tampilan TUI di terminal tetap bersih.

## Kontrol Permainan

| Tombol | Aksi |
|--------|------|
| `W` / `A` / `S` / `D` atau `Arrow Keys` | Gerak ke Atas / Kiri / Bawah / Kanan |
| `SPACE` atau `B` | Pasang Bomb pada tile saat ini |
| `1` / `2` / `3` | Pilih Normal Bomb / Pumped Bomb / Remote Bomb |
| `E` atau `F` | Ledakkan Remote Bomb (setelah item `r` diambil) |
| `P` | Pause / Resume permainan |
| `R` | Restart permainan |
| `Q` atau `ESC` | Pause saat bermain / Kembali ke Menu Utama saat Pause |
