---
status: implemented
authored_by: takumi
created: 2026-12-09
lang: vi
---

# Permissions

Mô hình phân quyền, đối chiếu với mã và migration trên nhánh `feat/home-kudos` (2026-12-10, sau khi giao màn Kudos): các bảng và khung nhìn Kudos, RLS và trigger của `kudos_hearts` nay có trong `backend/supabase/migrations/20261209093416_*`, `20261209164000_*` và `20261209201000_*`. Mã `PERM###` chưa được cấp, mọi chỗ cần mã ghi `TBD (draft)`. Lý do chọn mô hình thuộc về ADR, không ghi ở đây. Không dùng RBAC.

## 1. Mô hình phân quyền

- Loại hệ thống: không có vai trò ứng dụng (không RBAC, không ABAC, không ACL). Hai trạng thái truy cập, quyết định bởi phiên đăng nhập. Không có cổng domain email: đã gỡ ngày 2026-12-01.
- Có một lớp phân quyền ở tầng dữ liệu: RLS (row-level security) trên ba bảng `event`, `awards` và `award_prizes` của Postgres. Luật chung cho cả ba bảng: người đã đăng nhập (vai trò Postgres `authenticated`) chỉ được SELECT; không đăng nhập (`anon`) không đọc được gì; không ai ghi được qua API (chặn bằng RLS cộng REVOKE quyền ghi trên table). Plan Kudos thêm các bảng nội dung `sunners`, `kudos`, `hashtags`, `kudos_hashtags`, `secret_boxes`, `special_days` và năm khung nhìn đọc. Người dùng không đọc trực tiếp `sunners` (có `email`), `kudos`, `kudos_hashtags`, `secret_boxes` và `special_days`: app chỉ đọc qua các khung nhìn chạy bằng quyền chủ sở hữu, không bao giờ trả `email` và chỉ cho thấy tim dưới dạng số đếm; `hashtags` đọc trực tiếp được; riêng `kudos_hearts` người dùng chỉ đọc, thêm và xoá dòng của chính mình (`user_id = auth.uid()`), cộng một trigger BEFORE INSERT.
- Không có bảng vai trò, không có phân quyền theo từng người dùng hay theo từng dòng dữ liệu: mọi người đã đăng nhập thấy cùng một nội dung. Vì không còn cổng domain, "đã đăng nhập" nghĩa là có phiên Supabase hợp lệ từ tài khoản Google bất kỳ. Plan Kudos: `kudos_hearts` là phân quyền theo chủ sở hữu dòng đầu tiên, và danh tính người gọi lần đầu có trọng lượng: lấy từ claim `email` cấp ngoài của JWT (không bao giờ từ `user_metadata`, vì người dùng sửa được) để khớp Sunner và chặn tự tim, và từ `auth.uid()` để gắn dòng tim. Quyền đọc dữ liệu Kudos không còn là "đã đăng nhập thì đọc hết": email Sunner và việc ai đã tim gì không lộ cho app; số tim của mọi người chỉ ra ngoài qua khung nhìn dưới dạng số đếm.

## 2. Actors

| Actor | Điều kiện | Truy cập |
|---|---|---|
| Unauthenticated visitor | Chưa có phiên hợp lệ | Màn Login, dropdown ngôn ngữ; ở tầng API chỉ có publishable key (vai trò `anon`), đọc `event`, `awards` và `award_prizes` ra 0 dòng; không đọc và không ghi được các bảng, khung nhìn Kudos (không được cấp quyền, `42501`) |
| Authenticated Sunner | Có phiên Supabase hợp lệ (tài khoản Google bất kỳ, không kiểm domain) | Home, Awards, Kudos, Profile tạm (và các màn sau này); đọc `event`, `awards` và `award_prizes`, không ghi; đọc nội dung Kudos qua khung nhìn (không có `email`, tim chỉ là số đếm) và đọc, thêm, xoá dòng tim của chính mình |
| Authenticated, chưa khớp Sunner nào | Có phiên hợp lệ nhưng email của tài khoản không có trong `sunners` | Như Authenticated Sunner với Kudos: thấy nội dung chung; chỉ số cá nhân bằng 0, không phải lỗi; vẫn thả được tim (dòng gắn `auth.uid()`) |

## 3. Guard

| Guard | Loại | Nơi chạy | Luật | Code |
|---|---|---|---|---|
| Route guard Login ↔ vỏ đã đăng nhập | route-guard | Android app (root) | Có phiên hợp lệ thì vào vỏ đã đăng nhập (Home, Awards, Profile tạm), không thì ở Login. Kiểm khi mở app và sau khi đăng nhập/đăng xuất. Phiên đã lưu vẫn được tính là có phiên khi không có mạng; máy chủ từ chối phiên khi đang dùng thì hiện hộp thoại thông báo, bấm OK mới xoá phiên và về Login. Kiểm phiên mỗi lần app quay lại foreground chạy ở vỏ, áp dụng cho cả Home, Awards và Profile tạm (`SignedInShellViewModel#onStarted`, `AuthRepository#validateSession` thoát ngay khi phiên đã bị từ chối). Máy chủ trả 401 khi đọc `event`/`awards` (kể cả lần đọc `awards` kèm `award_prizes` riêng của tab Awards, và các khối của tab Kudos) cũng đi vào cùng hộp thoại phiên hết hạn này; riêng lần ghi tim (F006) gặp 401 chỉ hiện toast lỗi, không đi vào hộp thoại này (đã chốt). Login và vỏ thay nhau, không xếp chồng; Back ở Awards, Profile và Kudos về Home, Back ở Home thoát app | TBD (draft) |
| Cổng phiên sẵn sàng trước khi đọc dữ liệu | client-gate | Android app (`BlockLoader`, `AuthRepository#awaitSessionReady`) | Mọi lần tải nội dung (Home: `event`, `awards`; Awards: `awards` kèm `award_prizes`; Kudos: các khối của F005) chờ phiên sẵn sàng tối đa 3 giây (`SESSION_READY_WAIT`) rồi mới gửi yêu cầu. Chỉ `true` khi SDK đã nạp xong phiên và đang `Authenticated`. Không còn phiên, hoặc quá 3 giây vẫn chưa nạp xong (ví dụ làm mới phiên khi offline): yêu cầu KHÔNG được gửi, lần tải thất bại như lỗi mạng (popup Đóng / Thử lại), không đi vào hộp thoại phiên hết hạn. Lần ghi tim (F006) cũng chờ cổng này (`KudosHeartStore#written` gọi `awaitSessionReady` trước khi ghi, `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosHeartStore.kt:79-81`): chưa sẵn sàng thì không gửi yêu cầu, tính là ghi thất bại và hiện toast lỗi, không vào hộp thoại phiên hết hạn. Lý do: `sessionState` đã báo `SignedIn` lúc SDK còn nạp phiên, và yêu cầu gửi lúc đó không mang token nên PostgREST trả `200 []` như với `anon`, bị đọc nhầm thành bảng rỗng (`android/app/src/main/java/com/thanhdnv/saa/home/BlockLoader.kt:30-44`, `android/app/src/main/java/com/thanhdnv/saa/auth/SupabaseAuthRepository.kt:93-98`) | TBD (draft) |
| RLS đọc `event` | rls-policy | Postgres (Supabase local) | SELECT cho vai trò `authenticated`; không có policy nào cho `anon` (đọc ra 0 dòng); không có policy INSERT/UPDATE/DELETE, và quyền ghi trên table bị REVOKE | TBD (draft) |
| RLS đọc `awards` | rls-policy | Postgres (Supabase local) | SELECT cho vai trò `authenticated`; không có policy nào cho `anon` (đọc ra 0 dòng); không có policy INSERT/UPDATE/DELETE, và quyền ghi trên table bị REVOKE | TBD (draft) |
| RLS đọc `award_prizes` | rls-policy | Postgres (Supabase local) | Cùng luật với `event`/`awards`: SELECT cho vai trò `authenticated`; không có policy nào cho `anon` (đọc ra 0 dòng); không có policy INSERT/UPDATE/DELETE; `revoke all` rồi `grant select` cho `anon`, `authenticated` (`backend/supabase/migrations/20261203071125_add_award_quantity_and_prizes.sql:125-138`). Bảng có khoá ngoại `award_id` tới `awards` (`ON DELETE CASCADE`); select lồng `awards` → `award_prizes` chỉ trả đủ dòng khi cả hai bảng đều cho `authenticated` SELECT, thiếu policy ở bảng con thì danh sách giá trị rỗng mà không báo lỗi | TBD (draft) |
| Đóng bảng nội dung Kudos với client | rls-policy | Postgres (Supabase local) | Áp cho `sunners` (có `email`), `kudos`, `kudos_hashtags`, `secret_boxes`, `special_days`: bật RLS, không có chính sách nào, `revoke all` khỏi `anon, authenticated` và không cấp lại; client đọc trực tiếp bị từ chối `42501`, không ghi được. Chỉ các khung nhìn chủ sở hữu và trigger của F006 đọc chúng. `hashtags`: bật RLS, SELECT cho `authenticated` với `using (true)`, `revoke all` rồi chỉ `grant select` cho `authenticated`, không ghi được (không phải dữ liệu cá nhân). Supabase mặc định cấp rộng cho vai trò API trên bảng mới nên phải thu hồi tường minh | TBD (draft) |
| Khung nhìn Kudos quyền chủ sở hữu | rls-policy | Postgres (Supabase local) | `kudos_feed`, `kudos_spotlight_receivers`, `kudos_my_stats`, `kudos_recent_gifts`, `kudos_filter_departments` do chủ sở hữu (postgres) tạo, KHÔNG bật `security_invoker` (ghi tường minh `security_invoker = false`) nên đọc bảng gốc bằng quyền chủ sở hữu, tham chiếu bảng bằng tên đầy đủ `public.`; chỉ chứa cột an toàn — không `email`, không `user_id`; tim chỉ là `hearts_count` cùng cờ `hearted_by_me` và `sent_by_me`; `revoke all` rồi `grant select` chỉ cho `authenticated`. Các cờ riêng của người gọi và `kudos_my_stats` (luôn một dòng, mọi số bằng 0 nếu không khớp, kèm `is_special_day` tính theo Asia/Ho_Chi_Minh, viết thẳng quy tắc của trigger vào khung nhìn vì hàm gọi trong khung nhìn chạy bằng quyền người gọi mà client không có EXECUTE `kudos_heart_weight_for`; pgTAP kiểm hai nơi khớp nhau) so `lower(sunners.email)` với claim `email` cấp ngoài của JWT và `auth.uid()`, không dùng `user_metadata`. *[INFERRED]* Chọn quyền chủ sở hữu thay cho `security_invoker`: đếm tim của mọi người cần đọc mọi dòng `kudos_hearts`; `security_invoker` buộc phải mở SELECT toàn bảng (và bảng `sunners` có `email`) cho client, còn chính sách chỉ-dòng-của-mình thì đếm sai. Khung nhìn chủ sở hữu giữ bảng gốc đóng và chỉ trả cột đã chọn; đánh đổi là bộ lint Supabase cảnh báo "security definer view" (chấp nhận) và mọi cột thêm vào khung nhìn là quyết định bảo mật nên pgTAP kiểm danh sách cột | TBD (draft) |
| RLS `kudos_hearts` | rls-policy | Postgres (Supabase local) | Bật RLS. SELECT cho `authenticated` với `using (user_id = (select auth.uid()))` (chỉ dòng của mình; cần cho xoá có lọc và đọc lại, và để không lộ ai đã tim gì). INSERT cho `authenticated` với `with check (user_id = (select auth.uid()))`. DELETE cho `authenticated` với `using (user_id = (select auth.uid()))`. Không có policy UPDATE nên không sửa được `weight`. `revoke all` khỏi `anon, authenticated` rồi `grant select, insert, delete` cho `authenticated`, không cấp gì cho `anon`. `user_id` mặc định `auth.uid()` nên app không gửi nó | TBD (draft) |
| Trigger `kudos_hearts_before_insert` | db-trigger | Postgres (Supabase local) | BEFORE INSERT trên `kudos_hearts`, hàm SECURITY DEFINER (vì client không đọc được `sunners`, `kudos`, `special_days`): (1) chặn người gửi tự tim Kudos của mình: so `lower(sunners.email)` của người gửi (`kudos.sender_id`) với claim `email` cấp ngoài của JWT, khớp thì raise lỗi `P0001` với thông điệp cố định, không chèn; (2) ghi đè `created_at := now()` (giờ DB, không phải giờ client) rồi `weight`: 2 nếu ngày Asia/Ho_Chi_Minh của `created_at` có trong `special_days`, ngược lại 1, tính lại ở mỗi lần chèn nên thả lại sau khi bỏ lấy trọng số theo ngày thả lại. Hàm đặt `search_path` rỗng, gọi bảng bằng tên đầy đủ và `revoke execute from public` | TBD (draft) |
| Nút tim vô hiệu trên Kudos do mình gửi | client-gate | Android app | Nút xám, bấm không làm gì, dựa trên cờ "Kudos do mình gửi" của khung nhìn. Chỉ để người dùng hiểu; không thay được trigger (người gọi trực tiếp PostgREST vẫn bị trigger chặn) | TBD (draft) |
| ~~Domain gate (server)~~ | — | — | **Đã gỡ** (2026-12-01, requirement change by user): hook before-user-created và kiểm email + `hd` bị xoá | — |
| ~~Domain hint (client)~~ | — | — | **Đã gỡ** cùng domain gate: Credential Manager không còn gợi ý hosted-domain | — |

**Hệ quả / Ghi chú bảo mật:**

- Không còn cổng domain nên mọi tài khoản Google đăng nhập được đều qua được route guard và đều thoả `authenticated` của RLS. Chấp nhận được với `event`, `awards` và `award_prizes` vì đây là nội dung chung của sự kiện, không phải dữ liệu riêng của người dùng. Nội dung Kudos (Kudos, tên, mã phòng ban, danh hiệu, số đếm tim) đọc được bởi mọi tài khoản Google đã đăng nhập, nhưng `email` của `sunners` và việc ai đã tim gì (`kudos_hearts.user_id`) thì không (đã chốt: app chỉ đọc qua khung nhìn không có các cột đó, pgTAP chứng minh). Đăng ký bằng email/mật khẩu vẫn tắt, chỉ đăng nhập Google.
- **W4 (đã ghi nhận, không đổi mã; clarifications.md RP5 2026-12-10): provider email của Supabase đã host phải giữ TẮT.** Danh tính Sunner của tim (chặn tự tim ở trigger, `sent_by_me`, `kudos_my_stats`) tin claim `email` cấp ngoài của JWT. Khi provider email tắt, mọi tài khoản đều qua Google và email đã được Google xác nhận; nếu bật, ai đăng ký bằng địa chỉ email của đồng nghiệp sẽ mang claim `email` đó, thấy chỉ số của người ấy và bị coi là người gửi của họ. Việc kiểm thêm `app_metadata.provider = 'google'` ở trigger và khung nhìn là hướng gia cố sau, chưa làm.
- **Seed Kudos tạo tài khoản đăng nhập không mật khẩu.** `backend/supabase/seed_kudos.sql` chèn 9 dòng `auth.users` (một dòng cho mỗi sunner, email `@example.invalid`, không mật khẩu, không identity) làm người thả tim mẫu. Chỉ `supabase db reset` nạp nó; không bao giờ chạy với `db push --include-seed` hay trên nhánh preview của Supabase.
- RLS là rào chắn thật ở phía máy chủ; ẩn nút hay chặn ở app không thay được nó. App không có đường ghi tới ba bảng, và ngay cả khi có thì RLS từ chối. Đường ghi duy nhất của app là chèn và xoá dòng `kudos_hearts` của chính người dùng; mọi bảng khác vẫn không ghi được.
- **Còn mở (F-13), xử lý một phần bởi plan Kudos:** `kudos_hearts` là bảng đầu tiên app ghi và là phân quyền theo chủ sở hữu dòng đầu tiên. Phần được giải quyết: INSERT/DELETE chỉ trên dòng có `user_id = auth.uid()` (client không chọn được người thả); danh tính người gửi lấy từ claim `email` cấp ngoài của JWT, không từ `user_metadata`; khung nhìn quyền chủ sở hữu chỉ trả cột an toàn, bảng gốc `sunners`/`kudos`/`secret_boxes`/`special_days` đóng với client; `anon` bị thu hồi quyền và mọi quyền cấp theo từng bảng, từng hàm. Phần còn mở: vai trò hoặc allow-list cho ai được đăng nhập và ai được ghi (mọi tài khoản Google vẫn vào được và vẫn thả được tim); chỉ số cá nhân khớp theo email nên ai có tài khoản Google trùng email seed thì thấy chỉ số của hồ sơ đó (`kudos_my_stats` lọc theo email, không phải ranh giới đăng nhập); danh tính Sunner dựa vào việc Google xác nhận email và email đó có trong `sunners`, vì không còn cổng domain (tham chiếu: `docs/journals/2026-12-02-android-login-delivery-lessons.md`).
- Một yêu cầu đọc gửi khi phiên chưa nạp xong chạy bằng vai trò `anon` và nhận 0 dòng (không lộ dữ liệu); app chặn trường hợp này bằng cổng phiên sẵn sàng ở bảng Guard để không hiểu nhầm là bảng rỗng.
- Với `anon`, SELECT ra 0 dòng (không lộ dữ liệu). Quyền ghi (INSERT/UPDATE/DELETE) của `anon` và `authenticated` trên ba bảng bị REVOKE, thêm một lớp ngoài RLS; test pgTAP xác nhận cả hai. Với bảng và khung nhìn Kudos, `anon` không được cấp quyền nào (đọc bị từ chối `42501`, không phải 0 dòng; pgTAP dùng `throws_ok`); `authenticated` chỉ được cấp SELECT trên khung nhìn và `hashtags`, không có quyền trực tiếp trên `sunners`, `kudos`, `kudos_hashtags`, `secret_boxes`, `special_days`; riêng `kudos_hearts` có SELECT (dòng của mình), INSERT và DELETE.

## 4. Quy tắc dữ liệu (RLS)

Áp dụng cho `event` (F003), `awards` và `award_prizes` (F004), cùng một luật; các bảng và khung nhìn Kudos (F005, F006) theo hai bảng bên dưới (đóng với client trừ `hashtags` và khung nhìn; `kudos_hearts` theo dòng của mình). Bảng nào có RLS bật mà thiếu policy cho một thao tác thì thao tác đó bị từ chối; quyền ghi còn bị REVOKE ở mức table.

| Thao tác (qua API) | `anon` (chưa đăng nhập) | `authenticated` (đã đăng nhập) |
|---|---|---|
| SELECT | Không (0 dòng) | Cho phép (mọi dòng) |
| INSERT | Không | Không |
| UPDATE | Không | Không |
| DELETE | Không | Không |

- Nội dung ba bảng chỉ đổi qua migration hoặc `backend/supabase/seed.sql` (seed chỉ được nạp bởi `supabase db reset`), không đổi từ app; cùng quy tắc nạp cho các bảng Kudos, qua `backend/supabase/seed_kudos.sql` (nạp sau `seed.sql`, thứ tự ở `config.jsonc` `db.seed.sql_paths`), kể cả `special_days` có một ngày đặc biệt mẫu cố định (2025-10-30, không bao giờ là hôm nay); bộ E2E trên máy thật tự thêm ngày hôm nay bằng quyền quản trị ngoài app rồi xoá đúng ngày đã thêm (`docs/guides/e2e-on-device.md`). Seed phủ đủ 6 giải trong `awards` (cột số lượng và đơn vị) và 7 dòng `award_prizes` (Signature 2025 - Creator có 2 dòng).
- Test pgTAP kiểm từng ô của bảng trên cho cả ba bảng, ở `backend/supabase/tests/database/` (chạy bằng `supabase test db`, sau `supabase db reset` vì các test đọc dòng seed). Tổng 328 test, 10 tệp: `event_rls.test.sql` (23), `awards_rls.test.sql` (36; gồm cột số lượng và đơn vị, mô tả có ngắt dòng, ràng buộc số lượng), `award_prizes_rls.test.sql` (33; schema, khoá ngoại, policy, grant, ghi bị chặn, 7 dòng seed theo thứ tự, join `awards` → `award_prizes` như select lồng, ràng buộc số tiền và ghi chú), `vn_text_not_blank.test.sql` (16; chữ VN không trống) và sáu tệp Kudos: `kudos_base_tables.test.sql` (67), `kudos_hearts_rls.test.sql` (60), `kudos_hearts_seed_and_day_boundary.test.sql` (12), `kudos_views_privacy.test.sql` (45), `kudos_views_feed_and_stats.test.sql` (25) và `kudos_feed_keyset_index.test.sql` (11; chỉ mục phân trang của màn All Kudos, không đổi quyền: cổng riêng tư vẫn do hai tệp `kudos_views_*` giữ). Phần Kudos ở bảng dưới.
- Bảng và khung nhìn Kudos, thao tác qua API (mọi ghi bị chặn trừ `kudos_hearts`):

| Đối tượng | `anon` (chưa đăng nhập) | `authenticated` (đã đăng nhập) |
|---|---|---|
| `sunners`, `kudos`, `kudos_hashtags`, `secret_boxes`, `special_days` | Không (`42501`) | Không đọc trực tiếp (`42501`); không ghi |
| `hashtags` | Không (`42501`) | SELECT mọi dòng; không ghi |
| `kudos_feed`, `kudos_spotlight_receivers`, `kudos_my_stats`, `kudos_recent_gifts`, `kudos_filter_departments` | Không (`42501`) | SELECT (quyền chủ sở hữu, cột an toàn, không `email`, không `user_id`); không ghi |

- `kudos_hearts`, thao tác qua API:

| Thao tác (qua API) | `anon` (chưa đăng nhập) | `authenticated` (đã đăng nhập) |
|---|---|---|
| SELECT | Không | Chỉ dòng của mình (`user_id = auth.uid()`); số tim của mọi người chỉ ra ngoài qua khung nhìn dưới dạng số đếm |
| INSERT | Không | Chỉ dòng có `user_id = auth.uid()`; `weight` do trigger đặt (giá trị client gửi bị ghi đè); người gửi tự tim bị trigger từ chối; thả lần hai ra `23505` |
| UPDATE | Không | Không (không có policy, nên không sửa được `weight`) |
| DELETE | Không | Chỉ dòng của mình; xoá dòng của người khác ảnh hưởng 0 dòng |

- Test pgTAP cho `kudos_hearts`, bảng và khung nhìn Kudos (209 test ở năm tệp Kudos đầu tiên nói trên, không tính `kudos_feed_keyset_index.test.sql`): anon bị từ chối; `authenticated` `select` trên `sunners` (kể cả cột `email`), `kudos`, `kudos_hashtags`, `secret_boxes`, `special_days` bị từ chối `42501`; không khung nhìn nào có cột `email` hay `user_id` (`hasnt_column`) và không khung nhìn nào bật `security_invoker`; `select` trực tiếp trên `kudos_hearts` chỉ trả dòng của chính người gọi trong khi `kudos_feed.hearts_count` đếm đủ tim của mọi người; `weight` 1 ngày thường và 2 ngày đặc biệt (kể cả bỏ tim rồi thả lại ngày khác loại), `weight` do client gửi bị ghi đè, tự tim bị từ chối với `P0001`, `23505` khi thả trùng, `user_id` của người khác bị `42501`, xoá tim của người khác ảnh hưởng 0 dòng, ranh giới nửa đêm Asia/Ho_Chi_Minh, `is_special_day` của `kudos_my_stats` đúng theo ngày. Đổi vai bằng `set local role authenticated` kèm `request.jwt.claims` có `sub` và `email`. Con số 317 gồm 108 test của Home và Awards cộng 209 test Kudos.
- Vai trò `service_role` (khoá đặc quyền của backend) không bị RLS chặn; app không giữ và không dùng khoá này.

## 5. Ma trận truy cập (theo màn hình)

| Màn hình | Unauthenticated visitor | Authenticated Sunner | Ghi chú |
|---|---|---|---|
| Login | Cho phép | Chuyển sang Home | Có phiên hợp lệ thì không ở lại Login |
| Home | Chặn, về Login | Cho phép | Dữ liệu event và giải thưởng đọc qua RLS (mục 4) |
| Awards | Chặn, về Login | Cho phép | Tab Awards của vỏ đã đăng nhập; dữ liệu `awards` kèm `award_prizes` đọc qua RLS (mục 4); có header và thanh tab dùng chung với Home/Profile |
| Kudos | Chặn, về Login | Cho phép | Tab Kudos của vỏ đã đăng nhập; nội dung Kudos đọc qua khung nhìn không có `email` (mục 4); thả và bỏ tim ghi vào `kudos_hearts` theo luật dòng của mình (mục 4); dùng chung header và thanh tab với Home, Awards, Profile |
| Profile tạm | Chặn, về Login | Cho phép | Hiện email + nút Đăng xuất; dùng chung header và thanh tab với Home |
| Dropdown ngôn ngữ | Cho phép | Cho phép | Không cần đăng nhập; chỉ lưu cục bộ; có ở header Login và header Home/Awards/Kudos/Profile |

Mã màn hình: Login = SCR001_Login, Home = SCR002_Home (dropdown ngôn ngữ là vùng SCR001/REG001 ở Login; vùng tương ứng ở Home là SCR002/REG001), Profile tạm = SCR003_Profile (ô chọn ngôn ngữ ở header dùng chung là SCR003/REG001), Awards = SCR004_Awards (ô chọn ngôn ngữ ở header là SCR004/REG001); Kudos = SCR005_Kudos (ô chọn ngôn ngữ ở header thuộc F002 như ở các màn khác).

## 6. Chuyển trạng thái truy cập

| Sự kiện | Từ | Đến |
|---|---|---|
| Đăng nhập thành công (tài khoản Google bất kỳ) | Unauthenticated visitor | Authenticated Sunner |
| Đăng nhập thất bại (mạng lỗi, lỗi chung) | Unauthenticated visitor | Unauthenticated visitor, hiện lỗi |
| Huỷ chọn tài khoản | Unauthenticated visitor | Unauthenticated visitor, không lỗi |
| Mở app với phiên đã lưu (kể cả khi không có mạng) | (khởi động) | Authenticated Sunner |
| Máy chủ từ chối phiên khi đang dùng, ở bất kỳ tab nào của vỏ gồm Awards và Kudos (hết hạn, bị thu hồi, làm mới thất bại vì phiên không hợp lệ) | Authenticated Sunner | Unauthenticated visitor — sau khi hiện hộp thoại thông báo và người dùng bấm OK: xoá phiên, về Login (trước khi bấm OK vẫn là Authenticated Sunner) |
| Logout từ Profile tạm (sau khi xác nhận ở hộp thoại) | Authenticated Sunner | Unauthenticated visitor |

## 7. Chưa quyết (`TBD (draft)`)

- Phân quyền theo từng người dùng (F-13), phần còn lại sau plan Kudos: vai trò hoặc allow-list cho ai được đăng nhập và ghi (đã có từ trước plan Kudos, ngoài phạm vi plan này). Phần nội dung Kudos đã đóng: `sunners.email` và `kudos_hearts.user_id` không lộ cho app (khung nhìn không có các cột đó; RLS theo chủ sở hữu dòng cho `kudos_hearts`).
- Đã chốt ở plan Kudos (không còn mở): 401 khi ghi tim chỉ hiện toast lỗi, không hộp thoại phiên hết hạn; ghi tim cũng chờ cổng phiên sẵn sàng (theo mã; bản thiết kế ghi "không qua cổng"); lỗi khi trigger chặn tự tim là `P0001` với thông điệp cố định; `anon` đọc bảng và khung nhìn Kudos bị từ chối `42501` (không cấp quyền).
- Mã PERM### cho từng guard và từng policy RLS (gồm policy `award_prizes`, và các policy, trigger của Kudos): cấp khi reconcile theo code thực tế.
