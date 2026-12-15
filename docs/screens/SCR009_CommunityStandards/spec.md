---
status: implemented
authored_by: takumi
fcode: F007
created: 2026-12-13
lang: vi
---

# SCR009_CommunityStandards — Screen Spec

**Screen**: SCR009_CommunityStandards: Tiêu chuẩn cộng đồng — Figma "[iOS] Sun*Kudos_Tiêu chuẩn cộng đồng" 6885:10806 (MoMorph xms7csmDhD, fileKey 9ypp4enmFmdK3YAFJLIu6C; ảnh chụp ở `momorph/community-standards-6885-10806.png`, chữ lấy từ ảnh và hạng mục spec của thiết kế)
**Feature**: F007_KudosCompose
**Type**: atomic
**Route**: không có nav route (app không dùng thư viện điều hướng); là màn con của tab Kudos trong vỏ đã đăng nhập, bật bằng một cờ trạng thái của vỏ chồng lên màn Viết Kudo (mã ROUTE### TBD (draft))
**Generated**: 2026-12-13

## 1. Overview

**Purpose:** Sunner đang soạn Kudos mở màn này để đọc Tiêu chuẩn cộng đồng (các tiêu chí khiến nội dung bị gắn nhãn Spam) và Tiêu chuẩn bảo mật, rồi quay lại form tiếp tục soạn.
**Actors:** Sunner
**Entry Conditions:** Đã đăng nhập, đang ở màn Viết Kudo và bấm nút chữ "Tiêu chuẩn cộng đồng" trên thanh công cụ.
**Exit Conditions:** Bấm nút back hoặc Back hệ thống để về màn Viết Kudo còn nguyên dữ liệu; bấm tab trên thanh tab dưới thì sang tab đó (form bị bỏ); phiên bị máy chủ từ chối thì hộp thoại phiên hết hạn của F001 hiện và về Login sau khi bấm OK.

Quyền sở hữu: F007_KudosCompose sở hữu nội dung màn và chuỗi của nó. Cờ màn con, hành vi back, thanh tab dưới và hộp thoại phiên hết hạn thuộc F001_SunnerAuthentication; chuỗi ngôn ngữ thuộc F002_DisplayLanguage. Màn chỉ đọc: không có dữ liệu động, không gọi mạng; việc gắn nhãn Spam và ẩn nội dung do hệ thống làm sau này, không thuộc màn này.

## 2. Screen Layout

### Layout Sketch

Màn dọc, nền hình key-visual trải phía sau. Thanh trên (R1: nút back bên trái, tiêu đề "Tiêu chuẩn chung" ở giữa) ghim ở trên; vùng nội dung (R2) cuộn gồm logo "ROOT FURTHER", mục "Tiêu chuẩn cộng đồng" (giới thiệu, cảnh báo Spam, danh sách 10 tiêu chí), một đường kẻ ngang rồi mục "Tiêu chuẩn bảo mật" (đoạn cam kết, hai ý, dòng liên hệ hỗ trợ); thanh tab dưới của vỏ (R3) cố định ở đáy, Kudos đang chọn. Header chung của vỏ không hiện.

```
┌─────────────────────────────────────────┐
│ R1: Thanh trên (ghim)                   │
│   ◀ back          Tiêu chuẩn chung      │
├─────────────────────────────────────────┤
│ R2: Nội dung (cuộn)                     │
│   ROOT FURTHER (logo)                   │
│   Tiêu chuẩn cộng đồng                  │
│   giới thiệu · cảnh báo Spam            │
│   1. … 2. … … 10.                       │
│   ─────────────────────────────         │
│   Tiêu chuẩn bảo mật                    │
│   cam kết · • ý 1 · • ý 2 · liên hệ     │
├─────────────────────────────────────────┤
│ R3: Thanh tab dưới (fixed)  Kudos ●     │
└─────────────────────────────────────────┘
 nền key-visual phía sau
```

### Layout Regions

| Region ID | Name | Position | Scrollable | Key Components |
|-----------|------|----------|------------|----------------|
| R1 | Thanh trên (nút back, "Tiêu chuẩn chung") | fixed-top | no | TBD (draft) |
| R2 | Nội dung: logo, Tiêu chuẩn cộng đồng, Tiêu chuẩn bảo mật | static | yes | TBD (draft) |
| R3 | Thanh tab dưới | fixed-bottom | no | TBD (draft) |

Phần cuộn chỉ là R2; R1 đứng yên. Thiết kế liệt kê theo thứ tự: thanh trên, nền, logo, mục Tiêu chuẩn cộng đồng, đường kẻ, mục Tiêu chuẩn bảo mật, thanh tab dưới.

## 3. UI Elements

| ID | Element | Type | Required | Default | Visibility | Action | Source | Format | Empty Behavior | Cross-ref |
|----|---------|------|----------|---------|------------|--------|--------|--------|-----------------|-----------|
| E01 | Nút back ở thanh trên | button | — | Enabled | Always | Về màn Viết Kudo | static | — | — | N/A |
| E02 | Tiêu đề thanh trên "Tiêu chuẩn chung" (đổi theo ngôn ngữ) | display field | — | Hiện | Always | — | static | — | — | N/A |
| E03 | Nền hình key-visual | image | — | Hiện | Always | — | static | trang trí | — | N/A |
| E04 | Logo "ROOT FURTHER" | image | — | Hiện | Always | — | static | ảnh chữ trắng, cạnh trái | — | N/A |
| E05 | Tiêu đề mục "Tiêu chuẩn cộng đồng" | display field | — | Hiện | Always | — | static | đậm, màu nhấn | — | N/A |
| E06 | Đoạn giới thiệu Tiêu chuẩn Cộng đồng | display field | — | Hiện | Always | — | static | đậm, màu nhấn, nhiều dòng | — | N/A |
| E07 | Đoạn cảnh báo nhãn Spam | display field | — | Hiện | Always | — | static | thường, nhiều dòng | — | N/A |
| E08 | Danh sách đánh số 10 tiêu chí vi phạm | list | — | Hiện | Always | — | static | số thứ tự 1 đến 10 | — | N/A |
| E09 | Đường kẻ ngang ngăn hai mục | display field | — | Hiện | Always | — | static | trang trí | — | N/A |
| E10 | Tiêu đề mục "Tiêu chuẩn bảo mật" | display field | — | Hiện | Always | — | static | đậm, màu nhấn | — | N/A |
| E11 | Đoạn cam kết bảo mật (đậm) | display field | — | Hiện | Always | — | static | đậm, trắng | — | N/A |
| E12 | Hai ý "Bảo mật Thông tin" và "Phạm vi Chia sẻ" | list | — | Hiện | Always | — | static | dấu chấm đầu dòng | — | N/A |
| E13 | Dòng liên hệ hỗ trợ (đậm, màu nhấn; chữ thường, không bấm được) | display field | — | Hiện | Always | — | static | nhiều dòng | — | N/A |
| E14 | Thanh tab dưới (SAA 2025, Awards, Kudos, Profile; Kudos đang chọn) | region label | — | Hiện | Always | Chuyển tab | static | — | — | N/A |

### Chuỗi mới của màn (do F002 sở hữu; chữ VN lấy nguyên văn từ thiết kế, EN và JA do agent soạn khi làm, chờ người bản ngữ duyệt: đã chốt ở D015 của functional-spec.md)

| Khoá | VN | Ghi chú |
|------|----|---------|
| `community_standards_title` | Tiêu chuẩn chung | E02 (thanh trên) |
| `community_standards_heading` | Tiêu chuẩn cộng đồng | E05 |
| `community_standards_intro` | Tiêu chuẩn Cộng đồng (Community Standards) được xây dựng nhằm đảm bảo một môi trường văn minh, an toàn và tích cực cho tất cả thành viên tham gia phong trào ghi nhận, cảm ơn Sun* Kudos. | E06 |
| `community_standards_spam_notice` | Các nội dung phát hiện có một trong những tiêu chí vi phạm bên dưới sẽ được gắn nhãn Spam và được hệ thống chủ động ẩn. | E07 |
| `community_standards_rule_1` | Sử dụng từ ngữ thô tục, chửi bậy, hay có nội dung xúc phạm, bôi nhọ. | E08 mục 1 |
| `community_standards_rule_2` | Đề cập đến các vấn đề chính trị, tôn giáo, phân biệt giới tính. | E08 mục 2 |
| `community_standards_rule_3` | Chứa số liệu cụ thể (doanh thu, hợp đồng, KPI, khách hàng, mã dự án, số tài khoản...). | E08 mục 3 |
| `community_standards_rule_4` | Đề cập tên đối tác, khách hàng, tổ chức bên ngoài. | E08 mục 4 |
| `community_standards_rule_5` | Chứa thông tin cá nhân (email, số điện thoại, địa chỉ, thông tin gia đình). | E08 mục 5 |
| `community_standards_rule_6` | Gửi lặp lại 3+ tin nhắn có nội dung tương tự nhau trong thời gian ngắn. | E08 mục 6 |
| `community_standards_rule_7` | Nội dung Kudos quá ngắn (dưới 30 kí tự), không có ngữ cảnh (“Cảm ơn nhiều”, “Thanks nhé”, “Good job!”). | E08 mục 7 |
| `community_standards_rule_8` | Gửi cho quá nhiều người/nhóm người trong thời gian ngắn (<3s/lời nhắn). | E08 mục 8 |
| `community_standards_rule_9` | Ngôn từ spam (chỉ chứa ký tự như ".", ",", "...", hay ký tự không có nội dung). | E08 mục 9 |
| `community_standards_rule_10` | Mức độ “tim” tăng đột biến bất thường (theo hành vi người dùng trung bình). | E08 mục 10 |
| `community_standards_security_heading` | Tiêu chuẩn bảo mật | E10 |
| `community_standards_security_lead` | Sunner cam kết bảo vệ thông tin. Mọi thành viên có trách nhiệm bảo mật nội dung chia sẻ trên hệ thống. | E11 |
| `community_standards_security_info` | Bảo mật Thông tin: Toàn bộ thông tin Sunner chia sẻ sẽ được bảo mật trên hệ thống. | E12 ý 1 |
| `community_standards_security_scope` | Phạm vi Chia sẻ: Toàn bộ thông tin nhân sự và dự án trong hệ thống được bảo mật. Sunner vui lòng chỉ chia sẻ trong nội bộ Sun*. | E12 ý 2 |
| `community_standards_contact` | Liên hệ Hỗ trợ: Mọi thắc mắc, Sunner vui lòng liên hệ đại diện BTC SAA: Slack duong.thi.thuy.an để được hỗ trợ. | E13 |

Tiêu chí 7 nêu ngưỡng 30 ký tự nhưng màn Viết Kudo không áp dụng ngưỡng này khi gửi (quyết định của người dùng); màn này chỉ hiện nguyên văn. Dùng lại chuỗi có sẵn: nhãn đọc nút back E01 là `a11y_all_kudos_back`.

## 4. User Actions

### Available Actions

| Action | Element | Trigger | Condition | Result on this screen | Source |
|--------|---------|---------|-----------|------------------------|--------|
| Cuộn nội dung | R2 | vuốt dọc | Nội dung dài hơn màn | R2 cuộn; thanh trên đứng yên | TBD (draft) |
| Quay lại form | E01, Back hệ thống | tap hoặc Back | — | Rời màn; form Viết Kudo hiện lại nguyên vẹn | TBD (draft) |

### Happy Path

1. Sunner bấm "Tiêu chuẩn cộng đồng" ở màn Viết Kudo; màn mở với R1, nền E03 và R3, nội dung ở đầu trang (không có bước tải).
2. Sunner cuộn R2 đọc 10 tiêu chí (E08), mục bảo mật (E10 đến E12) và dòng liên hệ (E13).
3. Sunner bấm E01; màn đóng và form hiện lại với mọi dữ liệu đã nhập.

### Branches

N/A — single-action screen, no branches

## 5. UI States

N/A — no async ops

## 6. Validation & Feedback

N/A — no validation rules or submit-side error feedback detected.

## 7. Conditional UI

N/A — no conditional UI detected.

## 8. Navigation

> **D3 — the DRY statement that MUST appear verbatim in the template and the contract:**
>
> `## 8. Navigation` is the **per-screen projection** of `screen-flow.md § Screen Access Paths`.
> It is not a second source of truth. Every row here MUST be derivable from a path in
> `screen-flow.md`; every path in `screen-flow.md` touching this SCR### MUST appear here.
> Two-way consistency is a reviewer rule (`screen.nav_flow_skew`), not a Python check.

### Entry Points

| From | Trigger there | Condition | Source |
|------|----------------|-----------|--------|
| SCR008_WriteKudo | Bấm nút chữ "Tiêu chuẩn cộng đồng" trên thanh công cụ (E10 của màn Viết Kudo) | Đã đăng nhập | TBD (draft) |

### Exits

| Action | Element | Condition | Destination | Result | Source |
|--------|---------|-----------|-------------|--------|--------|
| Quay lại | E01, Back hệ thống | — | SCR008_WriteKudo | redirect về form còn nguyên dữ liệu | TBD (draft) |
| Bấm tab Kudos | E14 | — | SCR005_Kudos | redirect về tab Kudos, bỏ form | TBD (draft) |
| Bấm tab khác | E14 | — | SCR002_Home, SCR004_Awards hoặc SCR003_Profile | redirect, bỏ form | TBD (draft) |
| Phiên bị máy chủ từ chối (khi app quay lại từ nền) | — | Kiểm phiên của F001 | SCR001_Login | modal (hộp thoại phiên hết hạn) then redirect sau khi bấm OK | TBD (draft) |

## 9. Accessibility

| Aspect | Status | Notes |
|--------|--------|-------|
| ARIA roles/labels | [EXPECTED] | Tiêu đề mục là tiêu đề cho trình đọc màn hình; logo có nhãn "ROOT FURTHER"; nút back có nhãn đọc; danh sách 10 tiêu chí đọc kèm số thứ tự |
| Keyboard navigation | [EXPECTED] | Thứ tự duyệt từ nút back xuống theo thứ tự đọc của nội dung |
| Focus management | [EXPECTED] | Mở màn thì focus ở thanh trên; quay lại form trả focus về nút "Tiêu chuẩn cộng đồng" |
| Screen reader compatibility | [EXPECTED] | Toàn bộ chữ là văn bản thật (không nằm trong ảnh) trừ logo |
| Error announcement | [EXPECTED] | Không áp dụng: màn không có lỗi hay thông báo |

## 10. Responsive Behavior

N/A — no responsive behavior found in source.
