# เอกสารอ้างอิงทางวิชาการและแนวทางการทำวิจัย (Byteforge)

เอกสารนี้รวบรวมเหตุผลเชิงวิชาการ งานวิจัยที่เกี่ยวข้อง และกรอบการเชื่อมโยงเข้ากับระบบฐานข้อมูล Snapshot ของเกม **Byteforge** จัดทำไว้หลายรูปแบบ (ความเรียงสำหรับรูปเล่ม, ตารางเปรียบเทียบ, โครงสไลด์/สรุปย่อ, และบรรณานุกรม APA 7th Edition พร้อมลิงก์จริง) เพื่อนำไปใช้อ้างอิงและต่อยอดในการจัดทำรูปเล่มรายงานได้ทันที

---

## ส่วนที่ 1: ร่างความเรียงสำหรับรูปเล่ม (Academic Prose — บทที่ 1 และบทที่ 2)

### 1.1 ที่มาและความสำคัญของปัญหา (Rationale: Why Game-Based Learning?)

การเรียนรู้ทักษะพื้นฐานด้านวิทยาการคอมพิวเตอร์และความมั่นคงปลอดภัยสารสนเทศ ได้แก่ **การเข้ารหัสข้อมูล (Cryptography)**, **การใช้คำสั่งระบบปฏิบัติการลินุกซ์ (Linux Command Line)** และ **การสืบค้นฐานข้อมูล (SQL)** มักเป็นอุปสรรคสำหรับผู้เรียนเริ่มต้นเมื่อสอนด้วยวิธีบรรยายหรือแบบฝึกหัดเชิงไวยากรณ์แบบดั้งเดิม เนื่องจากผู้เรียนต้องรับภาระทางปัญญา (Cognitive Load) สูงจากการจดจำคำสั่งและรูปแบบไวยากรณ์ที่เป็นนามธรรม รวมถึงมีความกังวลต่อความผิดพลาดเมื่อต้องทดลองใช้งานบนระบบจริงหรือฐานข้อมูลจริง

ทฤษฎีแรงจูงใจในตนเองของ Ryan และ Deci (2000) ชี้ให้เห็นว่า **แรงจูงใจภายใน (Intrinsic Motivation)** เกิดขึ้นเมื่อผู้เรียนทำกิจกรรมด้วยความสนใจ ความเพลิดเพลิน (Enjoyment) และความท้าทายที่เหมาะสม ซึ่งส่งผลต่อความต่อเนื่องและความลึกซึ้งของการเรียนรู้มากกว่าแรงจูงใจจากภายนอกเพียงอย่างเดียว สอดคล้องกับการศึกษาเชิงประจักษ์ของ Hamari และคณะ (2016) ที่พบว่าความท้าทายและการเข้าสู่ **สภาวะลื่นไหล (Flow State)** รวมถึงการมีส่วนร่วมในเกมเพื่อการเรียนรู้ (Game-Based Learning) มีความสัมพันธ์เชิงบวกโดยตรงกับการรับรู้ผลการเรียนรู้ของผู้เรียน นอกจากนี้ งานทบทวนวรรณกรรมอย่างเป็นระบบของ Ng และ Hasan (2024) ยังระบุว่าเกมจริงจัง (Serious Games) ที่ออกแบบให้ **กลไกการเล่นผสานกับทักษะเชิงเทคนิคโดยตรง** (แทนการนำคะแนนหรือป้ายรางวัลมาแปะเสริมภายนอก) สามารถพัฒนาความเข้าใจเชิงปฏิบัติได้ดีกว่า

ด้วยเหตุนี้ โครงการ **Byteforge** จึงถูกออกแบบให้เป็นเกมผจญภัยไขปริศนา (Puzzle & Exploration Serious Game) ที่ผสานการเดินสำรวจโถง 2 มิติเข้ากับภารกิจปฏิบัติการจริงในสภาพแวดล้อมจำลองที่ปลอดภัย (**Safe Sandbox**) ได้แก่ การถอดรหัส Caesar Cipher, Virtual Terminal (`just-bash`) และฐานข้อมูล SQLite แบบจำลองในหน่วยความจำ เพื่อให้ผู้เรียนได้ลงมือลองผิดลองถูกอย่างสนุกสนาน รับผลป้อนกลับทันที (Immediate Feedback) และเกิดความอยากเรียนรู้ด้วยตนเอง

### 1.2 การประยุกต์ใช้งานวิจัยที่เกี่ยวข้องกับโครงสร้างของ Byteforge

1. **ด้านการเรียนรู้ SQL ผ่านบริบทเนื้อเรื่อง:**
   ได้แรงบันดาลใจจากเกม **SQL Island** (Schildgen, 2014) ซึ่งใช้เกมผจญภัยแบบโต้ตอบเพื่อเปลี่ยนคำสั่ง `SELECT`, `JOIN` และการกรองข้อมูลให้เป็นเครื่องมือคลี่คลายสถานการณ์ ใน Byteforge ผู้เล่นต้องเดินเก็บหลักฐานภาคสนามก่อนนำเงื่อนไขมาเขียนคำสั่ง SQL ค้นหาคำตอบในด่าน 3–7
2. **ด้านการฝึกใช้ Linux Command Line แบบเป็นลำดับขั้น:**
   นำแนวคิดแบบ Wargame ของ **OverTheWire (Bandit)** มาประยุกต์ให้ผู้เล่นใช้คำสั่ง `ls`, `cat`, `find`, `grep` และ pipe ภายใน Virtual Terminal ของ `just-bash` เพื่อค้นหาไฟล์เป้าหมายและปลดล็อกด่าน
3. **ด้านการออกแบบ Serious Game เชิงปฏิบัติการและความต่อเนื่องของผู้เรียน:**
   อ้างอิงแนวทางของ **CyberCIEGE** (Irvine et al., 2005) ในการจำลองภารกิจที่มีเป้าหมายและผลลัพธ์ชัดเจน พร้อมเสริมระบบ **Session Snapshot** และ **ประวัติการเคลียร์แคมเปญ** เพื่อรักษาสภาวะลื่นไหล (Flow State) เมื่อผู้เล่นต้องหยุดพักกลางคันและกลับมาเล่นต่อ

---

## ส่วนที่ 2: ตารางเปรียบเทียบระบบต้นแบบและงานวิจัยที่เกี่ยวข้อง (Comparison Matrix)

| เกม / งานวิจัย | รูปแบบเกมเพลย์ | ทักษะหลักที่สอน | สภาพแวดล้อมจำลอง | การบันทึกความคืบหน้า / จุดเด่นของ Byteforge |
| :--- | :--- | :--- | :--- | :--- |
| **SQL Island** (Schildgen, 2014) | Text Adventure | SQL Queries | Web SQL Sandbox | สอนเฉพาะ SQL; Byteforge ขยายให้ครอบคลุม Crypto + Linux + SQL ในเรื่องเดียวกัน |
| **OverTheWire: Bandit** | Terminal Wargame | Linux CLI / Bash | Remote SSH Server | ต้องเชื่อมต่อ SSH จริง; Byteforge รันแบบออฟไลน์ใน Virtual Terminal (`just-bash`) ปลอดภัยและไม่ต้องตั้งค่าเซิร์ฟเวอร์ |
| **CyberCIEGE** (Irvine et al., 2005) | Simulation / Resource Management | Information Assurance | Desktop Simulation | เน้นการตัดสินใจเชิงนโยบายความปลอดภัย; Byteforge เน้นลงมือพิมพ์คำสั่งจริงร่วมกับปริศนา 2D |
| **Byteforge** (โครงการนี้) | 2D Exploration + Puzzle Terminals | Cryptography, Linux CLI, SQL | JavaFX + `just-bash` + SQLite | มี 5 แคมเปญ (7 ด่าน/แคมเปญ), มีระบบ **SQLite Session Snapshot** จำทุกสถานะเมื่อออกเกม และเก็บ **`completed_runs`** หลังจบเกม |

---

## ส่วนที่ 3: การออกแบบระบบ Session Snapshot DB (`byteforge.db`) เพื่อสนับสนุนงานวิจัย

เพื่อให้สอดคล้องกับเป้าหมายด้าน **ความต่อเนื่องในการเรียนรู้ (Flow Continuity)** และ **การเก็บข้อมูลเชิงพฤติกรรมหลังเล่นจบ (Post-Completion Analytics)** ระบบบันทึกผลถูกแยกออกจากระบบโจทย์ SQL ในด่าน โดยจัดเก็บลงฐานข้อมูล SQLite ถาวรที่ `~/.cipherquest/byteforge.db` ประกอบด้วย 2 ตารางหลัก:

1. **ตาราง `active_session` (Single-Row Snapshot — `id = 1`):**
   - **วัตถุประสงค์:** แก้ปัญหาการขาดตอนเมื่อผู้เล่นปิดเกมกลางคัน โดยบันทึกสถานะทั้งหมด ณ ขณะนั้นโดยอัตโนมัติ (เมื่อเริ่มเกม, เก็บหลักฐาน, ทำกิจกรรมห้อง, ตอบคำถาม, เปิดคำใบ้, เปลี่ยนหน้าจอ, และปิดโปรแกรม)
   - **ข้อมูลที่จัดเก็บ:** `campaign_id`, `score`, `hints_used`, `current_checkpoint`, `completed_checkpoints`, `unlocked_checkpoints`, `discovered_clues`, `level_attempts`, `level_hint_level`, `level_hint_used`, พิกัด 2D (`walk_x`, `walk_y`, `walk_facing`, `walk_distance`), และ `collected_notes`
   - **พฤติกรรม UI:** เมื่อเปิดเกมใหม่ หน้า Main Menu จะแสดงสถานะล่าสุด (เช่น `แคมเปญ signal · ด่าน 2/7 · 200 คะแนน`) พร้อมปุ่ม **`เล่นต่อ →`** และ **`เริ่มใหม่`** (มีหน้าต่างยืนยันก่อนล้างเซฟเดิม)

2. **ตาราง `completed_runs` (Post-Completion History):**
   - **วัตถุประสงค์:** เมื่อผู้เล่นผ่านด่านที่ 7 สำเร็จ ระบบจะบันทึกสรุปผลรอบนั้นลง `completed_runs` ทันทีแบบ idempotent และ **ล้าง `active_session` ทิ้ง** เพื่อไม่ให้ค้างเซฟเก่าและพร้อมเริ่มรอบใหม่ได้สะอาด
   - **ข้อมูลที่จัดเก็บ:** `campaign_id`, `username`, `score`, `hints_used`, `evidence_count`, `completed_at`
   - **ประโยชน์ต่อเกมและงานวิจัย:**
     - เกมสามารถนับจำนวนแคมเปญที่ผู้เล่นเคลียร์แล้ว (แสดงผล `เคลียร์แล้ว X / 5 แคมเปญ` บนหน้าหลัก) และสุ่มแคมเปญที่ยังไม่เคยเคลียร์ให้เล่นในรอบถัดไป (`CampaignSet.randomExcluding`)
     - ในแง่งานวิจัย สามารถดึงข้อมูลจาก `completed_runs` ไปใช้วิเคราะห์คะแนนเฉลี่ย อัตราการใช้คำใบ้ จำนวนหลักฐานที่เก็บได้ และเปรียบเทียบพัฒนาการของผู้เรียนระหว่างรอบที่ 1 กับรอบถัดไป

---

## ส่วนที่ 4: โครงสรุปแบบ Bullet / Slide Outline (สำหรับเตรียมพรีเซนต์และวางโครงรูปเล่ม)

- **Problem (ปัญหาที่พบ):** การเรียน Cryptography, Linux CLI และ SQL แบบเดิมมี Cognitive Load สูง น่าเบื่อ และเสี่ยงต่อความผิดพลาดเมื่อทดลองบนระบบจริง
- **Core Idea (แนวคิดหลัก):** ใช้ **Enjoyment & Flow State** (Ryan & Deci, 2000; Hamari et al., 2016) เปลี่ยนแบบฝึกหัดเป็นเกมผจญภัย 2D + ภารกิจ Terminal/SQL ใน Safe Sandbox
- **Pedagogical Design (การออกแบบการเรียนรู้):**
  - ผสานกลไกเกมเข้ากับทักษะจริง (Ng & Hasan, 2024) — เดินเก็บหลักฐาน 2D -> ถอดรหัส / ค้นไฟล์บน Linux / Query SQL
  - มี Immediate Feedback + Progressive Hints ช่วยลดความท้อและคงระดับความท้าทาย
- **Technical Contribution (ระบบฐานข้อมูล Session Snapshot):**
  - `active_session` (1 แถว): ออกเกมกลางคันแล้วกลับมาต่อจุดเดิมได้ครบทุกสถานะ (พิกัด, เอกสาร, ด่าน, คะแนน, คำใบ้)
  - `completed_runs`: เคลียร์เกมแล้วล้าง session ปัจจุบันทิ้ง พร้อมเก็บสถิติรอบที่จบเพื่อสุ่มแคมเปญใหม่และใช้วิเคราะห์ผลในงานวิจัย

---

## ส่วนที่ 5: บรรณานุกรมและลิงก์อ้างอิงทั้งหมด (APA 7th Edition — Verified Links)

1. Hamari, J., Shernoff, D. J., Rowe, E., Coller, B., Asbell-Clarke, J., & Edwards, T. (2016). Challenging games help students learn: An empirical study on engagement, flow and immersion in game-based learning. *Computers in Human Behavior*, 54, 170–179.
   - **DOI:** https://doi.org/10.1016/j.chb.2015.07.045

2. Irvine, C. E., Thompson, M. F., & Allen, K. (2005). CyberCIEGE: Gaming for information assurance. *IEEE Security & Privacy*, 3(3), 61–64.
   - **DOI:** https://doi.org/10.1109/MSP.2005.64

3. Ng, C. Y., & Hasan, M. K. B. (2024). Cybersecurity serious games development: A systematic review. *Computers & Security*.
   - **DOI:** https://doi.org/10.1016/j.cose.2024.104307

4. OverTheWire Community. (n.d.). *Bandit Wargame*. OverTheWire.
   - **URL:** https://overthewire.org/wargames/bandit/

5. Ryan, R. M., & Deci, E. L. (2000). Intrinsic and extrinsic motivations: Classic definitions and new directions. *Contemporary Educational Psychology*, 25(1), 54–67.
   - **DOI:** https://doi.org/10.1006/ceps.1999.1020

6. Schildgen, J. (2014). SQL Island: An adventure game to learn the database language SQL. In *Proceedings of the 8th European Conference on Games Based Learning (ECGBL 2014)*.
   - **Full-Text (ResearchGate):** https://www.researchgate.net/publication/281650391_SQL_Island_An_Adventure_Game_to_Learn_the_Database_Language_SQL
   - **Game Website:** https://sql-island.de/
   - **Source Code (GitHub):** https://github.com/jschildgen/sql-island
