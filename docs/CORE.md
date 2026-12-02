# SecureVote — CORE (thiết kế V2.1)

Nguồn chính: `SecureVote_He_thong_va_kien_truc_v2.1.docx` và `SecureVote_ROADMAP.md` (02/12/2026). Tài liệu này tóm tắt thiết kế để người và công cụ AI dễ đọc; không thay thế các đặc tả gốc.

## 1. Bài toán và phạm vi

SecureVote là hệ thống bỏ phiếu điện tử nội bộ trên Android dùng Java Card Simulator. Mục tiêu: xác minh cử tri đủ điều kiện, cấp tối đa một quyền bỏ phiếu mỗi cuộc bầu chọn, hạn chế liên kết danh tính với lá phiếu, bảo mật lựa chọn trước kiểm phiếu và hỗ trợ kiểm toán. Cử tri chọn một ứng viên. Không phục vụ bầu cử chính thức, bỏ phiếu ngoại tuyến, AI khuôn mặt, blockchain, chống cưỡng ép hoàn chỉnh hoặc kiểm chứng end-to-end đầy đủ.

## 2. Phân hệ và công nghệ

| Phân hệ | Công nghệ và nhiệm vụ |
|---|---|
| Java Card | Java Card SDK/API, Java/JDK, jCardSim đề xuất hoặc Simulator tương thích; Applet xử lý APDU, OwnerPIN, sinh và giữ khóa ECDSA trong môi trường mô phỏng |
| Card Bridge | Java HTTP(S), chuyển APDU vào Simulator; giữ phiên/instance, không tự ký hoặc giả kết quả |
| Android | Kotlin, Compose, MVVM, CardTransport/SimulatorTransport, Retrofit/OkHttp, BiometricPrompt và Keystore, Blind Signature phía client, mã hóa lá phiếu |
| Backend | FastAPI, SQLAlchemy, Alembic, PostgreSQL; Identity/Auth, Issuer, Election, Ballot, Audit; RBAC; tách API/schema/quyền dữ liệu |
| Admin | Web đơn giản hoặc React; cử tri, thẻ ảo, election, ứng viên, mở/đóng, thống kê |
| Tally | Python CLI ngoại tuyến; giữ khóa giải mã, kiểm tra và kiểm phiếu, ký kết quả |
| Test/deploy | Docker Compose, HTTPS, Pytest, APDU scripts, Android tests, OWASP MASVS/MASTG |

## 3. Luồng sản phẩm cuối

1. Registrar đăng ký cử tri, khởi tạo Applet/thẻ ảo, PIN, cặp khóa ECDSA và thiết bị; Backend lưu public key đã xác minh.
2. Admin chuẩn bị election, eligibility và manifest ký số; khóa cấu hình sau khi mở. Issuer có khóa ký mù riêng, Tally có khóa giải mã offline.
3. Backend sinh challenge; Android dùng Bridge SELECT/VERIFY_PIN/SIGN; Applet ký ECDSA P-256/SHA-256; thiết bị ký bằng Keystore yêu cầu sinh trắc học; Backend verify, consume challenge và cấp phiên xin quyền.
4. Android tạo serial ngẫu nhiên, Blind Signature RSABSSA theo RFC 9474; Issuer chỉ cấp một quyền/voter/election. Token thường ở GĐ2 chỉ là baseline, không bảo đảm unlinkability.
5. Android mã hóa ballot bằng AES-256-GCM + RSA-OAEP SHA-256 (MGF1 SHA-256), nonce GCM 12 byte, tag 16 byte; AAD ràng buộc version/election/serial hash. Ballot Service không nhận voter ID/card ID/JWT định danh; verify credential, lưu phiếu và serial đã dùng trong transaction.
6. Trả receipt không chứa lựa chọn; sau close, Tally offline giải mã, kiểm tra tính hợp lệ và đếm, ký báo cáo; audit hash chain/checkpoint hỗ trợ phát hiện sửa đổi.

## 4. Kiến trúc và giới hạn

Android ↔ Card Bridge ↔ Applet trong Simulator; Android ↔ FastAPI ↔ PostgreSQL. Không dùng NFC, IsoDep, thẻ thật hay đầu đọc. Simulator thực thi logic Java Card nhưng host có thể truy cập bộ nhớ/khóa; không chứng minh bảo vệ phần cứng. Blind Signature không chống mọi tương quan IP/thời gian/log. Tally kiểm GCM tag và candidate sau đóng, không phải Ballot Service online. Receipt không chứng minh kiểm chứng bầu cử đầy đủ.

## 5. Ba giai đoạn

- GĐ1 (03–05/12): Foundation. SELECT/version/ID demo/ECHO; Bridge, Android, Backend, DB. Kết quả TRANSPORT_OK chỉ chứng minh giao tiếp. Xem APDU/API spec.
- GĐ2: Secure Voting MVP. OwnerPIN/ECDSA, challenge–response, anti-replay, election, credential thường, hybrid encryption, chống trùng, tally offline, TLS/RBAC.
- GĐ3: Complete & Evaluation. Blind Signature, sinh trắc học/Keystore, manifest, audit, quản trị, UI, kiểm thử và báo cáo.

## 6. Quy ước phát triển

Hoàng giữ hợp đồng giao tiếp và kiểm thử tích hợp; Hoàn phụ trách Applet/Simulator/Bridge; Hoàng Anh phụ trách Android; Tuyến phụ trách Backend/DB. Chốt SDK/JDK/Simulator thực tế trong GĐ1. DEV và release phải tách; không triển khai bảo mật nâng cao khi chưa có transport ổn định. Hợp đồng cụ thể và phân công lấy từ roadmap V2.1.
