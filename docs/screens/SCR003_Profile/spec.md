---
status: draft
authored_by: takumi
fcode: F001
created: 2026-12-02
lang: vi
---

# SCR003_Profile — Screen Spec

**Screen**: SCR003_Profile: Profile tạm
**Feature**: F001_SunnerAuthentication
**Type**: composite
**Route**: không có nav route (app không dùng thư viện điều hướng); là tab Profile của vỏ đã đăng nhập (`SignedInShellRoute` → `ProfileScreen`, mã ROUTE### TBD (draft))
**Generated**: 2026-12-02

## 1. Overview

**Purpose:** Màn tạm cho Sunner đã đăng nhập thấy mình đang dùng email nào và đăng xuất khi cần; mở bằng tab Profile trên thanh tab dưới của Home. Màn này nhận lại phần email và nút Logout của Home tạm trước đây (SCR002_Home bản cũ) khi Home được thay bằng thiết kế mới không có Logout (clarifications.md của plan home-screen, Session 2026-12-02). Chưa có thiết kế MoMorph cho phần thân màn này nên bố cục và giá trị hiển thị do bên triển khai chọn theo cùng bộ token của Home, không đặt giá trị riêng ở đây; header và thanh tab dưới lấy từ thiết kế Home (MoMorph [iOS] Home OuH1BUTYT0).
**Actors:** Sunner
**Entry Conditions:** Đã có phiên và đang ở Home, bấm tab Profile trên thanh tab dưới.
**Exit Conditions:** Xác nhận Logout thì về SCR001_Login; bấm tab SAA 2025 hoặc Back hệ thống thì về SCR002_Home (D009 đã chốt); máy chủ từ chối phiên (khi kiểm lại phiên, hoặc khi Home tải dữ liệu nhận 401) thì hiện hộp thoại thông báo, bấm OK mới về SCR001_Login.

## 2. Screen Layout

### Layout Sketch

Màn dọc, vẽ tràn viền dưới thanh trạng thái hệ thống. Ba vùng: header dùng chung với Home ở trên (R1: logo SAA, ô chọn ngôn ngữ thuộc F002_DisplayLanguage, nút tìm kiếm, nút chuông), phần thân (R2) hiện email của tài khoản đang đăng nhập và nút Logout, và thanh tab dưới dùng chung với Home (R3: SAA 2025, Awards, Kudos, Profile — Profile đang chọn). Phần thân không cuộn. Không có nút nổi (FAB) — đã chốt.

```
┌─────────────────────────────────────────┐
│ (thanh trạng thái hệ thống — ngoài app) │
│ R1: Header dùng chung (static)          │
│  [Logo SAA]     [VN ▾]  [🔍]  [🔔]      │
│                                         │
│ R2: Tài khoản (static)                  │
│  email của tài khoản đang đăng nhập     │
│  [ Logout ]                             │
│                                         │
│ R3: Thanh tab dưới dùng chung (static)  │
│  SAA 2025 | Awards | Kudos | [Profile]  │
└─────────────────────────────────────────┘
```

### Layout Regions

| Region ID | Name | Position | Scrollable | Key Components |
|-----------|------|----------|------------|----------------|
| R1 | Header dùng chung | static | no | TBD (draft) |
| R2 | Tài khoản | static | no | TBD (draft) |
| R3 | Thanh tab dưới dùng chung | static | no | TBD (draft) |

R1 và R3 là thành phần dùng chung với SCR002_Home do F003_HomeEventOverview sở hữu; ô chọn ngôn ngữ trong R1 do F002_DisplayLanguage sở hữu (vùng `SCR003/REG001` trong screen-list). F001 chỉ sở hữu R2 và các hộp thoại.

## 3. UI Elements

Chữ hiển thị theo ngôn ngữ VN/EN/JA đang chọn (cơ chế của F002_DisplayLanguage). Nhãn và nội dung các hộp thoại dưới đây do agent soạn, chờ product xác nhận (D001 trong functional-spec § 3); bản JA chưa qua native review. Các mã E01–E04 giữ nguyên số của Home tạm cũ để dễ đối chiếu.

| ID | Element | Type | Required | Default | Visibility | Action | Source | Format | Empty Behavior | Cross-ref |
|----|---------|------|----------|---------|------------|--------|--------|--------|-----------------|-----------|
| E01 | Email tài khoản đang đăng nhập | display field | — | Email của phiên hiện tại | Always | — | store state | raw | dash | TBD (draft) |
| E02 | Logout (VN: "Đăng xuất" · EN: "Log out" · JA: "ログアウト") | button | — | Enabled; khoá khi đang đăng xuất | Always | Mở hộp thoại xác nhận đăng xuất | static | — | — | N/A |
| E03 | Hộp thoại xác nhận đăng xuất (nội dung + nút Xác nhận + nút Huỷ) | dialog | — | Đóng | Conditional | Xác nhận: đăng xuất; Huỷ: đóng hộp thoại | static | — | — | clarifications.md của plan 261130-2228-login-screen, Session 2026-12-01 |
| E04 | Hộp thoại thông báo phiên hết hạn (nội dung + nút OK) | dialog | — | Đóng | Conditional | Bấm OK: xoá phiên và về Login | static | — | — | clarifications.md của plan 261130-2228-login-screen, Session 2026-12-01 (Rest Point 1.5b revision); dùng chung với SCR002_Home |
| E05 | Logo SAA | image | — | Hiển thị | Always | — | static | — | — | thiết kế Home, mục 1 (header); thành phần của F003_HomeEventOverview |
| E06 | Ô chọn ngôn ngữ (cờ + mã + mũi tên) | select | — | Ngôn ngữ đang chọn | Always | Mở danh sách ngôn ngữ dạng popup menu neo ngay dưới ô (hành vi thuộc F002_DisplayLanguage) | store state | raw | — | thiết kế Home, mục 1 (header) |
| E07 | Nút tìm kiếm | button | — | Enabled | Always | Hiện snackbar "Sắp ra mắt" | static | — | — | thiết kế Home, mục 1; clarifications.md của plan home-screen, dòng "Destinations that do not exist yet" |
| E08 | Nút chuông (chấm đỏ ẩn; giữ cờ `hasUnread` để bật sau) | button | — | Enabled | Always | Hiện snackbar "Sắp ra mắt" | static | — | — | thiết kế Home, mục 1; clarifications.md của plan home-screen, dòng "Notification bell red dot" |
| E09 | Tab SAA 2025 (nhãn tiếng Anh ở mọi ngôn ngữ) | button | — | Enabled | Always | Về Home | static | — | — | thiết kế Home, mục 7 (thanh tab dưới) |
| E10 | Tab Awards (nhãn tiếng Anh ở mọi ngôn ngữ) | button | — | Enabled | Always | Mở màn Awards (SCR004_Awards, F004) | static | — | — | thiết kế Home, mục 7 |
| E11 | Tab Kudos (nhãn tiếng Anh ở mọi ngôn ngữ) | button | — | Enabled | Always | Hiện snackbar "Sắp ra mắt" | static | — | — | thiết kế Home, mục 7 |
| E12 | Tab Profile (đang chọn; nhãn tiếng Anh ở mọi ngôn ngữ) | button | — | Đang chọn | Always | — (bấm lại không làm gì) | static | — | — | thiết kế Home, mục 7; clarifications.md của plan home-screen, dòng "Temporary Profile screen layout" |
| E13 | Snackbar "Sắp ra mắt" (VN: "Sắp ra mắt" · EN: "Coming soon" · JA: bản nháp của F003_HomeEventOverview) | message | — | Ẩn cho tới khi bấm một đích chưa có | Always | — | static | raw | hidden | cơ chế của F003_HomeEventOverview; bấm lặp không xếp chồng |

Nhãn bốn tab (SAA 2025, Awards, Kudos, Profile) là nhãn thương hiệu, giữ tiếng Anh ở cả ba ngôn ngữ (clarifications.md của plan home-screen, Session 2026-12-02 (spec gaps), mục English labels); giao diện thanh tab và header do F003_HomeEventOverview và F002_DisplayLanguage đặc tả, không lặp ở đây.

Nội dung hộp thoại E03:

| Phần | VN | EN | JA |
|------|----|----|----|
| Nội dung | "Bạn có muốn đăng xuất không?" | "Do you want to log out?" | "ログアウトしますか？" |
| Nút xác nhận | "Đăng xuất" | "Log out" | "ログアウト" |
| Nút huỷ | "Huỷ" | "Cancel" | "キャンセル" |

Nội dung hộp thoại E04:

| Phần | VN | EN | JA |
|------|----|----|----|
| Nội dung | "Phiên đăng nhập của bạn đã hết hạn. Vui lòng đăng nhập lại." | "Your session has expired. Please sign in again." | "セッションの有効期限が切れました。もう一度ログインしてください。" |
| Nút duy nhất | "OK" | "OK" | "OK" |

## 4. User Actions

> **Scope:** within-screen interactions only. Cross-screen navigation belongs in `## 8. Navigation`.

### Available Actions

| Action | Element | Trigger | Condition | Result on this screen | Source |
|--------|---------|---------|-----------|------------------------|--------|
| Mở hộp thoại đăng xuất | E02 | tap | Không đang đăng xuất | Hiện hộp thoại xác nhận E03 | TBD (draft) |
| Xác nhận đăng xuất | E03 | tap | Hộp thoại đang hiện | Phiên bị xoá; chuyển màn (xem `## 8. Navigation`) | TBD (draft) |
| Huỷ đăng xuất | E03 | tap | Hộp thoại đang hiện | Đóng hộp thoại, ở lại Profile, phiên giữ nguyên | TBD (draft) |
| Xác nhận phiên hết hạn | E04 | tap | Hộp thoại E04 đang hiện | Phiên bị xoá; chuyển sang Login (xem `## 8. Navigation`) | TBD (draft) |
| Mở danh sách ngôn ngữ | E06 | tap | — | Popup menu neo ngay dưới E06; hành vi do F002_DisplayLanguage đặc tả, F001 không định nghĩa | TBD (draft) |
| Bấm một đích chưa có | E07, E08, E11 | tap | — | Hiện snackbar E13, ở lại Profile; bấm lặp không xếp chồng | TBD (draft) |
| Về Home | E09 | tap | — | Rời Profile (xem `## 8. Navigation`) | TBD (draft) |

### Happy Path

1. Sunner thấy email của mình (E01) và nút Logout (E02) trong R2; tab Profile (E12) đang sáng.
2. Sunner bấm Logout (E02); hộp thoại xác nhận E03 hiện ra.
3. Sunner xác nhận; phiên bị xoá và rời màn Profile (xem `## 8. Navigation`). Nếu bấm Huỷ thì hộp thoại đóng và Sunner ở lại Profile.

### Branches

| Decision point | Condition | Outcome on this screen | Source |
|----------------|-----------|------------------------|--------|
| Bước 2 | Máy chủ từ chối phiên khi E03 đang mở | Chỉ E04 hiện, E03 bị che; bấm OK thì rời màn | TBD (draft) |
| Bước 3 | Không có mạng | Không hiện lỗi; vẫn xoá phiên cục bộ và rời màn (D007 trong functional-spec § 3) | TBD (draft) |
| Bước 1 | Sunner bấm E11 (tab Kudos) | Snackbar E13 hiện; ở lại Profile | TBD (draft) |

### Interaction Notes

- **Bấm Logout hoặc OK liên tiếp khi đang đăng xuất chỉ chạy một lần — nút khoá trong lúc chạy** — source: TBD (draft)
- **Bấm tab Profile đang chọn không làm gì** — source: TBD (draft)
- **Back hệ thống trên Profile đưa về Home; Back trên Home thoát app** — source: TBD (draft)

## 5. UI States

| State | Trigger | Visual Behavior | User Action Available | Source |
|-------|---------|----------------|-----------------------|--------|
| default | Vào màn với phiên đã lưu | E01 hiện email; E02 bật; E12 sáng | Bấm E02, tab, header | TBD (draft) |
| confirm-logout | Vừa bấm E02 | Hộp thoại xác nhận E03 hiện bằng ngôn ngữ đang chọn; Huỷ quay về default | Xác nhận hoặc Huỷ | TBD (draft) |
| logging-out | Vừa xác nhận ở E03 | E02 khoá; TBD (draft) — chưa có thiết kế; phiên xoá cục bộ nên chuyển màn gần như ngay | none | TBD (draft) |
| session-rejected | Máy chủ từ chối phiên khi đang dùng app (hết hạn hoặc bị thu hồi; phát hiện khi kiểm lại phiên hoặc khi Home tải dữ liệu nhận 401) | Hộp thoại thông báo E04 hiện đè lên màn bằng ngôn ngữ đang chọn, chỉ có nút OK; chưa xoá phiên, chưa chuyển màn cho tới khi bấm OK | Bấm OK (E04) | TBD (draft) |
| coming-soon | Bấm E07, E08 hoặc E11 | Snackbar E13 hiện rồi tự ẩn; không xếp chồng | Bấm tiếp | TBD (draft) |
| error | Xác nhận đăng xuất khi mất mạng | Không hiện lỗi; vẫn xoá phiên cục bộ và chuyển màn (mặc định D007 trong functional-spec § 3) | none | TBD (draft) |
| success | Phiên đã xoá | Rời màn Profile sang SCR001_Login | none | TBD (draft) |

Màn không có vùng hiển thị dữ liệu tải từ máy chủ nên không có trạng thái loading hay empty; email lấy từ phiên cục bộ (E01 rỗng thì hiện dấu gạch).

## 6. Validation & Feedback

N/A — no validation rules or submit-side error feedback detected.

## 7. Conditional UI

| Condition | Type | Element(s) | Visible when | Hidden when | Notes |
|-----------|------|------------|--------------|-------------|-------|
| Sunner vừa bấm Logout | auth | E03 | Sau khi bấm E02 và phiên chưa bị từ chối | Sau khi bấm Huỷ hoặc xác nhận, hoặc khi phiên đã bị từ chối (E04 thắng) | Hộp thoại xác nhận chỉ bị che khi E04 hiện, không bị ép đóng |
| Máy chủ từ chối phiên khi đang dùng app (kiểm phiên hoặc 401 khi Home tải dữ liệu) | auth | E04 | Phiên bị từ chối và Sunner chưa bấm OK | Sau khi bấm OK (đồng thời chuyển sang Login) | Hộp thoại do lớp vỏ đã đăng nhập vẽ, dùng chung với Home; Back hoặc chạm ra ngoài không đóng nó |

## 8. Navigation

> Phần này sẽ là hình chiếu của `screen-flow.md § Screen Access Paths` khi file đó tồn tại; hiện chưa có, nên mọi dòng dưới đây là dự kiến và sẽ đối chiếu lại khi promote.

### Entry Points

| From | Trigger there | Condition | Source |
|------|----------------|-----------|--------|
| SCR002_Home | Bấm tab Profile trên thanh tab dưới | Đã có phiên | TBD (draft) |

Không có đường vào trực tiếp khác: mở app luôn vào Home, kể cả khi lần trước app bị tắt lúc đang ở Profile (DEC-004 trong technical-spec § 3.2).

### Exits

| Action | Element | Condition | Destination | Result | Source |
|--------|---------|-----------|-------------|--------|--------|
| Xác nhận đăng xuất | E03 | Hộp thoại đang hiện | SCR001_Login | redirect (thay màn, Back không quay về Profile) | TBD (draft) |
| Huỷ đăng xuất | E03 | Hộp thoại đang hiện | (stays on screen) | đóng hộp thoại | TBD (draft) |
| Xác nhận phiên hết hạn | E04 | Máy chủ từ chối phiên, hộp thoại E04 đang hiện | SCR001_Login | redirect (thay màn, Back không quay về Profile) | TBD (draft) |
| Về Home | E09 | — | SCR002_Home | redirect (đổi tab) | TBD (draft) |
| Bấm tìm kiếm, chuông, Kudos | E07, E08, E11 | — | (stays on screen) | snackbar "Sắp ra mắt" | TBD (draft) |
| Bấm tab Awards | E10 | — | SCR004_Awards (F004) | redirect (chuyển tab trong cùng lớp vỏ; giữ giải và vị trí cuộn Awards đang có) | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:79-90`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ShellTabMapping.kt:6-11` |
| Back hệ thống | — | Đang ở Profile | SCR002_Home | redirect (đổi tab; D009 đã chốt) | TBD (draft) |

## 9. Accessibility

| Aspect | Status | Notes |
|--------|--------|-------|
| ARIA roles/labels | [EXPECTED] | Email, nút Logout, các nút header, các tab và hộp thoại có mô tả cho trình đọc màn hình (TalkBack); nhãn trợ năng theo ngôn ngữ đang chọn |
| Keyboard navigation | [EXPECTED] | Thứ tự focus: header (ô chọn ngôn ngữ, tìm kiếm, chuông), email (nếu focus được), nút Logout, thanh tab dưới |
| Focus management | [EXPECTED] | Hộp thoại E03 và E04 giữ focus trong hộp thoại cho tới khi đóng, trả focus về E02 khi Huỷ |
| Screen reader compatibility | [EXPECTED] | Email, nhãn nút, tab đang chọn và nội dung hộp thoại đọc được bằng TalkBack, bằng ngôn ngữ đang chọn |
| Error announcement | [EXPECTED] | Snackbar E13 được đọc ra khi xuất hiện; không có thông báo lỗi nào khác trên màn này |

## 10. Responsive Behavior

N/A — no responsive behavior found in source.
