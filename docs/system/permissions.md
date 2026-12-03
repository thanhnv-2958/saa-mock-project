---
status: implemented
authored_by: takumi
created: 2026-12-02
lang: vi
---

# Permissions

Mô hình phân quyền, đã đối chiếu với mã và migration trên nhánh `feat/home-saa` (2026-12-02). Chỉ ghi những gì thực sự có. Mã `PERM###` chưa được cấp, mọi chỗ cần mã ghi `TBD (draft)`. Lý do chọn mô hình thuộc về ADR, không ghi ở đây. Không dùng RBAC.

## 1. Mô hình phân quyền

- Loại hệ thống: không có vai trò ứng dụng (không RBAC, không ABAC, không ACL). Hai trạng thái truy cập, quyết định bởi phiên đăng nhập. Không có cổng domain email: đã gỡ ngày 2026-12-01.
- Có một lớp phân quyền ở tầng dữ liệu: RLS (row-level security) trên hai bảng `event` và `awards` của Postgres. Luật chung cho cả hai bảng: người đã đăng nhập (vai trò Postgres `authenticated`) chỉ được SELECT; không đăng nhập (`anon`) không đọc được gì; không ai ghi được qua API (chặn bằng RLS cộng REVOKE quyền ghi trên table).
- Không có bảng vai trò, không có phân quyền theo từng người dùng hay theo từng dòng dữ liệu: mọi người đã đăng nhập thấy cùng một nội dung. Vì không còn cổng domain, "đã đăng nhập" nghĩa là có phiên Supabase hợp lệ từ tài khoản Google bất kỳ.

## 2. Actors

| Actor | Điều kiện | Truy cập |
|---|---|---|
| Unauthenticated visitor | Chưa có phiên hợp lệ | Màn Login, dropdown ngôn ngữ; ở tầng API chỉ có publishable key (vai trò `anon`), đọc `event` và `awards` ra 0 dòng |
| Authenticated Sunner | Có phiên Supabase hợp lệ (tài khoản Google bất kỳ, không kiểm domain) | Home, Profile tạm (và các màn sau này); đọc `event` và `awards`, không ghi |

## 3. Guard

| Guard | Loại | Nơi chạy | Luật | Code |
|---|---|---|---|---|
| Route guard Login ↔ vỏ đã đăng nhập | route-guard | Android app (root) | Có phiên hợp lệ thì vào vỏ đã đăng nhập (Home, Profile tạm), không thì ở Login. Kiểm khi mở app và sau khi đăng nhập/đăng xuất. Phiên đã lưu vẫn được tính là có phiên khi không có mạng; máy chủ từ chối phiên khi đang dùng thì hiện hộp thoại thông báo, bấm OK mới xoá phiên và về Login. Kiểm phiên mỗi lần app quay lại foreground chạy ở vỏ, áp dụng cho cả Home và Profile tạm. Máy chủ trả 401 khi đọc `event`/`awards` cũng đi vào cùng hộp thoại phiên hết hạn này. Login và vỏ thay nhau, không xếp chồng; Back ở Profile về Home, Back ở Home thoát app | TBD (draft) |
| RLS đọc `event` | rls-policy | Postgres (Supabase local) | SELECT cho vai trò `authenticated`; không có policy nào cho `anon` (đọc ra 0 dòng); không có policy INSERT/UPDATE/DELETE, và quyền ghi trên table bị REVOKE | TBD (draft) |
| RLS đọc `awards` | rls-policy | Postgres (Supabase local) | SELECT cho vai trò `authenticated`; không có policy nào cho `anon` (đọc ra 0 dòng); không có policy INSERT/UPDATE/DELETE, và quyền ghi trên table bị REVOKE | TBD (draft) |
| ~~Domain gate (server)~~ | — | — | **Đã gỡ** (2026-12-01, requirement change by user): hook before-user-created và kiểm email + `hd` bị xoá | — |
| ~~Domain hint (client)~~ | — | — | **Đã gỡ** cùng domain gate: Credential Manager không còn gợi ý hosted-domain | — |

**Hệ quả / Ghi chú bảo mật:**

- Không còn cổng domain nên mọi tài khoản Google đăng nhập được đều qua được route guard và đều thoả `authenticated` của RLS. Chấp nhận được với `event` và `awards` vì đây là nội dung chung của sự kiện, không phải dữ liệu riêng của người dùng. Đăng ký bằng email/mật khẩu vẫn tắt, chỉ đăng nhập Google.
- RLS là rào chắn thật ở phía máy chủ; ẩn nút hay chặn ở app không thay được nó. App không có đường ghi tới hai bảng, và ngay cả khi có thì RLS từ chối.
- **Còn mở (F-13):** phân quyền thật theo từng người dùng (RLS theo chủ sở hữu dòng, vai trò hoặc allow-list) vẫn chưa thiết kế. Luật "authenticated đọc được" trên đây chỉ hợp lệ cho nội dung chung; phải xong F-13 trước khi app giữ dữ liệu riêng của người dùng (tham chiếu: `docs/journals/2026-12-02-android-login-delivery-lessons.md`).
- Với `anon`, SELECT ra 0 dòng (không lộ dữ liệu). Quyền ghi (INSERT/UPDATE/DELETE) của `anon` và `authenticated` trên hai bảng bị REVOKE, thêm một lớp ngoài RLS; test pgTAP xác nhận cả hai.

## 4. Quy tắc dữ liệu (RLS)

Áp dụng cho `event` (F003) và `awards` (F004), cùng một luật. Bảng nào có RLS bật mà thiếu policy cho một thao tác thì thao tác đó bị từ chối; quyền ghi còn bị REVOKE ở mức table.

| Thao tác (qua API) | `anon` (chưa đăng nhập) | `authenticated` (đã đăng nhập) |
|---|---|---|
| SELECT | Không (0 dòng) | Cho phép (mọi dòng) |
| INSERT | Không | Không |
| UPDATE | Không | Không |
| DELETE | Không | Không |

- Nội dung hai bảng chỉ đổi qua migration hoặc `backend/supabase/seed.sql` (seed chỉ được nạp bởi `supabase db reset`), không đổi từ app.
- Test pgTAP kiểm từng ô của bảng trên cho cả hai bảng, ở `backend/supabase/tests/database/` (chạy bằng `supabase test db`): `event_rls.test.sql` (23 test) và `awards_rls.test.sql` (25 test), tổng 48.
- Vai trò `service_role` (khoá đặc quyền của backend) không bị RLS chặn; app không giữ và không dùng khoá này.

## 5. Ma trận truy cập (theo màn hình)

| Màn hình | Unauthenticated visitor | Authenticated Sunner | Ghi chú |
|---|---|---|---|
| Login | Cho phép | Chuyển sang Home | Có phiên hợp lệ thì không ở lại Login |
| Home | Chặn, về Login | Cho phép | Dữ liệu event và giải thưởng đọc qua RLS (mục 4) |
| Profile tạm | Chặn, về Login | Cho phép | Hiện email + nút Đăng xuất; dùng chung header và thanh tab với Home |
| Dropdown ngôn ngữ | Cho phép | Cho phép | Không cần đăng nhập; chỉ lưu cục bộ; có ở header Login và header Home/Profile |

Mã màn hình: Login = SCR001_Login, Home = SCR002_Home (dropdown ngôn ngữ là vùng SCR001/REG001 ở Login; vùng tương ứng ở Home là SCR002/REG001), Profile tạm = SCR003_Profile (ô chọn ngôn ngữ ở header dùng chung là SCR003/REG001).

## 6. Chuyển trạng thái truy cập

| Sự kiện | Từ | Đến |
|---|---|---|
| Đăng nhập thành công (tài khoản Google bất kỳ) | Unauthenticated visitor | Authenticated Sunner |
| Đăng nhập thất bại (mạng lỗi, lỗi chung) | Unauthenticated visitor | Unauthenticated visitor, hiện lỗi |
| Huỷ chọn tài khoản | Unauthenticated visitor | Unauthenticated visitor, không lỗi |
| Mở app với phiên đã lưu (kể cả khi không có mạng) | (khởi động) | Authenticated Sunner |
| Máy chủ từ chối phiên khi đang dùng (hết hạn, bị thu hồi, làm mới thất bại vì phiên không hợp lệ) | Authenticated Sunner | Unauthenticated visitor — sau khi hiện hộp thoại thông báo và người dùng bấm OK: xoá phiên, về Login (trước khi bấm OK vẫn là Authenticated Sunner) |
| Logout từ Profile tạm (sau khi xác nhận ở hộp thoại) | Authenticated Sunner | Unauthenticated visitor |

## 7. Chưa quyết (`TBD (draft)`)

- Phân quyền theo từng người dùng (F-13): RLS theo chủ sở hữu, vai trò hoặc allow-list khi có dữ liệu riêng của người dùng; hiện không có bảng nào như vậy.
- Mã PERM### cho từng guard và từng policy RLS: cấp khi reconcile theo code thực tế.
