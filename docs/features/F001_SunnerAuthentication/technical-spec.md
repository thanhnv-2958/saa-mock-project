---
status: implemented
fcode: F001
authored_by: takumi
created: 2026-12-01
lang: vi
---

# F001_SunnerAuthentication — Technical Spec

**Priority**: P0
**Type**: mixed
**Generated**: 2026-12-01

**See also:** [`functional-spec.md`](./functional-spec.md) — mô tả dễ hiểu, quyết định còn mở, yêu cầu/luật nghiệp vụ dạng một dòng, màn hình, user story, kịch bản và edge case cho BA/QA.

## 1. Technical Overview

F001 cho người dùng đăng nhập vào app Android (Kotlin, Jetpack Compose) bằng một tài khoản Google bất kỳ, giữ phiên qua các lần mở app (kể cả khi không có mạng), đăng xuất được sau khi xác nhận, và khi máy chủ từ chối phiên thì hiện thông báo rồi quay về Login sau khi người dùng bấm OK. App lấy Google ID token qua Credential Manager rồi đổi lấy phiên Supabase bằng `signInWithIdToken`. **Không còn giới hạn domain** (clarifications.md, dòng "2026-12-01, requirement change by user"): không có hook phía server, không có gợi ý hosted-domain ở client, không có lỗi sai domain; đăng nhập bằng email/mật khẩu vẫn tắt, chỉ đăng nhập Google. Feature chạm ba phần: app Android (UI Compose, Credential Manager, Supabase client), Supabase local (Auth bật provider Google, tắt provider email) và cấu hình Google Cloud OAuth do người dùng tự tạo. Tên handler/component trong spec này là tên thiết kế ban đầu (ví dụ `GoogleSignInClient`, `AuthGate`); mã nguồn đã có trong `android/app/src/main/java/com/thanhdnv/saa/auth/` và dùng tên khác (ví dụ `GoogleIdTokenProvider`, `AppRootViewModel`) — xem § 5.4.

## 2. Action Index

| # | Action (handler) | Method · Path | Codes | Writes | Detail |
|---|---|---|---|---|---|
| **A0** | *cross-cutting — belongs to no single action* | — | FR-001, FR-002 | — | § 4.4 |
| **A1** | `LoginViewModel#onLoginClick` (planned) | — | FR-102, FR-201, FR-202, FR-203, FR-204, FR-105, US001, US002, BR-002, BR-003, DEC-001, DEC-003, SM-001, INT-001, INT-002 | `auth.users` *(Supabase Auth ghi)* | § 3.1 ▸ **diagram** |
| **A2** | ~~`enforce_sunner_email_domain`~~ *(đã gỡ 2026-12-01)* | ~~hook · Supabase Auth~~ | — *(FR-602, BR-001 đã gỡ)* | — | § 3.1 |
| **A3** | `AuthGate#resolveStartDestination` (planned) | — | FR-101, FR-104, FR-105, US003, DEC-004, DEC-005 | — *(chỉ xoá phiên cục bộ sau khi bấm OK ở hộp thoại phiên hết hạn)* | § 3.2 |
| **A4** | `HomeViewModel#onLogoutClick` (planned) | — | FR-103, FR-105, FR-301, FR-302, FR-303, FR-304, US004 | — *(xoá phiên cục bộ)* | § 3.3 |

## 3. Actions

### 3.1 CAP-01 — Đăng nhập bằng Google @sun-asterisk.com

Luồng chạy hoàn toàn từ handler A1 trên máy, gọi Supabase Auth; A2 (hook chặn domain) đã gỡ nên không còn bước kiểm tra tài khoản ở server ngoài việc Supabase xác minh ID token. Sơ đồ đặt ở mức capability; các block bên dưới chỉ giữ dữ kiện. Nhánh lỗi mạng và lỗi chung không vẽ lại (xem DEC-001, DEC-003 trong A1).

> **Ghi chú (2026-12-01):** tên capability ở tiêu đề trên nhắc `@sun-asterisk.com` theo yêu cầu cũ; yêu cầu đó đã bị thay thế (clarifications.md, "requirement change by user") — mọi tài khoản Google đều đăng nhập được.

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
UI · bấm nút (E06 của SCR001_Login) → `` `LoginViewModel#onLoginClick` `` (planned)
`FR-102` `FR-105` `FR-201` `FR-202` `FR-203` `FR-204` `US001` `US002` · `SCR001_Login` · `SM-001` `INT-001` `INT-002`

**Who** · Người dùng (Sunner) chưa có phiên; không cần xác thực trước khi bấm.
**FE** · SCR001_Login hiển thị khung tĩnh (FR-201), nút đăng nhập (E06) với nhãn "LOGIN With Google" cố định ở mọi ngôn ngữ, biểu tượng spinner ở bên trái trong nút khi đang xử lý (nhãn và biểu tượng Google vẫn hiện) và một dòng lỗi chữ cam dưới nút (E07). Chuỗi hiển thị (trừ nhãn nút) lấy từ cơ chế bản địa hoá của F002_DisplayLanguage. TBD (draft) cho tên file.
**Request** · không có request HTTP trực tiếp từ UI. Gửi tới Credential Manager: web client ID (đọc từ cấu hình cục bộ, § 4.6) và nonce đã băm SHA-256. Gửi tới Supabase Auth: provider `google` + Google ID token + nonce gốc (xem § 5.3, mục 2).
**BE** · `` `GoogleSignInClient#getIdToken` `` (planned) — INT-001: lấy Google ID token từ bộ chọn tài khoản trên thiết bị *(§ 4.5)*. `` `AuthRepository#signInWithGoogleIdToken` `` (planned) — INT-002: đổi ID token lấy phiên Supabase *(§ 4.5)*.
**Rule**
- ~~**BR-001 — Chỉ tài khoản có email `@sun-asterisk.com` VÀ claim `hd` = `sun-asterisk.com` được đăng nhập.**~~ **Đã gỡ** (clarifications.md, "2026-12-01, requirement change by user"): mọi tài khoản Google đều đăng nhập được. Mã BR-001 không dùng lại.
- **BR-002 — Người dùng huỷ bộ chọn tài khoản không phải lỗi.** Kết quả Cancelled đưa SM-001 về `idle`, không đặt thông báo lỗi nào.
- **BR-003 — Đang đăng nhập thì bỏ qua mọi lần bấm nút.** Nút bị khoá khi SM-001 ở `loading`, nên không bao giờ có hai yêu cầu đồng thời (chống bấm đúp).
- DEC-001 · DEC-003 quyết định dòng lỗi nào hiện dưới nút (DEC-002 đã gỡ):

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-001** | render | lỗi do không có kết nối mạng (không gọi được Google hoặc Supabase) | dòng lỗi mạng, chữ cam dưới nút | TBD |
| ~~**DEC-002**~~ | — | **Đã gỡ** — lỗi sai domain (HTTP 403 `DOMAIN_NOT_ALLOWED`) không còn tồn tại vì hook A2 đã xoá; thay thế bởi clarifications.md, "2026-12-01, requirement change by user". Mã DEC-002 không dùng lại | — | — |
| **DEC-003** | render | mọi lỗi còn lại (Credential Manager lỗi, Supabase lỗi không phân loại được) | dòng lỗi chung, chữ cam dưới nút | TBD |

**Result** · thành công: Supabase Auth tạo hoặc cập nhật user và cấp phiên, SDK lưu phiên trên thiết bị, app điều hướng sang SCR002_Home và thay SCR001_Login trong back stack nên Back không quay về Login (FR-102, FR-105). Thất bại: lưu loại lỗi (mạng / chung), hiển thị theo bảng DEC ở trên, nút dùng lại được. Trạng thái màn hình đi theo SM-001 (idle → loading → success | error | cancelled → idle, *§ 4.3*).
**Source:** TBD (draft)

---

#### A2 · Hook chặn email ngoài domain *(background, no FE)*
~~`hook · Supabase Auth` → `enforce_sunner_email_domain`~~ · ~~`FR-602`~~ · ~~`BR-001`~~

**Đã gỡ** (clarifications.md, "2026-12-01, requirement change by user"). Hook `before-user-created` và hàm `public.enforce_sunner_email_domain` bị xoá khỏi backend; Supabase không còn kiểm email hay claim `hd` của tài khoản Google, nên không còn kết quả từ chối HTTP 403 `DOMAIN_NOT_ALLOWED`. Mã A2, FR-602 và BR-001 không dùng lại; A3, A4 giữ nguyên số.

### 3.2 CAP-02 — Khôi phục phiên khi mở app

#### A3 · Chọn màn khởi động theo phiên đã lưu và xử lý phiên bị từ chối
UI · app khởi động, hoặc phiên bị từ chối khi đang dùng → `` `AuthGate#resolveStartDestination` `` (planned)
`FR-101` `FR-104` `FR-105` `US003` · `SCR001_Login` `SCR002_Home`

**Who** · Sunner, mọi lần mở app; không cần phiên trước đó.
**FE** · không có màn riêng; điều hướng khởi động mở SCR002_Home hoặc SCR001_Login, và Login/Home thay nhau trong back stack nên Back không quay về màn trước (FR-105, quyết định D002 đã chốt). Khi phiên bị từ chối lúc đang dùng thì SCR002_Home hiện hộp thoại thông báo phiên hết hạn (E04, một nút OK, chữ theo ngôn ngữ đang chọn) và chưa chuyển màn; bấm OK thì chuyển từ SCR002_Home sang SCR001_Login. Màn chờ trong lúc khởi tạo phiên: xem § 5.3, mục 7.
**BE** · `` `AuthRepository#currentSession` `` (planned) đọc phiên Supabase đã lưu trên thiết bị; SDK tự nạp và làm mới phiên. Phiên đã lưu mà không làm mới được vì mất mạng vẫn tính là có phiên (vào Home). `AuthGate` cũng theo dõi trạng thái phiên từ `AuthRepository`; khi máy chủ từ chối phiên (token bị từ chối hoặc làm mới thất bại vì phiên không hợp lệ) thì báo cho tầng UI hiện hộp thoại; chỉ khi người dùng bấm OK mới xoá phiên cục bộ và điều hướng về Login (FR-104).
**Rule** · DEC-004 quyết định màn khởi động, DEC-005 quyết định khi phiên bị từ chối lúc đang dùng:

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-004** | flow | có phiên Supabase đã lưu (kể cả khi không có mạng để làm mới) | vào thẳng SCR002_Home, bỏ qua SCR001_Login; không có phiên thì hiện SCR001_Login. Đã chốt trong clarifications.md (Session 2026-12-01) | TBD |
| **DEC-005** | flow | máy chủ từ chối phiên khi đang dùng app (token bị từ chối hoặc làm mới thất bại vì phiên không hợp lệ — hết hạn hoặc bị thu hồi) | hộp thoại thông báo hiện ra (một nút OK), chưa chuyển màn; bấm OK thì phiên bị xoá, app chuyển sang SCR001_Login, Home rời khỏi back stack; mất mạng đơn thuần không bị coi là từ chối. Đã chốt trong clarifications.md (Session 2026-12-01, dòng "Rest Point 1.5b revision") | TBD |

**Result** · khi khởi động: read-only — **không ghi dữ liệu**, chỉ điều hướng. Khi phiên bị từ chối (DEC-005): hiện hộp thoại thông báo; sau khi bấm OK thì xoá phiên lưu trên thiết bị rồi điều hướng về SCR001_Login; không ghi bảng nào của app.
**Source:** TBD (draft)

### 3.3 CAP-03 — Home tạm và đăng xuất

#### A4 · Bấm Logout trên Home tạm
UI · bấm nút Logout (E02 của SCR002_Home), rồi xác nhận ở hộp thoại (E03) → `` `HomeViewModel#onLogoutClick` `` (planned)
`FR-103` `FR-105` `FR-301` `FR-302` `FR-303` `FR-304` `US004` · `SCR002_Home`

**Who** · Sunner đang có phiên.
**FE** · SCR002_Home hiển thị email của tài khoản đang đăng nhập (E01, lấy từ phiên hiện tại) và nút Logout (E02). Bấm Logout thì hiện hộp thoại xác nhận (E03) trước khi đăng xuất; Huỷ đóng hộp thoại và ở lại Home. Chuỗi hiển thị (cả hộp thoại) theo ngôn ngữ đang chọn của F002_DisplayLanguage.
**BE** · `` `AuthRepository#signOut` `` (planned) kết thúc phiên Supabase và xoá phiên lưu trên thiết bị; chỉ gọi sau khi người dùng xác nhận ở hộp thoại (FR-304).
**Result** · xác nhận: phiên bị xoá, app điều hướng về SCR001_Login và Home rời khỏi back stack (FR-105); mở lại app thì A3 đưa tới SCR001_Login. Huỷ: không đổi gì, ở lại SCR002_Home. Không ghi bảng nào của app.
**Source:** TBD (draft)

### 3.4 Edge cases

| Action | Scenario | Behavior |
|---|---|---|
| A1 | Bấm nút hai lần liên tiếp | Lần hai bị bỏ qua vì nút khoá khi SM-001 ở `loading` (BR-003) |
| A1 | Mất mạng khi gọi Google hoặc Supabase | SM-001 về trạng thái lỗi mạng, hiện dòng lỗi mạng (DEC-001); bấm lại được |
| A1 | Chọn Gmail cá nhân hoặc tài khoản Workspace bất kỳ | Đăng nhập như mọi tài khoản Google khác và vào Home; không có kiểm tra domain (clarifications.md, "2026-12-01, requirement change by user") |
| A1 | Huỷ bộ chọn tài khoản | Về `idle`, không báo lỗi (BR-002) |
| A1 | Credential Manager trả lỗi cấu hình (ví dụ chưa điền client ID) | Coi là lỗi chung (DEC-003) |
| A1 | Xoay màn hình khi đang `loading` | Giữ trạng thái `loading`, không gửi lại yêu cầu (trạng thái nằm ở ViewModel) |
| A3 | Có phiên lưu nhưng không làm mới được vì mất mạng | Vào Home bằng phiên đã lưu (D003 đã chốt trong functional-spec § 3) |
| A3 | Máy chủ từ chối phiên khi đang dùng app | Hiện hộp thoại thông báo (một nút OK); bấm OK thì xoá phiên cục bộ và về SCR001_Login (DEC-005) |
| A3 | Khoá lưu phiên mất hẳn hoặc dữ liệu lưu hỏng (xem § 5.3, mục 5) | Coi như chưa có phiên: xoá dữ liệu hỏng, vào SCR001_Login, không hiện hộp thoại phiên hết hạn |
| A3 | Keystore tạm thời không đọc được (bận, bị khoá) khi mở app | Màn chờ giữ tối đa 6 lần thử (~7,75 giây), rồi vào SCR001_Login mà không xoá phiên; lần mở sau còn phiên |
| A3 | Thoát app khi hộp thoại phiên hết hạn đang hiện | Phiên chưa bị xoá; lần mở sau vẫn vào Home và gặp lại hộp thoại khi máy chủ từ chối phiên (đã xác nhận — clarifications.md) |
| A1 · A3 · A4 | Bấm Back sau đăng nhập, đăng xuất hoặc bị đưa về Login | Không quay về màn trước vì Login và Home thay nhau trong back stack (FR-105) |
| A4 | Bấm Huỷ ở hộp thoại xác nhận | Đóng hộp thoại, phiên giữ nguyên, ở lại SCR002_Home |
| A4 | Logout khi mất mạng | Vẫn xoá phiên cục bộ và về SCR001_Login (D007 trong functional-spec § 3) |

## 4. Shared Foundation

### 4.1 Components

| Component | Responsibility | Used in | File |
|---|---|---|---|
| `LoginViewModel` (planned) | giữ SM-001, điều phối đăng nhập | A1 | TBD (draft) |
| `GoogleSignInClient` (planned) | bọc Credential Manager (INT-001) | A1 | TBD (draft) |
| `AuthRepository` (planned) | bọc Supabase Auth: đổi ID token lấy phiên, đọc phiên, phát trạng thái phiên (kể cả khi bị từ chối), đăng xuất (INT-002) | A1, A3, A4 | TBD (draft) |
| `AuthGate` (planned) | chọn màn khởi động theo phiên; báo hiện hộp thoại khi phiên bị từ chối rồi về Login sau khi bấm OK | A3 | TBD (draft) |
| `HomeViewModel` (planned) | cung cấp email hiện tại, giữ trạng thái hộp thoại xác nhận, xử lý Logout sau khi xác nhận | A4 | TBD (draft) |

Composable của SCR001_Login và SCR002_Home mô tả ở `screens/*/spec.md`, không lặp lại ở đây.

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
**Source:** TBD (draft)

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

### 4.4 Shared Rules

#### Bin 3 — cross-cutting, belongs to no single action

**A0 · FR-001 / FR-002 — client ID Google đọc từ cấu hình cục bộ không đưa vào git, và Supabase local bật đăng nhập Google (provider email tắt).**
Thuộc phần dựng môi trường, áp dụng cho cả luồng đăng nhập chứ không riêng action nào — **cross-cutting, không phải luật của một action**. Thiếu một trong hai thì đăng nhập thật không chạy được. `auth.enable_signup` phải giữ bật, nếu không lần đăng nhập Google đầu tiên (tạo user) hỏng; việc tắt đăng ký bằng email do provider email `enabled = false`.
**Source:** TBD (draft)

#### Bin 2 — used by ≥2 named actions

~~**BR-001 — Chỉ tài khoản có email `@sun-asterisk.com` VÀ claim `hd` = `sun-asterisk.com` được vào hệ thống.**~~
**Đã gỡ** (clarifications.md, "2026-12-01, requirement change by user"): không còn luật domain ở client lẫn server; mọi tài khoản Google đều đăng nhập được. Mã BR-001 không dùng lại. Hệ quả: ai có tài khoản Google cũng vào được Home; khi app giữ dữ liệu thật cần thêm lớp phân quyền (xem `docs/system/permissions.md`).

### 4.5 Algorithms & Integrations

### Lấy Google ID token qua Credential Manager (INT-001)
**Linked FR:** FR-202
**Used in:** A1
**Source:** TBD (draft)
**Type:** api-call
**Target:** Android Credential Manager (Sign in with Google)
**Payload:** web client ID (từ cấu hình cục bộ), nonce đã băm SHA-256 (§ 5.3, mục 2); không có bộ lọc domain
**Failure handling:** người dùng huỷ → Cancelled (BR-002); không có tài khoản hoặc Credential Manager lỗi → lỗi chung (DEC-003). Không tự thử lại; người dùng bấm nút lần nữa.

### Đổi Google ID token lấy phiên Supabase (INT-002)
**Linked FR:** FR-102
**Used in:** A1
**Source:** TBD (draft)
**Type:** api-call
**Target:** Supabase Auth local (đăng nhập bằng ID token, provider Google)
**Payload:** provider `google`, Google ID token, nonce gốc (§ 5.3, mục 2); không kèm secret.
**Failure handling:** không có mạng → lỗi mạng (DEC-001); lỗi khác → lỗi chung (DEC-003). Không còn nhánh lỗi sai domain (DEC-002 đã gỡ). Không tự thử lại.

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
- ~~**SC-002** *(A1, A2)* Tài khoản ngoài domain bị Supabase từ chối, app hiện dòng lỗi sai domain (covers FR-602, DEC-002).~~ **Đã gỡ** cùng yêu cầu domain (clarifications.md, "2026-12-01, requirement change by user"); mã SC-002 không dùng lại.
- **SC-003** *(A1)* Lỗi mạng và lỗi chung hiện đúng dòng lỗi; huỷ chọn không hiện lỗi; bấm đúp chỉ gửi một yêu cầu (covers FR-203, FR-204, BR-002, BR-003, DEC-001, DEC-003).
- **SC-004** *(A3, A4)* Có phiên (kể cả khi không có mạng) thì mở app vào thẳng Home; phiên bị máy chủ từ chối thì hiện hộp thoại, bấm OK mới xoá phiên và về Login; Logout chỉ chạy sau khi xác nhận, xoá phiên, mở lại app vào Login; Back không quay về màn trước (covers FR-101, FR-103, FR-104, FR-105, FR-304, DEC-004, DEC-005).

Phần giao diện kiểm bằng ảnh chụp emulator đối chiếu thiết kế (visual-contract); phần logic (SM-001, chọn màn khởi động, phân loại lỗi, kiểm phiên) kiểm bằng unit test viết trước (RED-first).

#### US001_SignInWithGoogle *(A1)*

**Independent Test:** unit test `LoginViewModel` với `GoogleSignInClient` và `AuthRepository` giả trả token và phiên hợp lệ; kiểm SM-001 đi `idle → loading → success` và có lệnh điều hướng sang Home.

**Acceptance Scenarios:**

1. **Given** Sunner ở SCR001_Login, **When** chọn một tài khoản Google bất kỳ, **Then** có phiên hợp lệ và SCR002_Home hiện ra.
2. ~~**Given** tài khoản ngoài domain, **Then** hook từ chối.~~ **Đã gỡ** (clarifications.md, "2026-12-01, requirement change by user").
3. **Given** đăng nhập thành công và SCR002_Home hiện ra, **When** bấm Back, **Then** không quay về SCR001_Login (FR-105).

#### US002_SeeSignInError *(A1)*

**Independent Test:** unit test `LoginViewModel` với `AuthRepository` giả lần lượt trả lỗi mạng, lỗi khác và Cancelled; kiểm loại lỗi trong SM-001.

**Acceptance Scenarios:**

1. **Given** thiết bị mất mạng, **When** bấm nút đăng nhập, **Then** SM-001 vào lỗi `network` và dòng lỗi mạng hiện dưới nút.
2. **Given** bộ chọn tài khoản đang mở, **When** người dùng huỷ, **Then** SM-001 về `idle` và không có dòng lỗi.

#### US003_ResumeSession *(A3)*

**Independent Test:** unit test `AuthGate` với `AuthRepository` giả có và không có phiên; kiểm màn khởi động là Home hoặc Login, kể cả khi `AuthRepository` giả báo mất mạng lúc làm mới; kiểm khi `AuthRepository` giả báo phiên bị từ chối thì có trạng thái hiện hộp thoại, chưa xoá phiên, và chỉ sau khi bấm OK mới xoá phiên và điều hướng về Login.

**Acceptance Scenarios:**

1. **Given** phiên Supabase còn hợp lệ, **When** mở app, **Then** vào thẳng SCR002_Home.
2. **Given** chưa có phiên, **When** mở app, **Then** hiện SCR001_Login.
3. **Given** có phiên đã lưu nhưng không có mạng, **When** mở app, **Then** vào thẳng SCR002_Home.
4. **Given** Sunner đang ở SCR002_Home, **When** máy chủ từ chối phiên, **Then** hộp thoại thông báo hiện ra (một nút OK), chưa chuyển màn.
5. **Given** hộp thoại phiên hết hạn đang hiện, **When** Sunner bấm OK, **Then** phiên bị xoá và SCR001_Login hiện ra.

#### US004_SignOut *(A4)*

**Independent Test:** unit test `HomeViewModel` với `AuthRepository` giả; kiểm `signOut` chỉ được gọi sau khi xác nhận (Huỷ thì không gọi) và có lệnh điều hướng về Login.

**Acceptance Scenarios:**

1. **Given** Sunner ở SCR002_Home, **When** bấm Logout rồi xác nhận ở hộp thoại, **Then** phiên bị xoá và SCR001_Login hiện ra.
   - **Given** hộp thoại xác nhận đang hiện, **When** bấm Huỷ, **Then** ở lại SCR002_Home, phiên giữ nguyên.
2. **Given** đã Logout, **When** mở lại app, **Then** vào SCR001_Login (không còn phiên).

### 5.2 Assumptions

- *(A1)* Bấm lại sau lỗi thì dòng lỗi cũ bị xoá trước khi vào `loading`; ViewModel lưu loại lỗi chứ không lưu chuỗi, nên đổi ngôn ngữ lúc đang hiện lỗi thì dòng lỗi hiện bằng ngôn ngữ mới.
- *(A1)* Không có lớp phân quyền: mọi tài khoản Google đăng nhập được đều vào Home (clarifications.md, "2026-12-01, requirement change by user"). Khi app có dữ liệu thật cần thêm lớp phân quyền riêng.
- *(A3)* SDK Supabase tự lưu và làm mới phiên; app không tự giữ hay làm mới token. Chỉ lỗi báo phiên không hợp lệ mới xoá phiên (DEC-005); lỗi mạng khi làm mới thì giữ phiên. Hộp thoại phiên hết hạn chỉ có nút OK; Back hoặc chạm ra ngoài không đóng nó (đã xác nhận — clarifications.md).
- *(A1)* Google Cloud OAuth clients do người dùng tạo; khi chưa điền client ID thì app vẫn build và chạy, chỉ đăng nhập thật không thành công.

### 5.3 Unresolved Questions

Các mục đã được mã nguồn trả lời (thư mục `android/app/src/main/java/com/thanhdnv/saa/auth/`, đối chiếu ngày 2026-12-01) giữ dạng gạch ngang kèm **Đã chốt**, theo cách của mục 5 cũ. Không còn câu hỏi nào mở ngoài việc đổi tên handler/component (§ 5.4).

1. ~~**Chọn API Credential Manager và cách gợi ý domain** *(A1)*~~ **Đã chốt**: dùng `GetSignInWithGoogleOption` (tuỳ chọn "Sign in with Google" cho nút bấm) trong `CredentialManagerGoogleIdTokenProvider`, nhận về `GoogleIdTokenCredential`. Không đặt gợi ý hosted-domain vì giới hạn domain đã gỡ (clarifications.md, "2026-12-01, requirement change by user").
2. ~~**Nonce khi đổi ID token** *(A1)*~~ **Đã chốt**: mỗi lần đăng nhập sinh một nonce ngẫu nhiên (`GoogleSignInNonce`); bản gốc gửi cho Supabase (`signInWith(IDToken)`, trường `nonce`), bản băm SHA-256 dạng hex gửi cho Google qua `setNonce`, nên ID token ăn cắp không dùng lại được cho lần đăng nhập khác. Supabase local giữ `skip_nonce_check = false` trong `backend/supabase/config.jsonc`.
3. ~~**Loại hook và ngôn ngữ cài đặt** *(A2)*~~ **Đã gỡ**: không còn hook (xem A2).
4. ~~**Phân loại lỗi ở client** *(A1)*~~ **Đã chốt**: `SignInFailureClassifier` đổi mọi exception thành một trong ba kết quả. `GetCredentialCancellationException` → Cancelled (không lỗi). Mọi `IOException` (kể cả timeout) → lỗi mạng. Còn lại, kể cả `RestException` của Supabase và `NoCredentialException` → lỗi chung. Không còn loại lỗi sai domain.
5. ~~**Nơi lưu phiên** *(A3)*~~ **Đã chốt** (clarifications.md, Session 2026-12-01): phiên được mã hoá bằng khoá AES-256-GCM trong Android Keystore (`EncryptedSessionManager`, `KeystoreSessionCipher`) trước khi ghi xuống máy, không lưu dạng chữ thường; vẫn tắt sao lưu.
   - **Mất khoá hẳn thì bỏ phiên.** Các trường hợp: `UnrecoverableKeyException`, `KeyPermanentlyInvalidatedException`, `AEADBadTagException`, thiếu khoá, hoặc dữ liệu hỏng (Base64 sai, bản mã quá ngắn, JSON không đọc được). App xoá dữ liệu đã lưu và coi như chưa có phiên (Login); đây không phải máy chủ từ chối nên không hiện hộp thoại phiên hết hạn.
   - **Lỗi Keystore tạm thời thì giữ phiên.** Keystore bận hoặc đang khoá: màn chờ (splash) ở lại tối đa 6 lần thử, chờ 0,25 + 0,5 + 1 + 2 + 4 giây (~7,75 giây). Hết lần thử thì hiện Login và không xoá gì, nên lần mở sau vẫn còn phiên.
   - **Lưu mới thay khoá không dùng được nữa.** Khi ghi phiên, nếu khoá cũ không thể dùng (`UnrecoverableKeyException`, `KeyPermanentlyInvalidatedException`) thì tạo khoá mới thay thế; lỗi Keystore tạm thời thì không thay khoá, để khỏi làm mất phiên đang lưu.
6. ~~**Xoá trạng thái Credential Manager khi Logout** *(A4)*~~ **Đã chốt**: có. `AuthRepository#signOut` kết thúc phiên rồi gọi `clearCredentialState()` nên lần đăng nhập sau Credential Manager không nhớ tài khoản cũ. Lỗi khi xoá chỉ ghi log và bỏ qua (Logout vẫn xong).
7. ~~**Màn chờ lúc khởi tạo phiên** *(A3)*~~ **Đã chốt**: dùng splash screen của hệ thống, giữ đến khi biết cả ngôn ngữ đã lưu lẫn phiên đã lưu (`MainActivity` hỏi `AppRootViewModel.isReady`). Thời gian chờ tối đa khi Keystore lỗi tạm thời: xem mục 5.
8. ~~**Cách cài đặt back stack** *(A1, A3, A4)*~~ **Đã chốt**: `AppRootViewModel` chỉ giữ một màn gốc (Loading, Login hoặc Home) suy ra từ trạng thái phiên; Login và Home không bao giờ xếp chồng nên Back từ một trong hai thoát app.
9. ~~**Phát hiện phiên bị từ chối khi đang dùng** *(A3)*~~ **Đã chốt**: `SupabaseAuthRepository.validateSession()` chạy khi Home trở lại foreground (offline thì bỏ qua), một lần tại một thời điểm.
   - Chờ SDK nạp xong phiên tối đa 10 giây; chưa đăng nhập, hoặc access token đã quá hạn thì không kết luận gì (việc làm mới sẽ quyết định).
   - Gọi lấy user hiện tại (có làm mới phiên). Mã lỗi thu hồi (`SessionNotFound`, `SessionExpired`, `UserBanned`, `UserNotFound`, `RefreshTokenNotFound`, `RefreshTokenAlreadyUsed`) → từ chối ngay.
   - HTTP 401/403 khác: có thể chỉ vì token cũ, nên thử làm mới trước; làm mới bị từ chối bằng 4xx (trừ 408, 429) hoặc mã thu hồi thì từ chối phiên.
   - Mất mạng (`IOException`), 5xx, 408, 429 và lỗi không rõ: không đổi gì, giữ phiên. Phiên bị từ chối chuyển trạng thái sang `Rejected` (hộp thoại); dữ liệu phiên chỉ bị xoá sau khi bấm OK (`acknowledgeSessionRejection`), kể cả nếu app bị tắt giữa chừng.

### 5.4 Source References

Mã nguồn: `android/app/src/main/java/com/thanhdnv/saa/auth/` (đăng nhập, phiên, Keystore) và `.../ui/navigation/` (màn gốc). Tên trong spec này vẫn là tên thiết kế ban đầu: `GoogleSignInClient` ≈ `GoogleIdTokenProvider` / `CredentialManagerGoogleIdTokenProvider`, `AuthGate` ≈ `AppRootViewModel`; `LoginViewModel` và `AuthRepository` trùng tên. Chưa đối chiếu lại toàn bộ — chạy `/tkm:rebuild-spec --features F001` để reconcile.

#### Data Flow

Derived from § 3 above:

```text
Bấm nút -> LoginViewModel -> Credential Manager (Google ID token) -> Supabase Auth (ID token + nonce + provider) -> phiên lưu mã hoá trên thiết bị -> điều hướng Home
```

### 5.5 Artifact References

| Artifact | File | Codes Used | Reviewed |
|----------|------|------------|----------|
| System Overview | TBD (draft) | TBD (draft) | [ ] |
| Architecture | TBD (draft) | TBD (draft) | [ ] |
| Feature List | [feature-list.md](../../generated/feature-list.md) | F001 | [x] |
| API Map | TBD (draft) | TBD (draft) | [ ] |
| Entities | TBD (draft) | TBD (draft) | [ ] |
| Screens | [functional-spec.md § 6](./functional-spec.md#6-screens) | TBD (draft) | [ ] |
| Behavior Logic | TBD (draft) | TBD (draft) | [ ] |
| Permissions Matrix | TBD (draft) | TBD (draft) | [ ] |
| User Stories | TBD (draft) | TBD (draft) | [ ] |
