---
status: implemented
fcode: F001
authored_by: takumi
created: 2026-12-09
lang: vi
---

# F001_SunnerAuthentication

**Priority**: P0
**Type**: mixed
**Generated**: 2026-12-03

**See also:** [`functional-spec.md`](./functional-spec.md) — mô tả dễ hiểu, quyết định còn mở, yêu cầu/luật nghiệp vụ dạng một dòng, màn hình, user story, kịch bản và edge case cho BA/QA.

## 1. Technical Overview

F001 cho người dùng đăng nhập vào app Android (Kotlin, Jetpack Compose) bằng một tài khoản Google bất kỳ, giữ phiên qua các lần mở app (kể cả khi không có mạng), đăng xuất được sau khi xác nhận, và khi máy chủ từ chối phiên thì hiện thông báo rồi quay về Login sau khi người dùng bấm OK. App lấy Google ID token qua Credential Manager rồi đổi lấy phiên Supabase bằng `signInWithIdToken`. Không có giới hạn domain (clarifications.md của plan 261130-2228-login-screen, dòng "2026-12-01, requirement change by user"); đăng nhập bằng email/mật khẩu vẫn tắt, chỉ đăng nhập Google. Feature chạm ba phần: app Android (UI Compose, Credential Manager, Supabase client), Supabase local (Auth bật provider Google, tắt provider email) và cấu hình Google Cloud OAuth do người dùng tự tạo.

**Thay đổi của plan home-screen (2026-12-02, clarifications.md của plan này):** (1) Logout rời Home, chuyển sang màn Profile tạm mở bằng tab Profile; (2) khung màn SCR002_Home, thanh tab dưới và nội dung Home thuộc F003_HomeEventOverview — F001 chỉ điều hướng tới Home sau khi đăng nhập hoặc khôi phục phiên; (3) F001 sở hữu lớp vỏ đã đăng nhập (Home | Profile): tab đang chọn (không lưu, về Home mỗi lần đăng nhập hoặc mở app), kiểm phiên mỗi lần app quay lại foreground (trước đây nằm trong `HomeViewModel`; chỉ theo foreground, không theo đổi tab) và xử lý nút Back; (4) hộp thoại phiên hết hạn hiện đè lên Home hoặc Profile, tuỳ màn đang mở; (5) khi Home tải dữ liệu sự kiện hoặc giải thưởng mà Supabase trả 401 thì cũng đi vào hộp thoại này, khối dữ liệu không báo lỗi riêng; (6) Back trên Profile về Home, Back trên Home thoát app (clarifications.md của plan này, "Session 2026-12-02 (spec gaps, Stage 1.5 Step 3)"). Phần không đổi: đăng nhập chỉ bằng Google, mọi tài khoản Google, phiên mã hoá bằng Keystore, xoá phiên trì hoãn đến khi bấm OK, các trạng thái lỗi.

**Thay đổi của plan awards-screen (2026-12-03, clarifications.md của plan này, Session 2026-12-03):** (1) lớp vỏ đã đăng nhập có ba tab (Home | Awards | Profile): tab Awards mở màn Awards thật thay cho snackbar "Sắp ra mắt", tab Awards sáng khi Awards hiện; Kudos lúc đó vẫn "Sắp ra mắt" (đổi ở plan kudos-screen, đoạn dưới); (2) Back hệ thống trên Awards về Home như Profile; (3) giải đang chọn và vị trí cuộn của Awards sống suốt phiên — qua lại Home ↔ Awards ↔ Profile không mất, đặt lại khi đăng xuất, khi bấm OK ở hộp thoại phiên hết hạn hoặc khi khởi động lại app; (4) tab Awards không lưu, mọi phiên vẫn bắt đầu ở Home; (5) kiểm phiên foreground, định tuyến 401 và hộp thoại phiên hết hạn áp dụng cả khi Awards đang mở, hộp thoại hiện đè lên tab nào đang mở. F001 chỉ sở hữu tab đang chọn và vòng đời của lựa chọn; ý nghĩa của giải đang chọn, màn Awards và việc tải dữ liệu Awards thuộc F004_AwardCatalog. Home và Awards tải RIÊNG, mỗi tab ở lần mở đầu tiên của nó trong phiên (câu trả lời "tải riêng" thay thế câu "tải chung" trước đó trong clarifications.md), nên F001 không tải gì. Phần này đã có mã (đối chiếu 2026-12-04): chi tiết ở § 3.3 và § 5.4.

**Thay đổi của plan kudos-screen (2026-12-09, clarifications.md của plan này, Session 2026-12-09, và hàng F001 của feature-list.md):** (1) lớp vỏ đã đăng nhập có bốn tab (Home | Awards | Kudos | Profile): tab Kudos mở màn Kudos thật (`SelectedTab.Kudos`) thay cho snackbar "Sắp ra mắt", tab Kudos sáng khi Kudos hiện, bấm lại tab đang chọn là no-op; (2) Back hệ thống trên Kudos về Home như Awards và Profile (dropdown lọc đang mở tự nhận Back trước — F005); (3) vị trí cuộn, bộ lọc và trang carousel của Kudos sống suốt phiên — qua lại các tab không mất, đặt lại khi đăng xuất, khi bấm OK ở hộp thoại phiên hết hạn hoặc khi khởi động lại app; (4) thao tác `openKudos` của vỏ (cùng kiểu `openAwards`) cho nút nổi "S", ABOUT KUDOS và "Chi tiết" của khối Kudos trên Home và "Chi tiết" của khối Kudos trên Awards: mở tab Kudos, cuộn lên đầu, giữ bộ lọc và trang carousel (toast đang hiện vẫn tự mất theo thời gian của nó); (5) kiểm phiên foreground, định tuyến 401 và hộp thoại phiên hết hạn áp dụng cả khi Kudos đang mở, thứ tự ưu tiên hộp thoại không đổi; (6) một chỗ hiện toast chung của vỏ thay `ComingSoonSnackbar` (chỉ phục vụ "Sắp ra mắt", bỏ qua mọi lần bấm khi đang hiện), dùng cho "Sắp ra mắt", xác nhận Copy Link và lỗi thả tim, với quy tắc xếp hàng ở BR-007 (đã chốt: mới nhất thay, cùng nội dung bỏ qua, không hàng đợi); (7) phân quyền: route guard theo phiên không đổi; quyền theo từng người dùng cho Kudos thuộc F006_KudosHeart (chỉ tham chiếu). F001 chỉ sở hữu tab đang chọn, vòng đời trạng thái đang xem và chỗ hiện toast; màn Kudos, bộ lọc và việc tải dữ liệu thuộc F005_KudosBoard, nút tim và luật tim thuộc F006_KudosHeart. Kudos tải RIÊNG ở lần mở đầu tiên của tab trong phiên nên F001 không tải gì. Mã cho phần này **chưa viết**: mọi hành vi mới ghi *(planned)* và không có dòng Source; các Source hiện có vẫn đúng với mã đang ship.

Phần Login và lớp vỏ đã đăng nhập đã có trong mã dưới tên thật (`LoginViewModel`, `AuthRepository`, `SignedInShellViewModel`). Hai tên thiết kế còn lại (`GoogleSignInClient`, `AuthGate`) trong mã mang tên khác (`GoogleIdTokenProvider`, `AppRootViewModel`); bảng ánh xạ và đường dẫn ở § 5.4. Không có `ProfileViewModel`: Logout của Profile nằm trong `SignedInShellViewModel`.

## 2. Action Index

| # | Action (handler) | Method · Path | Codes | Writes | Detail |
|---|---|---|---|---|---|
| **A0** | *cross-cutting — belongs to no single action* | — | FR-001, FR-002 | — | § 4.4 |
| **A1** | `LoginViewModel#onLoginClick` | — | FR-102, FR-201, FR-202, FR-203, FR-204, US001, US002, BR-002, BR-003, DEC-001, DEC-003, SM-001, INT-001, INT-002 | `auth.users` *(Supabase Auth ghi)* | § 3.1 ▸ **diagram** |
| **A2** | ~~`enforce_sunner_email_domain`~~ *(đã gỡ 2026-12-01)* | ~~hook · Supabase Auth~~ | — *(các mã domain đã gỡ — xem functional-spec § 4–5)* | — | § 3.1 |
| **A3** | `AppRootViewModel#uiState` *(tên thiết kế: `AuthGate#resolveStartDestination`)* | — | FR-101, FR-104, FR-105, US003, BR-004, DEC-004, DEC-005 | — *(chỉ xoá phiên cục bộ sau khi bấm OK ở hộp thoại phiên hết hạn)* | § 3.2 |
| **A4** | `SignedInShellViewModel#onLogoutClick` | — | FR-103, FR-105, FR-301, FR-302, FR-303, FR-304, US004, BR-004 | — *(xoá phiên cục bộ)* | § 3.3 |
| **A5** | `SignedInShellViewModel#onStarted` | — | FR-107, US003, DEC-005, DEC-006, DEC-007 | — *(read-only; chỉ đổi trạng thái phiên trong bộ nhớ)* | § 3.2 |
| **A6** | `SignedInShellViewModel#onTabSelected` | — | FR-106, FR-109, FR-110, FR-111, FR-112, FR-113, FR-114, FR-115, FR-305, FR-306, US005, US006, US007, SM-002, BR-005, BR-006, DEC-008, DEC-009, DEC-010, DEC-012, DEC-013 | — *(read-only)* | § 3.3 ▸ **A6 mở rộng cho Awards và Kudos** |
| **A7** | `HomeViewModel` / `AwardsViewModel` / `KudosViewModel` *(planned, F005)* (bộ tải `BlockLoader`) → `AuthRepository#validateSession` | — | FR-108, US003, DEC-005, DEC-011 | — *(read-only; chỉ đổi trạng thái phiên trong bộ nhớ)* | § 3.2 |
| **A8** | `ShellToast#show` *(planned; thay `ComingSoonSnackbar#show`)* | — | FR-401, US008, BR-007, SM-003 | — *(read-only; chỉ trạng thái UI trong bộ nhớ)* | § 3.4 |

## 3. Actions

### 3.1 CAP-01 — Đăng nhập bằng Google @sun-asterisk.com

Luồng chạy hoàn toàn từ handler A1 trên máy, gọi Supabase Auth; A2 (hook chặn domain) đã gỡ nên không còn bước kiểm tra tài khoản ở server ngoài việc Supabase xác minh ID token. Sơ đồ đặt ở mức capability; các block bên dưới chỉ giữ dữ kiện. Nhánh lỗi mạng và lỗi chung không vẽ lại (xem DEC-001, DEC-003 trong A1).

> **Ghi chú (2026-12-01):** tên capability ở tiêu đề trên nhắc `@sun-asterisk.com` theo yêu cầu cũ; yêu cầu đó đã bị thay thế (clarifications.md của plan 261130-2228-login-screen, "requirement change by user") — mọi tài khoản Google đều đăng nhập được.

```mermaid
sequenceDiagram
    actor U as Sunner
    participant L as Màn Login
    participant G as Credential Manager
    participant S as Supabase Auth

    U->>L: Bấm LOGIN With Google
    L->>G: Mở bộ chọn tài khoản (mọi tài khoản Google trên máy)
    alt Người dùng huỷ
        G-->>L: Cancelled
        L->>L: Về idle, không báo lỗi
    else Chọn tài khoản
        G-->>L: Google ID token
        L->>S: Đổi ID token lấy phiên
        S-->>L: Phiên hợp lệ
    end
```

#### A1 · Bấm "LOGIN With Google"
UI · bấm nút (E06 của SCR001_Login) → `` `LoginViewModel#onLoginClick` ``
`FR-102` `FR-201` `FR-202` `FR-203` `FR-204` `US001` `US002` · `SCR001_Login` · `SM-001` `INT-001` `INT-002`

**Who** · Người dùng (Sunner) chưa có phiên; không cần xác thực trước khi bấm.
**FE** · SCR001_Login hiển thị khung tĩnh (FR-201), nút đăng nhập (E06) với nhãn "LOGIN With Google" cố định ở mọi ngôn ngữ, biểu tượng spinner ở bên trái trong nút khi đang xử lý (nhãn và biểu tượng Google vẫn hiện) và một dòng lỗi chữ cam dưới nút (E07). Chuỗi hiển thị (trừ nhãn nút) lấy từ cơ chế bản địa hoá của F002_DisplayLanguage.
**Request** · không có request HTTP trực tiếp từ UI. Gửi tới Credential Manager: web client ID (đọc từ cấu hình cục bộ, § 4.6) và nonce đã băm SHA-256. Gửi tới Supabase Auth: provider `google` + Google ID token + nonce gốc (xem § 5.3, mục 2).
**BE** · `` `GoogleIdTokenProvider#getIdToken` `` (tên thiết kế `GoogleSignInClient`) — INT-001: lấy Google ID token từ bộ chọn tài khoản trên thiết bị *(§ 4.5)*. `` `AuthRepository#signInWithGoogle` `` (tên thiết kế `signInWithGoogleIdToken`) — INT-002: đổi ID token lấy phiên Supabase *(§ 4.5)*.
**Rule**
- *Luật giới hạn domain đã gỡ* (clarifications.md của plan 261130-2228-login-screen, "2026-12-01, requirement change by user"): mọi tài khoản Google đều đăng nhập được. Mã của luật này không dùng lại (xem functional-spec § 5).
- **BR-002 — Người dùng huỷ bộ chọn tài khoản không phải lỗi.** Kết quả Cancelled đưa SM-001 về `idle`, không đặt thông báo lỗi nào.
- **BR-003 — Đang đăng nhập thì bỏ qua mọi lần bấm nút.** Nút bị khoá khi SM-001 ở `loading`, nên không bao giờ có hai yêu cầu đồng thời (chống bấm đúp).
- DEC-001 · DEC-003 quyết định dòng lỗi nào hiện dưới nút (lỗi sai domain đã gỡ):

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-001** | render | lỗi do không có kết nối mạng (không gọi được Google hoặc Supabase) | dòng lỗi mạng, chữ cam dưới nút `android/app/src/main/java/com/thanhdnv/saa/auth/LoginViewModel.kt:45-54` |
| **DEC-003** | render | mọi lỗi còn lại (Credential Manager lỗi, Supabase lỗi không phân loại được) | dòng lỗi chung, chữ cam dưới nút `android/app/src/main/java/com/thanhdnv/saa/auth/LoginViewModel.kt:62-81` |

**Result** · thành công: Supabase Auth tạo hoặc cập nhật user và cấp phiên, SDK lưu phiên trên thiết bị, app điều hướng sang SCR002_Home (khung màn do F003_HomeEventOverview sở hữu) và thay SCR001_Login trong back stack nên Back không quay về Login (FR-102, FR-105). Thất bại: lưu loại lỗi (mạng / chung), hiển thị theo bảng DEC ở trên, nút dùng lại được. Trạng thái màn hình đi theo SM-001 (idle → loading → success | error | cancelled → idle, *§ 4.3*).
**Source:** `android/app/src/main/java/com/thanhdnv/saa/auth/LoginViewModel.kt:45-54` → `android/app/src/main/java/com/thanhdnv/saa/auth/LoginViewModel.kt:62-81`

---

#### A2 · Hook chặn email ngoài domain *(background, no FE)*
~~`hook · Supabase Auth` → `enforce_sunner_email_domain`~~

**Đã gỡ** (clarifications.md của plan 261130-2228-login-screen, "2026-12-01, requirement change by user"). Hook `before-user-created` và hàm `public.enforce_sunner_email_domain` bị xoá khỏi backend; Supabase không còn kiểm email hay claim `hd` của tài khoản Google, nên không còn kết quả từ chối HTTP 403 `DOMAIN_NOT_ALLOWED`. Mã A2 và các mã domain liên quan (xem functional-spec § 4–5) không dùng lại; các A còn lại giữ nguyên số.

### 3.2 CAP-02 — Khôi phục và kiểm tra phiên

Ba thread cùng giữ cho phiên đúng với trạng thái máy chủ: A3 chọn màn khi mở app và xử lý kết quả "phiên bị từ chối"; A5 phát hiện việc bị từ chối mỗi lần app quay lại foreground; A7 phát hiện việc bị từ chối khi Home hoặc Awards tải dữ liệu và nhận 401. A5 và A7 chỉ chuyển trạng thái phiên sang "bị từ chối"; A3 hiện hộp thoại và chỉ xoá phiên sau khi bấm OK (cùng cơ chế xoá trì hoãn cho cả hai nguồn).

#### A3 · Chọn màn khởi động theo phiên đã lưu và xử lý phiên bị từ chối
UI · app khởi động, hoặc phiên bị từ chối khi đang dùng → `` `AppRootViewModel#uiState` `` (tên thiết kế `AuthGate#resolveStartDestination`)
`FR-101` `FR-104` `FR-105` `US003` · `SCR001_Login` `SCR002_Home` `SCR003_Profile` và SCR004_Awards, SCR005_Kudos

**Who** · Sunner, mọi lần mở app; không cần phiên trước đó.
**FE** · không có màn riêng; điều hướng khởi động mở SCR002_Home (khi có phiên) hoặc SCR001_Login (khi không), và Login với các màn đã đăng nhập thay nhau trong back stack nên Back không quay về màn trước (FR-105). Khi phiên bị từ chối lúc đang dùng, hộp thoại phiên hết hạn (E04 của SCR003_Profile, một nút OK, chữ theo ngôn ngữ đang chọn) hiện đè lên màn đang mở — SCR002_Home, SCR004_Awards, SCR005_Kudos *(planned)* hoặc SCR003_Profile — và chưa chuyển màn; hộp thoại do lớp vỏ đã đăng nhập vẽ nên cả bốn màn dùng chung một cái. Bấm OK thì chuyển sang SCR001_Login. Màn chờ trong lúc khởi tạo phiên: xem § 5.3, mục 7.
**BE** · `` `AuthRepository#sessionState` `` (tên thiết kế `currentSession`) phát phiên Supabase đã lưu trên thiết bị; SDK tự nạp và làm mới phiên. Phiên đã lưu mà không làm mới được vì mất mạng vẫn tính là có phiên (vào Home). `AppRootViewModel` (≈ `AuthGate`) suy ra màn gốc từ trạng thái phiên (`Loading`, `Login`, `SignedIn(email, showSessionExpired)`); khi máy chủ từ chối phiên thì `showSessionExpired = true` và lớp vỏ đã đăng nhập vẽ hộp thoại; chỉ khi người dùng bấm OK mới xoá phiên cục bộ (`AuthRepository#acknowledgeSessionRejection`, qua `SignedInShellViewModel#onSessionExpiredOk`) và `AppRoot` tự chuyển về Login (FR-104).
**Rule** · DEC-004 quyết định màn khởi động, DEC-005 quyết định khi phiên bị từ chối lúc đang dùng; BR-004 quyết định hộp thoại nào thắng khi hai hộp thoại cùng đủ điều kiện hiện:

- **BR-004 — Hộp thoại phiên hết hạn thắng hộp thoại xác nhận đăng xuất.** Khi phiên đã bị từ chối thì xác nhận đăng xuất vô nghĩa, nên chỉ hộp thoại phiên hết hạn được vẽ; bấm OK thì phiên bị xoá và về Login. *(§ 4.4)*

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-004** | flow | có phiên Supabase đã lưu (kể cả khi không có mạng để làm mới) | vào thẳng SCR002_Home, bỏ qua SCR001_Login (luôn mở tab Home, kể cả khi lần trước app bị tắt lúc đang ở Profile); không có phiên thì hiện SCR001_Login. Đã chốt trong clarifications.md của plan 261130-2228-login-screen (Session 2026-12-01) `android/app/src/main/java/com/thanhdnv/saa/ui/navigation/AppRootViewModel.kt:28-50` |
| **DEC-005** | flow | máy chủ từ chối phiên khi đang dùng app (hết hạn hoặc bị thu hồi — kết luận từ A5 theo DEC-006, hoặc từ A7 theo DEC-011) | hộp thoại thông báo hiện ra đè lên Home, Awards, Kudos hoặc Profile (một nút OK), chưa chuyển màn; bấm OK thì phiên bị xoá, app chuyển sang SCR001_Login và các màn đã đăng nhập rời khỏi back stack; mất mạng đơn thuần không bị coi là từ chối. Đã chốt trong clarifications.md của plan 261130-2228-login-screen (Session 2026-12-01, dòng "Rest Point 1.5b revision"); phạm vi mở rộng sang Profile theo clarifications.md của plan home-screen, dòng "Rest Point 1.5a"; sang Awards theo clarifications.md của plan awards-screen, Session 2026-12-03; sang Kudos *(planned)* theo hàng F001 của feature-list.md của plan kudos-screen `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:125-132` |

**Result** · khi khởi động: read-only — **không ghi dữ liệu**, chỉ điều hướng. Khi phiên bị từ chối (DEC-005): hiện hộp thoại thông báo; sau khi bấm OK thì xoá phiên lưu trên thiết bị rồi điều hướng về SCR001_Login; không ghi bảng nào của app.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/navigation/AppRootViewModel.kt:28-50` → `android/app/src/main/java/com/thanhdnv/saa/ui/navigation/AppRoot.kt:22-34` → `android/app/src/main/java/com/thanhdnv/saa/auth/SupabaseAuthRepository.kt:173-181`

---

#### A5 · Kiểm tra phiên mỗi lần app quay lại foreground
UI · app vào foreground khi đã đăng nhập (không có thao tác của người dùng) → `` `SignedInShellViewModel#onStarted` ``
`FR-107` `US003` · `SCR002_Home` `SCR003_Profile` và SCR004_Awards, SCR005_Kudos

**Who** · Sunner đang có phiên, ở Home, Awards, Kudos hoặc Profile; không cần thao tác nào.
**FE** · không có phần tử riêng: lần kiểm chạy ngầm, không spinner, không lỗi. Chỉ khi có kết luận "bị từ chối" thì hộp thoại phiên hết hạn của A3 hiện lên. Kiểm tra gắn với vòng đời foreground của lớp vỏ đã đăng nhập, không gắn với một màn: tab nào đang mở cũng được kiểm đúng một lần cho mỗi lần quay lại app (kể cả Awards và Kudos *(planned)*: kiểm phiên nằm ở lớp vỏ nên tab mới không cần mã riêng) (đã thay `HomeViewModel#onStarted`, trước đây chỉ chạy khi Home ở foreground). Đổi tab không kích hoạt kiểm phiên (đã chốt, clarifications.md của plan này, "Remaining defaults" mục 6).
**BE** · `SignedInShellRoute` gọi `onStarted` trong `LifecycleStartEffect` (mỗi lần lớp vỏ START, không gọi khi đổi tab); `` `AuthRepository#validateSession` `` hỏi máy chủ phiên còn hợp lệ không, một lần tại một thời điểm; chi tiết quy tắc kết luận ở § 5.3, mục 9. Không bao giờ ném lỗi ra ngoài trừ việc huỷ coroutine.
**Rule** · DEC-006 và DEC-007 chia kết quả lần kiểm thành "bị từ chối" và "không kết luận":

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-006** | flow | máy chủ nêu rõ phiên đã bị thu hồi (phiên không còn, người dùng bị khoá hoặc không còn, token làm mới không còn dùng được) hoặc từ chối cả token truy cập lẫn token làm mới bằng mã 4xx trừ 408 và 429 | trạng thái phiên thành "bị từ chối"; hộp thoại phiên hết hạn hiện (DEC-005) `android/app/src/main/java/com/thanhdnv/saa/auth/SessionRejectionRules.kt:8-33` |
| **DEC-007** | flow | không kết luận được: mất mạng hoặc quá thời gian, lỗi máy chủ 5xx, 408, 429, lỗi không rõ, chưa nạp xong phiên trong 10 giây, hoặc token truy cập đã quá hạn (việc làm mới sẽ quyết định) | không có gì thay đổi trên màn; phiên giữ nguyên, kiểm lại ở lần quay lại sau `android/app/src/main/java/com/thanhdnv/saa/auth/SupabaseAuthRepository.kt:100-152` |

**Result** · read-only — **không ghi dữ liệu**: chỉ có thể chuyển trạng thái phiên trong bộ nhớ sang "bị từ chối"; dữ liệu phiên trên thiết bị chỉ bị xoá sau khi bấm OK (A3), kể cả nếu app bị tắt giữa chừng thì lần mở sau gặp lại hộp thoại.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellViewModel.kt:84-90` → `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:63-66` → `android/app/src/main/java/com/thanhdnv/saa/auth/SupabaseAuthRepository.kt:79-152`

*Không vẽ sơ đồ: không ghi bảng nào, một cuộc gọi đồng bộ tới SDK, nhánh chỉ có hai kết quả (bảng DEC ở trên).*

#### A7 · Phiên bị từ chối khi Home, Awards hoặc Kudos tải dữ liệu (401)
UI · Home tải bảng `event` hoặc `awards` (hoặc Awards tải bảng `awards` kèm `award_prizes`, bộ tải của F004; hoặc Kudos tải các khối dữ liệu của F005 *(planned)*; lần ghi tim của F006 không thuộc đường này) và Supabase trả 401 (lúc vào lớp vỏ đã đăng nhập hoặc lần mở đầu của tab Awards, khi kéo để tải lại, hoặc khi bấm Thử lại) → `` `HomeViewModel` `` hoặc `` `AwardsViewModel` `` → `` `AuthRepository#validateSession` ``
`FR-108` `US003` · `SCR002_Home` `SCR003_Profile` và SCR004_Awards, SCR005_Kudos

**Who** · Sunner đang có phiên, ở Home, Awards, Kudos hoặc Profile; không cần thao tác riêng.
**FE** · khối dữ liệu của Home (do F003_HomeEventOverview và F004_AwardCatalog vẽ) **không** hiện popup lỗi hay gợi ý lỗi riêng cho kết quả 401; thay vào đó hộp thoại phiên hết hạn của A3 hiện đè lên màn đang mở (Home, Awards, Kudos hoặc Profile, nếu Sunner đã chuyển tab trong lúc chờ tải). Lỗi khác 401, và 401 mà phiên chưa bị xác nhận là bị từ chối, vẫn do F003 xử lý bằng popup "Đóng / Thử lại" của nó. Trên Awards cùng quy tắc: lỗi khác 401 hoặc 401 chưa xác nhận do F004 xử lý bằng popup Close/Retry riêng của Awards; lỗi `event` của Home không ảnh hưởng Awards vì hai tab tải riêng.
**BE** · không có API 401 riêng ở lớp vỏ. Repository của F003 và F004 trả `LoadResult.Unauthorized` khi HTTP 401; `HomeViewModel` (`BlockLoader`) khi đó gọi `AuthRepository#validateSession` — đúng đường và bộ lọc của A5 (`SessionRejectionRules`) — và chỉ khi trạng thái phiên thành `Rejected` thì khối sang `BlockState.SessionRejected` (không popup lỗi); không thì là lỗi thường. Hai khối cùng 401 dùng lại kết quả của khối đầu. Chi tiết: § 5.3, mục 11. Bộ tải của Awards (`AwardsViewModel`, F004) gọi `validateSession` theo cùng cách qua cùng `BlockLoader` (`AwardsViewModel#isSessionRejected`); F001 không thêm mã cho nhánh này; bộ tải của Kudos (`KudosViewModel`, F005 — *planned*, chưa có mã) sẽ gọi `validateSession` cùng cách qua cùng `BlockLoader`. Các nơi dừng sớm khi phiên đã là `Rejected` (không hỏi máy chủ lần nữa), và `SupabaseAuthRepository#validateCurrentSession` cũng thoát ngay khi phán quyết từ chối đã đặt (giữ đến khi bấm OK hoặc đăng xuất xoá). Trước mỗi yêu cầu dữ liệu, bộ tải chờ `AuthRepository#awaitSessionReady` (tối đa 3 giây, `SESSION_READY_WAIT`): `true` chỉ khi SDK đã nạp xong phiên và đang `Authenticated`; không thì yêu cầu không được gửi và lần tải thất bại như lỗi mạng (popup Đóng/Thử lại). Lý do: `sessionState` đã báo `SignedIn` trong lúc SDK còn nạp phiên, và yêu cầu gửi lúc đó không mang token, nên PostgREST trả `200 []` như với `anon` và bị đọc nhầm thành dữ liệu rỗng (lỗi cold start C-1).
**Rule** · DEC-011 quyết định kết quả của một phản hồi 401 khi tải dữ liệu:

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-011** | flow | Supabase trả 401 cho yêu cầu tải `event` hoặc `awards` của Home (hoặc `awards` của Awards, F004; hoặc một khối của Kudos, F005 — *planned*) **và** `validateSession` xác nhận phiên bị từ chối (DEC-006) | hộp thoại phiên hết hạn hiện đè lên màn đang mở (DEC-005); khối dữ liệu không báo lỗi riêng; chỉ có nút OK, bấm OK thì phiên bị xoá và về SCR001_Login. Đã chốt trong clarifications.md của plan này, "Session 2026-12-02 (spec gaps, Stage 1.5 Step 3)", dòng 401, thu hẹp ở dòng "401 during event/awards load" (chỉ khi phiên thành `Rejected`; chưa xác nhận thì popup lỗi thường) `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:118-123` |

**Result** · read-only — **không ghi dữ liệu**: chỉ chuyển trạng thái phiên trong bộ nhớ sang "bị từ chối"; dữ liệu phiên trên thiết bị chỉ bị xoá sau khi bấm OK (A3), cùng ngữ nghĩa xoá trì hoãn như A5 — tắt app giữa chừng thì lần mở sau gặp lại hộp thoại.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:118-123` → `android/app/src/main/java/com/thanhdnv/saa/home/BlockLoader.kt:30-44` → `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsViewModel.kt:103-108` → `android/app/src/main/java/com/thanhdnv/saa/auth/SupabaseAuthRepository.kt:93-98` → `android/app/src/main/java/com/thanhdnv/saa/content/LoadResult.kt:17-30`

*Không vẽ sơ đồ: không ghi bảng nào, một nhánh quyết định (bảng DEC ở trên).*

### 3.3 CAP-03 — Chuyển tab của vỏ, Profile tạm và đăng xuất

Logout không còn ở Home. Sunner chuyển sang Profile bằng thanh tab dưới (A6) rồi đăng xuất ở đó (A4). Hai action dùng chung một lớp vỏ đã đăng nhập (header + thanh tab dưới của F003_HomeEventOverview; ô chọn ngôn ngữ của F002_DisplayLanguage) và dùng chung hộp thoại phiên hết hạn với A3. Từ plan awards-screen, A6 còn chuyển sang tab Awards và giữ giải đang chọn cùng vị trí cuộn của Awards suốt phiên. Từ plan kudos-screen *(planned)*, A6 còn chuyển sang tab Kudos (kể cả từ các lối vào của Home và Awards) và giữ trạng thái đang xem của Kudos suốt phiên; A8 (§ 3.4) thay chỗ hiện "Sắp ra mắt" bằng toast chung.

#### A4 · Bấm Logout trên Profile tạm
UI · bấm nút Logout (E02 của SCR003_Profile), rồi xác nhận ở hộp thoại (E03) → `` `SignedInShellViewModel#onLogoutClick` `` rồi `` `onLogoutConfirm` ``
`FR-103` `FR-105` `FR-301` `FR-302` `FR-303` `FR-304` `US004` · `SCR003_Profile`

**Who** · Sunner đang có phiên.
**FE** · SCR003_Profile hiển thị email của tài khoản đang đăng nhập (E01, lấy từ phiên hiện tại; rỗng thì hiện dấu gạch) và nút Logout (E02). Bấm Logout thì hiện hộp thoại xác nhận (E03) trước khi đăng xuất; Huỷ đóng hộp thoại và ở lại Profile. Trong lúc đăng xuất đang chạy, nút Logout khoá nên bấm lặp bị bỏ qua. Chuỗi hiển thị (cả hộp thoại) theo ngôn ngữ đang chọn của F002_DisplayLanguage.
**BE** · `` `AuthRepository#signOut` `` kết thúc phiên Supabase khi gọi được máy chủ, và luôn xoá phiên lưu trên thiết bị (kể cả khi mất mạng); sau đó gọi `clearCredentialState()` của Credential Manager (§ 5.3, mục 6). Chỉ gọi sau khi người dùng xác nhận ở hộp thoại (FR-304). Lệnh này chạy trong `withContext(NonCancellable)` nên chạy hết dù `SignedInShellViewModel` bị huỷ giữa chừng (ví dụ Back ngay sau khi xác nhận), nên đăng xuất đã xác nhận không bao giờ dở dang.
**Rule** · hộp thoại nào hiện khi cả hai cùng đủ điều kiện do BR-004 quyết định:

- **BR-004 — Hộp thoại phiên hết hạn thắng hộp thoại xác nhận đăng xuất.** Nếu phiên bị từ chối khi hộp thoại xác nhận đang mở thì chỉ hộp thoại phiên hết hạn được vẽ; bấm OK thì phiên bị xoá và về Login, trạng thái đăng xuất đang chờ bị bỏ. *(§ 4.4)*

**Result** · xác nhận: phiên bị xoá, app điều hướng về SCR001_Login và các màn đã đăng nhập rời khỏi back stack (FR-105); mở lại app thì A3 đưa tới SCR001_Login. Huỷ: không đổi gì, ở lại SCR003_Profile. Không ghi bảng nào của app.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellViewModel.kt:71-110` → `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ProfileScreen.kt:25-55` → `android/app/src/main/java/com/thanhdnv/saa/auth/SupabaseAuthRepository.kt:154-171`

---

#### A6 · Chuyển giữa Home, Awards, Kudos và Profile bằng thanh tab dưới và nút Back
UI · bấm một tab trên thanh tab dưới của SCR002_Home, SCR004_Awards hoặc SCR003_Profile (E09–E12 của SCR003_Profile), hoặc bấm Back hệ thống; hai điểm vào Awards từ Home (nút ABOUT AWARD, nút "Chi tiết" của thẻ giải) cũng chuyển sang tab Awards; *(planned)* bốn điểm vào Kudos (nút nổi "S", "Chi tiết" của khối Kudos và ABOUT KUDOS trên Home, "Chi tiết" của khối Kudos trên Awards) cũng chuyển sang tab Kudos qua `openKudos` → `` `SignedInShellViewModel#onTabSelected` `` và `` `SignedInShellViewModel#onBack` ``
`FR-106` `FR-109` `FR-110` `FR-111` `FR-112` `FR-113` `FR-114` `FR-115` `FR-305` `FR-306` `US005` `US006` `US007` · `SCR002_Home` `SCR003_Profile` · `SM-002`

**Who** · Sunner đang có phiên.
**FE** · thanh tab dưới có bốn tab: SAA 2025, Awards, Kudos, Profile (nhãn tiếng Anh giữ nguyên ở cả ba ngôn ngữ — clarifications.md của plan home-screen, mục English labels); header có tìm kiếm và chuông. Cả hai dùng chung giữa SCR002_Home, Awards, Kudos *(planned)* và SCR003_Profile (UI do F003_HomeEventOverview sở hữu; ô chọn ngôn ngữ trong header do F002_DisplayLanguage); F001 sở hữu lớp vỏ và tab đang chọn. Trên Profile thì tab Profile đang chọn; trên Awards thì tab Awards đang chọn. Hiện nay bấm một đích chưa có (Kudos, tìm kiếm, chuông) thì hiện snackbar "Sắp ra mắt" của F003 (E13 của SCR003_Profile), bấm lặp không xếp chồng; tab Awards không còn báo "Sắp ra mắt" mà mở Awards. *Planned (plan kudos-screen):* tab Kudos cũng mở Kudos (SCR005_Kudos, F005, tab Kudos sáng) và chỉ còn tìm kiếm, chuông hiện "Sắp ra mắt", qua chỗ hiện toast chung (A8). Profile không có nút nổi (FAB) — đã chốt; Awards cũng không có (nút nổi chỉ ở Home, theo thiết kế Awards); Kudos cũng không có (thiết kế iOS không có nút nổi; ô "Hôm nay, bạn muốn gửi kudos đến ai?" thay vai cây bút; bấm thì mở màn Viết Kudo của F007).
**BE** · `SignedInShellViewModel` giữ tab đang chọn (SM-002, `SelectedTab { Home, Awards, Profile }`); `SignedInShellRoute` gắn `BackHandler(enabled = !onHome)` gọi `onBack` (tên cũ `onBackFromProfile`), còn ở Home thì để Back hệ thống thoát app. Thanh tab dưới đổi `BottomTab` sang `SelectedTab` bằng `ShellTabMapping` (`BottomTab.destination()`; hiện nay Kudos không có đích nên hiện snackbar — *planned*: có đích `SelectedTab.Kudos`; bấm lại tab đang chọn thì chọn lại chính nó, không đổi gì). Nút tìm kiếm, chuông (và hiện nay cả Kudos) không gọi ViewModel: route hiện snackbar trực tiếp. Đổi tab hay Back không chạm `AuthRepository`. Tab chỉ nằm trong bộ nhớ, không lưu xuống máy; mỗi lần đăng nhập xong hoặc mở app có phiên đều bắt đầu ở Home. Dữ liệu Home và vị trí cuộn được giữ khi qua lại giữa các tab (không tải lại), việc đó do F003 đảm bảo.
*Awards (plan awards-screen, đã giao):* (a) `SelectedTab` có thêm `Awards`; `SignedInShellRoute` đánh dấu tab sáng qua `ShellTabMapping`, còn thân từng tab nằm ở `SignedInShellTabBody` (tách để `SignedInShellRoute` dưới 200 dòng). (b) `BackHandler(enabled = !onHome)` bao cả Awards nên Back trên Awards về Home; `onBackFromProfile` đã đổi tên thành `onBack`. (c) Giải đang chọn nằm trong `AwardsViewModel` (`AwardsState.selection`, phạm vi Activity), không nằm trong `SignedInShellViewModel`, và tự đặt về giải đầu khi phiên thành `SignedOut` (`Rejected` thì giữ); vị trí cuộn của Awards (`awardsScroll`) nâng ra khỏi thân tab như `homeScroll` và mất cùng vỏ khi đăng xuất. Hai điểm vào từ Home (ABOUT AWARD, "Chi tiết" của thẻ giải) đi qua một lambda `openAwards` ở `SignedInShellRoute`: `AwardsViewModel#openAt(awardId)` rồi `SignedInShellViewModel#onTabSelected(Awards)`. (d) F001 không tải dữ liệu: Awards tự tải ở lần mở đầu tiên của tab trong phiên (`AwardsViewModel#onOpened`, F004); đổi tab không tải lại.
*Kudos (plan kudos-screen, **planned** — chưa có mã, nên không có dòng Source):* (a) `SelectedTab` thêm `Kudos`; `BottomTab.destination()` đổi `BottomTab.Kudos` từ không có đích sang `SelectedTab.Kudos` và `SelectedTab.bottomTab()` thêm nhánh ngược lại nên tab Kudos sáng khi Kudos hiện; bấm lại tab đang chọn vẫn chọn lại chính nó (no-op, D017). (b) `BackHandler(enabled = !onHome)` đã bao mọi tab ngoài Home nên Back trên Kudos về Home mà không đổi mã; dropdown lọc đang mở tự nhận Back trước (F005). (c) vị trí cuộn của Kudos (`kudosScroll`) nâng ra khỏi thân tab như `homeScroll` và `awardsScroll` và mất cùng vỏ khi đăng xuất; ba trạng thái cuộn gom vào một đối tượng để `SignedInShellTabBody` (đã 13 tham số) không thêm tham số; bộ lọc và trang carousel nằm trong `KudosViewModel` (F005, phạm vi Activity), tự đặt lại khi phiên thành `SignedOut` (`Rejected` thì giữ), cùng cách `AwardsViewModel`. (d) các lối vào — nút nổi "S", "Chi tiết" của khối Kudos và ABOUT KUDOS trên Home, "Chi tiết" của khối Kudos trên Awards — đi qua một lambda `openKudos` ở `SignedInShellRoute` (cùng kiểu `openAwards`): đặt `kudosScroll` về đầu trang rồi gọi `SignedInShellViewModel#onTabSelected(Kudos)`; không chạm bộ lọc. (e) F001 không tải dữ liệu: Kudos tự tải ở lần mở đầu tiên của tab trong phiên (F005); đổi tab không tải lại.
**Rule** · DEC-008, DEC-009, DEC-012 và DEC-013 quyết định kết quả của một lần bấm tab; DEC-010 quyết định kết quả của Back; BR-005 và BR-006 quyết định vòng đời lựa chọn trong Awards và trạng thái đang xem của Kudos:

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-008** | interaction | Sunner đang ở SCR002_Home và bấm tab Profile | mở SCR003_Profile, tab Profile sáng `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:79-90` |
| **DEC-009** | interaction | Sunner đang ở SCR003_Profile và bấm một tab | SAA 2025: về SCR002_Home; Awards: mở Awards, tab Awards sáng (DEC-012); Kudos: mở Kudos, tab Kudos sáng (DEC-013, *planned* — hiện nay hiện snackbar); nút tìm kiếm, chuông ở header: hiện snackbar "Sắp ra mắt" (sau plan kudos-screen: toast chung, A8), ở lại Profile; Profile (đang chọn): không làm gì `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:79-90` |
| **DEC-012** | interaction | Sunner ở Home hoặc Profile bấm tab Awards, hoặc dùng điểm vào ABOUT AWARD / "Chi tiết" của thẻ giải trên Home; hoặc bấm lại tab Awards khi đang ở Awards | mở Awards, tab Awards sáng, không còn snackbar; giải đang chọn và vị trí cuộn theo BR-005 (qua tab bar: giữ; qua điểm vào: F004 đặt giải và cuộn lên đầu); bấm lại tab Awards khi đang ở Awards: không làm gì (đã chốt, D016). Đã chốt ở clarifications.md của plan awards-screen, Session 2026-12-03, dòng "Which entry points open the Awards screen" | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ShellTabMapping.kt:6-11`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:56-60`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:79-90` |
| **DEC-013** | interaction | *(planned)* Sunner ở Home, Awards hoặc Profile bấm tab Kudos, hoặc dùng nút nổi "S" / ABOUT KUDOS / "Chi tiết" của khối Kudos (Home, Awards); hoặc bấm lại tab Kudos khi đang ở Kudos | mở Kudos, tab Kudos sáng, không còn snackbar; qua tab bar: giữ vị trí cuộn, bộ lọc, trang carousel (BR-006); qua lối vào: cuộn lên đầu, giữ bộ lọc và trang carousel, toast đang hiện không bị ẩn; bấm lại tab Kudos khi đang ở Kudos: không làm gì (D017). Đã chốt ở clarifications.md của plan kudos-screen, Session 2026-12-09 (Rest Point 1) | TBD |

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-010** | interaction | Sunner bấm Back hệ thống ở lớp vỏ đã đăng nhập | ở SCR003_Profile: về SCR002_Home (tab Home); ở Awards: về SCR002_Home, cùng quy tắc với Profile; ở Kudos: về SCR002_Home (*planned*, D017); ở SCR002_Home: thoát app (không có back stack giữa Login và lớp vỏ, FR-105). Đã chốt trong clarifications.md của plan home-screen, dòng "System Back on the temporary Profile", và của plan awards-screen, Session 2026-12-03, dòng "Selected award + scroll on tab switch" `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:67` |

- **BR-005 — Giải đang chọn và vị trí cuộn của Awards sống suốt phiên.** Chuyển qua lại Home ↔ Awards ↔ Profile giữ nguyên cả hai; điểm vào "Chi tiết" / ABOUT AWARD ghi đè (F004). Đặt lại về giải đầu tiên và đầu trang khi phiên kết thúc — đăng xuất (A4), bấm OK ở hộp thoại phiên hết hạn (A3) hoặc khởi động lại app. Phiên chuyển `SignedIn` ↔ `Rejected` vẫn ở trong vỏ, nên lúc hộp thoại hết hạn đang hiện thì lựa chọn chưa bị đặt lại. Không lưu xuống máy. Giải đang chọn nằm ở `AwardsViewModel` (đặt lại khi phiên thành `SignedOut`), vị trí cuộn ở `awardsScroll` của `SignedInShellRoute` (mất cùng vỏ).
- **BR-006 — Trạng thái đang xem của Kudos sống suốt phiên** *(planned — chưa có mã)*. Vị trí cuộn (`kudosScroll`), bộ lọc đang chọn và trang carousel giữ nguyên khi qua lại Home ↔ Awards ↔ Kudos ↔ Profile bằng thanh tab; các lối vào (`openKudos`) chỉ đặt vị trí cuộn về đầu trang, giữ bộ lọc và trang carousel. Đặt lại (không bộ lọc, trang đầu, đầu trang) khi phiên kết thúc — đăng xuất (A4), bấm OK ở hộp thoại phiên hết hạn (A3) hoặc khởi động lại app; `Rejected` ↔ `SignedIn` vẫn ở trong vỏ nên lúc hộp thoại hiện thì chưa đặt lại. Không lưu xuống máy. Bộ lọc và trang carousel nằm ở `KudosViewModel` (F005, phạm vi Activity, tự đặt lại khi phiên thành `SignedOut`); vị trí cuộn nằm ở vỏ, mất cùng vỏ.

**Result** · read-only — **không ghi dữ liệu**, chỉ đổi tab đang chọn trong bộ nhớ (SM-002, *§ 4.3*); thêm giữ hoặc đặt lại giải đang chọn và vị trí cuộn của Awards trong bộ nhớ (BR-005) và, *planned*, trạng thái đang xem của Kudos (BR-006). Không gọi mạng, không kiểm phiên (kiểm phiên chỉ theo foreground — A5).
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellViewModel.kt:63-69` → `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:67-90`

*Không vẽ sơ đồ: không ghi bảng nào, một thao tác đồng bộ đổi trạng thái UI.*

### 3.4 CAP-04 — Toast chung của vỏ

Hiện nay vỏ có `ComingSoonSnackbar`, chỉ phục vụ "Sắp ra mắt" và bỏ qua mọi lần bấm khi một snackbar đang hiện. Plan kudos-screen cần cùng chỗ hiện đó cho xác nhận Copy Link (F005) và lỗi thả tim (F006), nên khái quát thành một toast chung; nếu giữ quy tắc "bỏ qua khi đang hiện" thì toast mới khác nội dung bị rơi. Trạng thái của chỗ hiện đi theo SM-003 (§ 4.3).

#### A8 · Hiện toast chung của vỏ *(planned)*
UI · một thao tác sinh thông báo ngắn: bấm đích chưa có (tìm kiếm, chuông, các nút dẫn tới màn chưa làm), Copy Link (F005), thả tim lỗi (F006) → `` `ShellToast#show` `` *(planned; thay `ComingSoonSnackbar#show`)*
`FR-401` `US008` · `SM-003`

**Who** · Sunner đang có phiên, ở bất kỳ tab nào.
**FE** · một toast ngắn ở dưới màn (hiện là Material Snackbar, host trong `Scaffold` của vỏ nên hiện trên mọi tab), không có nút hành động. Chữ do nơi gọi chốt tại lúc yêu cầu theo ngôn ngữ đang chọn; đổi ngôn ngữ sau đó không đổi chữ toast đã hiện.
**BE** · hiện nay `ComingSoonSnackbar` giữ `SnackbarHostState` và một cờ `showing` đặt đồng bộ ngay tại lần bấm; `SignedInShellRoute` tạo một thể hiện, và `showComingSoon` gọi vào nó cho tìm kiếm, chuông, nút nổi và thân tab. *Planned:* đổi tên và khái quát thành `ShellToast` (`rememberShellToast`), cùng một thể hiện do `SignedInShellRoute` tạo và truyền xuống thân tab; F005 (Copy Link) và F006 (lỗi tim) gọi `show(message)` qua đúng thể hiện này, không tạo host riêng.
**Rule** · BR-007 quyết định khi có yêu cầu đến lúc một toast đang hiện:

- **BR-007 — Mỗi toast được yêu cầu đều được hiện; mới nhất thắng.** *(đã chốt ở D019)* Quy tắc hiện nay (cờ `showing`: bấm khi đang hiện thì bỏ qua) làm rơi toast mới có nội dung khác khi "Sắp ra mắt" đang hiện. Quy tắc mới: (1) yêu cầu cùng nội dung với toast đang hiện: bỏ qua, không chồng, không đặt lại thời gian hiện; (2) yêu cầu khác nội dung: đóng toast đang hiện ngay rồi hiện toast mới với thời gian hiện mặc định (ngắn); (3) không xếp hàng chờ. Giá trị "đang hiện" đặt đồng bộ ngay tại lần yêu cầu (như cờ `showing` hiện nay) nên hai yêu cầu trong cùng một khung hình không làm lọt cả hai. Toast chỉ sống trong bộ nhớ của vỏ: đăng xuất thì biến mất cùng vỏ.

**Result** · read-only — **không ghi dữ liệu**: chỉ đổi trạng thái UI trong bộ nhớ (SM-003, *§ 4.3*). Không gọi mạng, không chạm `AuthRepository`.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ComingSoonSnackbar.kt:18-33` → `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:53-55`

*Source trỏ tới mã hiện có sẽ được khái quát; hành vi mới của A8 chưa có mã. Không vẽ sơ đồ: không ghi bảng nào, một thao tác đồng bộ đổi trạng thái UI (sơ đồ trạng thái ở SM-003).*

### 3.5 Edge cases

| Action | Scenario | Behavior |
|---|---|---|
| A1 | Bấm nút hai lần liên tiếp | Lần hai bị bỏ qua vì nút khoá khi SM-001 ở `loading` (BR-003) |
| A1 | Mất mạng khi gọi Google hoặc Supabase | SM-001 về trạng thái lỗi mạng, hiện dòng lỗi mạng (DEC-001); bấm lại được |
| A1 | Chọn Gmail cá nhân hoặc tài khoản Workspace bất kỳ | Đăng nhập như mọi tài khoản Google khác và vào Home; không có kiểm tra domain |
| A1 | Huỷ bộ chọn tài khoản | Về `idle`, không báo lỗi (BR-002) |
| A1 | Credential Manager trả lỗi cấu hình (ví dụ chưa điền client ID) | Coi là lỗi chung (DEC-003) |
| A1 | Xoay màn hình khi đang `loading` | Giữ trạng thái `loading`, không gửi lại yêu cầu (trạng thái nằm ở ViewModel) |
| A3 | Có phiên lưu nhưng không làm mới được vì mất mạng | Vào Home bằng phiên đã lưu (D003 đã chốt trong functional-spec § 3) |
| A3 · A5 · A7 | Máy chủ từ chối phiên khi đang dùng app, ở Home | Hộp thoại phiên hết hạn đè lên Home (một nút OK); bấm OK thì xoá phiên cục bộ và về SCR001_Login (DEC-005) |
| A3 · A5 · A6 · A7 | Máy chủ từ chối phiên khi đang dùng app, ở Profile | Hộp thoại phiên hết hạn đè lên Profile; bấm OK thì xoá phiên và về SCR001_Login; lần đăng nhập sau mở lại ở tab Home (DEC-004) |
| A3 · A5 · A6 · A7 | Máy chủ từ chối phiên khi đang dùng app, ở Awards | Hộp thoại phiên hết hạn đè lên Awards; bấm OK thì xoá phiên, về SCR001_Login và đặt lại giải đang chọn (BR-005); lần đăng nhập sau mở ở tab Home |
| A3 · A5 · A6 · A7 | Máy chủ từ chối phiên khi đang dùng app, ở Kudos *(planned)* | Hộp thoại phiên hết hạn đè lên Kudos; bấm OK thì xoá phiên, về SCR001_Login và đặt lại trạng thái đang xem của Kudos (BR-006); lần đăng nhập sau mở ở tab Home |
| A3 | Khoá lưu phiên mất hẳn hoặc dữ liệu lưu hỏng (xem § 5.3, mục 5) | Coi như chưa có phiên: xoá dữ liệu hỏng, vào SCR001_Login, không hiện hộp thoại phiên hết hạn |
| A3 | Keystore tạm thời không đọc được (bận, bị khoá) khi mở app | Màn chờ giữ tối đa 6 lần thử (~7,75 giây), rồi vào SCR001_Login mà không xoá phiên; lần mở sau còn phiên |
| A3 | Thoát app khi hộp thoại phiên hết hạn đang hiện | Phiên chưa bị xoá; lần mở sau vẫn vào Home và gặp lại hộp thoại khi máy chủ từ chối phiên (đã xác nhận — clarifications.md của plan 261130-2228-login-screen) |
| A3 · A4 | Phiên bị từ chối khi hộp thoại xác nhận đăng xuất đang mở | Chỉ hộp thoại phiên hết hạn hiện (BR-004); bấm OK thì về Login, đăng xuất đang chờ bị bỏ |
| A5 | Quay lại app khi mất mạng | Không kết luận được (DEC-007): im lặng, giữ phiên, kiểm lại lần sau |
| A5 | Quay lại app khi đang ở Profile | Kiểm đúng một lần như ở Home; vẫn ở Profile nếu phiên còn hợp lệ |
| A5 | Quay lại app khi đang ở Awards | Kiểm đúng một lần như ở Home; vẫn ở Awards, giải đang chọn và vị trí cuộn không đổi nếu phiên còn hợp lệ |
| A5 | Quay lại app khi đang ở Kudos *(planned)* | Kiểm đúng một lần như ở Home; vẫn ở Kudos, bộ lọc, trang carousel và vị trí cuộn không đổi nếu phiên còn hợp lệ |
| A5 · A6 | Chuyển Home ↔ Awards ↔ Kudos ↔ Profile nhiều lần trong khi app ở foreground | Không gọi lại kiểm phiên; chỉ vòng đời foreground mới kích hoạt A5 (đã chốt) |
| A6 | Chuyển Awards → Home hoặc Profile → Awards nhiều lần | Giữ giải đang chọn và vị trí cuộn (BR-005); F001 không tải lại dữ liệu (F004 quyết định việc tải) |
| A4 · A6 | Đăng xuất rồi đăng nhập lại, rồi mở tab Awards | Vào Home; Awards hiện giải đầu tiên, đầu trang (BR-005) |
| A7 | Home tải `event` hoặc `awards` và Supabase trả 401 | `validateSession` xác nhận phiên bị từ chối: không popup lỗi dữ liệu, hộp thoại phiên hết hạn hiện (DEC-011), OK mới xoá phiên và về Login. Chưa xác nhận (token cũ làm mới được, mất mạng, token đã quá hạn): popup Đóng / Thử lại thường của F003 |
| A7 · A6 | Sunner đã chuyển sang Profile, Awards hoặc Kudos khi kết quả 401 của Home về tới | Hộp thoại phiên hết hạn hiện đè lên tab đang mở (DEC-011, DEC-005) |
| A7 | Awards tải `awards` và Supabase trả 401 (F004) | Cùng đường với Home: `validateSession` xác nhận từ chối thì hộp thoại phiên hết hạn (DEC-011); chưa xác nhận thì popup Close/Retry riêng của Awards |
| A7 | Cold start: phiên đã lưu chưa nạp xong khi Home hoặc Awards tải | `awaitSessionReady` chờ tối đa 3 giây rồi tải bình thường. Quá hạn hoặc không còn phiên: yêu cầu không được gửi, popup lỗi thường (Đóng / Thử lại) hiện; không phải hộp thoại phiên hết hạn, và không hiện nhầm "Chưa có giải thưởng" |
| A7 · A3 | Tắt app khi hộp thoại do 401 đang hiện | Phiên chưa bị xoá; lần mở sau lại tải dữ liệu hoặc kiểm phiên và gặp lại hộp thoại (cùng ngữ nghĩa xoá trì hoãn) |
| A1 · A3 · A4 | Bấm Back sau đăng nhập, đăng xuất hoặc bị đưa về Login | Không quay về màn trước vì Login và các màn đã đăng nhập thay nhau trong back stack (FR-105) |
| A6 | Bấm Back khi đang ở Profile | Về Home (FR-306, DEC-010) |
| A6 | Bấm Back khi đang ở Awards | Về Home (FR-110, DEC-010); Back tiếp ở Home thì thoát app |
| A6 | Bấm Back khi đang ở Kudos *(planned)* | Về Home (FR-113, DEC-010); Back tiếp ở Home thì thoát app; dropdown lọc đang mở thì Back đóng dropdown trước (F005) |
| A6 | Bấm Back khi đang ở Home | Thoát app (FR-105, DEC-010) |
| A6 | Bấm tab Profile khi đang ở Profile, hoặc bấm Awards/Kudos/tìm kiếm/chuông | Tab Profile: không làm gì; tab Awards: mở Awards (DEC-012); tab Kudos: mở Kudos (DEC-013, *planned* — hiện nay snackbar); tìm kiếm, chuông: snackbar "Sắp ra mắt", ở lại Profile (DEC-009) |
| A6 | Bấm lại tab Awards khi đang ở Awards | Không làm gì (đã chốt, D016) |
| A6 | Bấm tab Kudos ở Home, Awards hoặc Profile *(planned)* | Mở Kudos, tab Kudos sáng, không toast; giữ vị trí cuộn, bộ lọc, trang carousel của lần xem trước (DEC-013, BR-006) |
| A6 | Bấm lại tab Kudos khi đang ở Kudos *(planned)* | Không làm gì (D017) |
| A6 | Nút nổi "S", ABOUT KUDOS hoặc "Chi tiết" của khối Kudos (Home, Awards) *(planned)* | `openKudos`: cuộn lên đầu, mở Kudos, giữ bộ lọc (FR-115, BR-006) |
| A6 | Chuyển Kudos → Home, Awards hoặc Profile → Kudos nhiều lần *(planned)* | Giữ bộ lọc, trang carousel, vị trí cuộn (BR-006); F001 không tải lại dữ liệu (F005 quyết định việc tải) |
| A4 · A6 | Đăng xuất rồi đăng nhập lại, rồi mở tab Kudos *(planned)* | Vào Home; Kudos không bộ lọc, trang đầu, đầu trang (BR-006) |
| A6 | Tắt app khi đang ở Profile, Awards (hoặc Kudos) rồi mở lại | Vào Home (DEC-004; tab không lưu qua lần mở app); Awards bắt đầu ở giải đầu tiên (BR-005); Kudos không bộ lọc, ở đầu trang (BR-006, *planned*) |
| A4 | Bấm Huỷ ở hộp thoại xác nhận | Đóng hộp thoại, phiên giữ nguyên, ở lại SCR003_Profile |
| A4 | Logout khi mất mạng | Vẫn xoá phiên cục bộ và về SCR001_Login (D007 trong functional-spec § 3) |
| A4 | Bấm Logout liên tiếp khi đang đăng xuất | Chỉ chạy một lần; nút khoá trong lúc chạy |
| A4 | Phiên không có email | SCR003_Profile hiện dấu gạch ở chỗ email (E01) |
| A8 | Hai toast khác nội dung đến sát nhau (ví dụ lỗi thả tim rồi Copy Link) *(planned)* | Toast mới thay toast đang hiện ngay, không xếp hàng chờ (BR-007, D019) |
| A7 | Lần ghi tim (F006) trả 401 *(planned)* | Không vào đường 401 của A7: F006 chỉ hiện toast lỗi (qua A8), không hộp thoại phiên hết hạn (D021) |
| A8 | Cùng một toast đến khi nó đang hiện (bấm lặp "Sắp ra mắt") | Bỏ qua, không chồng, không đặt lại thời gian hiện (BR-007; giữ hành vi hiện tại cho trường hợp cùng nội dung) |
| A8 | Hai yêu cầu toast trong cùng một khung hình | Cờ "đang hiện" đặt đồng bộ tại lần yêu cầu nên không lọt cả hai (BR-007; giữ cơ chế của cờ `showing` hiện nay) |
| A8 | Đổi ngôn ngữ khi toast đang hiện | Toast đang hiện giữ chữ cũ; toast sau dùng ngôn ngữ mới (chữ chốt lúc yêu cầu) |
| A8 · A4 | Đăng xuất hoặc vỏ rời màn khi toast đang hiện | Toast biến mất cùng vỏ (host bị bỏ), cờ "đang hiện" về nghỉ |

## 4. Shared Foundation

### 4.1 Components

| Component | Responsibility | Used in | File |
|---|---|---|---|
| `LoginViewModel` | giữ SM-001, điều phối đăng nhập | A1 | `android/app/src/main/java/com/thanhdnv/saa/auth/LoginViewModel.kt` |
| `GoogleIdTokenProvider` *(tên thiết kế `GoogleSignInClient`)* | bọc Credential Manager (INT-001) | A1 | `android/app/src/main/java/com/thanhdnv/saa/auth/CredentialManagerGoogleIdTokenProvider.kt` |
| `AuthRepository` | bọc Supabase Auth: đổi ID token lấy phiên, đọc phiên, phát trạng thái phiên (kể cả khi bị từ chối), hỏi máy chủ phiên còn hợp lệ, đăng xuất, xoá phiên sau khi bấm OK, chờ phiên sẵn sàng trước mỗi yêu cầu dữ liệu (`awaitSessionReady`, tối đa 3 giây) (INT-002) | A1, A3, A4, A5, A7 | `android/app/src/main/java/com/thanhdnv/saa/auth/SupabaseAuthRepository.kt` |
| `AppRootViewModel` + `AppRoot` *(tên thiết kế `AuthGate`)* | suy ra màn gốc (`Loading`, `Login`, `SignedIn`) từ trạng thái phiên; `AppRoot` có slot `signedInContent` để `MainActivity` gắn vỏ đã đăng nhập; phiên bị từ chối thì giữ vỏ và bật `showSessionExpired` | A3 | `android/app/src/main/java/com/thanhdnv/saa/ui/navigation/AppRootViewModel.kt`, `android/app/src/main/java/com/thanhdnv/saa/ui/navigation/AppRoot.kt` |
| `SignedInShellViewModel` | trạng thái của lớp vỏ đã đăng nhập dùng chung cho Home, Awards và Profile (F001 sở hữu): kiểm phiên mỗi lần quay lại foreground (`onStarted`), xử lý OK của hộp thoại phiên hết hạn, giữ tab đang chọn (SM-002) và Back (`onBack`), Logout và hộp thoại xác nhận. Scope Activity nên sống qua lần đăng nhập, tự đưa tab về Home mỗi lần vào hoặc rời vỏ. Thay phần kiểm phiên, hộp thoại và Logout của `HomeViewModel` cũ. `SelectedTab { Home, Awards, Profile }` (*planned*: thêm `Kudos`); giải đang chọn của Awards không nằm ở đây mà ở `AwardsViewModel` (F004), tự đặt lại khi phiên thành `SignedOut` | A3, A4, A5, A6 | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellViewModel.kt` |
| `SignedInShellRoute` | composable của vỏ: header, thanh tab dưới, FAB (chỉ Home), snackbar "Sắp ra mắt", thân tab (Home, Awards hoặc Profile) và hộp thoại theo thứ tự ưu tiên phiên hết hạn > xác nhận đăng xuất > popup lỗi của tab đang mở; gắn `LifecycleStartEffect` (A5) và `BackHandler` (A6). Tab Awards: đánh dấu tab sáng qua `ShellTabMapping`, giữ vị trí cuộn của Awards như `homeScroll` (`awardsScroll`), popup lỗi chỉ hiện khi không có hộp thoại nào cao hơn (`errorPopupAllowed`), thân Awards do F004; file 137 dòng, thân tab tách ra `SignedInShellTabBody.kt` và ánh xạ tab ra `ShellTabMapping.kt`; *planned (plan kudos-screen):* thêm `kudosScroll` (gom ba trạng thái cuộn vào một đối tượng), lambda `openKudos`, tham số `KudosViewModel` và toast chung thay `ComingSoonSnackbar` | A3, A4, A5, A6, A8 | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellTabBody.kt`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ShellTabMapping.kt` |
| `ProfileScreen` | thân Profile tạm: email (dấu gạch khi rỗng) và nút Logout; khoá nút khi đang đăng xuất | A4 | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ProfileScreen.kt` |
| `ComingSoonSnackbar` → `ShellToast` *(planned)* | chỗ hiện thông báo ngắn của vỏ: hiện nay chỉ phục vụ "Sắp ra mắt" (một cái một lúc, bấm khi đang hiện thì bỏ qua); plan kudos-screen khái quát thành toast chung cho "Sắp ra mắt", Copy Link và lỗi tim (BR-007, SM-003) | A8 | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ComingSoonSnackbar.kt` |

`HomeViewModel` cũ (`ui/home/`) đã tách: kiểm phiên, Logout, hộp thoại và tab sang `SignedInShellViewModel` (`ui/shell/`), `HomeScreen` cũ thành `ProfileScreen`; `HomeViewModel` mới (`home/`, F003) chỉ giữ dữ liệu Home, và `ui/home/HomeRoute.kt` là tab Home của vỏ. Không có `ProfileViewModel`. Composable của SCR001_Login và SCR003_Profile mô tả ở `screens/*/spec.md`, không lặp lại ở đây. Màn SCR004_Awards và trạng thái dữ liệu của nó thuộc F004_AwardCatalog, không mô tả ở đây. Màn SCR005_Kudos, `KudosViewModel` và dữ liệu của nó thuộc F005_KudosBoard (nút tim: F006_KudosHeart), cũng không mô tả ở đây.

### 4.2 Data Model

#### Key Entities

| Entity | Table | Key Columns | Purpose |
|--------|-------|-------------|---------|
| User *(Supabase Auth quản lý; MODEL### TBD (draft))* | `auth.users` | `id`, `email` | Lưu tài khoản Sunner sau lần đăng nhập đầu; app không ghi trực tiếp. Chưa có bảng riêng nào của app. |

#### Polymorphic Behavior

N/A — no discriminator fields in Key Entities.

### 4.3 State Management

### Trạng thái đăng nhập của màn Login (SM-001)
**kind:** ui
**Linked FR:** FR-203, FR-204
**Source:** `android/app/src/main/java/com/thanhdnv/saa/auth/SignInUiState.kt:4-14`

```mermaid
stateDiagram-v2
    [*] --> idle
    idle --> loading : A1 bấm nút
    loading --> success : A1 nhận phiên hợp lệ
    loading --> error : A1 lỗi mạng hoặc lỗi chung
    loading --> cancelled : A1 huỷ bộ chọn tài khoản
    cancelled --> idle : A1 không báo lỗi
    error --> loading : A1 bấm lại
    success --> [*]
```

**Action transitions:** guard và tác dụng phụ của từng cạnh nằm ở rung **Result** của A1 (§ 3.1) — không lặp lại ở đây. Loại lỗi trong `error` là một trong `network`, `generic` (loại `domain` đã gỡ 2026-12-01). Ở `loading`, spinner hiện bên trái trong nút, nhãn và biểu tượng Google vẫn hiện, nút không bấm được.

### Tab đang chọn của lớp vỏ đã đăng nhập (SM-002)
**kind:** ui
**Linked FR:** FR-106, FR-109, FR-110, FR-112, FR-113, FR-306
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellViewModel.kt:26-61`

```mermaid
stateDiagram-v2
    [*] --> home : A1 hoặc A3 vào lớp vỏ đã đăng nhập
    home --> profile : A6 bấm tab Profile
    home --> awards : A6 bấm tab Awards hoặc điểm vào ABOUT AWARD / Chi tiết
    home --> kudos : A6 bấm tab Kudos hoặc lối vào Kudos (planned)
    profile --> home : A6 bấm tab SAA 2025 hoặc Back
    profile --> awards : A6 bấm tab Awards
    profile --> kudos : A6 bấm tab Kudos (planned)
    awards --> home : A6 bấm tab SAA 2025 hoặc Back
    awards --> profile : A6 bấm tab Profile
    awards --> kudos : A6 bấm tab Kudos hoặc Chi tiết của khối Kudos (planned)
    kudos --> home : A6 bấm tab SAA 2025 hoặc Back (planned)
    kudos --> profile : A6 bấm tab Profile (planned)
    kudos --> awards : A6 bấm tab Awards (planned)
    home --> [*] : A3 hoặc A4 phiên kết thúc
    profile --> [*] : A3 hoặc A4 phiên kết thúc
    awards --> [*] : A3 hoặc A4 phiên kết thúc
    kudos --> [*] : A3 hoặc A4 phiên kết thúc (planned)
```

**Action transitions:** guard của từng cạnh nằm ở rung **Result** của A6 (§ 3.3). Hiện nay chỉ ba tab đổi màn và Kudos chỉ hiện snackbar nên không phải trạng thái; *planned (plan kudos-screen):* Kudos thành trạng thái thứ tư (`kudos`), các cạnh có chữ "(planned)" trong sơ đồ chưa có mã. Ở `home`, Back thoát app (không phải chuyển trạng thái). Trạng thái này sống trong `SignedInShellViewModel` (scope Activity, giữ qua xoay màn hình) và không lưu xuống máy; ViewModel đưa tab về Home mỗi lần phiên vào hoặc rời vỏ (`init`); giải đang chọn và vị trí cuộn của Awards đặt lại theo vòng đời phiên (BR-005): `AwardsViewModel` tự đặt lại khi phiên thành `SignedOut`, vị trí cuộn mất cùng vỏ; Kudos theo cùng cách (BR-006, *planned*). Phiên chuyển `SignedIn` ↔ `Rejected` vẫn ở trong vỏ nên không đặt lại gì.

### Chỗ hiện toast chung của vỏ (SM-003)
**kind:** ui
**Linked FR:** FR-401
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ComingSoonSnackbar.kt:18-33`

```mermaid
stateDiagram-v2
    [*] --> idle
    idle --> showing : A8 yêu cầu toast
    showing --> showing : A8 yêu cầu khác nội dung (thay toast cũ, planned)
    showing --> showing : A8 yêu cầu cùng nội dung (bỏ qua)
    showing --> idle : hết giờ hoặc vỏ rời màn
```

**Action transitions:** guard và tác dụng phụ của từng cạnh nằm ở rung **Rule** và **Result** của A8 (§ 3.4) — không lặp lại ở đây. Mã hiện có chỉ có hai cạnh `idle → showing` và `showing → idle` (cờ `showing`; yêu cầu khi đang hiện thì bị bỏ qua); cạnh "khác nội dung thì thay" là *planned* theo BR-007 (đã chốt, D019). Trạng thái chỉ nằm trong bộ nhớ của vỏ.

### 4.4 Shared Rules

Luật giới hạn domain đã gỡ (clarifications.md của plan 261130-2228-login-screen, "2026-12-01, requirement change by user"): không còn luật domain ở client lẫn server; mã của luật này không dùng lại (xem functional-spec § 5). Hệ quả: ai có tài khoản Google cũng vào được Home, Awards, Kudos và Profile; khi app giữ dữ liệu thật cần thêm lớp phân quyền (xem `docs/system/permissions.md`). Với Kudos *(planned)*: route guard theo phiên của vỏ không đổi — mọi phiên hợp lệ mở được tab Kudos, vỏ không kiểm vai trò (D020); quyền theo từng người dùng (chỉ thêm hoặc xoá dòng tim của chính mình, mục còn mở trong `docs/system/permissions.md`) do RLS của F006_KudosHeart bảo đảm — F001 chỉ tham chiếu, không đặc tả.

#### Bin 3 — cross-cutting, belongs to no single action

**A0 · FR-001 / FR-002 — client ID Google đọc từ cấu hình cục bộ không đưa vào git, và Supabase local bật đăng nhập Google (provider email tắt).**
Thuộc phần dựng môi trường, áp dụng cho cả luồng đăng nhập chứ không riêng action nào — **cross-cutting, không phải luật của một action**. Thiếu một trong hai thì đăng nhập thật không chạy được. `auth.enable_signup` phải giữ bật, nếu không lần đăng nhập Google đầu tiên (tạo user) hỏng; việc tắt đăng ký bằng email do provider email `enabled = false`.
**Source:** TBD (draft)

#### Bin 2 — used by ≥2 named actions

**BR-004 — Hộp thoại phiên hết hạn thắng hộp thoại xác nhận đăng xuất.**
Used in: **A3** · **A4**. Cả hai hộp thoại cùng hiện trên một màn đã đăng nhập (Home, Awards, Kudos hoặc Profile); khi phiên đã bị máy chủ từ chối thì hộp thoại xác nhận không còn ý nghĩa, nên chỉ hộp thoại phiên hết hạn được vẽ. Hộp thoại xác nhận chỉ bị che, không bị ép đóng; sau khi bấm OK phiên bị xoá, app về Login và trạng thái đăng xuất đang chờ được đặt lại.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:125-132`
```text
if session.state == Rejected:
    show SessionExpiredDialog(onOk = acknowledgeSessionRejection)
else if shell.showLogoutConfirm:
    show LogoutConfirmDialog(onConfirm, onCancel)
# không bao giờ hiện cả hai cùng lúc
```

### 4.5 Algorithms & Integrations

### Lấy Google ID token qua Credential Manager (INT-001)
**Linked FR:** FR-202
**Used in:** A1
**Source:** `android/app/src/main/java/com/thanhdnv/saa/auth/CredentialManagerGoogleIdTokenProvider.kt:28-37`
**Type:** api-call
**Target:** Android Credential Manager (Sign in with Google)
**Payload:** web client ID (từ cấu hình cục bộ), nonce đã băm SHA-256 (§ 5.3, mục 2); không có bộ lọc domain
**Failure handling:** người dùng huỷ → Cancelled (BR-002); không có tài khoản hoặc Credential Manager lỗi → lỗi chung (DEC-003). Không tự thử lại; người dùng bấm nút lần nữa.

### Đổi Google ID token lấy phiên Supabase (INT-002)
**Linked FR:** FR-102
**Used in:** A1
**Source:** `android/app/src/main/java/com/thanhdnv/saa/auth/SupabaseAuthRepository.kt:62-77`
**Type:** api-call
**Target:** Supabase Auth local (đăng nhập bằng ID token, provider Google)
**Payload:** provider `google`, Google ID token, nonce gốc (§ 5.3, mục 2); không kèm secret.
**Failure handling:** không có mạng → lỗi mạng (DEC-001); lỗi khác → lỗi chung (DEC-003). Không còn nhánh lỗi sai domain. Không tự thử lại.

### 4.6 Configuration

```text
GOOGLE_WEB_CLIENT_ID = <người dùng điền>      # Web client ID; đọc từ tệp cấu hình cục bộ gitignored, không commit (A0, A1)
SUPABASE_URL = http://10.0.2.2:54321           # mặc định debug (emulator); build release bắt buộc https, xem docs/system/architecture.md § 3
SUPABASE_PUBLISHABLE_KEY = <từ `supabase status`>  # cùng tệp cấu hình cục bộ gitignored
# ALLOWED_EMAIL_DOMAIN đã gỡ (2026-12-01): không còn cấu hình domain nào
```

**Client behavior:** see behavior-logic.md, permissions.md, architecture.md

## 5. Verification & Technical Notes

### 5.1 Technical Verification

- **SC-001** *(A1)* Tài khoản Google bất kỳ đăng nhập xong thì có phiên hợp lệ và SCR002_Home hiện ra (covers FR-102).
- *SC-002 đã gỡ cùng yêu cầu domain (clarifications.md của plan 261130-2228-login-screen, "requirement change by user"); mã SC-002 không dùng lại.*
- **SC-003** *(A1)* Lỗi mạng và lỗi chung hiện đúng dòng lỗi; huỷ chọn không hiện lỗi; bấm đúp chỉ gửi một yêu cầu (covers FR-203, FR-204, BR-002, BR-003, DEC-001, DEC-003).
- **SC-004** *(A3, A4)* Có phiên (kể cả khi không có mạng) thì mở app vào thẳng Home; phiên bị máy chủ từ chối thì hiện hộp thoại, bấm OK mới xoá phiên và về Login; Logout trên Profile chỉ chạy sau khi xác nhận, xoá phiên, mở lại app vào Login; Back không quay về màn trước (covers FR-101, FR-103, FR-104, FR-105, FR-301, FR-302, FR-304, BR-004, DEC-004, DEC-005).
- **SC-005** *(A5)* Mỗi lần app quay lại foreground, ở Home, Awards, Kudos (*planned*) hay Profile đều chỉ có một lần kiểm phiên; mất mạng thì không có gì xảy ra; máy chủ từ chối thì hộp thoại hiện đè lên màn đang mở (covers FR-107, DEC-006, DEC-007).
- **SC-006** *(A6)* Bấm tab Profile ở Home mở Profile; bấm SAA 2025 ở Profile về Home; tìm kiếm, chuông ở Profile hiện snackbar và ở lại (Kudos mở Kudos từ plan kudos-screen, SC-009); Back trên Profile về Home, Back trên Home thoát app (covers FR-106, FR-305, FR-306, DEC-008, DEC-009, DEC-010).
- **SC-008** *(A6)* Bấm tab Awards ở Home hoặc Profile mở Awards với tab Awards sáng; qua lại các tab giữ giải đang chọn và vị trí cuộn; đăng xuất hoặc OK ở hộp thoại phiên hết hạn rồi đăng nhập lại thì Awards ở giải đầu tiên, đầu trang; Back trên Awards về Home; mở lại app vào Home (covers FR-109, FR-110, FR-111, BR-005, DEC-012, DEC-010).
- **SC-007** *(A7)* Yêu cầu tải dữ liệu Home, Awards (hoặc Kudos, *planned*) nhận 401 thì hộp thoại phiên hết hạn hiện, khối dữ liệu không báo lỗi riêng, bấm OK mới xoá phiên và về Login (covers FR-108, DEC-011).
- **SC-009** *(A6)* *(planned)* Bấm tab Kudos ở Home, Awards hoặc Profile mở Kudos với tab Kudos sáng, không toast; qua lại các tab bằng thanh tab giữ bộ lọc, trang carousel và vị trí cuộn; nút nổi "S", ABOUT KUDOS, "Chi tiết" mở Kudos ở đầu trang với bộ lọc giữ nguyên; đăng xuất hoặc OK ở hộp thoại phiên hết hạn rồi đăng nhập lại thì Kudos không bộ lọc, trang đầu, đầu trang; Back trên Kudos về Home; bấm lại tab Kudos không làm gì (covers FR-112, FR-113, FR-114, FR-115, BR-006, DEC-013, DEC-010).
- **SC-010** *(A8)* *(planned)* Toast khác nội dung thay toast đang hiện; cùng nội dung không chồng; toast hiện trên mọi tab và mất khi đăng xuất (covers FR-401, BR-007).

Phần giao diện kiểm bằng ảnh chụp emulator đối chiếu thiết kế (visual-contract; Profile chưa có thiết kế nên chỉ đối chiếu token với Home, xem RISK-03); phần logic (SM-001, SM-002, chọn màn khởi động, phân loại lỗi, kiểm phiên, thứ tự hộp thoại) kiểm bằng unit test viết trước (RED-first). Hộp thoại xác nhận đăng xuất và hộp thoại phiên hết hạn dùng lại test hiện có. Luồng Home → Profile → Logout kiểm bằng E2E trên thiết bị thật A22 (clarifications.md của plan home-screen, mục "Test approach"). Phần F001 của Awards kiểm bằng unit test viết trước mở rộng `SignedInShellTabStateTest` (Home → Awards → Profile, Back, đặt lại khi phiên kết thúc); chuỗi Home → Awards → đổi giải trên thiết bị A22 thuộc E2E của F004 (clarifications.md của plan awards-screen, dòng "Test policy"). Phần F001 của Kudos *(planned)* kiểm bằng unit test viết trước: mở rộng `SignedInShellTabStateTest` (Home → Kudos → Profile, Back, đặt lại khi phiên kết thúc) và `ShellTabMappingTest` (ca `kudosHasNoScreenYet` sẽ đổi vì Kudos có đích), thay `ComingSoonSnackbarTest` bằng test chỗ hiện toast chung (thay thế, bỏ qua cùng nội dung, hai yêu cầu trong một khung hình); `SignedInShellRouteTest` có ca nút nổi "S" hiện "Sắp ra mắt" sẽ đổi vì nút nổi mở Kudos. Chuỗi Home → Kudos → lọc → thả tim trên thiết bị A22 thuộc E2E của F005 và F006 (clarifications.md của plan kudos-screen, dòng "Test policy"). Plan này chạm RLS và migration (F006) nên bộ test theo danh sách an toàn trọng yếu chạy đầy đủ; phần F001 không thêm đường auth.

#### US001_SignInWithGoogle *(A1)*

**Independent Test:** unit test `LoginViewModel` với `GoogleSignInClient` và `AuthRepository` giả trả token và phiên hợp lệ; kiểm SM-001 đi `idle → loading → success` và có lệnh điều hướng sang Home.

**Acceptance Scenarios:**

1. **Given** Sunner ở SCR001_Login, **When** chọn một tài khoản Google bất kỳ, **Then** có phiên hợp lệ và SCR002_Home hiện ra.
2. ~~**Given** tài khoản ngoài domain, **Then** hook từ chối.~~ **Đã gỡ** (clarifications.md của plan 261130-2228-login-screen, "2026-12-01, requirement change by user").
3. **Given** đăng nhập thành công và SCR002_Home hiện ra, **When** bấm Back, **Then** không quay về SCR001_Login (FR-105).

#### US002_SeeSignInError *(A1)*

**Independent Test:** unit test `LoginViewModel` với `AuthRepository` giả lần lượt trả lỗi mạng, lỗi khác và Cancelled; kiểm loại lỗi trong SM-001.

**Acceptance Scenarios:**

1. **Given** thiết bị mất mạng, **When** bấm nút đăng nhập, **Then** SM-001 vào lỗi `network` và dòng lỗi mạng hiện dưới nút.
2. **Given** bộ chọn tài khoản đang mở, **When** người dùng huỷ, **Then** SM-001 về `idle` và không có dòng lỗi.

#### US003_ResumeSession *(A3, A5, A7)*

**Independent Test:** unit test `AuthGate` với `AuthRepository` giả có và không có phiên; kiểm màn khởi động là Home hoặc Login, kể cả khi `AuthRepository` giả báo mất mạng lúc làm mới. Unit test `SignedInShellViewModel` (`SignedInShellViewModelTest`) với `AuthRepository` giả: mỗi lần `onStarted` gọi `validateSession` đúng một lần (đổi tab không gọi); khi giả báo phiên bị từ chối thì có trạng thái hiện hộp thoại, chưa xoá phiên, và chỉ sau khi `onSessionExpiredOk` mới xoá phiên. Đường 401 của Home kiểm ở `HomeViewModelUnauthorizedTest`: 401 gọi `validateSession`, chỉ khi giả chuyển sang `Rejected` thì không có popup lỗi.

**Acceptance Scenarios:**

1. **Given** phiên Supabase còn hợp lệ, **When** mở app, **Then** vào thẳng SCR002_Home.
2. **Given** chưa có phiên, **When** mở app, **Then** hiện SCR001_Login.
3. **Given** có phiên đã lưu nhưng không có mạng, **When** mở app, **Then** vào thẳng SCR002_Home.
4. **Given** Sunner đang ở SCR002_Home, SCR004_Awards, SCR005_Kudos hoặc SCR003_Profile, **When** máy chủ từ chối phiên, **Then** hộp thoại thông báo hiện ra đè lên màn đang mở (một nút OK), chưa chuyển màn.
5. **Given** hộp thoại phiên hết hạn đang hiện, **When** Sunner bấm OK, **Then** phiên bị xoá và SCR001_Login hiện ra.
6. **Given** Home đang tải dữ liệu sự kiện hoặc giải thưởng, **When** Supabase trả 401, **Then** hộp thoại phiên hết hạn hiện (không có popup lỗi dữ liệu); bấm OK thì phiên bị xoá và SCR001_Login hiện ra.

#### US004_SignOut *(A4)*

**Independent Test:** unit test `SignedInShellViewModel` (`SignedInShellViewModelTest`) với `AuthRepository` giả; kiểm `signOut` chỉ được gọi sau khi xác nhận (Huỷ thì không gọi) và chỉ một lần dù bấm hai lần; kiểm OK ở hộp thoại phiên hết hạn bỏ xác nhận đăng xuất đang chờ (BR-004). Việc về Login do `AppRoot` theo trạng thái phiên, không có lệnh điều hướng.

**Acceptance Scenarios:**

1. **Given** Sunner ở SCR003_Profile, **When** bấm Logout rồi xác nhận ở hộp thoại, **Then** phiên bị xoá và SCR001_Login hiện ra.
   - **Given** hộp thoại xác nhận đang hiện, **When** bấm Huỷ, **Then** ở lại SCR003_Profile, phiên giữ nguyên.
2. **Given** đã Logout, **When** mở lại app, **Then** vào SCR001_Login (không còn phiên).

#### US005_OpenProfile *(A6)*

**Independent Test:** unit test `SignedInShellViewModel` kiểm SM-002 (`home → profile → home`) theo `onTabSelected` và `onBack` (`SignedInShellTabStateTest`); test giao diện kiểm email hiện ở Profile (rỗng thì dấu gạch) và tìm kiếm hiện snackbar mà không đổi tab.

**Acceptance Scenarios:**

1. **Given** Sunner ở SCR002_Home, **When** bấm tab Profile, **Then** SCR003_Profile hiện ra với email đang đăng nhập và nút Logout.
2. **Given** Sunner ở SCR003_Profile, **When** bấm tab SAA 2025, **Then** SCR002_Home hiện ra.
3. **Given** Sunner ở SCR003_Profile, **When** bấm tìm kiếm (hoặc chuông), **Then** snackbar "Sắp ra mắt" hiện và Sunner ở lại SCR003_Profile.
4. **Given** Sunner ở SCR003_Profile, **When** bấm Back hệ thống, **Then** SCR002_Home hiện ra; bấm Back lần nữa ở Home thì thoát app.

#### US006_OpenAwardsTab *(A6)*

**Independent Test:** unit test `SignedInShellViewModel` (mở rộng `SignedInShellTabStateTest`, `SignedInShellViewModelTest`) với `AuthRepository` giả: `onTabSelected(Awards)` đi `home → awards → profile → awards`; Back ở Awards về Home; lựa chọn của Awards (giữ ở `AwardsViewModel`, kiểm ở `AwardsViewModelSessionTest`) giữ qua đổi tab và đặt lại khi phiên giả đổi sang chưa đăng nhập; chuyển `SignedIn → Rejected` thì chưa đặt lại. Test giao diện kiểm tab Awards sáng khi ở Awards và không còn snackbar.

**Acceptance Scenarios:**

1. **Given** Sunner ở SCR002_Home hoặc SCR003_Profile, **When** bấm tab Awards, **Then** Awards hiện ra với tab Awards sáng, không có snackbar.
2. **Given** Sunner đã chọn một giải và cuộn xuống trong Awards, **When** sang Home hoặc Profile rồi quay lại Awards, **Then** giải đang chọn và vị trí cuộn không đổi.
3. **Given** Sunner ở Awards, **When** bấm Back hệ thống, **Then** SCR002_Home hiện ra; bấm Back lần nữa thì thoát app.
4. **Given** Sunner đã chọn một giải khác giải đầu, **When** đăng xuất (hoặc bấm OK ở hộp thoại phiên hết hạn) rồi đăng nhập lại và mở tab Awards, **Then** Awards ở giải đầu tiên, đầu trang; mở lại app cũng vào Home chứ không vào Awards.
5. **Given** Sunner ở Awards, **When** máy chủ từ chối phiên, **Then** hộp thoại phiên hết hạn hiện đè lên Awards (DEC-005).

#### US007_OpenKudosTab *(A6)* *(planned)*

**Independent Test:** unit test `SignedInShellViewModel` (mở rộng `SignedInShellTabStateTest`): `onTabSelected(Kudos)` đi `home → kudos → profile → kudos`; Back ở Kudos về Home; `ShellTabMappingTest` kiểm `BottomTab.Kudos` ↔ `SelectedTab.Kudos`. Bộ lọc và trang carousel (giữ ở `KudosViewModel`, kiểm ở test phiên của F005 theo mẫu `AwardsViewModelSessionTest`) giữ qua đổi tab và đặt lại khi phiên giả đổi sang chưa đăng nhập; chuyển `SignedIn → Rejected` thì chưa đặt lại. Test giao diện kiểm tab Kudos sáng khi ở Kudos, không còn snackbar, và nút nổi "S" mở Kudos ở đầu trang.

**Acceptance Scenarios:**

1. **Given** Sunner ở SCR002_Home, SCR004_Awards hoặc SCR003_Profile, **When** bấm tab Kudos, **Then** Kudos hiện ra với tab Kudos sáng, không có toast.
2. **Given** Sunner đã chọn bộ lọc và cuộn xuống trong Kudos, **When** sang tab khác rồi quay lại bằng thanh tab, **Then** bộ lọc, trang carousel và vị trí cuộn không đổi.
3. **Given** Sunner ở Home hoặc Awards, **When** bấm nút nổi "S", ABOUT KUDOS hoặc "Chi tiết" của khối Kudos, **Then** Kudos hiện ra ở đầu trang, bộ lọc giữ nguyên.
4. **Given** Sunner ở Kudos, **When** bấm Back hệ thống, **Then** SCR002_Home hiện ra; bấm Back lần nữa thì thoát app.
5. **Given** Sunner đã chọn một bộ lọc, **When** đăng xuất (hoặc bấm OK ở hộp thoại phiên hết hạn) rồi đăng nhập lại và mở tab Kudos, **Then** Kudos không bộ lọc, trang đầu, đầu trang; mở lại app cũng vào Home.
6. **Given** Sunner ở Kudos, **When** máy chủ từ chối phiên, **Then** hộp thoại phiên hết hạn hiện đè lên Kudos (DEC-005).

#### US008_SeeShellToast *(A8)* *(planned)*

**Independent Test:** unit test chỗ hiện toast chung (thay `ComingSoonSnackbarTest`): yêu cầu khi nghỉ thì hiện; yêu cầu khác nội dung khi đang hiện thì thay; cùng nội dung thì bỏ qua; hai yêu cầu trong cùng một khung hình không làm lọt cả hai; hết giờ về nghỉ.

**Acceptance Scenarios:**

1. **Given** Sunner ở bất kỳ tab nào, **When** bấm tìm kiếm, **Then** toast "Sắp ra mắt" hiện ở chỗ chung của vỏ và tự mất sau thời gian ngắn.
2. **Given** toast "Sắp ra mắt" đang hiện, **When** một thao tác khác sinh toast khác nội dung, **Then** toast mới thay toast cũ ngay (BR-007, D019).
3. **Given** toast đang hiện, **When** Sunner bấm lặp nút sinh đúng toast đó, **Then** không có toast thứ hai chồng lên.

### 5.2 Assumptions

- *(A1)* Bấm lại sau lỗi thì dòng lỗi cũ bị xoá trước khi vào `loading`; ViewModel lưu loại lỗi chứ không lưu chuỗi, nên đổi ngôn ngữ lúc đang hiện lỗi thì dòng lỗi hiện bằng ngôn ngữ mới.
- *(A1)* Không có lớp phân quyền: mọi tài khoản Google đăng nhập được đều vào Home và Profile (clarifications.md của plan 261130-2228-login-screen, "2026-12-01, requirement change by user"). Khi app có dữ liệu thật cần thêm lớp phân quyền riêng.
- *(A3)* SDK Supabase tự lưu và làm mới phiên; app không tự giữ hay làm mới token. Chỉ lỗi báo phiên không hợp lệ mới xoá phiên (DEC-005); lỗi mạng khi làm mới thì giữ phiên. Hộp thoại phiên hết hạn chỉ có nút OK; Back hoặc chạm ra ngoài không đóng nó (đã xác nhận — clarifications.md của plan 261130-2228-login-screen).
- *(A1)* Google Cloud OAuth clients do người dùng tạo; khi chưa điền client ID thì app vẫn build và chạy, chỉ đăng nhập thật không thành công.
- *(A5)* Kiểm phiên chạy theo vòng đời foreground của lớp vỏ đã đăng nhập (một lần mỗi lần quay lại app), không chạy lại khi chỉ chuyển tab — đã chốt (clarifications.md của plan này, "Remaining defaults" mục 6).
- *(A6)* Tab đang chọn (Home, Awards, Kudos hoặc Profile) giữ trong ViewModel của lớp vỏ (sống qua xoay màn hình), không lưu xuống máy; mỗi lần vào lớp vỏ đã đăng nhập (đăng nhập xong, mở app có phiên) đều bắt đầu ở Home — đã chốt (clarifications.md của plan này, dòng "Ownership (orchestrator)").
- *(A6)* Profile không có nút nổi (FAB) — đã chốt (clarifications.md của plan này, "Remaining defaults" mục 5).
- *(A7)* Dữ liệu Home chỉ tải lúc vào lớp vỏ, khi kéo để tải lại và khi bấm Thử lại; không tải lại khi quay lại foreground hay đổi tab (F003), nên A7 chỉ chạy trong ba trường hợp đó.
- *(A6)* Giải đang chọn và vị trí cuộn của Awards chỉ nằm trong bộ nhớ, sống suốt phiên và đặt lại khi phiên kết thúc hoặc app khởi động lại; F001 không biết giá trị lựa chọn có nghĩa gì (F004 định nghĩa). Home và Awards tải RIÊNG, mỗi tab ở lần mở đầu tiên của nó trong phiên; F001 không tải gì và không chặn việc tải (clarifications.md của plan awards-screen, Session 2026-12-03, hai dòng cuối).
- *(A6)* Tìm kiếm và chuông trên Profile dùng cùng cơ chế snackbar "Sắp ra mắt" của F003 (clarifications.md của plan này, dòng "Destinations that do not exist yet"); sau plan kudos-screen cơ chế đó thành toast chung (A8). Tab Kudos mở Kudos từ plan kudos-screen.
- *(A6)* *(planned)* Vị trí cuộn, bộ lọc và trang carousel của Kudos chỉ nằm trong bộ nhớ, sống suốt phiên và đặt lại khi phiên kết thúc hoặc app khởi động lại (clarifications.md của plan kudos-screen, Session 2026-12-09 (after Study, Rest Point 1)); các lối vào từ Home và Awards chỉ cuộn lên đầu, giữ bộ lọc. Bấm OK ở hộp thoại phiên hết hạn cũng đặt lại, cùng cách với Awards [INFERRED]. F001 không biết bộ lọc có nghĩa gì (F005 định nghĩa) và không tải gì.
- *(A8)* *(planned)* Quy tắc xếp hàng toast (mới nhất thắng, cùng nội dung bỏ qua, không hàng đợi) đã chốt (D019 trong functional-spec § 3); chữ toast chốt lúc yêu cầu; host nằm trong `Scaffold` của vỏ nên toast hiện trên mọi tab.
- *(A6)* *(planned)* Route guard theo phiên không đổi cho Kudos; quyền theo từng người dùng (RLS, mục còn mở trong `docs/system/permissions.md`) thuộc F006_KudosHeart — F001 chỉ tham chiếu (D020).

### 5.3 Unresolved Questions

Các mục đã được mã nguồn trả lời (thư mục `android/app/src/main/java/com/thanhdnv/saa/auth/`, đối chiếu ngày 2026-12-01; đối chiếu lại các mục 8–9 ngày 2026-12-02) giữ dạng gạch ngang kèm **Đã chốt**. Câu hỏi nghiệp vụ nằm ở functional-spec § 3, không lặp ở đây.

1. ~~**Chọn API Credential Manager và cách gợi ý domain** *(A1)*~~ **Đã chốt**: dùng `GetSignInWithGoogleOption` (tuỳ chọn "Sign in with Google" cho nút bấm) trong `CredentialManagerGoogleIdTokenProvider`, nhận về `GoogleIdTokenCredential`. Không đặt gợi ý hosted-domain vì giới hạn domain đã gỡ.
2. ~~**Nonce khi đổi ID token** *(A1)*~~ **Đã chốt**: mỗi lần đăng nhập sinh một nonce ngẫu nhiên (`GoogleSignInNonce`); bản gốc gửi cho Supabase (`signInWith(IDToken)`, trường `nonce`), bản băm SHA-256 dạng hex gửi cho Google qua `setNonce`, nên ID token ăn cắp không dùng lại được cho lần đăng nhập khác. Supabase local giữ `skip_nonce_check = false` trong `backend/supabase/config.jsonc`.
3. ~~**Loại hook và ngôn ngữ cài đặt** *(A2)*~~ **Đã gỡ**: không còn hook (xem A2).
4. ~~**Phân loại lỗi ở client** *(A1)*~~ **Đã chốt**: `SignInFailureClassifier` đổi mọi exception thành một trong ba kết quả. `GetCredentialCancellationException` → Cancelled (không lỗi). Mọi `IOException` (kể cả timeout) → lỗi mạng. Còn lại, kể cả `RestException` của Supabase và `NoCredentialException` → lỗi chung. Không còn loại lỗi sai domain.
5. ~~**Nơi lưu phiên** *(A3)*~~ **Đã chốt** (clarifications.md của plan 261130-2228-login-screen, Session 2026-12-01): phiên được mã hoá bằng khoá AES-256-GCM trong Android Keystore (`EncryptedSessionManager`, `KeystoreSessionCipher`) trước khi ghi xuống máy, không lưu dạng chữ thường; vẫn tắt sao lưu.
   - **Mất khoá hẳn thì bỏ phiên.** Các trường hợp: `UnrecoverableKeyException`, `KeyPermanentlyInvalidatedException`, `AEADBadTagException`, thiếu khoá, hoặc dữ liệu hỏng (Base64 sai, bản mã quá ngắn, JSON không đọc được). App xoá dữ liệu đã lưu và coi như chưa có phiên (Login); đây không phải máy chủ từ chối nên không hiện hộp thoại phiên hết hạn.
   - **Lỗi Keystore tạm thời thì giữ phiên.** Keystore bận hoặc đang khoá: màn chờ (splash) ở lại tối đa 6 lần thử, chờ 0,25 + 0,5 + 1 + 2 + 4 giây (~7,75 giây). Hết lần thử thì hiện Login và không xoá gì, nên lần mở sau vẫn còn phiên.
   - **Lưu mới thay khoá không dùng được nữa.** Khi ghi phiên, nếu khoá cũ không thể dùng (`UnrecoverableKeyException`, `KeyPermanentlyInvalidatedException`) thì tạo khoá mới thay thế; lỗi Keystore tạm thời thì không thay khoá, để khỏi làm mất phiên đang lưu.
6. ~~**Xoá trạng thái Credential Manager khi Logout** *(A4)*~~ **Đã chốt**: có. `AuthRepository#signOut` kết thúc phiên rồi gọi `clearCredentialState()` nên lần đăng nhập sau Credential Manager không nhớ tài khoản cũ. Lỗi khi xoá chỉ ghi log và bỏ qua (Logout vẫn xong).
7. ~~**Màn chờ lúc khởi tạo phiên** *(A3)*~~ **Đã chốt**: dùng splash screen của hệ thống, giữ đến khi biết cả ngôn ngữ đã lưu lẫn phiên đã lưu (`MainActivity` hỏi `AppRootViewModel.isReady`). Thời gian chờ tối đa khi Keystore lỗi tạm thời: xem mục 5.
8. ~~**Cách cài đặt back stack** *(A1, A3, A4)*~~ **Đã chốt (không đổi cách làm)**: `AppRootViewModel` chỉ giữ một màn gốc suy ra từ trạng thái phiên (mã hiện tại: `Loading`, `Login` hoặc `SignedIn`, nơi `SignedIn` là vỏ đã đăng nhập); các màn không bao giờ xếp chồng nên Back từ Login hay từ Home thoát app. Plan này mở rộng "màn đã đăng nhập" thành lớp vỏ có hai tab (Home, Profile) mà vẫn không có back stack giữa Login và lớp vỏ; Back trên Profile về Home là chuyển tab trong lớp vỏ (DEC-010, D009 đã chốt), không cần back stack.
9. ~~**Phát hiện phiên bị từ chối khi đang dùng** *(A5)*~~ **Đã chốt về quy tắc, đổi nơi chạy**: `SupabaseAuthRepository.validateSession()` chạy mỗi lần lớp vỏ đã đăng nhập quay lại foreground (`SignedInShellViewModel#onStarted`, gọi từ `LifecycleStartEffect` trong `SignedInShellRoute`, phủ cả Home, Awards và Profile); offline thì bỏ qua; một lần tại một thời điểm.
   - Đã có phán quyết từ chối (`rejectedByValidation`) thì thoát ngay, không hỏi máy chủ lần nữa (`validateCurrentSession`, `SupabaseAuthRepository.kt:100-104`); nhờ vậy hai khối cùng nhận 401 không xếp hàng hai lần kiểm.
   - Chờ SDK nạp xong phiên tối đa 10 giây; chưa đăng nhập, hoặc access token đã quá hạn thì không kết luận gì (việc làm mới sẽ quyết định).
   - Gọi lấy user hiện tại (có làm mới phiên). Mã lỗi thu hồi (`SessionNotFound`, `SessionExpired`, `UserBanned`, `UserNotFound`, `RefreshTokenNotFound`, `RefreshTokenAlreadyUsed`) → từ chối ngay.
   - HTTP 401/403 khác: có thể chỉ vì token cũ, nên thử làm mới trước; làm mới bị từ chối bằng 4xx (trừ 408, 429) hoặc mã thu hồi thì từ chối phiên.
   - Mất mạng (`IOException`), 5xx, 408, 429 và lỗi không rõ: không đổi gì, giữ phiên. Phiên bị từ chối chuyển trạng thái sang `Rejected` (hộp thoại); dữ liệu phiên chỉ bị xoá sau khi bấm OK (`acknowledgeSessionRejection`), kể cả nếu app bị tắt giữa chừng.
10. ~~**Ai sở hữu trạng thái tab của lớp vỏ** *(A6)*~~ **Đã chốt**: F001 sở hữu lớp vỏ đã đăng nhập, tab đang chọn (Home | Profile; từ plan awards-screen thêm Awards, từ plan kudos-screen thêm Kudos *(planned)*; không lưu, về Home khi đăng nhập hoặc mở app), kiểm phiên foreground, Back và định tuyến 401; F003 sở hữu UI thanh tab và nội dung Home (clarifications.md của plan này, dòng "Ownership (orchestrator)").
11. ~~**Cách bộ tải của F003/F004 báo 401 cho lớp vỏ** *(A7)*~~ **Đã chốt (khác bản thiết kế)**: không có `SignedInShellViewModel#onDataSessionRejected`. Repository trả `LoadResult.Unauthorized`; `HomeViewModel` (và `AwardsViewModel` cho Awards) gọi `AuthRepository#validateSession` (lọc như A5, mục 9) và chỉ khi trạng thái phiên thành `Rejected` thì hộp thoại hết hạn thay popup lỗi. Không coi mọi 401 là bị từ chối (clarifications.md của plan này, dòng "401 during event/awards load").
12. ~~**Nơi giữ giải đang chọn của Awards và cách các điểm vào đặt giải** *(A6)*~~ **Đã chốt (mặc định kỹ thuật, planner sở hữu)** (clarifications.md của plan awards-screen, Session 2026-12-03 spec gaps, ghi chú của orchestrator): giải đang chọn giữ ở state phạm vi vỏ và đặt lại cùng tab (`SignedInShellViewModel` đặt tab về Home); nút ABOUT AWARD và nút "Chi tiết" của thẻ giải gọi vào vỏ bằng một lời gọi (đặt giải kèm chuyển tab). Ràng buộc đã chốt: lựa chọn và vị trí cuộn phải đặt lại khi phiên kết thúc (BR-005), ý nghĩa của lựa chọn thuộc F004. **Như đã giao (khác mặc định):** giải đang chọn giữ ở `AwardsViewModel` (phạm vi Activity, tự đặt lại khi `SignedOut`), không ở `SignedInShellViewModel`; vị trí cuộn là `awardsScroll` của `SignedInShellRoute`; hai điểm vào gọi `AwardsViewModel#openAt` rồi `onTabSelected(Awards)` qua lambda `openAwards`; `onBackFromProfile` đã đổi tên thành `onBack`.
13. ~~**Yêu cầu dữ liệu gửi khi phiên chưa nạp xong** *(A7)*~~ **Đã chốt**: `AuthRepository#awaitSessionReady` chờ SDK rời `Initializing` tối đa 3 giây (`SESSION_READY_WAIT`) và trả `true` chỉ khi trạng thái là `Authenticated`; mọi lần tải dữ liệu của Home và Awards gọi hàm này trước (`BlockLoader`). `false` thì không gửi yêu cầu và lần tải thất bại như lỗi mạng. Lý do: `sessionState` đã là `SignedIn` khi SDK còn nạp phiên qua Keystore, và yêu cầu gửi lúc đó đi bằng vai trò `anon` (`200 []`).
14. ~~**Quy tắc xếp hàng của toast chung** *(A8)*~~ **Đã chốt** (clarifications.md, Session 2026-12-09 (spec gaps, Stage 1.5 Step 3); D019 trong functional-spec § 3): mới nhất thắng, cùng nội dung thì bỏ qua, không hàng đợi (BR-007). Đã cân: (a) giữ "bấm khi đang hiện thì bỏ qua" — làm rơi toast Copy Link và lỗi tim khi "Sắp ra mắt" đang hiện; (b) xếp hàng lần lượt (Material `SnackbarHostState` mặc định xếp hàng) — phản hồi của thao tác vừa làm hiện trễ vài giây khi bấm liên tiếp; (c) mới nhất thắng kèm bỏ qua cùng nội dung — đã chọn.
15. ~~**Trang carousel khi vào Kudos bằng lối vào ngoài thanh tab** *(A6)*~~ **Đã chốt** (clarifications.md, Session 2026-12-09 (spec gaps, Stage 1.5 Step 3), mục "Remaining defaults" (2)): giữ trang carousel (cùng bộ lọc thì cùng danh sách); toast đang hiện khi chuyển sang Kudos tự mất theo thời gian của nó.
16. ~~**Thả tim nhận 401** *(A7)*~~ **Đã chốt** (clarifications.md, Session 2026-12-09 (spec gaps, Stage 1.5 Step 3), quyết định của người dùng; D021 trong functional-spec § 3): lần ghi `kudos_hearts` trả 401 chỉ hiện toast lỗi, tim giữ nguyên, không hộp thoại phiên hết hạn; các lần đọc giữ nguyên. F001 không thêm mã cho nhánh này.

### 5.4 Source References

Đối chiếu với mã trên nhánh `feat/home-awards` (2026-12-04). Ánh xạ tên thiết kế sang tên trong mã: `GoogleSignInClient` ≈ `GoogleIdTokenProvider`, `AuthGate` ≈ `AppRootViewModel`, `AuthRepository#signInWithGoogleIdToken` ≈ `signInWithGoogle`, `AuthRepository#currentSession` ≈ `sessionState`; `LoginViewModel`, `AuthRepository` và `SignedInShellViewModel` trùng tên. Không có `ProfileViewModel` và `SignedInShellViewModel#onDataSessionRejected`. Phần của plan awards-screen (tab Awards, `onBack`, `openAwards`) đã có mã và nằm ở các dòng dưới. Phần của plan kudos-screen (tab Kudos, `openKudos`, toast chung) **chưa có mã**: không có dòng Source riêng, chỉ có các vị trí hiện có sẽ đổi (`ShellTabMapping.kt`, `SignedInShellRoute.kt`, `SignedInShellTabBody.kt`, `SignedInShellViewModel.kt`, `ComingSoonSnackbar.kt`).

| Action | Symbol | Path | Purpose |
|---|---|---|---|
| A1 | `LoginViewModel#onLoginClick` | `android/app/src/main/java/com/thanhdnv/saa/auth/LoginViewModel.kt:45-54` | Bấm LOGIN, chặn bấm đúp, kiểm mạng |
| A1 | `GoogleIdTokenProvider#getIdToken` | `android/app/src/main/java/com/thanhdnv/saa/auth/CredentialManagerGoogleIdTokenProvider.kt:28-37` | INT-001 |
| A1 | `AuthRepository#signInWithGoogle` | `android/app/src/main/java/com/thanhdnv/saa/auth/SupabaseAuthRepository.kt:62-77` | INT-002 |
| A3 | `AppRootViewModel`, `AppRoot` | `android/app/src/main/java/com/thanhdnv/saa/ui/navigation/AppRootViewModel.kt:28-50` | Màn gốc theo phiên; slot `signedInContent` ở `android/app/src/main/java/com/thanhdnv/saa/ui/navigation/AppRoot.kt:22-34` |
| A3, A4 | `acknowledgeSessionRejection`, `signOut` | `android/app/src/main/java/com/thanhdnv/saa/auth/SupabaseAuthRepository.kt:154-181` | Xoá phiên sau OK; đăng xuất |
| A4, A5, A6 | `SignedInShellViewModel` | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellViewModel.kt:45-110` | Tab, Back, Logout, kiểm foreground |
| A4, A5, A6 | `SignedInShellRoute` | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:39-133` | Vỏ: tab bar, snackbar, hộp thoại, `LifecycleStartEffect`, `BackHandler`, `openAwards` |
| A6 | `SignedInShellTabBody`, `ShellTabMapping` | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellTabBody.kt:21-67`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ShellTabMapping.kt:6-18` | Thân từng tab; `BottomTab` ↔ `SelectedTab` |
| A4 | `ProfileScreen` | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ProfileScreen.kt:25-55` | Email + Logout |
| A8 | `ComingSoonSnackbar#show` | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ComingSoonSnackbar.kt:18-33` | Chỗ hiện "Sắp ra mắt" hiện nay (cờ `showing`); sẽ khái quát thành toast chung |
| A5, A7 | `AuthRepository#validateSession` | `android/app/src/main/java/com/thanhdnv/saa/auth/SupabaseAuthRepository.kt:79-152` | Kiểm phiên với máy chủ |
| A7 | `HomeViewModel` (401) | `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:118-123` | 401 → `validateSession` |
| A7 | `AwardsViewModel` (401) | `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsViewModel.kt:103-108` | 401 → `validateSession` (Awards) |
| A7 | `AuthRepository#awaitSessionReady` | `android/app/src/main/java/com/thanhdnv/saa/auth/SupabaseAuthRepository.kt:93-98` | Chờ phiên sẵn sàng trước yêu cầu dữ liệu (≤ 3 giây) |

Wiring: `android/app/src/main/java/com/thanhdnv/saa/MainActivity.kt:57-78` gắn `AppRoot(loginContent, signedInContent)`; `android/app/src/main/java/com/thanhdnv/saa/ui/home/HomeRoute.kt` là tab Home bên trong vỏ.

#### Data Flow

Derived from § 3 above:

```text
A1: Bấm nút -> LoginViewModel -> Credential Manager (Google ID token) -> Supabase Auth (ID token + nonce + provider) -> phiên lưu mã hoá trên thiết bị -> điều hướng Home
A5: App quay lại foreground -> SignedInShellViewModel#onStarted -> AuthRepository#validateSession -> (máy chủ từ chối) trạng thái phiên "bị từ chối" -> hộp thoại phiên hết hạn (A3) -> OK -> xoá phiên -> Login
A7: Home tải event/awards (hoặc Awards tải awards) -> Supabase trả 401 -> HomeViewModel hoặc AwardsViewModel gọi AuthRepository#validateSession -> (phiên thành Rejected) hộp thoại phiên hết hạn (A3) -> OK -> xoá phiên -> Login; (chưa xác nhận) popup lỗi thường của F003
A4: Bấm Logout trên Profile -> SignedInShellViewModel#onLogoutClick -> hộp thoại xác nhận -> onLogoutConfirm -> AuthRepository#signOut -> xoá phiên -> Login
A6 (Kudos, planned): Bấm tab Kudos (hoặc nút nổi S / ABOUT KUDOS / Chi tiết qua openKudos: kudosScroll về đầu) -> SignedInShellViewModel#onTabSelected(Kudos) -> vỏ hiện Kudos, tab Kudos sáng; bộ lọc và trang carousel (KudosViewModel) cùng vị trí cuộn (kudosScroll) giữ trong bộ nhớ đến khi phiên kết thúc (A3/A4) -> đặt lại
A8 (planned): thao tác sinh thông báo -> ShellToast#show(text) -> (cùng chữ với toast đang hiện: bỏ qua) | (khác chữ: đóng toast cũ) -> hiện toast mới -> hết giờ hoặc vỏ rời màn -> nghỉ
A6: Bấm tab Awards (hoặc ABOUT AWARD / Chi tiết từ Home, qua AwardsViewModel#openAt) -> SignedInShellViewModel#onTabSelected(Awards) -> vỏ hiện Awards, tab Awards sáng; giải đang chọn (AwardsViewModel) và vị trí cuộn (awardsScroll) giữ trong bộ nhớ đến khi phiên kết thúc (A3/A4) -> đặt lại
```

### 5.5 Artifact References

| Artifact | File | Codes Used | Reviewed |
|----------|------|------------|----------|
| System Overview | TBD (draft) | TBD (draft) | [ ] |
| Architecture | [architecture.md](../../system/architecture.md) | — | [ ] |
| Feature List | [feature-list.md](../../generated/feature-list.md) | F001 | [x] |
| API Map | TBD (draft) | TBD (draft) | [ ] |
| Entities | TBD (draft) | TBD (draft) | [ ] |
| Screens | [functional-spec.md § 6](./functional-spec.md#6-screens) | SCR001_Login, SCR003_Profile | [ ] |
| Behavior Logic | TBD (draft) | TBD (draft) | [ ] |
| Permissions Matrix | TBD (draft) | TBD (draft) | [ ] |
| User Stories | TBD (draft) | TBD (draft) | [ ] |
