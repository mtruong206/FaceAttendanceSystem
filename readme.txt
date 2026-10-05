ỨNG DỤNG ĐIỂM DANH BẰNG KHUÔN MẶT(Face Recognition Attendance App)

- Môn học: Lập trình thiết bị di động  
- Bài tập: Báo cáo Tuần 1 - Lên ý tưởng, Phân tích & Thiết kế Giao diện (UI/UX)


1. Thông tin Nhóm
 - Tên nhóm: NHÓM F
- Thành viên:
  1. Nguyễn Minh Trường - 077206010307 
  2. Trần Minh Trường - 034206016374
  3. Nguyễn Ngọc Hồng Vy - 079306006012


2. Giới thiệu đề tài và mục tiêu
 - Đề tài: Xây dựng ứng dụng điểm danh sinh viên tự động bằng công nghệ nhận diện khuôn mặt trên thiết bị di động.
- Mục tiêu:
   Giúp sinh viên điểm danh nhanh chóng, chính xác thông qua camera điện thoại.
   Hỗ trợ chống gian lận (sử dụng ảnh/video giả mạo) nhờ công nghệ Liveness Detection.
   Tự động lưu trữ thông tin thời gian, buổi học và xuất báo cáo cho giảng viên.

3. Kiến trúc Công nghệ Sử dụng
 - Mobile App: Flutter 
- Backend API: FastAPI (Python)
- Database: PostgreSQL
- Xử lý AI / Khuôn mặt:OpenCV, InsightFace
- Chống gian lận: Anti-Spoofing

4. Thiết kế Giao diện UI/UX (Figma)
- Link bản thiết kế tương tác trên Figma:https://www.figma.com/design/FcpkVL9U9KgKxmyzsrps1B/Figma-agent-Playground--Community-?node-id=7-2&m=dev&t=IE1BHcgYNOFZohsa-1
 Hình ảnh xem trước các màn hình chính:

| 1. Đăng nhập | 2. Trang chủ Sinh viên | 3. Đăng ký khuôn mặt |
| :---: | :---: | :---: |
| ![Login](design/screenshots/01-login.png) | ![Home](design/screenshots/02-home.png) | ![Register](design/screenshots/03-face-register.png) |

| 4. Camera quét mặt | 5. Điểm danh thành công | 6. Cảnh báo mặt lạ (Unknown) |
| :---: | :---: | :---: |
| ![Scan](design/screenshots/04-scan.png) | ![Success](design/screenshots/05-scan-success.png) | ![Unknown](design/screenshots/06-unknown.png) |

| 7. Cảnh báo giả mạo | 8. Lịch sử điểm danh | 9. Trang Giảng viên |
| :---: | :---: | :---: |
| ![Anti-spoof](design/screenshots/07-anti-spoof.png) | ![History](design/screenshots/08-history.png) | ![Lecturer](design/screenshots/09-lecturer.png) |