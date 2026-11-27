# CubeSolve — 3D Twisty Puzzles Solver & Pattern Simulator

แอปพลิเคชัน Android (Kotlin + Jetpack Compose) สำหรับแก้ปริศนารูบิคและปริศนาบิดหมุน (Twisty Puzzles) 16 ชนิด พร้อมระบบสแกนสีด้วยกล้อง CameraX และโหมดจำลองลวดลายรูบิค 3×3×3 จำนวน 32 รูปแบบ

## ฟีเจอร์หลัก (Features)

1. **แถบเมนูหลัก 3 หมวดหมู่ (Bottom Navigation Bar)**
   - **ทรงลูกบาศก์ (Cubic Puzzles)**:
     - มาตรฐาน: `2×2×2`, `3×3×3` (Kociemba Two-Phase), `4×4×4`, `5×5×5`, `6×6×6`
     - ทรงสี่เหลี่ยมผืนผ้า (Cuboids): `2×2×3`, `3×2×1`, `3×3×2`
     - แบบพิเศษ: `3×3×3 Void Cube` (แกนกลางกลวง พร้อมรองรับ Void Parity)
   - **ปริศนาอื่น ๆ (Other Puzzles)**:
     - ทรงสิบสองหน้า: `Megaminx`, `Kilominx`, `Kilominx Void`
     - ทรงพีระมิด: `Pyraminx`
     - ทรงลูกบาศก์บิดแกนทแยง: `Skewb`, `Ivy Cube`, `Dino Cube`
   - **ลวดลายสวยงาม (Patterns — เฉพาะ 3×3×3)**:
     - รวบรวม 32 ลวดลายพร้อมภาพตัวอย่าง 3D แบบเรียลไทม์ (เช่น Checkerboard, Cube in a Cube, Cube in a Cube in a Cube, Anaconda, Python, Six Spots, Twister, Tetris, Spiral, Union Jack, Superflip ฯลฯ)

2. **หน้าจอลงสี & สแกนกล้อง (3D Virtual Cube + 2D Net + CameraX)**
   - โมเดล 3D หมุนได้ 360° พร้อมแผ่นคลี่ 2D สำหรับจิ้มระบายสี
   - ระบบตรวจสอบความถูกต้อง (Validation) ทั้งจำนวนสี, ชิ้นส่วนซ้ำ, Corner Twist Parity, Edge Flip Parity และ Permutation Parity
   - สแกนสีอัตโนมัติผ่านกล้อง CameraX (`YUV -> HSV Color Classifier`)

3. **ตัวเล่นวิธีแก้แบบโต้ตอบ (Interactive 3D Solution Player)**
   - จำลองการหมุนเลเยอร์ 3D จริงแบบทีละขั้นตอน พร้อมลูกศรชี้ทิศทาง 3D บนตัวลูกบาศก์
   - ปุ่ม Play/Pause, ย้อนกลับ (Prev), ถัดไป (Next), เริ่มใหม่, แถบขั้นตอนแบบเลื่อนกดได้ และปรับความเร็ว (`0.5×` – `2.0×`)

## โครงสร้างซอร์สโค้ด (Project Structure)

- `app/src/main/java/com/example/model/PuzzleModels.kt` — โมเดลข้อมูลชนิดรูบิค, สีสติกเกอร์, สถานะ และลวดลาย
- `app/src/main/java/com/example/engine/PuzzleGeometry.kt` — พิกัดเรขาคณิต 3D สำหรับทั้ง 16 ปริศนา
- `app/src/main/java/com/example/engine/PuzzleEngine.kt` — เอ็นจินคำนวณการหมุน, สุ่มสลับ (Scramble) และคำอธิบายภาษาไทย
- `app/src/main/java/com/example/engine/KociembaSolver.kt` — อัลกอริทึม Kociemba Two-Phase (Pure Kotlin) สำหรับ 3×3×3 และ Void Cube
- `app/src/main/java/com/example/engine/PuzzleSolverEngine.kt` — ระบบ Validation และ Solver สำหรับแต่ละรูปทรง
- `app/src/main/java/com/example/data/PatternCatalog.kt` — ลวดลาย 3×3×3 จำนวน 32 รูปแบบ
- `app/src/main/java/com/example/ui/components/` — `Puzzle3DCanvas.kt` และ `Puzzle2DNet.kt`
- `app/src/main/java/com/example/ui/screens/` — `CatalogScreen.kt`, `PuzzleInputScreen.kt`, `CameraScannerScreen.kt`, `SolutionPlayerScreen.kt`

## การติดตั้งและรันโปรเจกต์ (Build & Run)

1. เปิดโปรเจกต์ใน Android Studio (หรือใช้ Gradle CLI)
2. ตรวจสอบ Android SDK (compileSdk 36, minSdk 24, JDK 11+)
3. คอมไพล์แอปพลิเคชัน:
   ```bash
   gradle :app:assembleDebug
   ```
4. รัน Unit & Robolectric Tests:
   ```bash
   gradle :app:testDebugUnitTest
   ```
