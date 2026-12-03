---
status: draft
authored_by: takumi
fcode: F001
created: 2026-12-01
lang: vi
---

# SCR001_Login — Screen Spec

**Screen**: SCR001_Login: Login
**Feature**: F001_SunnerAuthentication
**Type**: composite
**Route**: `login` (nav route trong app Android)
**Generated**: 2026-12-01

## 1. Overview

**Purpose:** Sunner dùng màn này khi mở app mà chưa có phiên (lần đầu hoặc sau khi đăng xuất) để đăng nhập bằng một tài khoản Google bất kỳ (không giới hạn domain). Nguồn thiết kế: MoMorph [iOS] Login 8HGlvYGJWq (Figma node 6885:8963, 375×812); mọi giá trị màu, cỡ chữ, khoảng cách lấy từ thiết kế đó.
**Actors:** Sunner
**Entry Conditions:** Mở app mà không có phiên hợp lệ, hoặc vừa đăng xuất từ SCR003_Profile.
**Exit Conditions:** Đăng nhập thành công và chuyển sang SCR002_Home. Lỗi hoặc huỷ thì ở lại màn này.

## 2. Screen Layout

### Layout Sketch

Màn dọc, vẽ tràn viền dưới thanh trạng thái hệ thống (thanh này không do app vẽ; biểu tượng trên thanh hiển thị màu sáng vì app luôn tối — `SystemBarStyle.dark` trong `MainActivity`). Ảnh nền nghệ thuật phủ cả màn. Header ở trên: logo Sun* Annual Awards bên trái, ô chọn ngôn ngữ bên phải (vùng R1 này thuộc F002_DisplayLanguage về hành vi). Giữa màn là dòng "ROOT FURTHER" (R2). Phía dưới là mô tả, nút đăng nhập và dòng lỗi (R3); dòng bản quyền nằm cuối màn (R4). Thứ tự các phần theo specs MoMorph; vị trí và kích thước chính xác xem thiết kế.

```
┌─────────────────────────────────────────┐
│ (thanh trạng thái hệ thống — ngoài app) │
│ R1: Header (static)                     │
│  [Logo Sun* Annual Awards]     [VN ▾]   │
│                                         │
│ R2: Brand (static)                      │
│  ROOT FURTHER                           │
│                                         │
│ R3: Login (static + trạng thái)         │
│  Mô tả giới thiệu                       │
│  [ LOGIN With Google  (G) ]             │
│  dòng lỗi chữ cam (khi có lỗi)          │
│                                         │
│ R4: Footer (static)                     │
│  Bản quyền thuộc về Sun* © 2025         │
└─────────────────────────────────────────┘
```

### Layout Regions

| Region ID | Name | Position | Scrollable | Key Components |
|-----------|------|----------|------------|----------------|
| R1 | Header | static | no | TBD (draft) |
| R2 | Brand | static | no | TBD (draft) |
| R3 | Login | static | no | TBD (draft) |
| R4 | Footer | static | no | TBD (draft) |

## 3. UI Elements

| ID | Element | Type | Required | Default | Visibility | Action | Source | Format | Empty Behavior | Cross-ref |
|----|---------|------|----------|---------|------------|--------|--------|--------|-----------------|-----------|
| E01 | Ảnh nền | image | — | Hiển thị | Always | — | static | — | — | design: toàn màn (thấy trong thiết kế, không có trong specs CSV) |
| E02 | Logo Sun* Annual Awards | image | — | Hiển thị | Always | — | static | — | — | design: 6885:8977 |
| E03 | Ô chọn ngôn ngữ (cờ + "VN" + mũi tên) | select | — | VN | Always | Mở danh sách ngôn ngữ dạng popup menu neo ngay dưới ô (hành vi thuộc F002_DisplayLanguage) | store state | raw | — | design: 6885:8976 |
| E04 | ROOT FURTHER | display field | — | "ROOT FURTHER" | Always | — | static | raw | — | design: 6885:8967; không đổi theo ngôn ngữ |
| E05 | Mô tả giới thiệu | display field | — | "Bắt đầu hành trình của bạn cùng SAA 2025. Đăng nhập để khám phá!" | Always | — | static | raw | — | design: 6885:8968; đổi theo ngôn ngữ |
| E06 | LOGIN With Google (biểu tượng Google bên phải nhãn; spinner hiện bên trái khi đang xử lý) | button | — | Enabled | Always | Bắt đầu đăng nhập Google | — | — | — | design: 6885:8969; nhãn cố định, không đổi theo ngôn ngữ |
| E07 | Dòng lỗi đăng nhập | message | — | Trống | Always | — | store state | raw | hidden | TBD (draft); không có trong specs CSV, theo quyết định trong clarifications |
| E08 | Bản quyền "Bản quyền thuộc về Sun* © 2025" | display field | — | VN: "Bản quyền thuộc về Sun* © 2025" | Always | — | static | raw | — | design: 6885:8970 và 6885:8971 (hai bản VN/EN của cùng một dòng); đổi theo ngôn ngữ |

## 4. User Actions

> **Scope:** within-screen interactions only. Cross-screen navigation belongs in `## 8. Navigation`.

### Available Actions

| Action | Element | Trigger | Condition | Result on this screen | Source |
|--------|---------|---------|-----------|------------------------|--------|
| Đăng nhập Google | E06 | tap | Không đang ở trạng thái đang đăng nhập | Dòng lỗi cũ (nếu có) biến mất; spinner hiện bên trái trong nút (nhãn và biểu tượng Google vẫn hiện), nút không bấm được; bộ chọn tài khoản Google mở ra | TBD (draft) |
| Mở danh sách ngôn ngữ | E03 | tap | — | Popup menu neo ngay dưới E03; hành vi do F002_DisplayLanguage đặc tả, F001 không định nghĩa | TBD (draft) |

### Happy Path

1. Sunner thấy khung Login ở trạng thái ban đầu: nút bật, không có dòng lỗi (R3).
2. Sunner bấm "LOGIN With Google" (E06).
3. Spinner hiện bên trái trong nút, nhãn và biểu tượng Google vẫn hiện; nút khoá; bộ chọn tài khoản Google hiện ra.
4. Sunner chọn một tài khoản Google bất kỳ; màn hình chờ kết quả với nút vẫn khoá.
5. Kết quả thành công — rời màn Login (xem `## 8. Navigation`).

### Branches

| Decision point | Condition | Outcome on this screen | Source |
|----------------|-----------|------------------------|--------|
| Bước 3 | Sunner đóng bộ chọn tài khoản | Về trạng thái ban đầu, không có dòng lỗi | TBD (draft) |
| Bước 4 | Không có mạng | Nút dùng lại được; E07 hiện dòng lỗi mạng | TBD (draft) |
| ~~Bước 4~~ | ~~Tài khoản ngoài domain `@sun-asterisk.com` hoặc không có claim `hd`~~ — **Đã gỡ** (clarifications.md, "2026-12-01, requirement change by user"): mọi tài khoản Google đều đăng nhập được | ~~E07 hiện dòng lỗi sai domain~~ | — |
| Bước 4 | Lỗi khác | Nút dùng lại được; E07 hiện dòng lỗi chung | TBD (draft) |

## 5. UI States

| State | Trigger | Visual Behavior | User Action Available | Source |
|-------|---------|----------------|-----------------------|--------|
| idle | Mở màn, hoặc sau khi huỷ bộ chọn | Nút bật với nhãn và biểu tượng Google; E07 trống | Bấm E06, mở E03 | TBD (draft) |
| loading | Vừa bấm E06 | Biểu tượng spinner ở bên trái trong nút; nhãn và biểu tượng Google vẫn hiện (D004 đã chốt, functional-spec § 3); nút không bấm được | none | TBD (draft) |
| error-network | Không có mạng khi đăng nhập | E07 hiện dòng lỗi mạng, chữ cam; nút dùng lại được | Bấm lại E06 | TBD (draft) |
| ~~error-domain~~ | **Đã gỡ** (clarifications.md, "2026-12-01, requirement change by user"): máy chủ không còn từ chối theo domain, nên không còn trạng thái này | — | — | — |
| error-generic | Lỗi còn lại | E07 hiện dòng lỗi chung, chữ cam | Bấm lại E06 | TBD (draft) |
| success | Nhận được phiên hợp lệ | Rời màn Login sang SCR002_Home; Login rời khỏi back stack, Back không quay về Login; không có biểu hiện riêng | none | TBD (draft) |

Màn không có vùng hiển thị dữ liệu nên không có trạng thái empty.

Màu chữ lỗi (E07) là `DetailsError` = `#FF8A3D` trong `ui/theme/Color.kt`: **token tạm, không có trong Figma** (Figma chỉ có Details-Error `#B3261E`, tương phản 2,9:1 trên nền tối). Giữ cam cho tới khi designer cấp token chính thức (clarifications.md, mục màu chữ lỗi).

## 6. Validation & Feedback

Nội dung hai thông báo dưới đây do agent soạn, chờ product xác nhận (D001 trong functional-spec § 3). Bản JA chưa qua native review.

| Element | Rule | Feedback | Trigger |
|---------|------|----------|---------|
| E07 | Thiết bị phải có mạng để đăng nhập | VN: "Không có kết nối mạng. Vui lòng kiểm tra mạng và thử lại." · EN: "No network connection. Please check your connection and try again." · JA: "ネットワークに接続できません。接続を確認して、もう一度お試しください。" | server response |
| ~~E07~~ | ~~Tài khoản phải có email `@sun-asterisk.com` VÀ claim `hd` = `sun-asterisk.com`~~ | **Đã gỡ** (clarifications.md, "2026-12-01, requirement change by user"): không còn thông báo sai domain (chuỗi `login_error_domain` bị xoá) | — |
| E07 | Lỗi còn lại không phải lỗi mạng | VN: "Đăng nhập không thành công. Vui lòng thử lại." · EN: "Sign-in failed. Please try again." · JA: "ログインに失敗しました。もう一度お試しください。" | server response |

Người dùng huỷ bộ chọn tài khoản: không có thông báo.

## 7. Conditional UI

N/A — no conditional UI detected.

## 8. Navigation

> Phần này sẽ là hình chiếu của `screen-flow.md § Screen Access Paths` khi file đó tồn tại; hiện chưa có, nên mọi dòng dưới đây là dự kiến và sẽ đối chiếu lại khi promote.

### Entry Points

| From | Trigger there | Condition | Source |
|------|----------------|-----------|--------|
| external (khởi động app) | Mở app | Không có phiên Supabase hợp lệ | TBD (draft) |
| SCR003_Profile | Bấm Logout và xác nhận ở hộp thoại | — | TBD (draft) |
| SCR002_Home hoặc SCR003_Profile | Máy chủ từ chối phiên khi đang dùng app, sau khi bấm OK ở hộp thoại thông báo (E04 của SCR003_Profile; hộp thoại do vỏ đã đăng nhập vẽ đè lên tab đang mở) | — | TBD (draft) |

### Exits

| Action | Element | Condition | Destination | Result | Source |
|--------|---------|-----------|-------------|--------|--------|
| Đăng nhập Google | E06 | Đăng nhập thành công | SCR002_Home | redirect (thay màn, Back không quay về Login) | TBD (draft) |
| Đăng nhập Google | E06 | Lỗi hoặc huỷ | (stays on screen) | hiện lỗi hoặc không làm gì | TBD (draft) |

## 9. Accessibility

| Aspect | Status | Notes |
|--------|--------|-------|
| ARIA roles/labels | [EXPECTED] | Logo, ô chọn ngôn ngữ và nút đăng nhập có mô tả cho trình đọc màn hình (TalkBack); nhãn trợ năng theo ngôn ngữ đang chọn (clarifications.md, Session 2026-12-01) |
| Keyboard navigation | [EXPECTED] | Thứ tự focus: ô chọn ngôn ngữ, nút đăng nhập |
| Focus management | [EXPECTED] | Không có hộp thoại do app vẽ; bộ chọn tài khoản là giao diện của hệ thống |
| Screen reader compatibility | [EXPECTED] | Mô tả, nhãn nút và dòng lỗi đọc được bằng TalkBack, bằng ngôn ngữ đang chọn |
| Error announcement | [EXPECTED] | Dòng lỗi E07 được đọc ra khi xuất hiện |

## 10. Responsive Behavior

N/A — no responsive behavior found in source.
