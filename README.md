# Byteforge

Byteforge เป็นเกมผจญภัยแก้ปริศนาแบบ 2D บน JavaFX ผู้เล่นสำรวจคลังข้อมูล เก็บหลักฐาน และไขปริศนาด้วย Caesar Cipher, คำสั่ง Linux และ SQL เพื่อเปิดสถานีถัดไป

## ติดตั้งและรันบนเครื่อง

ติดตั้ง **JDK 25 ขึ้นไป**, **Apache Maven 3.9.x**, **Node.js 24 ขึ้นไป** พร้อม npm และ **Git** สำหรับโคลนโปรเจกต์ Maven จะดาวน์โหลด JavaFX และ SQLite JDBC ตามเวอร์ชันที่กำหนดใน [pom.xml](pom.xml) การติดตั้งครั้งแรกต้องเชื่อมต่ออินเทอร์เน็ตเพื่อดาวน์โหลด dependencies

หลังติดตั้ง ตรวจว่าเครื่องเรียกใช้เครื่องมือได้ และ `mvn -version` แสดง Java 25 ขึ้นไป

```sh
java -version
mvn -version
node --version
npm --version
```

โคลนโปรเจกต์แล้วรันคำสั่งจากโฟลเดอร์ที่มี `pom.xml` ถ้ามีโฟลเดอร์โปรเจกต์อยู่แล้ว ให้เริ่มจากคำสั่ง `npm ci`

```sh
git clone https://github.com/vixvify/byteforge-game.git
cd byteforge-game
npm ci --prefix terminal --ignore-scripts --omit=optional
mvn javafx:run
```

`npm ci` ติดตั้ง just-bash สำหรับด่าน Terminal ส่วน `mvn javafx:run` คอมไพล์และเปิดหน้าต่างเกม

### ทางลัดสำหรับ Windows

เมื่อมี JDK, Maven และ Node.js พร้อมแล้ว ให้รันจากโฟลเดอร์โปรเจกต์ใน Command Prompt

```bat
scripts\run-game.bat
```

หรือรันใน PowerShell

```powershell
.\scripts\run-game.ps1
```

ทั้งสองสคริปต์ติดตั้งแพ็กเกจ Terminal ให้เมื่อยังไม่มี แล้วเปิดเกมด้วย Maven

## ติดตั้งและรันด้วย Docker Compose

เปิด Docker Desktop หรือ Docker Engine ที่มี Docker Compose แล้วรันจากโฟลเดอร์ที่มี `compose.yaml` ตัว image รวม Java และ Node.js สำหรับรันเกมไว้แล้ว

```sh
docker compose up --build --wait
```

หลังคำสั่งเสร็จ ให้เปิด [หน้าต่าง Byteforge](http://localhost:6080/vnc.html?autoconnect=1&resize=scale) แล้วคลิกหน้าจอเกมเพื่อเริ่มใช้คีย์บอร์ด ใช้ `docker compose logs -f game` เพื่อดูบันทึกการทำงาน และ `docker compose down` เพื่อหยุดคอนเทนเนอร์

Compose เปิดพอร์ตเฉพาะบนเครื่องที่รัน Docker เปลี่ยนพอร์ตได้ด้วย `CIPHERQUEST_PORT` แล้วเปิด URL ด้วยพอร์ตที่ตั้งไว้ เซฟใน volume `saves` จะยังอยู่เมื่อใช้ `docker compose down` หน้าต่าง noVNC รองรับภาพ คีย์บอร์ด และเมาส์ ถ้าต้องการเสียง ให้รันแบบเดสก์ท็อปบนเครื่อง

<details>
<summary>รันคอนเทนเนอร์ด้วย X11 โดยตรง</summary>

ถ้าต้องการใช้จอ X11 ของเครื่องโดยตรง ให้ build เป้าหมาย `desktop` แล้วรันจากเซสชัน Linux ที่มี `DISPLAY` และไฟล์ Xauthority ของผู้ใช้

```sh
docker build --target desktop -t cipherquest .
mkdir -p "$HOME/.cipherquest"
docker run --rm --user "$(id -u):$(id -g)" --hostname "$(hostname)" \
  -e DISPLAY -e XAUTHORITY=/tmp/cipherquest.Xauthority \
  -e JAVA_TOOL_OPTIONS=-Duser.home=/app/home \
  -v /tmp/.X11-unix:/tmp/.X11-unix:ro \
  -v "${XAUTHORITY:-$HOME/.Xauthority}:/tmp/cipherquest.Xauthority:ro" \
  -v "$HOME/.cipherquest:/app/home/.cipherquest" \
  cipherquest
```

บน Docker Desktop สำหรับ Windows ต้องมี X server ที่อนุญาตให้คอนเทนเนอร์เชื่อมต่อผ่าน TCP จากนั้นตั้ง `DISPLAY` ให้ตรงกับหมายเลขจอ ตัวอย่างนี้ใช้จอ 0 และเก็บเซฟใน Docker volume

```powershell
docker build --target desktop -t cipherquest .
docker run --rm -e DISPLAY=host.docker.internal:0 -v cipherquest-saves:/home/cipherquest/.cipherquest cipherquest
```

</details>

## วิธีเล่นและการทำงานของเกม

1. กด **เข้าสู่โถง** เพื่อเริ่มรอบใหม่ เกมจะเลือกหนึ่งใน 5 แคมเปญ แต่ละแคมเปญมี 7 ด่าน พร้อมชุดโจทย์ คำใบ้ และมินิเกมของตัวเอง เกมให้สิทธิ์แคมเปญที่ยังเล่นไม่จบก่อน
2. เดินด้วย **WASD** หรือ **ปุ่มลูกศร** แล้วกด **E** ที่เอกสารสีทองเพื่อเก็บข้อมูลลงสมุดภาคสนาม ใช้ข้อมูลนั้นแก้มินิเกมที่จุดสีฟ้าเพื่อรับเบาะแสของด่านเดียวกัน
3. กด **E** ที่สถานีสีเขียวเพื่อเข้าภารกิจหลัก ด่านแรกใช้ **Caesar Cipher** ถอดรหัสผ่าน ด่านที่สองใช้ **Terminal** ค้นหาและรันไฟล์เป้าหมายในระบบไฟล์เสมือนของ just-bash ส่วนด่าน 3–7 ใช้ **SQL** ดึงข้อมูลจากฐาน SQLite ในหน่วยความจำ ตั้งแต่การกรองข้อมูลไปจนถึงการเชื่อมตารางและใช้คำสั่งย่อย
4. เมื่อส่งคำตอบถูก เกมให้คะแนนและปลดล็อกสถานีถัดไป กด **Esc** ในหน้าภารกิจเพื่อกลับโถง หรือเปิด **เมนู** ในโถงเพื่อพักเกม กลับหน้าหลัก หรือออกจากเกม

### เซฟและเล่นต่อ

**เล่นต่อ** จะกลับเข้าแคมเปญเดิมที่ตำแหน่งล่าสุดในโถง เกมเก็บด่านที่ผ่าน คะแนน และเบาะแสที่ได้รับจากมินิเกมที่ทำจบแล้ว ถ้าออกจากเกมระหว่างทำมินิเกม ให้เริ่มกิจกรรมนั้นใหม่ ปุ่ม **เริ่มใหม่** จะขอยืนยันก่อนแทนที่เซฟรอบปัจจุบัน

บนเครื่อง เซฟและประวัติรอบที่เล่นจบอยู่ใน `~/.cipherquest/byteforge.db` บน Windows ปกติจะอยู่ที่ `%USERPROFILE%\.cipherquest\byteforge.db`

## โค้ดทำงานอย่างไร

```text
กดเล่นใหม่  → MainMenuController → ScreenNavigator → GameSession.start()
                                                ├→ GameEngine → LevelManager → Level
                                                ├→ ArchiveMap → ArchiveWalk
                                                └→ SessionDatabase → active_session

ส่งคำตอบ    → ตัวควบคุมหน้าภารกิจ → GameSession → GameEngine.submitAnswer()
                                           ← AnswerResult ← Level.checkAnswer()

กดเล่นต่อ   → ScreenNavigator.resumeExploration()
             ├→ GameSession.resume() → อ่าน SessionSnapshot → กู้ผู้เล่นและด่าน
             └→ ArchiveWalk.restore() → กู้ตำแหน่งและหลักฐาน → แสดงโถง
```

### 1. เปิดโปรแกรมและสร้างรอบ

1. `mvn javafx:run` ใช้คลาส `com.cipherquest.Main` ที่กำหนดใน Maven plugin เมื่อ JavaFX เรียก `Main.start(Stage)` โค้ดจะโหลดฟอนต์ Kanit กำหนดขนาดขั้นต่ำของหน้าต่าง และส่งเหตุการณ์ปิดหน้าต่างให้ `ScreenNavigator` จัดการ จากนั้นโหลดเมนูจาก `main-menu.fxml` และเปิดระบบเสียง [pom.xml](pom.xml) · [Main.java](src/main/java/com/cipherquest/Main.java)
2. ตอนโหลดเมนู `MainMenuController` ขอข้อมูลเซฟผ่าน `GameSession.activeSessionSummary()` ถ้ามีเซฟจะแสดง **เล่นต่อ** และ **เริ่มใหม่** พร้อมด่านปัจจุบัน หากอ่านฐานเซฟไม่ได้ เมนูจะแจ้งให้ลองใหม่ การกด **เริ่มใหม่** ขณะที่มีเซฟจะเปิดกล่องยืนยันก่อน [MainMenuController.java](src/main/java/com/cipherquest/ui/menu/MainMenuController.java)
3. `GameSession.start()` ตรวจว่าอ่านฐานเซฟได้ แล้วใช้ `CampaignSet.randomExcluding()` เลือกจากรายชื่อใน `catalog.properties` โดยให้สิทธิ์แคมเปญที่ยังเล่นไม่จบก่อน เมื่อเล่นจบครบทุกแคมเปญจึงกลับมาเลือกจากทุกชุด เกมสร้าง `ArchiveWalk` ที่จุดเกิด เรียก `GameEngine.startNewGame()` เพื่อสร้างผู้เล่นและเปิดด่าน 1 แล้วบันทึกเซฟเริ่มต้นก่อนแสดงโถง [GameSession.java](src/main/java/com/cipherquest/core/GameSession.java) · [CampaignSet.java](src/main/java/com/cipherquest/campaign/CampaignSet.java)

### 2. โหลดโจทย์และหลักฐานของแคมเปญ

- **โจทย์หลัก** — `LevelManager.createLevel()` เลือก `CaesarLevel` สำหรับด่าน 1, `LinuxLevel` สำหรับด่าน 2 และ `DatabaseLevel` สำหรับด่าน 3–7 เมื่อสร้างด่านแล้ว `GameEngine` เรียก `loadChallenge()` ให้ด่านอ่านค่าของตัวเอง `ChallengeDefinition` อ่านค่าพื้นฐานจาก `data/challenges/checkpoint-N.properties` แล้วทับเฉพาะคีย์ที่แคมเปญระบุใน `mission.N.*` [LevelManager.java](src/main/java/com/cipherquest/levels/LevelManager.java) · [ChallengeDefinition.java](src/main/java/com/cipherquest/levels/ChallengeDefinition.java)
- **แผนที่และมินิเกม** — `ArchiveMap` โหลดแผนที่ช่องเดินจาก `archive.map` ส่วน `FieldNote.load()` รวมตำแหน่งจาก `field-layout.properties` กับข้อความ รางวัล และค่ามินิเกมจาก `field.*` ของแคมเปญเดียวกัน ตัวอย่างเช่น ค่า `activity=signal` จะสร้าง `FieldActivity.Signal` โดยใช้ความถี่และเฟสที่ระบุ ส่วน `activity=cargo` จะสร้างผังลังและจุดส่งสำหรับ `RoomWorkshop` [ArchiveMap.java](src/main/java/com/cipherquest/exploration/ArchiveMap.java) · [FieldNote.java](src/main/java/com/cipherquest/exploration/FieldNote.java)
- **เบาะแสมีสองทาง** — หลักฐานที่เก็บในโถงระบุด้วย ID ของ `FieldNote` และเก็บใน `ArchiveWalk` ส่วนเบาะแสหลักที่ปลดล็อกหลังผ่านภารกิจอยู่ใน `ClueArchive` ของผู้เล่น ซึ่งอ่านข้อมูลจาก `archive.*` ทั้งสองส่วนจึงอ้างข้อมูลจากแคมเปญเดียวกัน แต่เกิดคนละจังหวะของเกม [ArchiveWalk.java](src/main/java/com/cipherquest/exploration/ArchiveWalk.java) · [ClueArchive.java](src/main/java/com/cipherquest/clues/ClueArchive.java)

### 3. เดินในโถง โต้ตอบ และรับรางวัล

1. `ArchiveController` เก็บชุดปุ่มที่กดค้างไว้ ทุกครั้งที่ `AnimationTimer` อัปเดต มันแปลงปุ่มเป็นทิศทางแกน X/Y กับช่วงเวลาที่ผ่านไป แล้วส่งให้ `ArchiveWalk.move()` คำนวณตำแหน่งใหม่ ฟังก์ชันนี้ปรับความเร็วแนวทแยงให้เท่ากับเดินตรงและตรวจการชนแยกทีละแกน โดยรับสถานะปลดล็อกด่านจาก `GameSession` เพื่อใช้ตัดสินว่าผ่านประตูได้หรือไม่ [ArchiveController.java](src/main/java/com/cipherquest/ui/exploration/ArchiveController.java) · [ArchiveWalk.java](src/main/java/com/cipherquest/exploration/ArchiveWalk.java)
2. เมื่อปล่อยปุ่ม **E** ตัวควบคุมจะเรียก `onInteract()` ตามลำดับจากอุปกรณ์ในมินิเกมที่กำลังทำ → หลักฐานใกล้ตัว → สถานีภารกิจ `nearbyNote()` เลือกหลักฐานที่ใกล้ที่สุดจากด่านที่กำลังสำรวจและยังไม่เคยเก็บ ถ้าเป็นสถานี `GameSession.enterCheckpoint()` จะตรวจว่าด่านปลดล็อกแล้ว จากนั้น `ScreenNavigator` เลือกหน้า Passkey, Terminal หรือ SQL ตาม `Level.ScreenType` [ArchiveController.java](src/main/java/com/cipherquest/ui/exploration/ArchiveController.java) · [ScreenNavigator.java](src/main/java/com/cipherquest/ui/ScreenNavigator.java)
3. ถ้าเป็นเอกสาร เกมส่ง `Attempt.Read` ให้ `ArchiveWalk.completeNote()` ถ้าเป็นมินิเกมแบบกล่องโต้ตอบ เช่น จูนคลื่นหรือหมุนวงจร หน้าจอจะแปลงสิ่งที่ผู้เล่นเลือกเป็น `FieldActivity.Attempt` แล้วให้ `solvedBy()` ของกิจกรรมนั้นตรวจ สำหรับมินิเกมบนแผนที่ เช่น ดันลังหรือจำทาง `startWorkshop()` สร้างสถานะจากผังกิจกรรม แล้ว `updateWorkshop()` ตรวจว่าเล่นสำเร็จหรือยัง ทั้งสองเส้นทางจะเพิ่ม ID ของรางวัลลงใน `collectedNotes` และให้ตัวควบคุมบันทึกเซฟเมื่อสำเร็จ [FieldActivity.java](src/main/java/com/cipherquest/exploration/FieldActivity.java) · [RoomWorkshop.java](src/main/java/com/cipherquest/exploration/RoomWorkshop.java)

### 4. แต่ละด่านตรวจคำตอบต่างกันอย่างไร

| ด่าน | สิ่งที่หน้าจอส่ง | การตรวจคำตอบในโค้ด |
| --- | --- | --- |
| Caesar | ข้อความจากช่อง Passkey ไปยัง `GameSession.submit()` | `CaesarLevel` โหลด `ciphertext` เพื่อแสดงโจทย์ และเทียบข้อความที่ผู้เล่นกรอกกับ `answer` หลังตัดช่องว่างหัวท้ายโดยไม่แยกตัวพิมพ์ใหญ่และเล็ก [CaesarLevel.java](src/main/java/com/cipherquest/levels/caesar/CaesarLevel.java) |
| Terminal | คำสั่งหนึ่งบรรทัดผ่าน JavaFX `Task` ไปยัง `GameSession.runCommand()` | `VirtualTerminal` เปิดโปรเซส Node.js เมื่อรับคำสั่งแรก โดยใช้ `worker.mjs` สร้างระบบไฟล์ในหน่วยความจำจากข้อมูลด่าน Java ส่งคำสั่งผ่าน stdin และรับผลลัพธ์ผ่าน stdout พร้อมโฟลเดอร์ปัจจุบันและสถานะว่ารันไฟล์เป้าหมายสำเร็จหรือยัง `LinuxLevel` ใช้สถานะนี้ตัดสินว่าผ่านด่าน [VirtualTerminal.java](src/main/java/com/cipherquest/levels/linux/VirtualTerminal.java) · [worker.mjs](terminal/worker.mjs) |
| SQL | คำสั่ง SQL ไปยัง `GameSession.runQuery()` และรับทั้ง `AnswerResult` กับ `QueryResult` | `DatabaseLevel` สร้าง SQLite ในหน่วยความจำจากข้อมูลพื้นฐานและ seed ของแคมเปญ ฐานด่านรับคำสั่งอ่านข้อมูล จากนั้น `evaluateAnswer()` รัน `expected_query` และเทียบจำนวนคอลัมน์ จำนวนแถว และค่าที่คืนมา ถ้าคำสั่งเฉลยมี `ORDER BY` จะเทียบลำดับแถวด้วย ผู้เล่นจึงใช้รูปแบบคิวรีต่างจากเฉลยได้เมื่อได้ผลลัพธ์ตรงเงื่อนไข [DatabaseLevel.java](src/main/java/com/cipherquest/levels/database/DatabaseLevel.java) · [SqlDatabaseEnvironment.java](src/main/java/com/cipherquest/levels/database/SqlDatabaseEnvironment.java) |

ทั้งสามทางไปลงที่ `GameEngine.submitAnswer()` ซึ่งเรียก `checkAnswer()` ของด่านที่กำลังเล่น ถ้าตอบผิดจะส่ง `AnswerResult` พร้อมข้อความจากด่าน ถ้าตอบถูกจะบันทึกว่าผ่าน ปลดล็อกด่านถัดไป และเพิ่มคะแนนเฉพาะการผ่านครั้งแรก `DefaultScoreCalculator` ใช้ฐาน 100 คะแนน ปรับตามจำนวนครั้งที่ลองและการกดเปิดคำใบ้ คะแนนต่อด่านต่ำสุดคือ 25 [GameEngine.java](src/main/java/com/cipherquest/core/GameEngine.java) · [DefaultScoreCalculator.java](src/main/java/com/cipherquest/core/DefaultScoreCalculator.java)

เมื่อผ่านด่าน 1–6 สถานะเปลี่ยนจาก `PLAYING` เป็น `CHECKPOINT_CLEARED` หลังแสดงผล `ScreenNavigator.continueAfterFeedback()` ให้ `GameSession.advance()` โหลดด่านถัดไปแล้วกลับโถง เมื่อผ่านด่านสุดท้ายสถานะจะเป็น `VICTORY` และเปิดหน้าสรุป [ScreenNavigator.java](src/main/java/com/cipherquest/ui/ScreenNavigator.java)

### 5. เซฟบันทึกอะไรและกู้คืนอย่างไร

| ข้อมูล | ที่มาของข้อมูลและวิธีกู้ |
| --- | --- |
| แคมเปญ ด่านปัจจุบัน ด่านที่ผ่านและปลดล็อก คะแนน และเบาะแสหลัก | อ่านจาก `GameEngine` กับ `Player` แล้วกู้ใน `GameEngine.restoreFromSnapshot()` |
| จำนวนครั้งที่ลอง ระดับคำใบ้ และสถานะการใช้คำใบ้ของด่านปัจจุบัน | อ่านจาก `Level` แล้วกู้ด้วย `restoreProgressState()` หลังโหลดด่านจากข้อมูลแคมเปญ |
| พิกัด X/Y ทิศที่หัน ระยะเดิน และ ID หลักฐานที่เก็บ | อ่านจาก `ArchiveWalk` แล้วกู้หลังสร้างแผนที่ใหม่ `restore()` กรอง ID ให้ตรงกับแผนที่และย้ายไปจุดเกิดหากพิกัดเดิมเดินไม่ได้ |

`GameSession.saveSnapshot()` รวมข้อมูลเหล่านี้เป็น `SessionSnapshot` และส่งให้ `SessionDatabase` เขียนทับแถวเดียวใน `active_session` ระบบเรียกเซฟตามเหตุการณ์ เช่น เริ่มเกม เก็บหลักฐาน เปิดคำใบ้ ส่งคำตอบ เปลี่ยนหน้าภารกิจ หรือเลือกออกจากเกม เซฟเก็บผลของมินิเกมที่จบแล้วผ่าน ID รางวัล ส่วนสถานะชั่วคราวระหว่างมินิเกมและระบบไฟล์ Terminal จะถูกสร้างใหม่เมื่อกู้รอบ [SessionSnapshot.java](src/main/java/com/cipherquest/storage/SessionSnapshot.java) · [GameSession.java](src/main/java/com/cipherquest/core/GameSession.java)

เมื่อชนะ `GameSession.completeCurrentRun()` ส่งคะแนนและสถิติให้ `SessionDatabase.finishActiveSession()` ซึ่งลบแถวของรอบปัจจุบันแล้วเพิ่มประวัติลง `completed_runs` ใน SQLite transaction เดียว ถ้าขั้นตอนใดล้มเหลว transaction จะ rollback ทำให้เซฟเดิมยังอยู่ และผู้เล่นกดบันทึกผลอีกครั้งจากหน้าสรุปได้ [SessionDatabase.java](src/main/java/com/cipherquest/storage/SessionDatabase.java) · [VictoryScreenController.java](src/main/java/com/cipherquest/ui/menu/VictoryScreenController.java)

### ตัวอย่างที่ไล่ตามโค้ดได้จริง

ด่าน 3 ของแคมเปญ `original` ใช้หลักฐาน `03-desk` เป็นเครื่องรับสัญญาณ ตำแหน่งอ่านจากคีย์ `03-desk.tile` ส่วนชนิดกิจกรรม ค่าความถี่ เฟส และข้อความรางวัลอ่านจากกลุ่ม `field.03-desk.*` เมื่อคลื่นตรงกัน `ArchiveWalk` จะเก็บ ID `03-desk` และหน้าจอแสดงชื่อผู้บันทึกที่เพิ่งกู้ได้ ผู้เล่นใช้ชื่อนั้นกรอง `explorers.explorer_name` ในสถานี SQL แล้วระบบเทียบผลกับ `mission.3.expected_query` ในไฟล์แคมเปญเดียวกัน ถ้าออกหลังจูนคลื่นสำเร็จแล้วเปิดเกมใหม่ ID นี้จะกลับมาพร้อมเซฟ ทำให้ผู้เล่นเปิดสมุดดูรางวัลเดิมและทำโจทย์ SQL ต่อได้ [field-layout.properties](src/main/resources/data/exploration/field-layout.properties) · [campaign.properties](src/main/resources/data/campaigns/original/campaign.properties)

### หลัก OOP ที่ใช้ในเส้นทางนี้

| หลัก | ตัวอย่างจากโค้ด |
| --- | --- |
| Encapsulation | `ArchiveWalk` เก็บพิกัดและหลักฐานเป็นสถานะภายใน การเดินและการเก็บหลักฐานจึงผ่านเมธอดที่ตรวจการชนกับระยะโต้ตอบ |
| Abstraction | `Level` กำหนดสัญญาร่วม เช่น `loadChallenge()` และ `checkAnswer()` ให้ `GameEngine` ใช้งานได้กับทุกประเภทด่าน |
| Inheritance | `CaesarLevel`, `LinuxLevel` และ `DatabaseLevel` สืบทอดจาก `BaseLevel` เพื่อใช้สถานะร่วม เช่น จำนวนครั้งที่ลองและระดับคำใบ้ |
| Polymorphism | ตอน `GameEngine` เรียก `currentLevel.checkAnswer(input)` เมธอดที่ทำงานจะขึ้นกับชนิดของด่านที่ `LevelManager` สร้างไว้ |

## รันทดสอบ

หลังติดตั้งแพ็กเกจ Terminal ตามขั้นตอนด้านบน ให้รันจากโฟลเดอร์หลักของโปรเจกต์

```sh
mvn test
```

ชุดทดสอบครอบคลุมการตรวจคำตอบ การเล่นแต่ละแคมเปญ การบันทึกและกู้เซฟ และการโหลดหน้าจอ JavaFX

## การแก้ปัญหา

- **เกมเปิดไม่ได้** ตรวจ `mvn -version` ว่าใช้ JDK 25 ขึ้นไป ถ้า Maven ใช้ Java คนละตัว ให้ตั้ง `JAVA_HOME` ให้ชี้ไปที่โฟลเดอร์ JDK แล้วเปิดเทอร์มินัลใหม่
- **ด่าน Terminal ขึ้นว่าไม่พร้อม** ตรวจ `node --version` และรัน `npm ci --prefix terminal --ignore-scripts --omit=optional` จากโฟลเดอร์โปรเจกต์ ถ้ามี Node.js หลายเวอร์ชัน ให้ตั้ง `CIPHERQUEST_NODE` เป็นพาธเต็มของไฟล์ `node` หรือ `node.exe`
- **PowerShell เรียก `npm` ไม่ได้เพราะข้อกำหนดการรันสคริปต์** ใช้ `npm.cmd` หรือรัน `scripts\run-game.bat` จาก Command Prompt
- **หน้า Docker เปิดไม่ได้** ตรวจ `docker compose ps` และ `docker compose logs game` แล้วตรวจว่าพอร์ตใน URL ตรงกับค่าที่ Compose ใช้

## โครงสร้างโปรแกรม

| ส่วน | หน้าที่ |
| --- | --- |
| [`ui/`](src/main/java/com/cipherquest/ui) | ควบคุมหน้าจอ JavaFX การรับอินพุต และการเปลี่ยนหน้า ใช้ FXML กำหนดโครงหน้าและ CSS กำหนดรูปแบบ |
| [`core/`](src/main/java/com/cipherquest/core) | `GameSession` เชื่อมหน้าจอกับเกมและจัดการเซฟ ส่วน `GameEngine` ดูแลกติกา คะแนน และการปลดล็อกด่าน |
| [`exploration/`](src/main/java/com/cipherquest/exploration) | ดูแลแผนที่ การเดิน การชน การเก็บหลักฐาน และกติกามินิเกม |
| [`levels/`](src/main/java/com/cipherquest/levels) | สร้างและตรวจคำตอบของด่าน Caesar, Terminal และ SQL ผ่านอินเทอร์เฟซ `Level` |
| [`storage/`](src/main/java/com/cipherquest/storage) | ใช้ SQLite เก็บเซฟรอบปัจจุบันและประวัติรอบที่เล่นจบ |
| [`terminal/`](terminal) | ใช้ Node.js และ just-bash เพื่อรันคำสั่งบนระบบไฟล์เสมือนของด่าน Linux |
| [`data/campaigns/`](src/main/resources/data/campaigns) | กำหนดโจทย์ คำใบ้ มินิเกม และรางวัลแต่ละแคมเปญในไฟล์ข้อมูล |

ตำแหน่งสถานี ประตู และกำแพงอยู่ใน [archive.map](src/main/resources/data/exploration/archive.map) ส่วนตำแหน่งหลักฐานอยู่ใน [field-layout.properties](src/main/resources/data/exploration/field-layout.properties)

เพิ่มแคมเปญได้โดยคัดลอกโฟลเดอร์หนึ่งชุดและลงชื่อใน [catalog.properties](src/main/resources/data/campaigns/catalog.properties) กลุ่ม `mission.*` เก็บโจทย์และคำใบ้ กลุ่ม `field.*` เก็บมินิเกมและเบาะแส และกลุ่ม `archive.*` เก็บบันทึกหลังผ่านด่าน ถ้าต้องเพิ่มข้อมูล SQL ให้ใส่ใน `seed.sql` และระบุชื่อไฟล์ใน `database.seed`

ดูความสัมพันธ์ของคลาสได้ใน [Class Diagram](docs/class-diagram.md)

## License

MIT License
