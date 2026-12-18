---
status: draft
authored_by: takumi
fcode: F005
created: 2026-12-10
lang: vi
---

# SCR006_AllKudos — Screen Spec

**Screen**: SCR006_AllKudos: All Kudos — Sun*Kudos_All Kudos (MoMorph [iOS] Sun*Kudos_All Kudos, màn j_a2GQWKDJ, Figma 6891:15995; dữ liệu V1 chưa đối chiếu lại với Figma, không có PNG, 13 hàng spec chỉ có liên kết lớp, không mô tả)
**Feature**: F005_KudosBoard
**Type**: composite
**Route**: không có nav route (app không dùng thư viện điều hướng); là màn con của tab Kudos trong vỏ đã đăng nhập, bật bằng một cờ trạng thái của vỏ (mã ROUTE### TBD (draft))
**Generated**: 2026-12-10

## 1. Overview

**Purpose:** Sunner đã đăng nhập dùng màn này để xem toàn bộ Kudos trong công ty, mới nhất trước, và cuộn xuống để tải thêm; mở từ nút "View all Kudos" ở cuối tab Kudos.
**Actors:** Sunner
**Entry Conditions:** Đã đăng nhập, đang ở tab Kudos và bấm "View all Kudos". Mỗi lần mở đều tải lại từ trang đầu.
**Exit Conditions:** Bấm nút back trên thanh trên, Back hệ thống hoặc bấm lại tab Kudos để về tab Kudos đúng vị trí cũ; bấm tab khác để sang tab đó; phiên bị máy chủ từ chối thì hộp thoại phiên hết hạn của F001 hiện và về Login sau khi bấm OK.

Quyền sở hữu: F005_KudosBoard sở hữu nội dung màn (danh sách, trạng thái tải, thanh trên và khối tiêu đề), trừ thẻ Kudos dùng lại từ tab (cùng thẻ, nút tim và luật tim do F006_KudosHeart), hành vi màn con (mở, back, Back hệ thống, bấm lại tab Kudos, ẩn header của vỏ), thanh tab dưới, chỗ hiện toast chung và kiểm tra phiên (F001_SunnerAuthentication), chuỗi VN/EN/JA (F002_DisplayLanguage), kiểu spinner và popup lỗi (F003_HomeEventOverview).

## 2. Screen Layout

### Layout Sketch

Màn dọc, nền hình key-visual (bóng trái, ảnh, bóng dưới) trải phía sau. Thanh trên (R1: thanh trạng thái hệ thống, nút back bên trái, tiêu đề "All Kudos") và khối tiêu đề (R2: "Sun* Annual Awards 2025", "ALL KUDOS") ghim ở trên và không cuộn; chỉ danh sách thẻ Kudos (R3) cuộn và kéo xuống để làm mới. Cuối danh sách có spinner nhỏ khi đang tải trang kế; trang kế lỗi thì chỉ có một toast, không có hàng thử lại. Thanh tab dưới của vỏ (R4) cố định ở đáy, Kudos đang chọn. Header chung của vỏ (ngôn ngữ, tìm kiếm, chuông) không hiện. Popup lỗi (R5) và toast (R6) nổi tạm.

```
┌─────────────────────────────────────────┐
│ R1: Thanh trên (ghim)                   │
│   ◀ back          All Kudos             │
├─────────────────────────────────────────┤
│ R2: Khối tiêu đề (ghim)                 │
│   Sun* Annual Awards 2025               │
│   ALL KUDOS                             │
├─────────────────────────────────────────┤
│ R3: Danh sách thẻ Kudos (cuộn)          │
│   ┌ thẻ Kudos ┐                         │
│   ┌ thẻ Kudos ┐                         │
│   ┌ thẻ Kudos ┐                         │
│   … spinner nhỏ ở cuối (đang tải thêm)  │
├─────────────────────────────────────────┤
│ R4: Thanh tab dưới (fixed)  Kudos ●     │
└─────────────────────────────────────────┘
 nền key-visual phía sau · R5 popup lỗi · R6 toast: nổi tạm
```

### Layout Regions

| Region ID | Name | Position | Scrollable | Key Components |
|-----------|------|----------|------------|----------------|
| R1 | Thanh trên (nút back, "All Kudos") | fixed-top | no | TBD (draft) |
| R2 | Khối tiêu đề "Sun* Annual Awards 2025" / "ALL KUDOS" | fixed-top (ngay dưới R1) | no | TBD (draft) |
| R3 | Danh sách thẻ Kudos, spinner nhỏ ở cuối | static | yes | TBD (draft) |
| R4 | Thanh tab dưới | fixed-bottom | no | TBD (draft) |
| R5 | Popup lỗi tải | floating | no | TBD (draft) |
| R6 | Toast | floating | no | TBD (draft) |

Phần cuộn chỉ là R3; R1 và R2 nằm ngoài danh sách nên đứng yên. Thiết kế liệt kê theo thứ tự: thanh trên, nền, khối tiêu đề, danh sách thẻ, thanh tab dưới.

## 3. UI Elements

| ID | Element | Type | Required | Default | Visibility | Action | Source | Format | Empty Behavior | Cross-ref |
|----|---------|------|----------|---------|------------|--------|--------|--------|-----------------|-----------|
| E01 | Nút back ở thanh trên | button | — | Enabled | Always | Về tab Kudos | static | — | — | N/A |
| E02 | Tiêu đề thanh trên "All Kudos" (luôn tiếng Anh ở cả ba ngôn ngữ) | display field | — | Hiện | Always | — | static | — | — | N/A |
| E03 | Nền hình key-visual (bóng trái, ảnh, bóng dưới) | image | — | Hiện | Always | — | static | trang trí | — | N/A |
| E04 | Khối tiêu đề: dòng nhỏ "Sun* Annual Awards 2025" và "ALL KUDOS" (luôn tiếng Anh ở cả ba ngôn ngữ) | display field | — | Hiện | Always | — | static | — | — | N/A |
| E05 | Danh sách thẻ Kudos, mới nhất trước (hoà theo id), mỗi lần 10 thẻ | list | — | Trang đầu | Conditional | Cuộn gần cuối thì tải 10 thẻ kế | API field | thẻ cùng kiểu thẻ ở tab Kudos | hiện E15 | binding: `kudos_feed` |
| E06 | Thẻ: người gửi, người nhận (chữ cái đầu, tên, mã phòng ban, sao, chip danh hiệu) | display field | — | Dữ liệu của Kudos | Conditional | Bấm hiện "Sắp ra mắt" | API field | tên cắt gọn một dòng; 0 sao thì ẩn sao; không có danh hiệu thì ẩn chip | hidden | binding: `kudos_feed.sender_name`, `receiver_name`, `sender_department`, `receiver_department`, `sender_title_badge`, `receiver_title_badge`, `*_kudos_received` |
| E07 | Thẻ: thời gian, tiêu đề, nội dung | display field | — | Dữ liệu của Kudos | Conditional | Bấm thẻ hiện "Sắp ra mắt" | API field | thời gian "HH:mm - MM/DD/YYYY" giờ máy; nội dung cắt gọn 3 dòng và dựng định dạng như E10 của SCR005_Kudos (cùng thẻ, F007): liên kết chỉ được tô màu, không bấm được riêng; nhắc tên màu nhấn, không bấm được; Kudos cũ chữ thuần hiện y như trước | hidden | binding: `kudos_feed.created_at`, `title`, `content` |
| E08 | Thẻ: hàng hashtag (chip) | list | — | Hashtag của Kudos | Conditional | Bấm hashtag hiện "Sắp ra mắt", không lọc | API field | "#tên" | hidden (không hashtag) | binding: `kudos_feed.hashtags` |
| E09 | Thẻ: số tim và nút tim (F006 sở hữu hành vi) | button | — | Số người đã tim | Conditional | Thả hoặc bỏ tim; đổi ngay ở tab Kudos | API field | số nguyên | 0 | binding: `kudos_feed.hearts_count`, `hearted_by_me` |
| E10 | Thẻ: Copy Link | button | — | Enabled | Conditional | Chép link, hiện toast E19 | computed | — | — | N/A |
| E11 | Thẻ: "Xem chi tiết" | button | — | Enabled | Conditional | Hiện "Sắp ra mắt" | static | — | — | N/A |
| E12 | Spinner trang đầu | display field | — | Ẩn | Conditional | — | computed | — | hidden | N/A |
| E13 | Spinner nhỏ ở cuối danh sách (đang tải trang kế) | display field | — | Ẩn | Conditional | — | computed | — | hidden | N/A |
| E14 | Toast lỗi tải trang kế "Không tải được dữ liệu. Vui lòng thử lại." (qua toast chung của vỏ) | message | — | Ẩn | Conditional | — | static | raw | hidden | N/A |
| E15 | "Hiện tại chưa có Kudos nào." | message | — | Ẩn | Conditional | — | static | raw | hidden | N/A |
| E16 | Gợi ý "Kéo xuống để tải lại" (vùng danh sách khi trang đầu lỗi và đã đóng popup) | message | — | Ẩn | Conditional | — | static | raw, nhỏ | hidden | N/A |
| E17 | Popup lỗi tải "Không tải được dữ liệu. Vui lòng thử lại." kèm "Đóng" và "Thử lại" | message | — | Ẩn | Conditional | Đóng tắt popup; Thử lại tải lại trang đầu | static | raw | hidden | N/A |
| E18 | Chỉ báo kéo để làm mới | display field | — | Ẩn | Conditional | — | computed | — | hidden | N/A |
| E19 | Toast ("Link copied — ready to share!", "Sắp ra mắt" và lỗi tim của F006) | message | — | Ẩn | Conditional | — | static | raw | hidden | N/A |
| E20 | Thanh tab dưới (SAA 2025, Awards, Kudos, Profile; Kudos đang chọn) | region label | — | Hiện | Always | Chuyển tab; bấm lại Kudos thì về tab Kudos | static | — | — | N/A |

Màn không thêm chuỗi mới: E14 dùng lại chuỗi lỗi tải có sẵn và nhãn đọc của nút back E01 dùng chuỗi back có sẵn của app (D027 ở functional-spec; chuỗi do F002 sở hữu). Hai tiêu đề E02, E04 luôn tiếng Anh. Tên, mã phòng ban, chip danh hiệu và hashtag là nội dung seed nên giữ nguyên văn. Nút tim E09 và luật tim do F006 sở hữu; thẻ E06 tới E11 là thẻ có sẵn của tab Kudos.

## 4. User Actions

### Available Actions

| Action | Element | Trigger | Condition | Result on this screen | Source |
|--------|---------|---------|-----------|------------------------|--------|
| Cuộn để tải thêm | E05 | vuốt dọc | Gần cuối danh sách và còn trang để tải; sau một lần lỗi thì cuộn rời rồi tới cuối lần nữa | Tải 10 thẻ kế; E13 hiện cho tới khi xong; hết Kudos thì dừng | TBD (draft) |
| Kéo để làm mới | E18 | kéo xuống ở đầu danh sách | Không đang tải | Tải lại từ trang đầu; thẻ cũ vẫn hiện, chỉ có E18; xong thì thay bằng 10 thẻ đầu | TBD (draft) |
| Đóng popup lỗi | E17 | tap "Đóng" | Popup đang mở | Popup tắt; chưa có thẻ thì hiện E16, đã có thẻ thì giữ thẻ cũ | TBD (draft) |
| Thử lại trang đầu | E17 | tap "Thử lại" | Popup đang mở | Tải lại trang đầu; E12 hiện nếu chưa có thẻ | TBD (draft) |
| Thả hoặc bỏ tim | E09 | tap | Kudos không phải của mình | Số tim và màu tim đổi sau khi máy chủ trả lời (F006); cùng Kudos ở tab Kudos đổi theo ngay | TBD (draft) |
| Chép link | E10 | tap | Thẻ đang hiện | Link vào clipboard; hiện E19 "Link copied — ready to share!" | TBD (draft) |
| Bấm nút chưa có màn | E06, E07, E08, E11 | tap người gửi, người nhận, thẻ, hashtag, "Xem chi tiết" | — | Hiện E19 "Sắp ra mắt"; ở lại màn; hashtag không lọc; bấm liên tiếp không xếp chồng | TBD (draft) |

### Happy Path

1. Sunner bấm "View all Kudos" ở tab Kudos; màn mở với thanh trên E01, E02, khối tiêu đề E04 và nền E03; vùng danh sách hiện E12 trong lúc trang đầu tải.
2. Trang đầu tải xong: E05 hiện 10 thẻ mới nhất trước.
3. Sunner cuộn xuống; gần cuối, E13 hiện và 10 thẻ kế được nối vào cuối; thanh trên và khối tiêu đề không cuộn theo.
4. Sunner thả tim trên một thẻ (E09); số tim và màu tim đổi khi máy chủ trả lời.
5. Sunner bấm Copy Link (E10); E19 hiện "Link copied — ready to share!".
6. Sunner cuộn tới cuối; khi hết Kudos thì không tải nữa và không hiện thêm gì ở cuối.

### Branches

| Decision point | Condition | Outcome on this screen | Source |
|----------------|-----------|------------------------|--------|
| Bước 1 (tải trang đầu) | Trang đầu lỗi | Vùng danh sách trống; E17 hiện; sau "Đóng" hiện E16 | TBD (draft) |
| Bước 1 (tải trang đầu) | Không có Kudos nào | Hiện E15; không popup | TBD (draft) |
| Bước 1 (tải trang đầu) | Máy chủ trả 401 và phiên bị từ chối | Không popup; hộp thoại phiên hết hạn của F001 hiện | TBD (draft) |
| Bước 3 (tải trang kế) | Trang kế lỗi | Giữ các thẻ đã có; E14 hiện; không popup, không hàng thử lại; cuộn tới cuối lần nữa tải lại trang lỗi | TBD (draft) |
| Bước 3 (tải trang kế) | Trang trả về ít hơn 10 thẻ | Là trang cuối; không tải nữa | TBD (draft) |
| Bước 3 (tải trang kế) | Kéo để làm mới khi đang tải trang kế | Huỷ tải trang kế; tải lại từ trang đầu | TBD (draft) |
| Kéo để làm mới | Làm mới lỗi khi đã có thẻ | Thẻ cũ vẫn hiện; E17 hiện; sau "Đóng" vẫn thẻ cũ | TBD (draft) |
| Bước 4 | Kudos do mình gửi | Nút tim xám và không bấm được (F006) | TBD (draft) |
| Bước 5 | Toast khác đang hiện | Link vẫn được chép và toast Copy Link vẫn hiện | TBD (draft) |

### Interaction Notes

- **Thanh trên và khối tiêu đề đứng yên khi cuộn; chỉ danh sách thẻ cuộn** — source: TBD (draft)
- **Mỗi lần mở màn đều tải lại từ trang đầu và ở đầu danh sách; thẻ của lần mở trước không còn** — source: TBD (draft)
- **Đổi ngôn ngữ ở tab khác rồi mở lại: chữ đổi theo ngôn ngữ đang chọn; hai tiêu đề E02, E04 vẫn tiếng Anh** — source: TBD (draft)
- **Cùng một Kudos ở màn này và ở tab Kudos luôn có cùng số tim và màu tim** — source: TBD (draft)

## 5. UI States

| State | Trigger | Visual Behavior | User Action Available | Source |
|-------|---------|----------------|-----------------------|--------|
| loading | Mở màn, trang đầu đang tải | E12 ở vùng danh sách; thanh trên, khối tiêu đề, thanh tab dưới vẫn hiện | none | TBD (draft) |
| loading-more | Cuộn gần cuối, đang tải trang kế | Các thẻ vẫn hiện; E13 ở cuối | cuộn | TBD (draft) |
| load-more-failed | Trang kế tải lỗi | Các thẻ vẫn hiện; toast E14; không popup, không hàng thử lại | cuộn tới cuối lần nữa để tải lại trang lỗi | TBD (draft) |
| end-reached | Trang trả về ít hơn 10 thẻ | Thẻ cuối là cuối danh sách; không E13 | none | TBD (draft) |
| empty | Không có Kudos nào | E15 ở vùng danh sách; không popup | kéo để làm mới | TBD (draft) |
| error | Trang đầu tải lỗi | Vùng danh sách trống; E17 hiện | Đóng, Thử lại | TBD (draft) |
| error-dismissed | Đóng popup khi chưa có thẻ | Vùng danh sách hiện E16 | kéo để làm mới | TBD (draft) |
| refreshing | Kéo để làm mới khi đã có thẻ | Thẻ cũ giữ nguyên, chỉ E18 | none | TBD (draft) |
| refresh-failed | Làm mới lỗi khi đã có thẻ | Thẻ cũ giữ nguyên; E17 hiện; sau "Đóng" vẫn thẻ cũ | Đóng, Thử lại | TBD (draft) |
| success | Chép link xong | Toast E19 "Link copied — ready to share!" | none | TBD (draft) |
| session-rejected | Máy chủ trả 401 và phiên bị từ chối | Không hiện gì thêm; hộp thoại phiên hết hạn của F001 hiện | OK trên hộp thoại | TBD (draft) |

Màn không có thao tác ghi dữ liệu của F005 nên không có trạng thái saving; tim đang chờ máy chủ (spinner nhỏ trên nút) thuộc F006.

## 6. Validation & Feedback

| Element | Rule | Feedback | Trigger |
|---------|------|----------|---------|
| E10 | Chép link xong luôn báo, kể cả khi Android 13+ hiện khung xác nhận của hệ thống | "Link copied — ready to share!" | submit |
| E06, E07, E08, E11 | Đích chưa có màn | "Sắp ra mắt" | submit |
| E17 | Trang đầu tải lỗi | "Không tải được dữ liệu. Vui lòng thử lại." | server response |
| E14 | Trang sau tải lỗi | "Không tải được dữ liệu. Vui lòng thử lại." (toast) | server response |
| E15 | Không có Kudos nào | "Hiện tại chưa có Kudos nào." | server response |
| E16 | Đã đóng popup khi chưa có thẻ | "Kéo xuống để tải lại" | change |

Màn không có ô nhập nên không có luật kiểm tra dữ liệu nhập.

## 7. Conditional UI

| Condition | Type | Element(s) | Visible when | Hidden when | Notes |
|-----------|------|------------|--------------|-------------|-------|
| Có thẻ để hiện | configuration | E05 so với E12, E15, E16 | Trang đầu đã tải và có Kudos | Đang tải (E12), rỗng (E15), lỗi đã đóng (E16) | Theo trạng thái ở § 5 |
| Đang tải trang kế | configuration | E13 | Có thẻ và trang kế đang tải | Còn lại | — |
| Trang kế lỗi | configuration | E14 | Có thẻ và trang kế vừa tải lỗi | Toast tự mất theo thời gian của toast chung | Không popup, không hàng thử lại |
| Người nhận hoặc người gửi có từ 10 Kudos đã nhận | configuration | E06 (sao cạnh tên) | Số Kudos đã nhận ≥ 10 (1 sao), ≥ 20 (2 sao), ≥ 50 (3 sao) | Dưới 10 | Cùng ngưỡng với tab Kudos |
| Sunner có danh hiệu | configuration | E06 (chip danh hiệu) | `title_badge` không rỗng | Rỗng | Chữ seed giữ nguyên, không dịch |
| Kudos có hashtag | configuration | E08 | Có ít nhất một hashtag | Không có hashtag | — |
| Kudos do mình gửi | configuration | E09 | Nút tim bấm được | Nút tim xám, không bấm được | F006 sở hữu luật |

## 8. Navigation

> **D3 — the DRY statement that MUST appear verbatim in the template and the contract:**
>
> `## 8. Navigation` is the **per-screen projection** of `screen-flow.md § Screen Access Paths`.
> It is not a second source of truth. Every row here MUST be derivable from a path in
> `screen-flow.md`; every path in `screen-flow.md` touching this SCR### MUST appear here.
> Two-way consistency is a reviewer rule (`screen.nav_flow_skew`), not a Python check.
> `## 4. User Actions § Happy Path` narrative keeps its v27 scope rule unchanged: **prose still
> must not narrate cross-screen navigation**; only the § Exits *table* may name destinations.

### Entry Points

| From | Trigger there | Condition | Source |
|------|----------------|-----------|--------|
| SCR005_Kudos | Bấm "View all Kudos" ở cuối tab Kudos | Đã đăng nhập | TBD (draft) |

Nút nổi "S", ABOUT KUDOS và "Chi tiết" (Home, Awards) mở tab Kudos, không mở màn này. Mỗi lần vào đều tải lại từ trang đầu.

### Exits

| Action | Element | Condition | Destination | Result | Source |
|--------|---------|-----------|-------------|--------|--------|
| Bấm nút back | E01 | — | SCR005_Kudos (đúng vị trí cuộn, bộ lọc, trang carousel cũ) | chuyển màn con về tab | TBD (draft) |
| Back hệ thống | — | — | SCR005_Kudos | chuyển màn con về tab | TBD (draft) |
| Bấm lại tab Kudos | E20 | — | SCR005_Kudos | chuyển màn con về tab | TBD (draft) |
| Bấm tab SAA 2025, Awards hoặc Profile | E20 | — | Tab tương ứng của vỏ (SCR002_Home, SCR004_Awards, SCR003_Profile) | chuyển tab; màn này đóng | TBD (draft) |
| Bấm người gửi, người nhận, thẻ, hashtag, "Xem chi tiết" | E06, E07, E08, E11 | — | (stays on screen) | toast "Sắp ra mắt" | TBD (draft) |
| Phiên bị từ chối | — | Máy chủ trả 401 và phiên bị từ chối | SCR001_Login sau khi bấm OK trên hộp thoại của F001 | modal rồi chuyển màn | TBD (draft) |

## 9. Accessibility

| Aspect | Status | Notes |
|--------|--------|-------|
| ARIA roles/labels | [EXPECTED] | Nút back và Copy Link có nhãn đọc được (Copy Link kèm tên người nhận); sao đọc "1 sao", "2 sao", "3 sao"; ảnh chữ cái đầu và nền key-visual là trang trí; nhãn nút back dùng chuỗi back có sẵn của app (D027) |
| Keyboard navigation | [EXPECTED] | Phần tử bấm được tới bằng thanh điều hướng của TalkBack; thứ tự từ trên xuống: back, tiêu đề, các thẻ |
| Focus management | [EXPECTED] | Popup lỗi giữ tiêu điểm tới khi đóng; sau khi tải thêm trang kế, tiêu điểm đang ở thẻ nào vẫn ở thẻ đó |
| Screen reader compatibility | [EXPECTED] | Spinner trang đầu và spinner cuối có mô tả "đang tải"; nội dung thẻ có định dạng đọc từng đoạn ở một dòng riêng |
| Error announcement | [EXPECTED] | Popup lỗi và toast (kể cả toast lỗi trang kế) được đọc khi xuất hiện |

## 10. Responsive Behavior

N/A — no responsive behavior found in source.
