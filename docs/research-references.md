# เอกสารอ้างอิงทางวิชาการและเหตุผลเชิงวิจัย (Byteforge)

เอกสารนี้สรุปที่มา เหตุผลเชิงการเรียนรู้ (Pedagogical Rationale) และงานวิจัยที่เกี่ยวข้องกับการพัฒนาเกม **Byteforge** (เดิมชื่อ CipherQuest) เพื่อใช้เป็นฐานอ้างอิงสำหรับรายงานโครงการและรูปเล่มวิจัย

---

## 1. เหตุผลและแรงจูงใจในการพัฒนาเกม (Research Rationale)

การเรียนการสอนด้านวิทยาการคอมพิวเตอร์และความมั่นคงปลอดภัยไซเบอร์ โดยเฉพาะใน 3 ทักษะหลัก ได้แก่ **การเข้ารหัสข้อมูล (Cryptography)**, **การใช้งานคำสั่งระบบ (Linux Command Line)** และ **การสืบค้นฐานข้อมูล (SQL)** มักพบอุปสรรคสำคัญในการเรียนรู้แบบดั้งเดิม 3 ประการ:

1. **ความสนุกและแรงจูงใจภายใน (Enjoyment & Intrinsic Motivation):**
   เนื้อหาเชิงไวยากรณ์และทฤษฎี (เช่น การเขียน SQL Query, การใช้ Pipe/Redirection บน Bash, หรือการถอดรหัส Caesar Cipher) มักดูแห้งและห่างไกลจากบริบทจริง การนำรูปแบบ **Game-Based Learning (GBL)** และ **Serious Games** เข้ามาใช้ ช่วยเปลี่ยนแบบฝึกหัดให้เป็นการผจญภัยและไขปริศนา (Puzzle & Narrative) ทำให้ผู้เรียนรู้สึกสนุก อยากค้นหาคำตอบ และมีแรงจูงใจในการเรียนรู้ด้วยตนเองอย่างต่อเนื่อง
2. **สภาวะลื่นไหลและการป้อนกลับทันที (Flow State & Immediate Feedback):**
   เมื่อผู้เรียนพิมพ์คำสั่งหรือส่งคำตอบ ระบบจะประมวลผลและตอบกลับทันทีว่าถูกต้องหรือไม่ พร้อมระบบคำใบ้แบบเป็นขั้น (Progressive Hints) และคะแนนที่สะท้อนความพยายาม ช่วยให้ผู้เรียนปรับแก้ความเข้าใจได้ทันทีโดยไม่เกิดความท้อถอย
3. **พื้นที่ทดลองที่ปลอดภัยและลดภาระการติดตั้ง (Safe Sandbox & Low Cognitive Load):**
   การฝึกใช้งาน Linux หรือ Database ในสภาพแวดล้อมจริงมีความเสี่ยงต่อการทำข้อมูลเสียหายและต้องตั้งค่าเครื่อง/Virtual Machine ที่ซับซ้อน Byteforge แก้ปัญหานี้ด้วยการจำลองสภาพแวดล้อม **Virtual Terminal (`just-bash`)** และ **In-Memory SQLite Sandbox** ทำให้ผู้เรียนทดลองผิดลองถูกได้อย่างปลอดภัย

---

## 2. การเชื่อมโยงหลักการวิจัยสู่ระบบของเกมและฐานข้อมูล Snapshot

เพื่อให้เกมตอบโจทย์ทั้งด้านความสนุกและการเก็บข้อมูลสนับสนุนงานวิจัย โครงสร้างของ Byteforge จึงเชื่อมโยงกลไกเกมเข้ากับระบบบันทึกข้อมูลดังนี้:

| องค์ประกอบในเกม Byteforge | แนวคิดเชิงทฤษฎี / วิจัยที่รองรับ | บทบาทต่อการเรียนรู้ |
| :--- | :--- | :--- |
| **โถงสำรวจ 2D (`ArchiveWalk` & `RoomWorkshop`)** | Narrative & Spatial Exploration | สร้างบริบทเรื่องราว เชื่อมโยงหลักฐานภาคสนามเข้ากับภารกิจหลัก ลดความจำเจของการทำโจทย์เรียงข้อ |
| **ด่าน Passkey (Caesar Cipher)** | Puzzle-based Cryptography Learning | เปลี่ยนคณิตศาสตร์และหลักการเข้ารหัสให้เป็นปริศนาถอดรหัสที่จับต้องได้ |
| **ด่าน Terminal (`VirtualTerminal` + `just-bash`)** | Wargame / Terminal Sandbox | ลดความกลัว Command Line เปิดโอกาสให้ลองคำสั่ง `ls`, `cat`, `grep`, pipe ได้อย่างปลอดภัย |
| **ด่าน SQL Workbench (`SqlDatabaseEnvironment`)** | Experiential SQL Learning | ให้ผู้เรียนสืบค้นข้อมูลจากตารางจริงเพื่อคลี่คลายเบาะแสและเห็นผลลัพธ์แบบตารางทันที |
| **ระบบ SQLite Session Snapshot (`byteforge.db`)** | Continuity & Learning Analytics | จำสถานะทั้งหมดระหว่างเล่น (`active_session`) ให้ออกเกมแล้วกลับมาต่อจุดเดิมได้ ไม่ขาดช่วงอารมณ์ (Flow) และเก็บบันทึกรอบที่เคลียร์แล้ว (`completed_runs`) สำหรับสรุปผลผู้เรียนและแคมเปญที่ผ่าน |

### โครงสร้างข้อมูลเพื่อสนับสนุนงานวิจัยใน `byteforge.db`

- **`active_session` (Single-Row Snapshot):** เก็บสถานะปัจจุบันของผู้เล่นครบทุกมิติ ทั้งแคมเปญ (`campaign_id`), ด่านปัจจุบัน (`current_checkpoint`), ด่านที่ผ่าน/ปลดล็อก, คะแนน, จำนวนคำใบ้ที่ใช้, สถานะของด่านที่ทำค้าง (`level_attempts`, `level_hint_level`), รวมถึงตำแหน่งบนแผนที่ 2D (`walk_x`, `walk_y`, `walk_facing`) และเอกสารหลักฐานที่เก็บแล้ว (`collected_notes`)
- **`completed_runs` (Post-Completion History):** เมื่อผู้เล่นเคลียร์ด่านสุดท้าย ระบบจะล้าง `active_session` เพื่อให้เริ่มรอบใหม่ได้อย่างสะอาด (โดยสุ่มแคมเปญที่ยังไม่เคยเคลียร์ก่อน) พร้อมบันทึกรอบที่จบลงตาราง `completed_runs` (`campaign_id`, `score`, `hints_used`, `evidence_count`, `completed_at`) เพื่อใช้วิเคราะห์พัฒนาการและเปรียบเทียบผลในงานวิจัย

---

## 3. งานวิจัยและระบบต้นแบบที่เกี่ยวข้อง (Related Works & Verified References)

1. **Schildgen, J. (2014).** *SQL Island: An Adventure Game to Learn the Database Language SQL.* Proceedings of the 8th European Conference on Games Based Learning (ECGBL 2014).
   - **สาระสำคัญ:** งานวิจัยต้นแบบของการสอนภาษา SQL ผ่านเกมผจญภัยเชิงเนื้อเรื่อง ที่ให้ผู้เล่นใช้คำสั่ง SQL จริงในการโต้ตอบและเอาตัวรอดในเกม พบว่าช่วยเพิ่มความสนุกและการมีส่วนร่วมของผู้เรียนได้ดีกว่าแบบฝึกหัดทั่วไป
   - **ลิงก์บทความ (ResearchGate):** https://www.researchgate.net/publication/281650391_SQL_Island_An_Adventure_Game_to_Learn_the_Database_Language_SQL
   - **เว็บไซต์ตัวเกม (SQL Island):** https://sql-island.de/
   - **ซอร์สโค้ดต้นแบบ (GitHub):** https://github.com/jschildgen/sql-island

2. **Irvine, C. E., Thompson, M. F., & Allen, K. (2005).** *CyberCIEGE: Gaming for Information Assurance.* IEEE Security & Privacy, 3(3), 61–64.
   - **สาระสำคัญ:** บทความวิชาการจาก IEEE ที่นำเสนอแนวทางการออกแบบ Serious Game เพื่อสอนแนวคิดด้านความมั่นคงปลอดภัยสารสนเทศ โดยผสานการตัดสินใจเชิงเทคนิคเข้ากับสถานการณ์จำลองที่ให้ผลลัพธ์ชัดเจน
   - **DOI:** https://doi.org/10.1109/MSP.2005.64

3. **Ng, C. Y., & Hasan, M. K. B. (2024).** *Cybersecurity serious games development: A systematic review.* Computers & Security.
   - **สาระสำคัญ:** งานทบทวนวรรณกรรมอย่างเป็นระบบ (Systematic Literature Review) ที่รวบรวมและวิเคราะห์แนวทางการพัฒนา Serious Games ด้าน Cybersecurity โดยชี้ให้เห็นว่าเกมที่ผสานกลไกการเล่นเข้ากับทักษะเชิงเทคนิคโดยตรง (แทนการแปะแค่คะแนนหรือป้ายรางวัล) ให้ผลลัพธ์ทางการเรียนรู้และความเพลิดเพลินสูงกว่า
   - **DOI:** https://doi.org/10.1016/j.cose.2024.104307

4. **OverTheWire Community.** *Bandit Wargame — Linux Command-Line Training.*
   - **สาระสำคัญ:** แพลตฟอร์มฝึกทักษะ Linux Command Line แบบเป็นด่านต่อเนื่อง (Wargame) ที่ได้รับความนิยมในการศึกษาด้านระบบและความมั่นคงปลอดภัย เป็นแนวทางสำคัญในการออกแบบปริศนา Terminal ที่เน้นการลงมือพิมพ์คำสั่งจริงทีละขั้น
   - **เว็บไซต์ทางการ:** https://overthewire.org/wargames/bandit/
