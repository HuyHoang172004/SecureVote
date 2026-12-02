# SECUREVOTE — ROADMAP & PHÂN CÔNG TRIỂN KHAI

**Phiên bản 2.1 | Ngày lập: 02/12/2026**  
**Nhóm:** 4 thành viên — Hoàng, Hoàn, Hoàng Anh, Tuyến.  
**Tài liệu nền:** `SecureVote_He_thong_va_kien_truc_v2.1.docx`  
**Mốc gần nhất:** báo cáo tiến độ sau 3 ngày (dự kiến 05/12/2026; xác nhận giờ nộp với giảng viên).

## 1. Mục tiêu và nguyên tắc

SecureVote là nguyên mẫu bỏ phiếu điện tử nội bộ trên Android sử dụng Java Card để xác thực, cấp quyền bỏ phiếu dùng một lần, bảo vệ riêng tư bằng Blind Signature, mã hóa lá phiếu và kiểm phiếu ngoại tuyến. Đích cuối là nguyên mẫu có Java Card Applet thực thi trên Simulator, có kiểm thử bảo mật và minh chứng cho cả hai học phần. Không sử dụng thẻ vật lý, đầu đọc hoặc NFC. Đề xuất jCardSim trên máy tính và Card Bridge Java để Android trao đổi APDU; chốt SDK/JDK và phiên bản Simulator ngày đầu.

**Giai đoạn 1 không phải MVP bảo mật.** Trong 3 ngày đầu, ưu tiên làm một lát cắt nhỏ nhưng chạy xuyên suốt từ Java Card qua Android tới Backend và ngược lại. Không triển khai đồng thời tất cả thuật toán, màn hình hay quản trị. Mọi tính năng giả lập phải được đánh dấu DEV/DEMO, không dùng thông tin cá nhân hoặc PIN thật và không được đưa vào bản phát hành.

### 1.1. Phân vai chính

| Thành viên | Vai trò xuyên suốt | Đầu ra chính |
|---|---|---|
| Hoàng | Kiến trúc, điều phối, hợp đồng APDU/API, tích hợp, QA/security, tally/audit | Tài liệu, repository chung, bộ test, tích hợp, công cụ kiểm phiếu và báo cáo |
| Hoàn | Java Card | Applet, Simulator, Card Bridge, cá thể hóa thẻ ảo, APDU, OwnerPIN, ECDSA, test Applet |
| Hoàng Anh | Android | Kotlin/Compose, SimulatorTransport, APDU client, API client, biometric/Keystore, mật mã phía client, UI |
| Tuyến | Backend và dữ liệu | FastAPI, PostgreSQL, API, auth, issuer, ballot, quản trị, transaction và triển khai |

Phân vai trên là đề xuất theo module, chưa dựa trên kỹ năng hoặc thiết bị riêng của từng người. Có thể hoán đổi người phụ trách trước khi bắt đầu; mỗi module luôn có một chủ sở hữu chính. Người phụ trách không có nghĩa phải làm một mình: các công việc mật mã liên ngôn ngữ và tích hợp cần review chéo.

### 1.2. Cấu trúc repository và quy tắc làm việc

```text
SecureVote/
├── README.md
├── docs/
│   ├── SecureVote_He_thong_va_kien_truc_v2.1.docx
│   ├── SecureVote_ROADMAP.md
│   ├── APDU_SPEC.md
│   ├── API_SPEC.md
│   ├── SECURITY.md
│   └── TEST_PLAN.md
├── card-applet/      # Hoàn — Applet + simulator + card-bridge
├── android-app/      # Hoàng Anh
├── backend/          # Tuyến
├── tally-tool/       # Hoàng
├── deployment/       # Tuyến + Hoàng
└── tests/            # Integration test, fixtures, demo evidence
```

- Một repository chung; `main` giữ bản chạy được. Mỗi người dùng branch `feat/card-*`, `feat/android-*`, `feat/backend-*`, `feat/integration-*`; merge qua PR sau review.
- Hoàng giữ `APDU_SPEC.md`, `API_SPEC.md` (bao gồm Card Bridge); Hoàn/Hoàng Anh/Tuyến đồng duyệt thay đổi giao diện liên module. Không tự sửa INS, schema, encoding rồi mới thông báo.
- Commit nhỏ, có hướng dẫn build/run; không commit mật khẩu, khóa riêng, PIN, token, file `.env` thật. Dùng `.env.example` và dữ liệu giả.
- Mỗi tối: báo ngắn **Đã xong / Đang làm / Blocker / Minh chứng / Việc ngày mai**. Nếu vướng Simulator hoặc tích hợp quá nửa buổi, báo ngay để chuyển sang adapter/mock phù hợp.

## 2. Roadmap tổng thể — 3 giai đoạn

| Giai đoạn | Mục tiêu | Điều kiện chuyển tiếp |
|---|---|---|
| GĐ1 — Foundation (3 ngày) | Applet cơ bản trên Simulator, Card Bridge, Android, API/DB; trao đổi dữ liệu hai chiều | Demo đầu cuối qua Applet thật chạy mô phỏng, test lỗi kết nối |
| GĐ2 — Secure Voting MVP | OwnerPIN, ECDSA, anti-replay, election, credential thường, mã hóa, chống trùng, kiểm phiếu offline | Xác thực mật mã và một cuộc bầu chọn chạy hết vòng đời |
| GĐ3 — Complete & Evaluation | Blind Signature, MFA, quản trị, signed manifest, audit, kiểm thử, thực nghiệm, báo cáo | Sản phẩm hoàn thiện, minh chứng kiểm thử và demo cuối |

GĐ2–GĐ3 chưa ấn định ngày kết thúc khi chưa có deadline cuối. Phát triển song song theo module; thử tương thích ECDSA và thư viện Blind Signature sớm để tránh dồn rủi ro tới cuối dự án. GĐ3 gồm hai mốc nội bộ: hoàn thiện tính năng, rồi nghiệm thu/release; không tách thành giai đoạn riêng.

---

## 3. GIAI ĐOẠN 1 — FOUNDATION (03–05/12/2026)

### 3.1. Mục tiêu demo sau 3 ngày

**Luồng bắt buộc:** Android mở phiên thẻ ảo qua Card Bridge → SELECT Applet → đọc version/ID demo → gọi Backend lấy dữ liệu thử thách → gửi APDU tới Simulator → Applet trả dữ liệu echo → Android chuyển phản hồi lên Backend → Backend kiểm tra khớp, lưu kết quả → Android hiển thị `TRANSPORT_OK`.

```mermaid
sequenceDiagram
    participant A as Android
    participant R as Card Bridge
    participant C as Java Card Simulator
    participant B as FastAPI
    participant D as Database
    A->>R: SELECT + GET_VERSION + GET_DEMO_CARD_ID (từng APDU)
    R->>C: transmitCommand
    C-->>R: Response APDU
    R-->>A: Version + Demo ID + SW 9000
    A->>B: POST /api/v1/dev/transport/start
    B->>D: Lưu session + challenge
    B-->>A: session_id + challenge_hex
    A->>R: ECHO_DEMO(challenge)
    R->>C: transmitCommand
    C-->>R: Echo + SW 9000
    R-->>A: Echo + SW 9000
    A->>B: POST /api/v1/dev/transport/complete
    B->>D: Kiểm tra, ghi nhận trạng thái
    B-->>A: TRANSPORT_OK
```

Echo chỉ chứng minh đường truyền byte hoạt động, **không phải chữ ký số, xác thực cử tri hay bằng chứng sở hữu khóa**. ID demo là mã giả lập trên applet, không dùng ID demo làm bằng chứng xác thực. Chưa cần OwnerPIN, ECDSA, Blind Signature, biometric, mã hóa ballot, admin đầy đủ. Nếu đủ thời gian, bổ sung GET danh sách election mẫu và hiển thị lựa chọn mẫu (không phải lá phiếu thật).

### 3.2. Hợp đồng tích hợp tối thiểu GĐ1 (chốt trước khi code)

#### A. APDU DEV/DEMO

- AID Applet demo đề xuất: `F0 53 56 01 00 02` (6 byte, khác AID phát hành `F0 53 56 01 00 01`; xác nhận tránh trùng trong Simulator).
- CLA nghiệp vụ: `80`; P1/P2: `00 00`; dùng short APDU. Các INS `70`, `71` chỉ tồn tại trong bản DEV, không có trong applet phát hành. `GET_VERSION` giữ INS `10` cho cả hai bản.
- Response = `Data || SW1 || SW2`; Android tách hai byte cuối, chỉ xử lý Data nếu SW = `9000`.

| Lệnh | Command APDU (hex) | Response Data | Điều kiện |
|---|---|---|---|
| SELECT | `00 A4 04 00 06 F0 53 56 01 00 02 00` | Có thể rỗng hoặc FCI; SW `9000` | AID cài thực tế phải đúng |
| GET_VERSION | `80 10 00 00 00` | `01 00 00` (major, minor, build) | SELECT thành công |
| GET_DEMO_CARD_ID | `80 70 00 00 00` | 8 byte ID demo; ví dụ `0102030405060708` | Không dùng làm xác thực |
| ECHO_DEMO | `80 71 00 00 20 <32-byte challenge> 20` | Chính xác 32 byte đầu vào | Sai độ dài trả lỗi |

`0x20` ở Lc/Le ECHO là 32 theo hệ thập lục phân. Applet không cần ghi challenge vào bộ nhớ bền vững. Nếu SDK/Simulator yêu cầu điều chỉnh case APDU hoặc SELECT Le, cập nhật hợp đồng và test cả ba module.

**SW tối thiểu:** `9000` thành công; `6700` sai độ dài; `6A86` sai P1/P2; `6D00` INS không hỗ trợ; `6E00` CLA không hỗ trợ. AID sai do JCRE mô phỏng trả lỗi, Android hiển thị lỗi thay vì tiếp tục. Chú ý nhận đủ dữ liệu APDU theo API của Java Card, không mặc định một lần receive luôn đủ.

**Test vector cố định trước khi nối Backend:**

```text
challenge_hex = 000102030405060708090A0B0C0D0E0F101112131415161718191A1B1C1D1E1F
ECHO command  = 8071000020000102030405060708090A0B0C0D0E0F101112131415161718191A1B1C1D1E1F20
ECHO response = 000102030405060708090A0B0C0D0E0F101112131415161718191A1B1C1D1E1F9000
```

#### B. Card Bridge — kết nối Android với Java Card Simulator

Java Card Applet vẫn viết bằng Java Card API và thực thi trong Simulator (đề xuất jCardSim). Hoàn triển khai một tiến trình Java chạy cùng Simulator, giữ các instance thẻ ảo và chuyển APDU tới `transmitCommand`; Bridge không tự tạo dữ liệu echo hoặc chữ ký. Android dùng `CardTransport` → `SimulatorTransport`, không dùng `IsoDep` hay Reader Mode. Backend nghiệp vụ vẫn là FastAPI riêng.

| Method | Endpoint Bridge (đề xuất port 8081) | Xử lý |
|---|---|---|
| GET | `/health` | Kiểm tra Bridge đang chạy, Simulator sẵn sàng |
| POST | `/card-sessions` | Chọn `card_ref` demo, mở phiên mô phỏng; trả `card_session_id` |
| POST | `/card-sessions/{id}/apdu` | Nhận `command_hex`, chuyển byte lệnh tới Simulator và trả nguyên `response_hex` gồm SW |
| DELETE | `/card-sessions/{id}` | Kết thúc/reset phiên xác thực; không tự cấp lại PIN hoặc sinh lại khóa |

Ví dụ mở phiên: `{"card_ref":"demo-card-01"}` → `{"card_session_id":"<uuid>"}`. Gửi APDU GET_VERSION:

```json
{"command_hex":"8010000000"}
```

```json
{"response_hex":"0100009000"}
```

- GĐ1 chỉ cần một thẻ ảo, một phiên hoạt động tại một thời điểm. Giữ nguyên instance Applet giữa các APDU; không install lại mỗi request. SELECT được chuyển vào Simulator (hoặc API SELECT tương đương của Simulator, ghi rõ cách xử lý).
- Bridge validate hex/độ dài APDU; mã HTTP thể hiện lỗi transport (404 phiên không tồn tại, 409 phiên bận, 422 dữ liệu sai), SW thể hiện kết quả Applet. Android xử lý riêng hai loại lỗi.
- Base URL Bridge và Backend cấu hình độc lập. Android Emulator có thể dùng `10.0.2.2` để gọi máy host (Bridge `:8081`, Backend `:8000`); điện thoại thật dùng IP LAN của host. GĐ1 HTTP chỉ dùng debug/lab với dữ liệu giả, không công khai cổng; GĐ2+ bảo vệ Bridge bằng TLS, xác thực/phân quyền, phiên cô lập và không log APDU nhạy cảm. Máy chạy Simulator thuộc vùng tin cậy của demo; không tuyên bố khả năng bảo vệ khóa như thẻ vật lý.
- Tham khảo API Simulator: https://jcardsim.org/docs/quick-start-guide-simulator-api . Phiên bản và khả năng thuật toán cần test trước khi chốt.

#### C. REST API Backend DEV/DEMO

Base URL: IP LAN của máy chạy Backend + port (ví dụ `http://192.168.x.x:8000`); không hard-code IP thật vào repository. HTTP chỉ cho debug build trong mạng lab tin cậy, không đưa endpoint DEV ra Internet. Bản phát hành bắt buộc HTTPS/TLS và không cho cleartext.

Tất cả trường hex viết liền, viết hoa, không khoảng trắng; validate độ dài và ký tự. `session_id` là UUID do Backend sinh. Các giá trị dưới đây chỉ minh họa.

| Method | Endpoint | Mục đích |
|---|---|---|
| GET | `/health` | Kiểm tra API sống |
| POST | `/api/v1/dev/transport/start` | Nhận ID/version, tạo session và challenge 32 byte |
| POST | `/api/v1/dev/transport/complete` | So sánh echo, lưu kết quả; không cấp auth session |
| GET (tùy chọn) | `/api/v1/dev/elections` | Danh sách election/candidate mẫu, không có dữ liệu cá nhân |

`POST /api/v1/dev/transport/start`:

```json
{"card_id_hex":"0102030405060708","applet_version":"1.0.0"}
```

Response HTTP 201:

```json
{"session_id":"550e8400-e29b-41d4-a716-446655440000","challenge_hex":"000102030405060708090A0B0C0D0E0F101112131415161718191A1B1C1D1E1F","status":"PENDING"}
```

Backend thực tế sinh ngẫu nhiên 32 byte cho mỗi session; vector cố định chỉ dùng test. `POST /api/v1/dev/transport/complete`:

```json
{"session_id":"550e8400-e29b-41d4-a716-446655440000","echo_hex":"000102030405060708090A0B0C0D0E0F101112131415161718191A1B1C1D1E1F","sw":"9000"}
```

Response HTTP 200:

```json
{"session_id":"550e8400-e29b-41d4-a716-446655440000","status":"TRANSPORT_OK"}
```

Lỗi: `404` session không tồn tại, `409` đã hoàn thành, `422` sai schema/hex/echo hoặc SW khác `9000`. Các mã lỗi trên là hợp đồng GĐ1. Backend lưu session, ID demo, version, challenge, echo, trạng thái và timestamp vào bảng `dev_transport_sessions`; PostgreSQL ưu tiên, SQLite tạm được nếu setup DB vướng và phải ghi rõ trong báo cáo. Không dùng bảng DEV để quản lý danh tính hoặc lá phiếu thật.

### 3.3. Phân công chi tiết 3 ngày

| Thành viên | Ngày 1 — 03/12 | Ngày 2 — 04/12 | Ngày 3 — 05/12 |
|---|---|---|---|
| Hoàng | Tạo repo, phân quyền, chốt APDU/API/Bridge, fixtures và checklist; xác nhận JDK/SDK | Review PR; tích hợp từng cặp module, kiểm tra địa chỉ host/port, theo dõi blocker | Ghép end-to-end, test, chuẩn bị slide/ảnh/video, tổng hợp tiến độ |
| Hoàn | Cài SDK/JDK và Simulator; install/select Applet, GET_VERSION; tạo khung Card Bridge | ID demo, ECHO, SW, test vector; Bridge mở phiên/transmit/close, test curl | Hỗ trợ kết nối Android, sửa lỗi APDU/phiên; bàn giao Applet + Bridge, test và run guide |
| Hoàng Anh | Tạo Kotlin project, màn hình debug, CardTransport interface, mock và API client khung | SimulatorTransport, SELECT/version/ID/ECHO; parse SW, timeout; tích hợp Bridge | Ghép Android với Bridge + Backend, xử lý lỗi/mất kết nối, bàn giao APK debug và demo |
| Tuyến | Khởi tạo FastAPI, `/health`, DB, schema/DTO và `.env.example` | Hoàn thiện start/complete, validate, persist; OpenAPI/curl test | Hỗ trợ tích hợp app, kiểm tra DB và lỗi, bàn giao hướng dẫn chạy/API evidence |

### 3.4. Task checklist — GitHub Issues

| ID | Owner | Việc | Tiêu chí hoàn thành | Phụ thuộc |
|---|---|---|---|---|
| F1-01 | Hoàng | Repo + APDU/API/Bridge spec + fixtures | Hợp đồng được cả nhóm xác nhận | Không |
| F1-02 | Hoàng + Hoàn | Setup Simulator/JDK/SDK | Ghi phiên bản, install/select được; kiểm tra hỗ trợ ECDSA dự kiến | Không |
| F1-03 | Hoàn | Applet install/select/version | SELECT `9000`, version 3 byte | F1-01,02 |
| F1-04 | Hoàn | ID demo + ECHO | Vector khớp, sai INS/Lc bị từ chối | F1-03 |
| F1-05 | Hoàng Anh | Android skeleton + mock | Build APK; mock kết nối được | F1-01 |
| F1-06 | Hoàn + Hoàng Anh | Card Bridge + SimulatorTransport | Android đọc version/ID và echo qua Applet; xử lý SW/timeout | F1-04,05 |
| F1-07 | Tuyến | API/DB nền | `/health`, schema/migration, run guide | F1-01 |
| F1-08 | Tuyến | Start/complete | Test success/error, DB có bản ghi | F1-07 |
| F1-09 | Hoàng Anh + Tuyến | Android gọi API | App nhận challenge và gửi echo, nhận status | F1-05,08 |
| F1-10 | Cả nhóm; Hoàng điều phối | Tích hợp 3 thành phần | Applet trong Simulator → Android → Backend → TRANSPORT_OK và DB | F1-04,06,09 |
| F1-11 | Hoàng | Báo cáo tiến độ | Demo, kiến trúc, checklist, blocker và kế hoạch tiếp | F1-10 |

### 3.5. Cách chạy tích hợp và phương án dự phòng

1. Hoàn chạy Simulator và test Applet độc lập; khởi động Card Bridge, thử `/health` và APDU bằng curl. Hoàng Anh dùng mock cùng test vector từ ngày 1, không cần đợi Bridge.
2. Tuyến chạy `uvicorn` và DB; kiểm tra `/health` từ Android. Hoàng Anh cấu hình hai base URL (Bridge, Backend). Android Emulator dùng host alias `10.0.2.2` nếu phù hợp; nếu dùng điện thoại thật, kết nối mạng lab cùng host và mở cổng cần thiết giới hạn LAN.
3. Android mở phiên Bridge, SELECT, đọc version/ID, gọi Backend lấy challenge, gửi ECHO vào Simulator và chuyển phản hồi lên Backend. Kết thúc phiên trong `finally`; nếu mất kết nối/timeout thì báo lỗi, không giả thành công.
4. Nếu Bridge chưa xong, demo Applet độc lập và Android ↔ Backend qua mock; ghi rõ thiếu luồng end-to-end và tiếp tục sửa Bridge. Mock không được coi là đã tích hợp Simulator. Không cần mua thẻ hoặc đầu đọc để xử lý blocker.

### 3.6. Nghiệm thu báo cáo 3 ngày

- [ ] Repo có README, hướng dẫn chạy, APDU/API/Bridge spec được thống nhất.
- [ ] Applet SELECT/GET_VERSION/GET_DEMO_CARD_ID/ECHO chạy trong Simulator; test đúng/sai Lc và INS.
- [ ] Android parse APDU, hiển thị version/ID, xử lý lỗi phiên/timeout; có mock tách riêng.
- [ ] Bridge trả response Applet thực thi, không hard-code echo; SELECT sai AID hoặc phiên lỗi bị báo lỗi.
- [ ] Backend `/health`, start/complete hoạt động; kiểm tra echo không khớp, session không tồn tại, request lặp.
- [ ] Demo ít nhất 3 lần luồng đầu cuối liên tiếp qua Simulator; mỗi lần challenge khác nhau, DB ghi trạng thái đúng.
- [ ] Minh chứng DB và APDU trace khớp với màn hình Android; ghi rõ phần nào thực thi, phần nào mock.
- [ ] Chụp ảnh/video; lưu kết quả `tests/` và tag `v0.1-foundation` nếu đạt.

**Kịch bản báo cáo 3–5 phút:** giới thiệu mục tiêu và kiến trúc; demo Android gửi APDU qua Bridge tới Simulator, echo/Backend/DB; demo một lỗi; trình bày phần đã xong, blocker và GĐ2. Không gọi echo là xác thực bảo mật.

---

## 4. GIAI ĐOẠN 2 — SECURE VOTING MVP

**Mục tiêu:** thay ECHO bằng xác thực mật mã trong Applet, xây dựng một cuộc bầu chọn thử nghiệm chạy từ đăng ký tới kiểm phiếu. Credential thường là baseline chưa có unlinkability mật mã.

| Thành viên | Công việc chính | Bàn giao |
|---|---|---|
| Hoàng | Chuẩn hóa payload/encoding, test vector ECDSA liên ngôn ngữ, Python verify độc lập; threat model; phát triển `tally-tool` sinh khóa offline, decrypt/validate/count; integration test và fixture biết trước | Spec, công cụ kiểm phiếu, bộ test tích hợp, demo MVP |
| Hoàn | Kiểm tra P-256/SHA-256; Applet release AID riêng, OwnerPIN, retry, sinh khóa trong Simulator, GET_PUBLIC_KEY, SIGN_AUTH_CHALLENGE, CHANGE_PIN, reset phiên; provisioning nhiều thẻ ảo, bỏ DEV INS; Bridge quản lý phiên và truy cập | Applet chạy Simulator, Bridge, APDU spec, vector chữ ký và test |
| Hoàng Anh | SELECT → VERIFY_PIN → SIGN qua Bridge, không lưu PIN; đọc public key/fingerprint, auth flow; election list/detail, chọn ứng viên, credential cache, AES-GCM + RSA-OAEP, gửi phiếu/receipt; cấu hình HTTPS | Android voting MVP, crypto test vector, APK |
| Tuyến | Registrar/card registry, proof of possession, revoke; challenge 120 giây, verify ECDSA/consume atomic; election/candidate/eligibility, DRAFT–OPEN–CLOSED–TALLIED; issuer baseline, unique issuance/spent, transaction, ballot/export, RBAC/TLS | FastAPI/DB, OpenAPI, test auth/duplicate/close race, hướng dẫn chạy |

**Mốc nội bộ A — Card Authentication:** Hoàn và Tuyến chứng minh chữ ký do Applet trong Simulator tạo được Backend verify; Hoàng Anh tích hợp Android, Hoàng kiểm thử độc lập. Từ chối PIN sai/blocked, chưa PIN, chữ ký sai, challenge hết hạn/dùng lại, thẻ ảo revoked, sai election. Nếu Simulator không hỗ trợ thuật toán, xác minh phiên bản/cấu hình hoặc đổi Simulator/thuật toán có tài liệu và test; không chuyển phép ký sang Android hay Bridge để giả là Applet ký.

**Mốc nội bộ B — Voting MVP:** Android gửi phiếu mã hóa, mỗi voter tối đa một credential, mỗi serial tối đa một ballot; online Backend không có khóa giải mã. Tally offline kiểm đúng fixture. Kiểm thử đồng thời, phiếu lỗi và phân quyền. Cố định một cấu hình election để demo; chưa cần UI quản trị đẹp.

- [ ] Applet ký thực sự trong môi trường mô phỏng; ECHO_DEV không còn trong bản release.
- [ ] Backend xác thực và chống replay, cấp quyền một lần.
- [ ] Luồng đăng ký → xác thực → gửi phiếu → receipt → đóng → tally chạy end-to-end.
- [ ] Unique issuance/spent, transaction, TLS/RBAC, Bridge kiểm soát phiên; không lưu PIN/khóa riêng vào log.
- [ ] Có tag `v0.2-mvp`, test report và demo; không tuyên bố token thường ẩn danh hoàn chỉnh.

---

## 5. GIAI ĐOẠN 3 — COMPLETE & EVALUATION

**Mục tiêu:** hoàn thiện quyền riêng tư, MFA, quản trị, kiểm toán, kiểm thử và bảo vệ đồ án. Đây là giai đoạn cuối, không mở rộng sang AI/blockchain hay thẻ thật.

| Thành viên | Công việc hoàn thiện | Công việc nghiệm thu |
|---|---|---|
| Hoàng | Thử sớm thư viện RFC 9474, chuẩn hóa test vector; audit hash chain/checkpoint độc lập, ký/kiểm tally report, review manifest/export; điều phối tích hợp | Security regression, đối chiếu issuance/spent/ballot, benchmark baseline, tổng hợp báo cáo hai môn, slide/video/release |
| Hoàn | Hardening Applet và Bridge, PIN/session/provisioning/revoke, nhiều instance thẻ ảo, không export khóa qua APDU, run guide | Test PIN, malformed APDU, reset/deselect, thẻ sai khóa, đo APDU trong Simulator; nêu giới hạn host và không suy diễn phần cứng |
| Hoàng Anh | BiometricPrompt.CryptoObject + Keystore, ký challenge thiết bị; RSABSSA Prepare/Blind/Finalize, lưu state retry; tách HTTP client Ballot không gửi JWT/cookie định danh; signed manifest verify, receipt/idempotency, UI và kết quả | OWASP MASVS/MASTG theo phạm vi, review storage/network/log/manifest, benchmark crypto/Bridge, APK release |
| Tuyến | Verify device signature, RSABSSA BlindSign per-election, issuance atomic/idempotent, Ballot verify; tách schema/DB role/log; Admin UI, RBAC, freeze/sign manifest, export, thống kê, import báo cáo ký số, triển khai HTTPS | API auth, replay, concurrency, close race, tamper, deploy/backup; test report, run guide |

### 5.1. Mốc nội bộ A — hoàn thiện tính năng

- [ ] Vector RFC 9474 khớp Android/Backend; credential mù được xác minh; từ chối chữ ký sai, election sai; retry cùng yêu cầu không cấp thêm quyền.
- [ ] MFA kiểm chữ ký thiết bị đã đăng ký, không tin `biometricSuccess=true`; nếu chưa attestation, ghi rõ giả định tin cậy của khóa thiết bị.
- [ ] Ballot API/DB không chứa voter ID/card ID/JWT định danh; review metadata/IP/timestamp; không tuyên bố ẩn danh tuyệt đối.
- [ ] Admin tạo/mở/đóng election; manifest ký số và khóa cấu hình; receipt retry đúng payload, từ chối phiếu mới sau close.
- [ ] Tally ngoại tuyến có báo cáo ký số; audit log sửa đổi bị phát hiện khi đối chiếu checkpoint đáng tin cậy.

### 5.2. Mốc nội bộ B — kiểm thử, thực nghiệm và phát hành

| Nhóm kiểm thử | Tiêu chí |
|---|---|
| Applet/Bridge | PIN đúng/sai/blocked, chưa PIN mà ký, thẻ khác khóa, sai CLA/INS/Lc, reset phiên; private key không trả qua APDU; phiên không lẫn nhau |
| Auth | Chữ ký sai, replay, hết hạn, sai election, revoke, device signature sai; verify đồng thời chỉ một lần thành công |
| Credential/ballot | Cấp trùng, sai chữ ký/expiry/election, gửi trùng tuần tự/đồng thời, retry đúng payload, close race; không thêm phiếu |
| Tally/audit | Ciphertext/tag/wrapped key/AAD sai, candidate sai, export/log/report bị sửa; tally đúng fixture; GCM tag kiểm ở offline tally |
| Android/privacy | Không log PIN/plaintext, không gửi token định danh tới Ballot, TLS, exported components, dữ liệu local, quyền DB và log |

Đo 50–100 lần xác thực hợp lệ nếu thời gian cho phép, báo cáo cấu hình host, phiên bản Simulator, thiết bị Android, median/p95 và số mẫu. Đo APDU/Bridge, end-to-end, credential, crypto; so sánh baseline ID/token thường (chỉ lab) với ECDSA/MFA/Blind Signature; thử 10–100 request đồng thời theo khả năng môi trường. Không diễn giải độ trễ mô phỏng là hiệu năng NFC/thẻ vật lý.

**Trọng tâm báo cáo Smart Card:** lifecycle, JCRE/AID/APDU, OwnerPIN, bộ nhớ, ECDSA và kiểm thử Applet trong Simulator.  
**Trọng tâm báo cáo Mobile Security:** MFA, Keystore, anti-replay, blind credential, mã hóa, TLS/RBAC, MASVS và kiểm thử bảo mật.

**Gate cuối:** demo đầy đủ, có bộ test và số liệu thực nghiệm, tài liệu chạy lại được, tag `v1.0-complete`, báo cáo trung thực cơ chế đã hoàn thành và giới hạn còn lại.

## 6. Ưu tiên và giới hạn phạm vi

| Ưu tiên | Hạng mục |
|---|---|
| P0 — GĐ1 | Foundation: Simulator/Bridge/APDU/Android/API/DB end-to-end |
| P1 — GĐ2 | PIN, Applet ký ECDSA, anti-replay, election, quyền một lần, mã hóa phiếu, tally offline, TLS/RBAC |
| P2 — GĐ3 | Blind Signature, biometric-bound key, signed manifest, tách dữ liệu, receipt, audit/checkpoint, UI/test/report |
| P3 — nếu còn nguồn lực | Secure Messaging theo chuẩn tương thích Simulator, key attestation, tách deployment, threshold decryption |

Không dùng thẻ vật lý/đầu đọc/NFC, không tự xây AI khuôn mặt hoặc blockchain. Simulator chạy logic Java Card và mật mã phần mềm; host quản trị có thể truy cập bộ nhớ/khóa, không có bằng chứng chống trích xuất phần cứng, side-channel hoặc NFC relay. Không tự chế secure messaging. Blind Signature không loại bỏ tương quan metadata; credential có thể mất/chia sẻ và không cấp lại tự động. Thu hồi thẻ ảo ngăn xác thực/cấp quyền mới, không tự thu hồi credential mù đã phát hành.

## 7. Quy trình cập nhật tiến độ

Một task DONE khi có code/PR chạy được, hướng dẫn, test/evidence và không phá hợp đồng giao tiếp. Mỗi giai đoạn kết thúc bằng buổi tích hợp chung và release demo. Hoàng cập nhật checklist, blocker và thời hạn tiếp theo. Hoàn, Hoàng Anh, Tuyến báo ngay khi có thay đổi giao diện liên module.

```text
Ngày:
Thành viên:
Task ID:
Đã hoàn thành:
Minh chứng (PR/test/ảnh/video):
Đang làm:
Blocker + người cần hỗ trợ:
Việc tiếp theo:
```
