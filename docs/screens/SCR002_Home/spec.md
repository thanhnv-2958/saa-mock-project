---
status: draft
authored_by: takumi
fcode: F001
created: 2026-12-01
lang: vi
---

# SCR002_Home — Screen Spec

**Screen**: SCR002_Home: Home tạm
**Feature**: F001_SunnerAuthentication
**Type**: atomic
**Route**: `home` (nav route trong app Android)
**Generated**: 2026-12-01

## 1. Overview

**Purpose:** Màn tạm cho Sunner thấy mình đã đăng nhập bằng email nào và đăng xuất khi cần; sẽ được thay khi có thiết kế Home chính thức. Chưa có thiết kế MoMorph cho màn này nên bố cục và giá trị hiển thị do bên triển khai chọn theo cùng bộ token của màn Login, không đặt giá trị riêng ở đây.
**Actors:** Sunner
**Entry Conditions:** Vừa đăng nhập thành công, hoặc mở app khi có phiên đã lưu (kể cả khi không có mạng).
**Exit Conditions:** Xác nhận Logout thì về SCR001_Login; máy chủ từ chối phiên khi đang dùng thì hiện hộp thoại thông báo, bấm OK mới về SCR001_Login. Back không quay về màn trước.

## 2. Screen Layout

### Layout Sketch

Màn dọc tối giản, vẽ tràn viền dưới thanh trạng thái hệ thống. Một vùng nội dung hiện email của tài khoản đang đăng nhập (R1) và nút Logout (R2). Không có header, không có ô chọn ngôn ngữ.

```
┌─────────────────────────────────────────┐
│ (thanh trạng thái hệ thống — ngoài app) │
│                                         │
│ R1: Tài khoản (static)                  │
│  email của tài khoản đang đăng nhập     │
│                                         │
│ R2: Hành động (static)                  │
│  [ Logout ]                             │
└─────────────────────────────────────────┘
```

### Layout Regions

| Region ID | Name | Position | Scrollable | Key Components |
|-----------|------|----------|------------|----------------|
| R1 | Tài khoản | static | no | TBD (draft) |
| R2 | Hành động | static | no | TBD (draft) |

## 3. UI Elements

Chữ hiển thị theo ngôn ngữ VN/EN/JA đang chọn (cơ chế của F002_DisplayLanguage). Nhãn và nội dung các hộp thoại dưới đây do agent soạn, chờ product xác nhận (D001 trong functional-spec § 3); bản JA chưa qua native review.

| ID | Element | Type | Required | Default | Visibility | Action | Source | Format | Empty Behavior | Cross-ref |
|----|---------|------|----------|---------|------------|--------|--------|--------|-----------------|-----------|
| E01 | Email tài khoản đang đăng nhập | display field | — | Email của phiên hiện tại | Always | — | store state | raw | dash | TBD (draft) |
| E02 | Logout (VN: "Đăng xuất" · EN: "Log out" · JA: "ログアウト") | button | — | Enabled | Always | Mở hộp thoại xác nhận đăng xuất | static | — | — | N/A |
| E03 | Hộp thoại xác nhận đăng xuất (nội dung + nút Xác nhận + nút Huỷ) | dialog | — | Đóng | Sau khi bấm E02 | Xác nhận: đăng xuất; Huỷ: đóng hộp thoại | static | — | — | clarifications.md, Session 2026-12-01 |
| E04 | Hộp thoại thông báo phiên hết hạn (nội dung + nút OK) | dialog | — | Đóng | Khi máy chủ từ chối phiên lúc đang dùng | Bấm OK: xoá phiên và về Login | static | — | — | clarifications.md, Session 2026-12-01 (Rest Point 1.5b revision) |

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
| Mở hộp thoại đăng xuất | E02 | tap | — | Hiện hộp thoại xác nhận E03 | TBD (draft) |
| Xác nhận đăng xuất | E03 | tap | Hộp thoại đang hiện | Phiên bị xoá; chuyển màn (xem `## 8. Navigation`) | TBD (draft) |
| Huỷ đăng xuất | E03 | tap | Hộp thoại đang hiện | Đóng hộp thoại, ở lại Home, phiên giữ nguyên | TBD (draft) |
| Xác nhận phiên hết hạn | E04 | tap | Hộp thoại E04 đang hiện | Phiên bị xoá; chuyển sang Login (xem `## 8. Navigation`) | TBD (draft) |

### Happy Path

1. Sunner thấy email của mình (E01) và nút Logout (E02).
2. Sunner bấm Logout (E02); hộp thoại xác nhận E03 hiện ra.
3. Sunner xác nhận; phiên bị xoá và rời màn Home (xem `## 8. Navigation`). Nếu bấm Huỷ thì hộp thoại đóng và Sunner ở lại Home.

## 5. UI States

| State | Trigger | Visual Behavior | User Action Available | Source |
|-------|---------|----------------|-----------------------|--------|
| default | Vào màn với phiên đã lưu | E01 hiện email; E02 bật | Bấm E02 | TBD (draft) |
| confirm-logout | Vừa bấm E02 | Hộp thoại xác nhận E03 hiện bằng ngôn ngữ đang chọn; Huỷ quay về default | Xác nhận hoặc Huỷ | TBD (draft) |
| logging-out | Vừa xác nhận ở E03 | TBD (draft) — chưa có thiết kế; phiên xoá cục bộ nên chuyển màn gần như ngay | none | TBD (draft) |
| session-rejected | Máy chủ từ chối phiên khi đang dùng app (hết hạn hoặc bị thu hồi) | Hộp thoại thông báo E04 hiện bằng ngôn ngữ đang chọn, chỉ có nút OK; chưa xoá phiên, chưa chuyển màn cho tới khi bấm OK | Bấm OK (E04) | TBD (draft) |
| error | Xác nhận đăng xuất khi mất mạng | Không hiện lỗi; vẫn xoá phiên cục bộ và chuyển màn (mặc định D007 trong functional-spec § 3) | none | TBD (draft) |
| success | Phiên đã xoá | Rời màn Home sang SCR001_Login | none | TBD (draft) |

## 6. Validation & Feedback

N/A — no validation rules or submit-side error feedback detected.

## 7. Conditional UI

| Element | Điều kiện hiện | Ghi chú |
|---------|----------------|---------|
| E03 | Sau khi bấm E02 | Đóng khi bấm Huỷ hoặc sau khi xác nhận |
| E04 | Khi máy chủ từ chối phiên lúc đang dùng app | Chỉ đóng khi bấm OK (đồng thời chuyển sang Login) |

## 8. Navigation

> Phần này sẽ là hình chiếu của `screen-flow.md § Screen Access Paths` khi file đó tồn tại; hiện chưa có, nên mọi dòng dưới đây là dự kiến và sẽ đối chiếu lại khi promote.

### Entry Points

| From | Trigger there | Condition | Source |
|------|----------------|-----------|--------|
| SCR001_Login | Đăng nhập thành công | — | TBD (draft) |
| external (khởi động app) | Mở app | Có phiên Supabase đã lưu (kể cả khi không có mạng) | TBD (draft) |

### Exits

| Action | Element | Condition | Destination | Result | Source |
|--------|---------|-----------|-------------|--------|--------|
| Xác nhận đăng xuất | E03 | Hộp thoại đang hiện | SCR001_Login | redirect (thay màn, Back không quay về Home) | TBD (draft) |
| Huỷ đăng xuất | E03 | Hộp thoại đang hiện | (stays on screen) | đóng hộp thoại | TBD (draft) |
| Xác nhận phiên hết hạn | E04 | Máy chủ từ chối phiên, hộp thoại E04 đang hiện | SCR001_Login | redirect (thay màn, Back không quay về Home) | TBD (draft) |

## 9. Accessibility

| Aspect | Status | Notes |
|--------|--------|-------|
| ARIA roles/labels | [EXPECTED] | Email, nút Logout và hộp thoại xác nhận có mô tả cho trình đọc màn hình (TalkBack); nhãn trợ năng theo ngôn ngữ đang chọn |
| Keyboard navigation | [EXPECTED] | Thứ tự focus: email (nếu focus được), nút Logout |
| Focus management | [EXPECTED] | Hộp thoại xác nhận E03 giữ focus trong hộp thoại cho tới khi đóng, trả focus về E02 khi Huỷ |
| Screen reader compatibility | [EXPECTED] | Email, nhãn nút và nội dung hộp thoại đọc được bằng TalkBack, bằng ngôn ngữ đang chọn |
| Error announcement | [EXPECTED] | Không có thông báo lỗi trên màn này |

## 10. Responsive Behavior

N/A — no responsive behavior found in source.
