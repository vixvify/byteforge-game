# Byteforge — Class Diagram

แผนภาพแสดงคลาสและเมธอดหลักที่เกี่ยวกับการเปิดหน้าด่าน การเล่น และการบันทึกความคืบหน้า กดที่ภาพเพื่อเปิดขนาดเต็ม หรือเปิด [ต้นฉบับ Mermaid](class-diagram-source.md) เพื่อแก้ไขแผนภาพ

## 1. ภาพรวมแพ็กเกจ

[![ภาพรวมแพ็กเกจของ Byteforge](diagrams/class-diagram-1.svg)](diagrams/class-diagram-1.svg)

## 2. หน้าด่าน คำใบ้ และความรู้ SQL

[![คลาสหน้าด่านและระบบช่วยผู้เล่น](diagrams/class-diagram-2.svg)](diagrams/class-diagram-2.svg)

ผู้เล่นเปิดคำใบ้ได้ทีละขั้นจากหน้าด่าน `GameSession.revealHint()` เรียก `GameEngine.requestHint()` เมื่อยังเปิดเพิ่มได้ การเปิดคลังความรู้หรือคลังเบาะแสใช้ข้อมูลแบบอ่านอย่างเดียว ความรู้ SQL จะแสดงตามหัวข้อของด่าน ส่วนคลังเบาะแสแสดงรายการที่ผู้เล่นค้นพบแล้ว เมื่อผ่านด่าน `BaseMissionController` แสดงคะแนนและเบาะแสก่อนส่งให้ `ScreenNavigator` ไปหน้าถัดไป

## 3. โครงสร้างด่านและการโหลดข้อมูล

[![ลำดับชั้นของด่านและการโหลดข้อมูล](diagrams/class-diagram-3.svg)](diagrams/class-diagram-3.svg)

`LevelManager` สร้าง `CaesarLevel` สำหรับด่าน 1, `LinuxLevel` สำหรับด่าน 2 และ `DatabaseLevel` สำหรับด่าน 3–7 แต่ละด่านตรวจคำตอบผ่านสัญญา `Level` และใช้สถานะร่วมจาก `BaseLevel` ส่วน `SqlKnowledgeCenter` กับ `ClueArchive` ใช้ `ResourceLoader` อ่านไฟล์ `.properties` ด้วย UTF-8 เช่นเดียวกับข้อมูลโจทย์

## 4. Linux Terminal

`VirtualTerminal` เริ่ม Node.js worker เมื่อได้รับคำสั่งแรก และปิด worker เมื่อออกจากด่านหรือรีเซ็ต ระหว่างเล่น just-bash รันคำสั่งบนระบบไฟล์เสมือนและส่งผลกลับให้ `LinuxLevel` ตรวจความสำเร็จของภารกิจ

[![เส้นทางคำสั่งของ Linux Terminal](diagrams/class-diagram-4.svg)](diagrams/class-diagram-4.svg)

## 5. Game Engine และความคืบหน้า

[![คลาส Game Engine และความคืบหน้า](diagrams/class-diagram-5.svg)](diagrams/class-diagram-5.svg)

หลังตรวจคำตอบถูก `GameEngine` คำนวณคะแนน ปลดล็อกด่านถัดไปและเบาะแสตามภารกิจ แล้วบันทึกความคืบหน้า ฝั่ง `GameSession` เชื่อมกับ `SessionDatabase` (`storage/`) เพื่อบันทึก snapshot ระหว่างเล่นลง SQLite (`~/.cipherquest/byteforge.db`) รวมทั้งตำแหน่งเดินในโถง 2 มิติ (`ArchiveWalk`) และเมื่อเคลียร์ด่านสุดท้าย (`VICTORY`) ระบบจะบันทึกรอบที่จบลง `completed_runs` พร้อมล้าง `active_session` ให้เริ่มแคมเปญใหม่ผ่าน `CampaignSet.randomExcluding(...)` ได้ทันที

## 6. ระบบบันทึก Session Snapshot และประวัติรอบที่เล่นจบ

[![ระบบบันทึก Session Snapshot และประวัติรอบที่เล่นจบ](diagrams/class-diagram-6.svg)](diagrams/class-diagram-6.svg)

`GameSession` ประสานงานกับ `SessionDatabase` (`storage/`) เพื่อบันทึก snapshot ระหว่างเล่นลง `active_session` (รวมพิกัด `ArchiveWalk` และหลักฐานที่เก็บ) และเมื่อเคลียร์ด่านสุดท้าย จะบันทึกสถิติลง `completed_runs` พร้อมล้าง `active_session` เพื่อสุ่มแคมเปญใหม่ผ่าน `CampaignSet.randomExcluding(...)`

## 7. รูปแบบที่ใช้ในโค้ด

| รูปแบบ | คลาส | หน้าที่ |
|---|---|---|
| Singleton | `GameEngine` | ให้ส่วนต่าง ๆ ของแอปใช้สถานะเกมชุดเดียวกัน |
| Factory | `LevelFactory` และ `LevelManager` | สร้างด่านตามหมายเลข checkpoint |
| Strategy | `ScoreCalculator` | กำหนดวิธีคิดคะแนน โดยค่าเริ่มต้นใช้ `DefaultScoreCalculator` |
| Observer | `GameEventListener` | รับการแจ้งเตือนเมื่อสถานะเกมหรือผลการเล่นเปลี่ยน |
| Adapter | `VirtualTerminal` | รับส่งคำสั่งและผลลัพธ์ระหว่าง Java กับ Node.js worker |
| Facade | `GameSession` | ให้หน้าจอเรียกคำสั่งเกมและอ่านข้อมูลสำหรับแสดงผลผ่าน API เดียว |
