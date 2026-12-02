# Security — Foundation và định hướng

GĐ1 là mạng lab sử dụng dữ liệu giả; DEV ECHO chỉ kiểm chứng transport, không xác thực. Không có phiếu thật hoặc dữ liệu cá nhân. Không dùng mã PIN thật. Không mở Bridge/Backend DEV ra Internet. HTTP debug không phải kênh an toàn; release yêu cầu HTTPS/TLS và không cho cleartext. Không commit secret; không log PIN, token, private key, ballot plaintext. Applet phải thật sự chạy trong Simulator; không coi mock là xác thực.

GĐ2–GĐ3 triển khai theo Word V2.1: OwnerPIN, ECDSA challenge–response, challenge one-time có hạn, registry/revoke, TLS/RBAC, một credential/voter/election và một ballot/serial/election, mã hóa lai, tally offline, RSABSSA, sinh trắc học ràng buộc Keystore, manifest, audit checkpoint. Không tự thiết kế thuật toán hoặc secure messaging.

Giới hạn: Simulator không bảo vệ khóa như thẻ vật lý, host thuộc vùng tin cậy. Không kiểm chứng side-channel, chống trích xuất khóa hay NFC relay. Blind Signature không loại bỏ tương quan metadata. Mọi tuyên bố bảo mật cần có test/evidence; GĐ1 chưa có các cơ chế này.
