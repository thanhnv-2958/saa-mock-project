---
status: implemented
authored_by: takumi
created: 2026-12-10
lang: vi
fcode: F005
---

# F005_KudosBoard

## 1. Technical Overview

Feature chạy trên app Android (Kotlin + Jetpack Compose) và backend Supabase local (Postgres 17). Màn Kudos là tab Kudos của vỏ đã đăng nhập, dựng từ năm lần đọc độc lập qua supabase-kt: Highlight (top 5 theo số người tim), Spotlight (tổng, tên người nhận, Kudos mới nhất), chỉ số cá nhân kèm 10 hộp quà mở gần nhất, 3 Kudos mới nhất và danh sách lọc (hashtag, phòng ban). Mọi lần đọc là SELECT từ khung nhìn chạy bằng quyền chủ sở hữu (và bảng `hashtags`, không phải dữ liệu cá nhân), giới hạn ngay trong truy vấn (LIMIT), sắp xếp và lọc ở server; app không ghi bảng nào của feature này. Số tim (chỉ dạng số đếm), "mình đã tim", "Kudos do mình gửi", "Số tim bạn nhận được" và cờ `is_special_day` do các khung nhìn tính từ bảng của F006_KudosHeart; app không đọc trực tiếp `sunners` hay `kudos_hearts` nên không bao giờ nhận `email` hay biết ai đã tim.

Mỗi khối có một `BlockLoader` và một `BlockState` riêng trong cùng một `KudosViewModel` (cùng kiểu `HomeViewModel`); popup lỗi là một popup chung khi có khối lỗi và không khối nào đang chạy. Đổi bộ lọc thì huỷ và tải lại Highlight, 3 Kudos mới nhất, các khối còn lại không đổi. Số sao, định dạng thời gian và bố cục tên Spotlight là hàm thuần chạy ở client trên dữ liệu đã tải, nên đổi ngôn ngữ chỉ dựng lại giao diện mà không gọi mạng.

Feature sở hữu: khung màn Kudos (bare ref `SCR005_Kudos`), màn All Kudos (tên nháp `SCR006_AllKudos`), `KudosViewModel` và các lần đọc của nó, các bảng nền `sunners`, `kudos`, `hashtags`, `kudos_hashtags`, `secret_boxes` và khung nhìn đọc, bộ lọc, Copy Link, bố cục và cử chỉ Spotlight, quy tắc số sao và thời gian. Không thuộc feature: tab Kudos, Back, giữ vị trí cuộn, kiểm tra phiên, chỗ hiện toast chung và hành vi màn con của vỏ (mở, back, bấm lại tab, ẩn header; F001_SunnerAuthentication); chuỗi, kể cả chữ mới của All Kudos, và ô chọn ngôn ngữ (F002_DisplayLanguage); nút nổi "S", ABOUT KUDOS, "Chi tiết" trên Home (F003_HomeEventOverview), "Chi tiết" trên Awards (F004_AwardCatalog); bảng `kudos_hearts`, `special_days`, nút tim, trigger và luật tim (F006_KudosHeart).

Mã đã có trên nhánh `feat/home-kudos` và mọi tên handler dưới đây khớp mã (đối chiếu 2026-12-10), mỗi khối có `**Source:**` trỏ tới đường dẫn và dòng. Tên bảng, cột và khung nhìn là tên thật trong migration `20261209093416_*`, `20261209164000_*` và `20261209201000_*` (`backend/supabase/migrations/`); `MODEL###` cấp lúc promote.

**Bản cập nhật All Kudos (đã có mã, đối chiếu 2026-12-11).** Nút "View all Kudos" mở màn All Kudos, một màn con của tab Kudos: `SignedInShellUiState` thêm một cờ màn con, tab Kudos vẫn được chọn và header của vỏ không dựng (A22). Danh sách là các lần đọc có trang của cùng khung nhìn `kudos_feed`, không lọc, sắp `created_at` giảm dần rồi `id`, 10 dòng mỗi trang, phân trang theo con trỏ `(created_at, id)` của thẻ cuối đang hiện (A18); bảng `kudos` có thêm chỉ mục `kudos_created_at_id_idx` trên `(created_at giảm dần, id)` ở migration `backend/supabase/migrations/20261211091500_add_kudos_created_at_id_index.sql` (FR-008). Danh sách nằm trong `KudosState` của `KudosViewModel` đang dùng chung, không có ViewModel mới, để kho tim `KudosHeartStore` dùng chung cho tab và màn All Kudos: trang đầu đi qua `BlockLoader` và máy trạng thái SM-001 (A19), các trang sau đi qua một bộ nạp riêng và máy trạng thái SM-003, trang sau lỗi chỉ báo bằng toast chung của vỏ (A20), giao diện ở A21. Tên handler đã khớp mã (đã bỏ nhãn *(planned)*); các dòng `**Source:**` của A18-A22 còn `TBD (draft)` vì chưa ghi `path:N-M`: chạy `/tkm:rebuild-spec --artifact F005` để điền. Chú ý tên: khối `allKudos` hiện có là 3 Kudos mới nhất của tab, không phải màn All Kudos.

```mermaid
flowchart LR
    subgraph CAP01[CAP-01 Khung màn và tải]
        A1[A1 mở tab lần đầu] --> A2[A2 làm mới / thử lại]
        A1 --> A3[A3 đóng popup]
        A4[A4 thao tác chưa có màn]
    end
    subgraph CAP02[CAP-02 Highlight]
        A5[A5 đọc top 5] --> A6[A6 carousel]
        A7[A7 dựng thẻ]
    end
    subgraph CAP03[CAP-03 Spotlight]
        A8[A8 đọc bảng] --> A9[A9 bố cục tên] --> A10[A10 kéo, thu phóng]
    end
    subgraph CAP04[CAP-04 Chỉ số và quà]
        A11[A11 đọc chỉ số, quà] --> A12[A12 dựng khu thống kê]
    end
    subgraph CAP05[CAP-05 3 Kudos mới nhất]
        A13[A13 đọc 3 mới nhất]
    end
    subgraph CAP06[CAP-06 Bộ lọc]
        A16[A16 đọc danh sách lọc] --> A15[A15 dropdown] --> A14[A14 chọn, bỏ lọc]
    end
    subgraph CAP07[CAP-07 Copy Link]
        A17[A17 chép link]
    end
    subgraph CAP08[CAP-08 Màn All Kudos]
        A22[A22 mở, rời màn] --> A19[A19 trang đầu, làm mới] --> A20[A20 trang kế]
        A21[A21 dựng danh sách, thao tác thẻ]
    end
    A19 & A20 --> A18[A18 đọc một trang]
    A1 --> A5 & A8 & A11 & A13 & A16
    A14 --> A5 & A13
    A5 & A13 & A18 --> V[(kudos_feed)]
    A8 --> S[(spotlight + kudos_feed)]
    A11 --> M[(my_stats + recent_gifts)]
    A16 --> H[(hashtags + kudos_filter_departments)]
```

## 2. Action Index

| # | Action (handler) | Method · Path | Codes | Writes | Detail |
|---|---|---|---|---|---|
| **A0** | *cross-cutting — belongs to no single action* | — | FR-001, FR-002, FR-003, FR-004, FR-005, FR-006, FR-007, FR-008, FR-214, FR-401, FR-601, FR-603, BR-011 | — | § 4.4 |
| **A1** | `KudosViewModel#onOpened` — chạy năm `BlockLoader` khi mở tab lần đầu trong phiên | — | FR-101, FR-102, FR-201, FR-202, FR-203, FR-204, FR-602, DEC-001, SM-001, US001 | — *(read-only)* | § 3.1 |
| **A2** | `KudosViewModel#onPullToRefresh` / `onErrorRetry` | — | FR-202, FR-203, SM-001, US001 | — *(read-only)* | § 3.1 |
| **A3** | `KudosViewModel#onErrorClose` | — | FR-203, SM-001, US001 | — *(read-only)* | § 3.1 |
| **A4** | `KudosRoute` — tham số `onComingSoon` (chuyển xuống `KudosBodyActions`) | — | FR-201, FR-224, FR-235, FR-402, US008 | — *(read-only)* | § 3.1 |
| **A5** | `SupabaseKudosRepository#loadHighlight` | `GET` `.../rest/v1/kudos_feed` | FR-210, FR-215, BR-001, BR-003, SM-001, INT-001, US002 | — *(read-only)* | § 3.2 |
| **A6** | `HighlightCarousel`, `KudosViewModel#onHighlightPageChanged` | — | FR-210, FR-215, FR-252, US002 | — *(read-only)* | § 3.2 |
| **A7** | `KudosCardUiMapper#card` | — | FR-211, FR-212, FR-213, BR-004, BR-005, DEC-002, ALG-001, US002, US005 | — *(read-only)* | § 3.2 |
| **A8** | `SupabaseKudosRepository#loadSpotlight` | `GET` `.../rest/v1/kudos_spotlight_receivers`, `.../kudos_feed` | FR-220, FR-223, FR-225, SM-001, INT-001, US003 | — *(read-only)* | § 3.3 |
| **A9** | `SpotlightLayout#layout` | — | FR-221, BR-009, ALG-002, US003 | — *(read-only)* | § 3.3 |
| **A10** | `SpotlightTransformState#onTransform` | — | FR-222, SM-002, ALG-003, US003 | — *(read-only)* | § 3.3 |
| **A11** | `SupabaseKudosRepository#loadStats` | `GET` `.../rest/v1/kudos_my_stats`, `.../kudos_recent_gifts` | FR-230, FR-231, FR-232, FR-234, FR-603, BR-006, BR-007, BR-008, SM-001, INT-001, US004 | — *(read-only)* | § 3.4 |
| **A12** | `KudosUiMapper#toUi` (nhánh chỉ số) | — | FR-233, DEC-003, US004 | — *(read-only)* | § 3.4 |
| **A13** | `SupabaseKudosRepository#loadAllKudos` | `GET` `.../rest/v1/kudos_feed` | FR-240, BR-002, BR-003, SM-001, INT-001, US005 | — *(read-only)* | § 3.5 |
| **A14** | `KudosViewModel#onHashtagSelected` / `onDepartmentSelected` / `onCardHashtagTap` | — | FR-251, FR-252, FR-253, BR-003, US006 | — *(read-only)* | § 3.6 |
| **A15** | `KudosFilterDropdown` | — | FR-250, FR-254, US006 | — *(read-only)* | § 3.6 |
| **A16** | `SupabaseKudosRepository#loadFilterOptions` | `GET` `.../rest/v1/hashtags`, `.../kudos_filter_departments` | FR-251, SM-001, INT-001, US006 | — *(read-only)* | § 3.6 |
| **A17** | `KudosRoute#copyShareLink` | — | FR-260, FR-261, BR-010, INT-002, US007 | — *(read-only)* | § 3.7 |
| **A18** | `SupabaseKudosRepository#loadAllKudosPage` | `GET` `.../rest/v1/kudos_feed` | FR-271, FR-272, BR-012, INT-001, US009 | — *(read-only)* | § 3.8 |
| **A19** | `KudosViewModel#onAllKudosOpened` / `onAllKudosPullToRefresh` / `onAllKudosErrorRetry` / `onAllKudosErrorClose` | — | FR-271, FR-273, FR-275, FR-276, FR-602, BR-013, SM-001, US009, US011 | — *(read-only)* | § 3.8 |
| **A20** | `KudosViewModel#onAllKudosLoadMore` | — | FR-272, FR-274, SM-003, ALG-004, US009, US011 | — *(read-only)* | § 3.8 |
| **A21** | `AllKudosRoute` | — | FR-270, FR-276, FR-277, FR-278, FR-401, DEC-004, US009, US011 | — *(read-only)* | § 3.8 |
| **A22** | `SignedInShellViewModel#onOpenAllKudos` / `onTabSelected` / `onBack` *(F001 sở hữu)* | — | FR-103, FR-104, FR-241, DEC-005, US010 | — *(read-only)* | § 3.8 |

## 3. Actions

### 3.1 CAP-01 — Khung màn và tải dữ liệu độc lập

#### A1 · Tải các khối khi mở tab Kudos lần đầu trong phiên
`—` → `KudosViewModel#onOpened`
`FR-101` `FR-102` `FR-201` `FR-202` `FR-203` `FR-204` `FR-602` `DEC-001` `SM-001` `US001` · `SCR005_Kudos`

**Who** · Sunner đã đăng nhập; lệnh do `KudosRoute` phát khi tab Kudos lên màn hình lần đầu trong phiên *(gate A0 — § 4.4)*
**FE** · `KudosRoute` bọc `PinnedHeaderScreen` (header ghim của F003) và dựng, từ trên xuống: banner "Hệ thống ghi nhận và cảm ơn", ô gửi Kudos (`FR-201`, bấm thì A4), khối Highlight, Spotlight, ALL KUDOS (khu thống kê, danh sách quà, 3 Kudos mới nhất). Mở từ tab, nút nổi "S", ABOUT KUDOS hoặc hai "Chi tiết" đều chạy cùng `onOpened` rồi cuộn lên đầu, giữ bộ lọc và trang carousel (`FR-101`); rời tab rồi quay lại thì giữ cuộn, bộ lọc, trang carousel vì trạng thái nằm trong `KudosViewModel` và vỏ (`FR-102`); về từ màn All Kudos cũng vậy và không tải lại (A22).
**Request** · phiên đăng nhập của Sunner đi kèm mọi lần đọc; mỗi `BlockLoader` chờ `sessionReady` (tối đa 3 giây) trước khi gọi, không gửi yêu cầu ẩn danh
**BE** · `KudosViewModel#onOpened` chạy năm `BlockLoader` độc lập (Highlight A5, Spotlight A8, chỉ số + quà A11, 3 Kudos mới nhất A13, danh sách lọc A16), mỗi cái có `BlockState` riêng trong một `KudosState` (cùng kiểu `HomeViewModel`). Chỉ chạy khi mọi khối còn `Idle` và phiên là `SignedIn`. `showErrorPopup` là true khi có khối `Failed` và không khối nào đang chạy. Đăng xuất, bấm OK ở hộp thoại phiên hết hạn và khởi động lại app đều đặt `KudosState` về rỗng, kể cả bộ lọc và trang carousel (`FR-202`).
**Rule**
- `FR-602` khi Supabase trả 401 và phiên được xác nhận hết hạn thì khối đó thành `SessionRejected`: không popup, không lỗi riêng, F001 xử lý bằng hộp thoại phiên hết hạn.
- `DEC-001` quyết định mỗi khối hiện gì theo trạng thái `SM-001` của chính nó (xem bảng dưới; `SM-001` là máy trạng thái tải của một khối, § 4.3):

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-001** | render | khối ở `Loading` (chưa có dữ liệu) | Spinner trong vùng khối; các khối khác vẫn hiện | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosUiMapper.kt:51-56` |
| **DEC-001** | render | khối ở `Loaded` có dữ liệu | Nội dung khối (A5, A8, A11, A13 dựng) | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosUiMapper.kt:51-56` |
| **DEC-001** | render | Highlight hoặc 3 Kudos mới nhất ở `Loaded` rỗng (kể cả do bộ lọc) | Dòng "Hiện tại chưa có Kudos nào." trong vùng khối, không popup | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosUiMapper.kt:51-56` |
| **DEC-001** | render | khối ở `Failed` chưa có dữ liệu, popup chung đang mở | Vùng khối trống; popup có "Đóng", "Thử lại" | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosUiMapper.kt:51-56` |
| **DEC-001** | render | khối ở `ErrorDismissed` (chưa có dữ liệu, đã bấm "Đóng") | Vùng khối trống kèm gợi ý "Kéo xuống để tải lại" | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosUiMapper.kt:51-56` |
| **DEC-001** | render | khối ở `Refreshing` hoặc `RefreshFailed` (đã có dữ liệu) | Nội dung cũ giữ nguyên; làm mới lỗi thì popup chung, sau "Đóng" vẫn nội dung cũ, không gợi ý | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosUiMapper.kt:51-56` |
| **DEC-001** | render | khối ở `SessionRejected` | Không hiện gì thêm; hộp thoại của F001 hiện lên | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosUiMapper.kt:51-56` |

**Result** · read-only — **không ghi dữ liệu**. Người dùng thấy từng khối theo `US001` (thấy trạng thái tải, lỗi, rỗng của màn Kudos).
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosViewModel.kt:56-59` → `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosLoaders.kt:21-47` → `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosRoute.kt:92`

<!-- No diagram: below threshold — chỉ đọc, năm lần đọc độc lập chạy song song, phần rẽ nhánh nằm trong bảng DEC-001 và SM-001 (§ 4.3). -->

---

#### A2 · Tải lại các khối (Thử lại hoặc kéo để làm mới)
`—` → `KudosViewModel#onPullToRefresh` / `KudosViewModel#onErrorRetry`
`FR-202` `FR-203` `SM-001` `US001` · `SCR005_Kudos`

**Who** · Sunner đang ở tab Kudos *(gate A0 — § 4.4)*
**FE** · Kéo xuống ở đầu trang (chỉ báo của `PinnedHeaderScreen`) hoặc bấm "Thử lại" trên popup chung. Popup có "Đóng" và "Thử lại"; lời nhắn VN "Không tải được dữ liệu. Vui lòng thử lại." (`FR-203`).
**BE** · `onPullToRefresh` tải lại cả năm khối, giữ bộ lọc đang chọn; `onErrorRetry` chỉ tải lại khối đang `Failed`, khối thành công không bị tải lại (`FR-203`). Khối đã có dữ liệu chuyển sang `Refreshing` (nội dung cũ vẫn hiện), khối chưa có thì sang `Loading`, rồi chạy lại đúng luồng A5, A8, A11, A13 hoặc A16 của khối đó.
**Rule** · Chấp nhận khi `SM-001` của khối ở `Failed`, `ErrorDismissed`, `RefreshFailed` hoặc `Loaded`; bỏ qua khi khối đang `Loading` hoặc `Refreshing`, hoặc đang `SessionRejected` hay chưa tải (`Idle`). `SM-001` là máy trạng thái tải của một khối (§ 4.3).
**Result** · read-only — **không ghi dữ liệu**. Thành công thì khối hiện nội dung mới; thất bại thì popup chung hiện lại, đúng `US001`.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosViewModel.kt:61-68` → `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosLoaders.kt:49-55`

<!-- No diagram: below threshold — chỉ quay lại luồng đọc của A1. -->

---

#### A3 · Đóng popup lỗi
`—` → `KudosViewModel#onErrorClose`
`FR-203` `SM-001` `US001` · `SCR005_Kudos`

**Who** · Sunner đang thấy popup lỗi chung *(gate A0 — § 4.4)*
**FE** · Bấm "Đóng" thì popup tắt. Khối nào chưa có dữ liệu thì vùng của khối đó trống kèm gợi ý "Kéo xuống để tải lại" (VN/EN/JA); khối đã có dữ liệu (làm mới lỗi) thì giữ nội dung cũ, không gợi ý (`FR-203`).
**BE** · `onErrorClose` đưa mọi khối `Failed` sang `ErrorDismissed` (chưa có dữ liệu) hoặc `RefreshFailed` sang `Loaded` (đã có dữ liệu, nội dung cũ hiện lại). `SM-001` là máy trạng thái tải của một khối (§ 4.3).
**Rule** · Chỉ chấp nhận khi có khối ở `Failed` hoặc `RefreshFailed`. Sau `ErrorDismissed`, kéo để làm mới (A2) là cách tải lại duy nhất; nếu lại lỗi thì popup hiện lại.
**Result** · read-only — **không ghi dữ liệu**; người dùng thấy vùng trống kèm gợi ý, đúng `US001`.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosViewModel.kt:67-68` → `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosLoaders.kt:55` → `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosState.kt:41-42`

<!-- No diagram: below threshold — một chuyển trạng thái UI. -->

---

#### A4 · Bấm thao tác tới màn chưa có
`—` → `KudosRoute` (tham số `onComingSoon`, chuyển xuống `KudosBodyActions`)
`FR-201` `FR-224` `FR-235` `FR-402` `US008` · `SCR005_Kudos`

**Who** · Sunner đã đăng nhập *(gate A0 — § 4.4)*
**FE** · Các điểm chạm tới màn chưa xây (`FR-402`): ô "Hôm nay, bạn muốn gửi kudos đến ai?" (`FR-201`), người gửi, người nhận, thẻ và "Xem chi tiết" trên thẻ, ô tìm Sunner của Spotlight (`FR-224`), "Mở quà" (`FR-235`, chỉ bấm được khi còn hộp chưa mở). Đều gọi cùng một lambda `onComingSoon` do vỏ truyền vào. "View all Kudos" không còn thuộc nhóm này: nó mở màn All Kudos qua A22 (`FR-241`).
**BE** · `onComingSoon` là chỗ hiện toast chung của vỏ (F001, thay cho snackbar chỉ phục vụ "Sắp ra mắt"); văn bản `home_coming_soon_snackbar` ("Sắp ra mắt") đọc theo ngôn ngữ lúc bấm. Không có điều hướng, không đổi trạng thái màn.
**Rule** · Đã chốt ở F001: toast mới khác chữ thay toast đang hiện, cùng chữ thì bỏ qua, không hàng đợi; nhờ đó bấm liên tiếp không xếp chồng và Copy Link, lỗi tim không bị bỏ rơi (xem A17).
**Result** · read-only — **không ghi dữ liệu**; người dùng thấy "Sắp ra mắt" và ở lại màn, đúng `US008`.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosRoute.kt:78-90` → `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/components/KudosUiModels.kt:84-94`

<!-- No diagram: below threshold — một sự kiện UI, không ghi bảng nào. -->

### 3.2 CAP-02 — Highlight Kudos (top 5)

#### A5 · Đọc top 5 Kudos theo số người tim
`GET .../rest/v1/kudos_feed` → `SupabaseKudosRepository#loadHighlight`
`FR-210` `FR-215` `BR-001` `BR-003` `SM-001` `INT-001` `US002` · `SCR005_Kudos`

**Who** · Sunner đã đăng nhập; chạy trong `BlockLoader` Highlight của A1 và khi A14 đổi bộ lọc *(gate A0 — § 4.4)*
**FE** · Kết quả vào `HighlightCarousel` (A6), thẻ dựng bởi A7. Khối chưa có dữ liệu thì hiện theo `DEC-001` (A1).
**Request** · `select` = danh sách cột tường minh của `kudos_feed` · `order` = `hearts_count` giảm dần, `created_at` giảm dần, `id` · `limit` = 5 · lọc `cs("hashtag_ids", [hashtagId])` khi có lọc hashtag và `eq("receiver_department", mã)` khi có lọc phòng ban
**BE** · `loadHighlight` dựng truy vấn PostgREST (`INT-001`: đọc khung nhìn qua supabase-kt, § 4.5), trả `LoadResult<List<KudosRecord>>` (dòng `KudosFeedRow` giải mã thành `KudosRecord`) qua `loadCatching` (401 thành `Unauthorized`). Khi lọc đổi, `KudosLoaders#reloadLists` gọi `cancel()` rồi `load()` để kết quả muộn của bộ lọc cũ bị bỏ; PostgREST không sắp theo số phần tử của quan hệ nhiều-nhiều nên số tim là cột của khung nhìn.
**Rule**
- **BR-001 — Highlight xếp theo số người đã tim giảm dần, hoà thì Kudos mới hơn trước rồi theo id, tối đa 5, trọng số x2 không ảnh hưởng.** Số hiện trên thẻ là số người tim; trọng số chỉ phục vụ "Số tim bạn nhận được" (A11).
- `BR-003` bộ lọc kết hợp bằng AND, phòng ban là của người nhận, chỉ áp Highlight và 3 Kudos mới nhất (cùng quy tắc ở A13, A14) *(§ 4.4)*.
**Result** · read-only — **không ghi dữ liệu**. Người dùng thấy tối đa 5 thẻ theo `US002` (xem Highlight Kudos).
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/SupabaseKudosRepository.kt:20-27` → `android/app/src/main/java/com/thanhdnv/saa/kudos/SupabaseKudosRepository.kt:82-89`

<!-- No diagram: below threshold — một lần đọc, một khung nhìn, không ghi. -->

---

#### A6 · Chuyển thẻ trong carousel Highlight
`—` → `HighlightCarousel` (+ `KudosViewModel#onHighlightPageChanged`)
`FR-210` `FR-215` `FR-252` `US002` · `SCR005_Kudos`

**Who** · Sunner đang xem Highlight *(gate A0 — § 4.4)*
**FE** · `HorizontalPager` với `contentPadding` đối xứng; thẻ giữa to và rõ, thẻ bên cạnh thu nhỏ và mờ theo khoảng cách trang (`graphicsLayer`). Vuốt hoặc bấm nút trước, sau (`animateScrollToPage`); chỉ báo "n/m" đọc từ `currentPage` và số thẻ thật (`FR-210`, `FR-215`). Nút trước vô hiệu ở trang 1, nút sau vô hiệu ở trang cuối.
**BE** · Trang hiện tại nằm ở `KudosState.highlightPage` của `KudosViewModel` (qua `onHighlightPageChanged`, kẹp trong số thẻ đang có) nên rời tab rồi quay lại vẫn đúng trang (`FR-102`); khoá của pager là id thẻ nên đổi tim ở thẻ không đặt lại trang, còn đổi bộ lọc (A14) đặt về trang 1 (`FR-252`).
**Rule** · Chỉ số trang luôn nằm trong `1..m` với `m` là số thẻ đang có (0 thẻ thì không hiện chỉ báo, khối ở trạng thái rỗng theo `DEC-001`).
**Result** · read-only — **không ghi dữ liệu**; người dùng thấy thẻ và chỉ báo đúng `US002`.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/components/HighlightCarousel.kt:53-103` → `android/app/src/main/java/com/thanhdnv/saa/kudos/HighlightPaging.kt:4-11` → `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosViewModel.kt:79-82`

<!-- No diagram: below threshold — trạng thái UI cục bộ. -->

---

#### A7 · Dựng thẻ Kudos (dùng cho Highlight và 3 Kudos mới nhất)
`—` → `KudosCardUiMapper#card`
`FR-211` `FR-212` `FR-213` `BR-004` `BR-005` `DEC-002` `ALG-001` `US002` `US005` · `SCR005_Kudos`

**Who** · Sunner đã đăng nhập; chạy khi có dữ liệu mới hoặc khi ngôn ngữ đổi, cho cả A5 và A13 *(gate A0 — § 4.4)*
**FE** · Mỗi thẻ gồm: người gửi và người nhận (ảnh chữ cái đầu `FR-214`, tên, mã phòng ban, sao, chip danh hiệu), tiêu đề, thời gian, nội dung, hàng hashtag, số tim, nút tim (F006), Copy Link (A17) và "Xem chi tiết" (A4) (`FR-211`). Bấm hashtag chạy A14. Dữ liệu nằm trong một danh sách chung giữa hai khối nên cùng một Kudos ở Highlight và 3 Kudos mới nhất hiện cùng một giá trị.
**Request** · `KudosRecord` (một dòng `kudos_feed` đã giải mã từ `KudosFeedRow`) · ngôn ngữ đang dùng · múi giờ của máy
**BE** · `KudosCardUiMapper#card` là hàm thuần: định dạng thời gian, tính sao từ `sender_kudos_received` và `receiver_kudos_received` (`ALG-001`: số Kudos đã nhận → số sao), ghép hàng hashtag từ cột `hashtags`, rút chữ cái đầu cho ảnh đại diện; mã phòng ban và chip danh hiệu lấy thẳng từ `sender_department`, `receiver_department`, `sender_title_badge`, `receiver_title_badge` (chữ seed giữ nguyên, không dịch).
**Rule**
- **BR-004 — Thời gian trên thẻ là "HH:mm - MM/DD/YYYY" theo giờ địa phương của máy, không đổi theo ngôn ngữ.** Dùng `OffsetDateTime`/`DateTimeFormatter` với `ZoneId.systemDefault()`; ví dụ mẫu Figma "10:00 - 10/30/2025".
- **BR-005 — Số sao theo số Kudos đã nhận: từ 10 thì 1, từ 20 thì 2, từ 50 thì 3, dưới 10 thì không sao.** Tính bằng hàm thuần `ALG-001` (tính số sao từ số Kudos đã nhận), kiểm thử RED-first ở 9, 10, 19, 20, 49, 50.
- `DEC-002` quyết định phần nào của thẻ hiện:

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-002** | render | số Kudos đã nhận của người đó dưới 10 | Không hiện sao cạnh tên | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosCardUiMapper.kt:24-63` |
| **DEC-002** | render | Kudos không có hashtag | Ẩn hàng hashtag | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosCardUiMapper.kt:24-63` |
| **DEC-002** | render | Sunner không có danh hiệu (`title_badge` rỗng) | Ẩn chip danh hiệu, mã phòng ban và sao vẫn hiện | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosCardUiMapper.kt:24-63` |
| **DEC-002** | render | tên quá dài | Cắt gọn một dòng, không vỡ bố cục | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosCardUiMapper.kt:24-63` |

**Result** · read-only — **không ghi dữ liệu**; người dùng thấy thẻ đầy đủ theo `US002` và `US005`.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosCardUiMapper.kt:24-63` → `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosTimeFormatter.kt:12-21` → `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosStars.kt:4-16`
**Shared structure:** `ALG-001` — tính số sao từ số Kudos đã nhận, full detail *(§ 4.5)*

<!-- No diagram: below threshold — hàm thuần, không ghi, không bất đồng bộ. -->

### 3.3 CAP-03 — Spotlight board

#### A8 · Đọc dữ liệu Spotlight
`GET .../rest/v1/kudos_spotlight_receivers`, `GET .../rest/v1/kudos_feed` → `SupabaseKudosRepository#loadSpotlight`
`FR-220` `FR-223` `FR-225` `SM-001` `INT-001` `US003` · `SCR005_Kudos`

**Who** · Sunner đã đăng nhập; chạy trong `BlockLoader` Spotlight của A1 *(gate A0 — § 4.4)*
**FE** · Tiêu đề "SPOTLIGHT BOARD", tổng số Kudos, bảng tên (A9, A10), dòng "08:30PM X đã nhận được một Kudos mới" (`FR-223`), ô tìm (A4). Không đọc bộ lọc (`FR-225`).
**Request** · ba lần đọc trong một khối: (1) số dòng của `kudos_feed` không lọc (`count=exact`, `head=true`; mỗi Kudos đúng một dòng), (2) `kudos_spotlight_receivers` (mỗi người nhận một dòng) sắp theo `last_kudos_at` giảm dần, `limit` = `SPOTLIGHT_MAX_NAMES`, tức 100 người nhận khác nhau gần nhất, (3) `kudos_feed` sắp `created_at` giảm dần, `limit` 1, chỉ cột người nhận và thời gian
**BE** · `loadSpotlight` chạy ba lần đọc, gộp thành một `LoadResult<SpotlightData>`; bất kỳ lần nào lỗi thì cả khối `Failed` (`INT-001`, § 4.5). Giờ trong dòng "đã nhận được một Kudos mới" định dạng "hh:mma" theo giờ địa phương (D015).
**Rule** · Tổng, tên và dòng Kudos mới nhất luôn lấy toàn hệ thống, không áp bộ lọc; chưa có Kudos nào thì tổng 0, không tên và ẩn dòng "đã nhận được một Kudos mới" (`FR-223`).
**Result** · read-only — **không ghi dữ liệu**; người dùng thấy bảng theo `US003`.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/SupabaseKudosRepository.kt:43-58`

<!-- No diagram: below threshold — ba lần đọc chỉ đọc, không ghi bảng nào. -->

---

#### A9 · Bố cục tên trên Spotlight
`—` → `SpotlightLayout#layout`
`FR-221` `BR-009` `ALG-002` `US003` · `SCR005_Kudos`

**Who** · Sunner đang xem Spotlight; chạy khi có dữ liệu mới hoặc khi kích thước khung đổi *(gate A0 — § 4.4)*
**FE** · Mỗi tên là một chữ trong khung `Box`; vị trí lấy từ kết quả `SpotlightLayout#layout` (tỉ lệ 0..1 của bề rộng và chiều cao bảng), kích cỡ chữ đồng đều.
**BE** · `SpotlightLayout#layout(receiversSortedById, seed)` là hàm thuần (`ALG-002`: sắp tên theo id rồi rải lên lưới có nhiễu, nhiễu lấy từ băm số nguyên tự viết, không dùng `kotlin.Random`).
**Rule** · **BR-009 — Vị trí tên chỉ phụ thuộc id và kích thước khung, không phụ thuộc thứ tự trả về hay lần tải.** Cùng dữ liệu thì cùng bố cục.
**Result** · read-only — **không ghi dữ liệu**; người dùng thấy bảng ổn định giữa các lần mở, đúng `US003`.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/SpotlightLayout.kt:14-41` → `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosUiMapper.kt:58-67`
**Shared structure:** `ALG-002` — rải tên lên lưới có nhiễu cố định, full detail *(§ 4.5)*

<!-- No diagram: below threshold — hàm thuần. -->

---

#### A10 · Kéo, thu phóng, nhấn đúp Spotlight
`—` → `SpotlightTransformState#onTransform`
`FR-222` `SM-002` `ALG-003` `US003` · `SCR005_Kudos`

**Who** · Sunner đang xem Spotlight *(gate A0 — § 4.4)*
**FE** · `Modifier.transformable(state, canPan = { scale != 1f })` kèm `graphicsLayer` cho phóng và dịch; nhấn đúp (`detectTapGestures`) về 1x. Ở 1x vuốt dọc không bị bảng chặn nên cuộn cả màn như thường (`FR-222`).
**BE** · `onTransform` cập nhật `scale` và `offset`, kẹp `scale` trong `1..4` và `offset` trong biên của khung (`ALG-003`: kẹp dịch chuyển theo mức phóng). Trạng thái của bảng chỉ giữ trong bộ nhớ (không lưu qua lần tải).
**Rule** · `SM-002` là máy trạng thái của bảng: ở 1x (mặc định) hoặc đã phóng; chụm phóng đi sang đã phóng, nhấn đúp hoặc thu về 1x thì về mặc định (§ 4.3). Kéo chỉ dịch bảng khi đã phóng.
**Result** · read-only — **không ghi dữ liệu**; người dùng thấy bảng phóng, dịch, đặt lại, đúng `US003`.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/components/SpotlightBoard.kt:79-100` → `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/SpotlightTransformState.kt:19-33` → `android/app/src/main/java/com/thanhdnv/saa/kudos/SpotlightTransform.kt:8-34`
**Shared structure:** `ALG-003` — kẹp dịch chuyển theo mức phóng, full detail *(§ 4.5)*

<!-- No diagram: below threshold — trạng thái UI cục bộ. -->

### 3.4 CAP-04 — Chỉ số cá nhân và danh sách quà

#### A11 · Đọc chỉ số cá nhân và 10 hộp quà mở gần nhất
`GET .../rest/v1/kudos_my_stats`, `GET .../rest/v1/kudos_recent_gifts` → `SupabaseKudosRepository#loadStats`
`FR-230` `FR-231` `FR-232` `FR-234` `FR-603` `BR-006` `BR-007` `BR-008` `SM-001` `INT-001` `US004` · `SCR005_Kudos`

**Who** · Sunner đã đăng nhập; chạy trong `BlockLoader` chỉ số + quà của A1 *(gate A0 — § 4.4)*
**FE** · Khu thống kê (số Kudos nhận, gửi, tim, Secret Box đã mở và chưa mở), nút "Mở quà" (A4) và danh sách 10 Sunner nhận quà (A12 dựng).
**Request** · (1) `kudos_my_stats` không tham số (khung nhìn tự khớp theo email của JWT, luôn trả đúng một dòng) · (2) `kudos_recent_gifts` (khung nhìn chỉ chứa hộp đã mở: `opened_at`, `gift_name_vn|en|ja`, `sunner_name`) sắp `opened_at` giảm dần rồi `id`, `limit` 10
**BE** · Hai lần đọc chạy trong một khối, hợp thành `LoadResult<StatsData>` (`INT-001`, § 4.5). Khớp hồ sơ nằm ở server (`FR-231`): khung nhìn so email trong JWT với `sunners.email` không phân biệt hoa thường, và client không cần uid. Dòng chỉ số mang cờ `is_special_day` do máy chủ tính theo Asia/Ho_Chi_Minh (F006 dùng cờ này cho huy hiệu "x2").
**Rule**
- **BR-006 — Chỉ số cá nhân tính cho Sunner khớp email của tài khoản; không khớp thì mọi số bằng 0 và không phải lỗi.** Khung nhìn luôn trả một dòng nên client không phân biệt "không khớp" với "khớp nhưng 0".
- **BR-007 — "Số tim bạn nhận được" là tổng trọng số trên các Kudos mình gửi, khác số người tim hiện trên thẻ.** Tính trong khung nhìn `kudos_my_stats` từ bảng tim của F006.
- **BR-008 — Số hộp đã mở là số hộp có `opened_at`, chưa mở là số chưa có; danh sách quà là 10 hộp mở gần nhất của mọi Sunner.**
**Result** · read-only — **không ghi dữ liệu**. Người dùng thấy chỉ số và danh sách quà theo `US004`. Một khung nhìn riêng cho từng người (`FR-603`) chỉ trả dòng của chính người gọi.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/SupabaseKudosRepository.kt:60-69`

<!-- No diagram: below threshold — hai lần đọc, không ghi. -->

---

#### A12 · Dựng khu thống kê và danh sách quà
`—` → `KudosUiMapper#toUi` (nhánh chỉ số)
`FR-233` `DEC-003` `US004` · `SCR005_Kudos`

**Who** · Sunner đã đăng nhập; chạy khi có dữ liệu mới hoặc khi ngôn ngữ đổi *(gate A0 — § 4.4)*
**FE** · Các số theo định dạng số của ngôn ngữ (VN dấu chấm, EN và JA dấu phẩy ngăn hàng nghìn, cùng quy tắc Awards); huy hiệu "x2" cạnh "Số tim bạn nhận được"; mỗi hàng quà gồm chữ cái đầu, tên Sunner, tên quà (`LocalizedText#pick`, lùi về VN) (`FR-233`).
**BE** · `KudosUiMapper#toUi` (nhánh chỉ số) là hàm thuần: định dạng số, chọn tên quà theo ngôn ngữ, đọc cờ `is_special_day` của dòng chỉ số (cờ do khung nhìn tính từ bảng `special_days` của F006, ngày theo Asia/Ho_Chi_Minh).
**Rule** · `DEC-003` quyết định khu thống kê hiện gì:

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-003** | render | dòng chỉ số có mọi số bằng 0 (kể cả không khớp hồ sơ) | Các số hiện 0, không lỗi | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosUiMapper.kt:69-82` |
| **DEC-003** | render | `is_special_day` bằng đúng | Huy hiệu "x2" hiện trong khu thống kê | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosUiMapper.kt:69-82` |
| **DEC-003** | render | không có hộp quà nào đã mở | Giữ tiêu đề "10 SUNNER NHẬN QUÀ MỚI NHẤT", hiện dòng "Chưa có dữ liệu" thay cho danh sách (D011) | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosUiMapper.kt:69-82` |

**Result** · read-only — **không ghi dữ liệu**; người dùng thấy khu thống kê đúng `US004`.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosUiMapper.kt:69-82` → `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/components/KudosStatsCard.kt:44-68` → `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/components/KudosGiftList.kt:32-60`

<!-- No diagram: below threshold — hàm thuần. -->

### 3.5 CAP-05 — 3 Kudos mới nhất

#### A13 · Đọc 3 Kudos mới nhất
`GET .../rest/v1/kudos_feed` → `SupabaseKudosRepository#loadAllKudos`
`FR-240` `BR-002` `BR-003` `SM-001` `INT-001` `US005` · `SCR005_Kudos`

**Who** · Sunner đã đăng nhập; chạy trong `BlockLoader` 3 Kudos mới nhất của A1 và khi A14 đổi bộ lọc *(gate A0 — § 4.4)*
**FE** · Danh sách tối đa 3 thẻ dựng bởi A7, dưới tiêu đề "ALL KUDOS", kèm "View all Kudos" mở màn All Kudos (A22) (`FR-240`).
**Request** · `select` = danh sách cột tường minh của `kudos_feed` · `order` = `created_at` giảm dần, `id` · `limit` = 3 · cùng bộ lọc như A5
**BE** · `loadAllKudos` dựng truy vấn như A5 chỉ khác sắp xếp và `limit`; khi lọc đổi thì huỷ và tải lại như A5 (`INT-001`, § 4.5). Cùng một Kudos ở Highlight và ở đây dùng chung một dòng trạng thái theo `kudosId` (F006).
**Rule**
- **BR-002 — Ba Kudos mới nhất xếp theo thời điểm tạo giảm dần, hoà thì theo id, và LIMIT 3 nằm ngay trong truy vấn, không kéo hết rồi cắt ở app.**
- `BR-003` bộ lọc kết hợp bằng AND, phòng ban là của người nhận, chỉ áp Highlight và khối này *(§ 4.4)*.
**Result** · read-only — **không ghi dữ liệu**; người dùng thấy đúng 3 Kudos theo `US005`.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/SupabaseKudosRepository.kt:29-35`

<!-- No diagram: below threshold — một lần đọc, một khung nhìn, không ghi. -->

### 3.6 CAP-06 — Bộ lọc Hashtag và Phòng ban

#### A14 · Chọn, bỏ chọn bộ lọc
`—` → `KudosViewModel#onHashtagSelected` / `onDepartmentSelected` / `onCardHashtagTap`
`FR-251` `FR-252` `FR-253` `BR-003` `US006` · `SCR005_Kudos`

**Who** · Sunner đang xem màn Kudos; từ dropdown (A15) hoặc từ hashtag trên thẻ *(gate A0 — § 4.4)*
**FE** · Hai nút "Hashtag" và "Phòng ban" hiện giá trị đang chọn (placeholder khi chưa chọn); chọn một mục thì dropdown đóng. Bấm hashtag trên thẻ cũng gọi hàm này với hashtag đó (`FR-253`).
**BE** · `KudosViewModel#changeFilter` đổi `KudosFilter` (`selectHashtag`, `selectDepartment` hoặc `tapCardHashtag`), đặt `highlightPage` về 0, rồi `KudosLoaders#reloadLists` huỷ và tải lại hai `BlockLoader` Highlight (A5) và 3 Kudos mới nhất (A13); Spotlight, chỉ số, danh sách lọc không bị tải lại (`FR-252`). Đồng thời đặt trang carousel về 1 (A6).
**Rule** · `BR-003` kết hợp bằng AND, phòng ban là của người nhận, bấm lại mục đang chọn trong dropdown thì bỏ chọn (giá trị về rỗng), bấm hashtag trên thẻ chỉ đặt hashtag (D010) *(§ 4.4)*.
**Result** · read-only — **không ghi dữ liệu**; người dùng thấy Highlight và 3 Kudos thu hẹp theo `US006`.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosFilter.kt:7-16` → `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosViewModel.kt:70-95` → `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosLoaders.kt:62-69`

<!-- No diagram: below threshold — một sự kiện cập nhật trạng thái rồi hai lần đọc đã có ở A5, A13. -->

---

#### A15 · Mở, đóng dropdown lọc
`—` → `KudosFilterDropdown`
`FR-250` `FR-254` `US006` · `SCR005_Kudos`

**Who** · Sunner đang xem màn Kudos *(gate A0 — § 4.4)*
**FE** · Dropdown neo ngay dưới nút lọc theo thiết kế iOS V5GRjAdJyb (không phải bottom sheet): `Popup` (không dùng `DropdownMenu` của Material vì nó lật lên trên nút khi dưới không đủ chỗ) đặt bởi `BelowFieldPositionProvider`: luôn mở dưới nút 4dp, mép trái thẳng với nút, rộng 129 như nút, cao tối đa 252dp, quá thì cuộn dọc trong menu; nền `surfaceContainerLowest`, viền `outline`, hàng cao tối thiểu 40dp theo thiết kế (người dùng chấp nhận thấp hơn khuyến nghị vùng chạm 48dp của Android, clarifications.md, RP6 2026-12-10), mục đang chọn nền vàng, chữ Bold có quầng sáng và `semantics { selected }`; tên hashtag dài xuống dòng đủ, không cắt, hàng cao thêm (đã chấp nhận ở clarifications.md, RP3 2026-12-09); danh sách từ A16. Chạm ra ngoài hoặc Back hệ thống khi đang mở thì chỉ đóng dropdown (`FR-254`).
**BE** · Trạng thái mở nằm cục bộ trong composable; Back do `Popup` (`PopupProperties(focusable = true)`, `onDismissRequest`) nhận nên không đẩy lên `onBack` của vỏ; tab Kudos vẫn ở lại.
**Rule** · Danh sách rỗng khi A16 chưa thành công (D012); mục đang chọn hiện đúng khi mở lại: khi mở, menu cuộn để dòng đang chọn nằm trong khung (`BringIntoViewRequester` trên dòng đó, chạy sau một khung hình trong nội dung `Popup`); chưa chọn gì thì menu mở ở đầu danh sách (clarifications.md RP6).
**Result** · read-only — **không ghi dữ liệu**; người dùng thấy dropdown theo `US006`.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/components/KudosFilterDropdown.kt:40-112` → `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/components/KudosFilterMenu.kt:52-134` → `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/components/KudosFilterMenuPositioning.kt:16-34`

<!-- No diagram: below threshold — trạng thái UI cục bộ. -->

---

#### A16 · Đọc danh sách hashtag và phòng ban
`GET .../rest/v1/hashtags`, `GET .../rest/v1/kudos_filter_departments` → `SupabaseKudosRepository#loadFilterOptions`
`FR-251` `SM-001` `INT-001` `US006` · `SCR005_Kudos`

**Who** · Sunner đã đăng nhập; chạy trong `BlockLoader` danh sách lọc của A1 *(gate A0 — § 4.4)*
**FE** · Kết quả đổ vào hai dropdown của A15.
**Request** · (1) `hashtags` chọn `id`, `name`, sắp `name` · (2) `kudos_filter_departments` (khung nhìn một cột `department_code`, giá trị khác nhau lấy từ `sunners`, không lộ cột nào khác của bảng đó; D013)
**BE** · `loadFilterOptions` trả `LoadResult<FilterOptions>`; lỗi thì khối `Failed` góp vào popup chung (D012), không chặn các khối khác (`INT-001`, § 4.5).
**Rule** · Danh sách lọc không bị tải lại khi đổi bộ lọc.
**Result** · read-only — **không ghi dữ liệu**; người dùng thấy danh sách khi mở dropdown, đúng `US006`.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/SupabaseKudosRepository.kt:71-79`

<!-- No diagram: below threshold — hai lần đọc, không ghi. -->

### 3.7 CAP-07 — Copy Link

#### A17 · Chép link Kudos vào clipboard
`—` → `KudosRoute#copyShareLink`
`FR-260` `FR-261` `BR-010` `INT-002` `US007` · `SCR005_Kudos`

**Who** · Sunner đã đăng nhập *(gate A0 — § 4.4)*
**FE** · Nút Copy Link trên mỗi thẻ (Highlight và 3 Kudos mới nhất). Luôn hiện toast "Link copied — ready to share!" qua chỗ hiện toast chung của vỏ, kể cả khi Android 13+ đã hiện khung xác nhận (`FR-261`).
**BE** · `copyShareLink(kudosId, ...)` ghép bằng `KudosShareLink.of(BuildConfig.KUDOS_SHARE_URL_PREFIX, kudosId)` (`<tiền tố>/kudos/<id>`, đúng một dấu `/` ở chỗ nối), chép bằng `LocalClipboard.current.setClipEntry(ClipEntry(ClipData.newPlainText(...)))` từ coroutine giao diện (`INT-002`: ghi chuỗi vào clipboard hệ thống, § 4.5) và gọi toast của vỏ ngay, không chờ clipboard. Tiền tố hoặc id trống thì `KudosShareLink.of` ném lỗi: không chép, không toast, chỉ ghi log cảnh báo (bản build thật không gặp vì debug có tiền tố mặc định `http://localhost` và release bắt buộc `https://`, xem § 4.6).
**Rule** · **BR-010 — Đường dẫn chia sẻ là tiền tố cấu hình, "/kudos/", id Kudos; chép xong luôn hiện toast xác nhận.** Toast Copy Link không bị bỏ qua khi một toast khác đang hiện (đã chốt ở F001: toast mới khác chữ thay toast đang hiện, cùng chữ bỏ qua).
**Result** · không ghi DB; ghi một chuỗi vào clipboard của máy và hiện toast, đúng `US007`. Mở đường dẫn ngoài phạm vi.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosRoute.kt:123-147` → `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosShareLink.kt:4-12`

<!-- No diagram: below threshold — một thao tác cục bộ. -->

### 3.8 CAP-08 — Màn All Kudos

#### A18 · Đọc một trang Kudos cho màn All Kudos
`GET .../rest/v1/kudos_feed` → `SupabaseKudosRepository#loadAllKudosPage`
`FR-271` `FR-272` `BR-012` `INT-001` `US009` · `SCR006_AllKudos`

**Who** · Sunner đã đăng nhập; chạy trong A19 (trang đầu) và A20 (các trang sau) *(gate A0 — § 4.4)*
**FE** · Các dòng đi vào danh sách thẻ của A21, thẻ dựng bởi A7. Màn không đọc bộ lọc của tab (`FR-271`).
**Request** · `select` = danh sách cột tường minh của `kudos_feed` (cùng `FEED_COLUMNS` với A5, A13) · `order` = `created_at` giảm dần, `id` tăng dần · `limit` = 10 · không lọc theo hashtag hay phòng ban · từ trang thứ hai thêm điều kiện con trỏ `or(created_at.lt.<mốc>, and(created_at.eq.<mốc>, id.gt.<id>))` với `<mốc>` và `<id>` của thẻ cuối đang hiện
**BE** · `loadAllKudosPage(after)` với `after` là con trỏ `(created_at, id)` của thẻ cuối, hoặc rỗng cho trang đầu. Điều kiện dựng bằng DSL của supabase-kt: `filter { lte("created_at", mốc); or { lt("created_at", mốc); and { eq("created_at", mốc); gt("id", id) } } }`; `lte` là cận thừa so với nhánh `or` nhưng cần: Postgres không dùng được `or` làm cận bắt đầu của chỉ mục, còn `created_at <= mốc` thì thành Index Cond của `kudos_created_at_id_idx` nên trang sâu nhảy thẳng tới mốc thay vì quét lọc từ đầu chỉ mục (`SupabaseKudosRepository.kt`, pgTAP `kudos_feed_keyset_index.test.sql` kiểm Index Cond trên truy vấn của bảng `kudos`, chưa trên khung nhìn `kudos_feed`) (3.9.0 có `or`, `and`, `lt`, `eq`, `gt` trên `PostgrestFilterBuilder`; trong biểu thức logic thư viện tự bọc nháy kép giá trị có `:` hay `.`, đọc từ nguồn ở tag 3.9.0). Mốc là `createdAt` của thẻ cuối đổi sang UTC và in dạng ISO có `Z`, đủ tới micro giây như Postgres và tránh dấu `+` trong URL; SC-009 kiểm việc này. Trả `LoadResult<List<KudosRecord>>` qua `loadCatching` (`INT-001`: đọc khung nhìn qua supabase-kt, § 4.5; 401 thành `Unauthorized`). Đọc theo con trỏ chứ không theo vị trí: lý do và đánh đổi ở § 5.2; chỉ mục `kudos(created_at giảm dần, id)` (FR-008, migration `20261211091500_add_kudos_created_at_id_index.sql`) phục vụ chính truy vấn này. Đây là lần đọc GET nên chịu retry dựng sẵn của postgrest-kt 3.9.0 (§ 4.5): lỗi mạng hoặc 503/520 thì cùng một con trỏ được gửi lại tối đa 3 lần, kèm header `x-retry-count`; đó là hành vi dự kiến, không phải lần tải đôi của app.
**Rule** · **BR-012 — All Kudos luôn không lọc, xếp `created_at` giảm dần rồi `id`; mỗi trang 10 dòng, trang kế là các dòng đứng ngay sau thẻ cuối đang hiện theo đúng thứ tự đó; trang trả về ít hơn 10 dòng là hết.** Cặp `(created_at, id)` là thứ tự toàn phần (hai cột đều không rỗng, `id` phá hoà) nên con trỏ không lặp và không sót khi có Kudos thêm vào lúc đang cuộn; việc nhận biết hết và nối trang do A20 làm (`ALG-004`, § 4.5).
**Result** · read-only — **không ghi dữ liệu**. Người dùng thấy các trang Kudos theo `US009` (xem toàn bộ Kudos).
**Source:** TBD (draft)

<!-- No diagram: below threshold — một lần đọc, một khung nhìn, không ghi. -->

---

#### A19 · Mở, làm mới, thử lại, đóng popup của danh sách All Kudos
`—` → `KudosViewModel#onAllKudosOpened` / `onAllKudosPullToRefresh` / `onAllKudosErrorRetry` / `onAllKudosErrorClose`
`FR-271` `FR-273` `FR-275` `FR-276` `FR-602` `BR-013` `SM-001` `US009` `US011` · `SCR006_AllKudos`

**Who** · Sunner ở màn All Kudos; lệnh mở do `SignedInShellRoute` phát khi Sunner bấm "View all Kudos" (A22), không do composable vào khung hình, để xoay máy hay dựng lại giao diện không tải lại *(gate A0 — § 4.4)*
**FE** · Spinner ở vùng danh sách khi trang đầu đang tải, trong khi thanh trên, khối tiêu đề và thanh tab dưới vẫn hiện (`FR-271`). Kéo xuống ở đầu danh sách là kéo để làm mới (`FR-275`). Trang đầu lỗi thì popup chung "Đóng"/"Thử lại" của tab (`LoadErrorDialog`); sau "Đóng" vùng danh sách trống kèm "Kéo xuống để tải lại" (`FR-273`). Không có Kudos nào thì hiện "Hiện tại chưa có Kudos nào." (`FR-276`, dựng ở A21).
**Request** · phiên đăng nhập đi kèm; mỗi lần tải chờ `sessionReady` như A1, không gửi yêu cầu ẩn danh
**BE** · `onAllKudosOpened` huỷ mọi lần tải đang bay của danh sách, đặt danh sách về `Loading` (bỏ thẻ cũ, dù trạng thái trước là gì) rồi chạy `BlockLoader` của trang đầu với A18 (không con trỏ). `onAllKudosPullToRefresh` huỷ cả lần tải trang kế rồi tải lại trang đầu phía sau thẻ cũ; `onAllKudosErrorRetry` tải lại trang đầu khi `Failed`; `onAllKudosErrorClose` đưa `Failed` sang `Dismissed` (chưa có thẻ) hoặc về `Loaded` (đã có thẻ). Trang đầu đi đúng `SM-001` (máy trạng thái tải một khối, § 4.3). Các dòng trả về đi vào kho tim dùng chung theo cách của A5, A13: lấy tem `listRequestStamp` trước khi gửi, rồi `onServerRecords` khi có kết quả. Popup lỗi của All Kudos tách khỏi popup của tab (`showErrorPopup` của tab chỉ tính năm khối của tab). Đăng xuất, bấm OK ở hộp thoại phiên hết hạn và khởi động lại app đều đặt `KudosState` về rỗng, kể cả danh sách.
**Rule**
- **BR-013 — Mỗi lần mở màn All Kudos tải lại từ trang đầu và bỏ thẻ cũ; danh sách không giữ lại khi rời màn; tab Kudos không tải lại.** Danh sách chỉ sống trong `KudosState` tới lần mở kế tiếp hoặc tới khi phiên kết thúc; vì lần mở kế tiếp luôn đặt lại nên không cần lệnh đóng màn.
- `FR-602` khi Supabase trả 401 và phiên được xác nhận hết hạn thì danh sách thành `SessionRejected`: không popup, thẻ đã có giữ nguyên, F001 hiện hộp thoại phiên hết hạn.
- `SM-001` là máy trạng thái tải của một khối (§ 4.3): với danh sách, "mở" từ mọi trạng thái đưa về `Loading`, còn kéo để làm mới, Thử lại và Đóng chạy như ở A2, A3.
**Result** · read-only — **không ghi dữ liệu**. Người dùng thấy spinner, thẻ, trạng thái rỗng hoặc lỗi theo `US009` và `US011`.
**Source:** TBD (draft)

<!-- No diagram: below threshold — chỉ đọc, trạng thái nằm ở SM-001 (§ 4.3). -->

---

#### A20 · Tải trang kế khi cuộn gần cuối
`—` → `KudosViewModel#onAllKudosLoadMore`
`FR-272` `FR-274` `SM-003` `ALG-004` `US009` `US011` · `SCR006_AllKudos`

**Who** · Sunner đang cuộn danh sách; `AllKudosRoute` (A21) phát `onAllKudosLoadMore` khi điều kiện "thẻ cuối đang hiện cách cuối danh sách tối đa `ALL_KUDOS_LOAD_AHEAD` thẻ" chuyển từ sai sang đúng (không phát lặp khi đứng yên ở cuối, nên lỗi không gây vòng lặp tải) *(gate A0 — § 4.4)*
**FE** · Đang tải trang kế thì spinner nhỏ ở cuối danh sách; lỗi thì một toast lỗi tải (dựng ở A21), các thẻ đã có giữ nguyên, không popup, không hàng thử lại (`FR-274`); đã hết thì không thêm gì (`FR-272`). Muốn tải lại trang lỗi, Sunner cuộn rời rồi tới cuối lần nữa.
**Request** · A18 với con trỏ là `(created_at, id)` của thẻ cuối đang hiện (`ALG-004`), 10 dòng mỗi lần
**BE** · `onAllKudosLoadMore` chỉ chạy khi danh sách là `Loaded` không đang làm mới và đuôi (`SM-003`) đang chờ; đặt đuôi sang đang tải, chờ phiên sẵn sàng, gọi A18; thành công thì nối trang vào cuối bằng `ALG-004` (bỏ dòng có id đã hiện, vì danh sách khoá theo id) và đuôi về chờ hoặc đã hết; lỗi thì đuôi về chờ, thẻ cũ giữ, các khối của tab không bị chạm, và phát một sự kiện một lần `KudosEvent.AllKudosPageFailed` (cùng kiểu `KudosEvent.HeartFailed`) để `AllKudosRoute` hiện toast lỗi tải qua toast chung của vỏ; toast cùng chữ đang hiện thì vỏ bỏ qua. Khi 401, hỏi kiểm tra phiên: bị từ chối thì danh sách thành `SessionRejected` (thẻ giữ, không popup, không toast), không thì coi như lỗi trang kế. Dòng mới đi vào kho tim như A19. Mở lại hoặc làm mới (A19) huỷ lần tải trang kế đang bay. Khi phiên chuyển sang `Rejected`, `KudosViewModel` cũng bỏ trang đang bay (`AllKudosLoaders#leave`, đuôi về chờ) để toast lỗi không xếp hàng dưới hộp thoại của F001. Khi trang kế chậm hay lỗi, đuôi ở trạng thái đang tải suốt chuỗi retry của postgrest-kt (10 s mỗi lần kèm lùi 1/2/4 s theo báo cáo debugger 2026-12-11, khoảng 47 s trước khi có toast), vẫn một yêu cầu logic do SM-003 giữ.
**Rule**
- `SM-003` là máy trạng thái đuôi của danh sách (§ 4.3): chờ (còn trang để tải), đang tải trang kế, đã hết; chỉ trạng thái chờ nhận lệnh tải, lỗi đưa về chờ, đã hết là điểm cuối cho tới khi làm mới hoặc mở lại.
- `ALG-004` lấy con trỏ từ thẻ cuối, nối trang vào danh sách và nhận biết hết (§ 4.5).
**Result** · read-only — **không ghi dữ liệu**; người dùng thấy thêm 10 thẻ mỗi lần hoặc một toast lỗi, đúng `US009` và `US011`.
**Source:** TBD (draft)

<!-- No diagram: below threshold — trạng thái đuôi nằm ở SM-003 (§ 4.3). -->

---

#### A21 · Dựng màn All Kudos và thao tác trên thẻ
`—` → `AllKudosRoute`
`FR-270` `FR-276` `FR-277` `FR-278` `FR-401` `DEC-004` `US009` `US011` · `SCR006_AllKudos`

**Who** · Sunner đang ở màn All Kudos (cờ màn con của vỏ bật, A22) *(gate A0 — § 4.4)*
**FE** · Theo thiết kế j_a2GQWKDJ, từ trên xuống: thanh trên (nút back bên trái, "All Kudos"), nền key-visual phía sau, khối tiêu đề "Sun* Annual Awards 2025" / "ALL KUDOS", danh sách thẻ, thanh tab dưới của vỏ (Kudos được chọn). Thanh trên và khối tiêu đề nằm ngoài danh sách nên đứng yên khi cuộn, chỉ danh sách thẻ cuộn (`FR-270`); danh sách là `LazyColumn` khoá theo id Kudos, bọc kéo để làm mới. Thẻ dùng lại nguyên `KudosCard` (cùng thẻ Highlight và 3 Kudos mới nhất): nút tim → `onHeartTap`, Copy Link → `copyShareLink` (A17), người gửi, người nhận, thẻ, "Xem chi tiết" và hashtag → `onComingSoon` (`FR-278`); hashtag không nối `onCardHashtagTap` nên không đổi bộ lọc. Tiêu đề "All Kudos" và "ALL KUDOS" tiếng Anh ở cả ba ngôn ngữ (`FR-401`); nhãn đọc của nút back dùng chuỗi back có sẵn của app.
**Request** · danh sách thẻ và `KudosState#hearts` từ `KudosViewModel` · ngôn ngữ đang dùng · múi giờ của máy
**BE** · Hàm thuần dựng thẻ từ danh sách và kho tim bằng `KudosCardUiMapper#card` (A7) nên thẻ và số tim giống tab; đổi ngôn ngữ chỉ dựng lại giao diện. Nút tim đi qua `KudosViewModel#onHeartTap` và `KudosHeartStore`: `KudosState#recordOrNull` hiện chỉ tìm trong Highlight và 3 Kudos mới nhất nên phải tìm thêm trong danh sách All Kudos; `KudosState#hearts` là một mục theo id Kudos nên tim đổi ở đâu thì đổi ngay ở cả tab và All Kudos (`FR-277`). Gần cuối danh sách phát A20. Copy Link dùng chung toast của vỏ như A17. Toast lỗi tải của trang kế: `AllKudosRoute` thu sự kiện `KudosEvent.AllKudosPageFailed` theo vòng đời như `KudosRoute` thu `KudosEvent.HeartFailed`, rồi gọi `showToast` của vỏ với chuỗi lỗi tải có sẵn (`home_load_error_message`, chuỗi của `LoadErrorDialog`).
**Rule** · `DEC-004` quyết định vùng danh sách hiện gì theo trạng thái trang đầu (`SM-001`) và đuôi (`SM-003`):

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-004** | render | trang đầu `Loading`, chưa có thẻ | Spinner ở vùng danh sách; thanh trên, khối tiêu đề, thanh tab dưới vẫn hiện | TBD |
| **DEC-004** | render | `Loaded` có thẻ | Các thẻ theo thứ tự mới nhất trước | TBD |
| **DEC-004** | render | `Loaded` rỗng | "Hiện tại chưa có Kudos nào.", không popup | TBD |
| **DEC-004** | render | đuôi đang tải trang kế | Các thẻ vẫn hiện, spinner nhỏ ở cuối | TBD |
| **DEC-004** | render | trang kế vừa lỗi | Các thẻ vẫn hiện; một toast lỗi tải; không hàng thử lại, không popup | TBD |
| **DEC-004** | render | đuôi đã hết | Thẻ cuối là cuối danh sách, không spinner hay hàng nào thêm | TBD |
| **DEC-004** | render | trang đầu `Failed`, chưa có thẻ | Vùng danh sách trống; popup "Đóng", "Thử lại" | TBD |
| **DEC-004** | render | trang đầu `Dismissed` | Vùng danh sách trống kèm "Kéo xuống để tải lại" | TBD |
| **DEC-004** | render | `Refreshing` hoặc `RefreshFailed` (đã có thẻ) | Thẻ cũ giữ nguyên; làm mới lỗi thì popup, sau "Đóng" vẫn thẻ cũ | TBD |
| **DEC-004** | render | `SessionRejected` | Không hiện gì thêm; hộp thoại của F001 hiện lên | TBD |

**Result** · read-only — **không ghi dữ liệu**; người dùng thấy màn đúng `US009` và `US011`.
**Source:** TBD (draft)

<!-- No diagram: below threshold — dựng giao diện từ trạng thái, không ghi. -->

---

#### A22 · Mở và rời màn All Kudos trong vỏ (F001 sở hữu)
`—` → `SignedInShellViewModel#onOpenAllKudos` / `onTabSelected` / `onBack` *(F001 sở hữu)*
`FR-103` `FR-104` `FR-241` `DEC-005` `US010` · `SCR006_AllKudos`

**Who** · Sunner ở tab Kudos hoặc ở màn All Kudos *(gate A0 — § 4.4)*
**FE** · "View all Kudos" ở cuối tab Kudos (nay nối `onViewAllKudos`, không còn `onComingSoon`) mở màn All Kudos (`FR-241`, `FR-103`). Khi All Kudos mở: thanh tab dưới vẫn chọn Kudos, header của vỏ không dựng, nút back trên thanh trên, Back hệ thống và bấm lại tab Kudos đều đóng màn (`FR-104`).
**BE** · `SignedInShellUiState` thêm cờ màn con `allKudosOpen` (`selectedTab` vẫn là `Kudos`). `SignedInShellRoute` có lambda `openAllKudos` chạy `KudosViewModel#onAllKudosOpened` (A19) rồi `onOpenAllKudos` (bật cờ), cùng kiểu `openAwards`. Mọi lần chọn tab và Back đều gọi `KudosViewModel#onAllKudosClosed` (`AllKudosLoaders#leave`) trước `onTabSelected` / `onBack`, để trang kế đang bay bị bỏ và không có toast lỗi theo người dùng ra khỏi màn. `onTabSelected`: tab Kudos khi cờ bật thì tắt cờ; tab khác thì đổi tab và tắt cờ. `onBack`: cờ bật thì tắt cờ, không thì về Home như hiện nay; `BackHandler` vẫn bật vì tab Kudos không phải Home. Đăng nhập và đăng xuất đặt lại cờ cùng `selectedTab`. `SignedInShellTabBody` nhận cụm điều hướng Kudos qua một đối tượng `ShellKudosNav` (`allKudosOpen`, `onOpenKudos`, `onOpenAllKudos`, `onCloseAllKudos`) và nhánh Kudos dựng `AllKudosRoute` khi cờ bật, `KudosRoute` khi tắt. Vị trí cuộn của tab nằm trong `ShellScrollStates.kudos` do vỏ giữ, bộ lọc và trang carousel nằm trong `KudosState`, và `KudosViewModel#onOpened` chỉ tải khi mọi khối còn `Idle`, nên về tab Kudos là đúng chỗ cũ và không tải lại.
**Rule** · `DEC-005` quyết định điều gì xảy ra với màn All Kudos theo thao tác:

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-005** | flow | bấm "View all Kudos" ở tab Kudos | Mở All Kudos, tải lại từ trang đầu; thanh tab dưới giữ Kudos | TBD |
| **DEC-005** | flow | bấm nút back trên thanh trên | Về tab Kudos đúng vị trí cuộn, bộ lọc, trang carousel; tab không tải lại | TBD |
| **DEC-005** | flow | Back hệ thống khi All Kudos mở | Như nút back; không về Home | TBD |
| **DEC-005** | flow | bấm lại tab Kudos khi All Kudos mở | Như nút back | TBD |
| **DEC-005** | flow | bấm tab khác | Sang tab đó, All Kudos đóng; bấm tab Kudos sau đó vào tab Kudos | TBD |
| **DEC-005** | flow | nút nổi "S", ABOUT KUDOS, "Chi tiết" (Home, Awards) | Mở tab Kudos ở đầu trang, không mở All Kudos | TBD |
| **DEC-005** | flow | đăng xuất hoặc OK ở hộp thoại phiên hết hạn | Vỏ đặt lại, All Kudos đóng, danh sách xoá | TBD |

**Result** · read-only — **không ghi dữ liệu**; người dùng vào và ra màn All Kudos đúng `US010`.
**Source:** TBD (draft)

<!-- No diagram: below threshold — chuyển trạng thái UI của vỏ, nằm trong bảng DEC-005. -->

### 3.9 Edge cases

| Action | Scenario | Behavior |
|---|---|---|
| A1 | Một khối lỗi, các khối khác thành công | Chỉ khối đó `Failed`; popup chung; Thử lại (A2) chỉ chạy lại khối đó |
| A1 · A2 | Kéo để làm mới trong lúc khối đang `Loading` hoặc `Refreshing` | Bỏ qua, không sinh thêm lần tải |
| A5 · A13 · A14 | Đổi bộ lọc khi Highlight đang tải | `cancel()` rồi `load()`; kết quả của bộ lọc cũ bị bỏ |
| A5 · A13 | Bộ lọc không khớp Kudos nào | Cả hai khối `Loaded` rỗng, hiện "Hiện tại chưa có Kudos nào." |
| A6 | Chỉ có 3 Kudos trong Highlight | Chỉ báo "1/3", nút sau vô hiệu ở thẻ 3 |
| A7 | Người nhận có đúng 9 hoặc 10 Kudos | 9 không sao, 10 một sao (`ALG-001`) |
| A8 | Chưa có Kudos nào | Tổng 0, không tên, ẩn dòng Kudos mới nhất |
| A10 | Chụm phóng vượt 4x hoặc kéo ra ngoài khung | Kẹp về 4x và biên khung |
| A11 | Tài khoản không khớp Sunner nào | Dòng chỉ số có mọi số 0; danh sách quà vẫn đọc được |
| A11 | Email Google viết hoa khác email seed | Vẫn khớp (so khớp không phân biệt hoa thường) |
| A15 | Back khi dropdown đang mở | Chỉ đóng dropdown, bộ lọc và tab không đổi |
| A17 | Bấm Copy Link khi toast "Sắp ra mắt" đang hiện | Link vẫn được chép, toast Copy Link vẫn hiện |
| A11 | Chưa có hộp quà nào đã mở | Giữ tiêu đề, hiện "Chưa có dữ liệu" (DEC-003) |
| A7 | Sunner không có danh hiệu | Ẩn chip, vẫn hiện mã phòng ban và sao (DEC-002) |
| A1-A21 | Gọi khi chưa đăng nhập | DB từ chối `anon` vì không được cấp quyền (cross-cutting, xem A0 § 4.4) |
| A1-A21 | Gọi thẳng PostgREST vào `sunners`, `kudos`, `secret_boxes` hoặc `kudos_hearts` của người khác | `sunners`, `kudos`, `secret_boxes` bị từ chối; `kudos_hearts` chỉ trả dòng của chính mình; không khung nhìn nào có cột `email` hay `user_id` |
| A1-A21 | Máy chủ trả 401 | `SessionRejected` nếu phiên xác nhận hết hạn, không popup (`FR-602`) |
| A18 · A20 | Kudos thêm vào trong lúc đang cuộn | Trang kế vẫn nối đúng sau thẻ cuối nhờ con trỏ (không lặp, không sót); Kudos mới hơn chỉ hiện khi mở lại hoặc kéo để làm mới |
| A18 | Nhiều Kudos cùng `created_at` | `id` phá hoà nên con trỏ đúng; `created_at = mốc` và `id > id cuối` lấy phần còn lại của nhóm cùng thời điểm |
| A18 · A20 | Tổng số Kudos là bội của 10 | Trang cuối đủ 10 dòng; lần đọc kế trả 0 dòng thì đuôi sang đã hết |
| A19 | Mở lại màn All Kudos | Huỷ lần tải cũ, danh sách về `Loading`, thẻ cũ bỏ, ở đầu danh sách |
| A19 · A20 | Kéo để làm mới khi đang tải trang kế | Huỷ lần tải trang kế; tải lại trang đầu phía sau thẻ cũ; đuôi tính lại theo trang đầu mới |
| A19 | Trang đầu lỗi | Popup riêng của All Kudos (không chung trạng thái với tab); Thử lại tải lại trang đầu; Đóng thì vùng trống kèm gợi ý |
| A20 | Một trang sau lỗi | Đuôi về chờ; thẻ cũ giữ; một toast lỗi tải qua toast chung (cùng chữ đang hiện thì bỏ qua); không popup, không hàng thử lại; không tự tải lại, chỉ tải lại khi điều kiện gần cuối chuyển từ sai sang đúng lần nữa |
| A19 · A20 | Máy chủ trả 401 khi tải một trang | Hỏi kiểm tra phiên; bị từ chối thì `SessionRejected`, giữ thẻ, không popup (`FR-602`) |
| A21 | Thả tim ở thẻ All Kudos | `onHeartTap` tìm Kudos trong danh sách All Kudos; mục tim dùng chung theo id nên tab đổi ngay |
| A21 | Bấm hashtag trên thẻ | `onComingSoon`; `KudosFilter` không đổi |
| A22 | Back hệ thống, nút back hoặc bấm lại tab Kudos | Tắt cờ màn con; về tab Kudos, không tải lại |
| A22 | Bấm tab khác khi All Kudos mở | Đổi tab và tắt cờ; bấm tab Kudos sau đó vào tab Kudos |
| A19 · A22 | Xoay máy khi All Kudos mở | Cờ nằm trong ViewModel của vỏ, danh sách trong `KudosViewModel`, `LazyListState` lưu được; lệnh mở là sự kiện bấm nên không tải lại |

## 4. Shared Foundation

### 4.1 Components

| Component | Responsibility | Used in | File |
|---|---|---|---|
| `KudosRoute` | Khung màn trong `PinnedHeaderScreen`, nhận lambda mở, toast, quay lại | A1-A4, A17 | TBD (draft) |
| `KudosViewModel`, `KudosLoaders`, `KudosState` | Năm `BlockLoader`, `KudosState`, bộ lọc, đặt lại khi đăng xuất | A1-A3, A5, A8, A11, A13, A14, A16, A19, A20 | TBD (draft) |
| `SupabaseKudosRepository` | Các lần đọc qua supabase-kt trả `LoadResult` | A5, A8, A11, A13, A16, A18 | TBD (draft) |
| `KudosCardUiMapper`, `KudosUiMapper` | Hàm thuần dựng dữ liệu giao diện | A7, A12, A21 | TBD (draft) |
| `HighlightCarousel` | Pager, chỉ báo "n/m", nút trước, sau | A6 | TBD (draft) |
| `SpotlightBoard`, `SpotlightLayout`, `SpotlightTransform` | Bảng phóng, dịch và bố cục tên | A9, A10 | TBD (draft) |
| `KudosFilter`, `KudosFilterDropdown` | Trạng thái bộ lọc và dropdown | A14, A15 | TBD (draft) |
| `KudosCardActions` (trong `KudosUiModels.kt`), `KudosShareLink` | Copy Link, bấm hashtag | A14, A17, A21 | TBD (draft) |
| `HomeSectionHeader`, `PinnedHeaderScreen`, `HomeLoadingIndicator`, `LoadErrorDialog`, `LanguageSelector` | Dùng lại nguyên của F003, F002 | A1-A3, A19 | TBD (draft) |
| `AllKudosRoute` | Màn con: thanh trên ghim, khối tiêu đề ghim, `LazyColumn` thẻ, spinner cuối, toast lỗi trang kế, popup lỗi trang đầu, kéo để làm mới | A21 | TBD (draft) |
| Bộ nạp danh sách All Kudos và trạng thái danh sách trong `KudosState` (`AllKudosLoaders`, `AllKudosPaging`) | Trang đầu qua `BlockLoader`, trang kế qua bộ nạp riêng với đuôi (SM-003) | A19, A20 | TBD (draft) |
| `SignedInShellViewModel`, `SignedInShellRoute`, `SignedInShellTabBody` (F001, sửa) | Cờ màn con All Kudos, nút back, bấm lại tab Kudos, ẩn header, chọn thân màn | A22 | TBD (draft) |

### 4.2 Data Model

```mermaid
erDiagram
    SUNNERS ||--o{ KUDOS : "gửi (sender_id)"
    SUNNERS ||--o{ KUDOS : "nhận (receiver_id)"
    KUDOS ||--o{ KUDOS_HASHTAGS : "có"
    HASHTAGS ||--o{ KUDOS_HASHTAGS : "gắn"
    SUNNERS ||--o{ SECRET_BOXES : "sở hữu"
    KUDOS ||--o{ KUDOS_HEARTS : "được tim (F006)"
    SUNNERS {
        uuid id
        text full_name
        text department_code
        text title_badge
        text email
        text avatar_url
    }
    KUDOS {
        uuid id
        uuid sender_id
        uuid receiver_id
        text title
        text content
        timestamptz created_at
    }
    HASHTAGS {
        uuid id
        text name
    }
    SECRET_BOXES {
        uuid id
        uuid sunner_id
        timestamptz opened_at
        text gift_name_vn
    }
```

#### Key Entities

| Entity | Table | Key Columns | Purpose |
|--------|-------|-------------|---------|
| TBD (draft) | `sunners` | `id`, `full_name`, `department_code`, `title_badge` (chữ danh hiệu seed như "Legend Hero", có thể rỗng, không dịch), `email` (duy nhất; chỉ dùng phía máy chủ, không khung nhìn nào trả ra), `avatar_url` (app chưa dùng) | Hồ sơ người gửi, người nhận; khớp tài khoản theo email; client không có quyền đọc trực tiếp |
| TBD (draft) | `kudos` | `id`, `sender_id`, `receiver_id`, `title`, `content`, `created_at` | Một lời ghi nhận; một người gửi, một người nhận; client không đọc trực tiếp, chỉ qua khung nhìn; chỉ mục `kudos_created_at_id_idx` theo `(created_at giảm dần, id)` (migration `backend/supabase/migrations/20261211091500_add_kudos_created_at_id_index.sql`) phục vụ các trang đọc của A18 |
| TBD (draft) | `hashtags` | `id`, `name` (duy nhất) | Danh sách hashtag cho bộ lọc và thẻ (client đọc trực tiếp được vì không phải dữ liệu cá nhân) |
| TBD (draft) | `kudos_hashtags` | `kudos_id`, `hashtag_id` (khoá chính kép) | Bảng nối nhiều-nhiều |
| TBD (draft) | `secret_boxes` | `id`, `sunner_id`, `opened_at` (rỗng nếu chưa mở), `gift_name_vn`, `gift_name_en`, `gift_name_ja` | Hộp quà seed chỉ đọc; client không đọc trực tiếp, chỉ qua `kudos_recent_gifts` |
| TBD (draft) | `kudos_feed` (khung nhìn quyền chủ sở hữu, không `security_invoker`) | các cột của `kudos`, `sender_name`, `receiver_name`, `sender_department`, `receiver_department`, `sender_title_badge`, `receiver_title_badge`, `sender_kudos_received`, `receiver_kudos_received`, `hashtag_ids uuid[]`, `hashtags jsonb`, `hearts_count` (chỉ số đếm), `hearted_by_me`, `sent_by_me`; không có `email`, không có `user_id` | Một nguồn cho thẻ Kudos (A5, A13, A18, A8 dòng mới nhất và tổng) |
| TBD (draft) | `kudos_spotlight_receivers` (khung nhìn quyền chủ sở hữu) | `receiver_id`, `receiver_name`, `kudos_count`, `last_kudos_at` | Danh sách tên cho Spotlight |
| TBD (draft) | `kudos_my_stats` (khung nhìn quyền chủ sở hữu, một dòng) | `kudos_received`, `kudos_sent`, `hearts_received`, `boxes_opened`, `boxes_unopened`, `is_special_day` | Chỉ số của người gọi, khớp theo email trong JWT |
| TBD (draft) | `kudos_recent_gifts` (khung nhìn quyền chủ sở hữu) | `opened_at`, `gift_name_vn`, `gift_name_en`, `gift_name_ja`, `sunner_name`; chỉ hộp đã mở | 10 hộp quà mở gần nhất (A11) |
| TBD (draft) | `kudos_filter_departments` (khung nhìn quyền chủ sở hữu) | `department_code` (khác nhau) | Danh sách phòng ban cho bộ lọc (A16) |
| TBD (draft) | `kudos_hearts`, `special_days` (F006; F005 chỉ dùng qua khung nhìn) | xem technical-spec của F006 | Đếm tim, "mình đã tim", trọng số, cờ ngày đặc biệt |

#### Polymorphic Behavior

N/A — no discriminator fields in Key Entities.

### 4.3 State Management

### Tải một khối của màn Kudos được diễn tả bằng một máy trạng thái (SM-001)
**kind:** ui
**Linked FR:** FR-202, FR-203, FR-271, FR-273
**Used in:** A1, A2, A3, A5, A8, A11, A13, A16, A19
**Source:** `android/app/src/main/java/com/thanhdnv/saa/home/BlockState.kt:4-22` → `android/app/src/main/java/com/thanhdnv/saa/home/BlockLoader.kt:17-59` (ErrorDismissed = `BlockState.Dismissed`; Refreshing = `Loaded(refreshing = true)`; RefreshFailed = `Failed` có `stale`)

```mermaid
stateDiagram-v2
    Idle --> Loading : A1 mở tab lần đầu, A19 mở All Kudos
    Loading --> Loaded : thành công, có dữ liệu hoặc rỗng
    Loading --> Failed : lỗi, chưa có dữ liệu
    Loading --> SessionRejected : 401 và phiên bị từ chối
    Failed --> ErrorDismissed : A3 Đóng
    Failed --> Loading : A2 Thử lại
    ErrorDismissed --> Loading : A2 kéo để làm mới
    Loaded --> Refreshing : A2 kéo để làm mới
    Refreshing --> Loaded : thành công
    Refreshing --> RefreshFailed : lỗi, đã có dữ liệu
    RefreshFailed --> Loaded : A3 Đóng
    Loaded --> Loading : A14 đổi bộ lọc (chỉ Highlight, 3 Kudos mới nhất), A19 mở lại All Kudos
```

**Action transitions:** guard và tác dụng của từng cạnh nằm ở rung **Rule** hoặc **BE** của action nêu trên cạnh (§ 3.1) — không lặp ở đây.

### Bảng Spotlight có hai trạng thái nhìn: 1x và đã phóng (SM-002)
**kind:** ui
**Linked FR:** FR-222
**Used in:** A10
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/SpotlightTransformState.kt:19-33` → `android/app/src/main/java/com/thanhdnv/saa/kudos/SpotlightTransform.kt:8-34`

```mermaid
stateDiagram-v2
    [*] --> Rest
    Rest --> Zoomed : A10 chụm phóng
    Zoomed --> Zoomed : A10 kéo hoặc chụm tiếp
    Zoomed --> Rest : A10 nhấn đúp hoặc thu về 1x
```

**Action transitions:** guard và kẹp biên nằm ở rung Rule của A10 (§ 3.3).

### Đuôi danh sách All Kudos có ba trạng thái: chờ, đang tải trang kế, đã hết (SM-003)
**kind:** ui
**Linked FR:** FR-272, FR-274
**Used in:** A19, A20
**Source:** TBD (draft)

```mermaid
stateDiagram-v2
    [*] --> Idle : A19 trang đầu đủ 10 thẻ
    [*] --> End : A19 trang đầu ít hơn 10 thẻ
    Idle --> LoadingMore : A20 cuộn gần cuối
    LoadingMore --> Idle : trang đủ 10 thẻ
    LoadingMore --> End : trang ít hơn 10 thẻ
    LoadingMore --> Idle : lỗi, toast lỗi tải, thẻ giữ
```

**Action transitions:** guard và tác dụng của từng cạnh nằm ở rung **BE** và **Rule** của A20 (§ 3.8); trang đầu (A19) đặt đuôi lúc khởi đầu; làm mới và mở lại đặt đuôi lại từ đầu.

### 4.4 Shared Rules

#### Bin 3 — cross-cutting, belongs to no single action

**A0 · FR-601 / FR-603 / BR-011 — mọi lần đọc của feature là chỉ đọc theo phiên đăng nhập.**
App chỉ đọc qua các khung nhìn và `hashtags`; không đọc trực tiếp `sunners`, `kudos`, `kudos_hashtags`, `secret_boxes` hay `kudos_hearts` của người khác (không lộ `sunners.email`, không lộ ai đã tim gì). Thiết kế: `sunners`, `kudos`, `kudos_hashtags`, `secret_boxes` bật RLS, không có chính sách và `revoke all` khỏi `anon, authenticated` (client không có quyền đọc, `special_days` của F006 cùng luật); `hashtags` có chính sách SELECT `using (true)` cho `authenticated`; `kudos_hearts` chỉ trả dòng của chính người gọi (F006). Các khung nhìn `kudos_feed`, `kudos_spotlight_receivers`, `kudos_my_stats`, `kudos_recent_gifts`, `kudos_filter_departments` do chủ sở hữu (postgres) tạo và chạy bằng quyền chủ sở hữu (không `security_invoker`, ghi tường minh `security_invoker = false`), tham chiếu bảng bằng tên đầy đủ `public.`; chỉ chứa cột an toàn (không `email`, không `user_id`; tim chỉ là `hearts_count`, `hearted_by_me`, `sent_by_me`); `revoke all ... from anon, authenticated` rồi chỉ `grant select ... to authenticated` (mặc định của Supabase cấp rộng trên bảng mới nên phải thu hồi tường minh). `anon` bị từ chối vì không được cấp quyền, không ai ghi được qua API. Các cờ riêng của người gọi so `lower(sunners.email)` với claim `email` cấp ngoài của JWT và `auth.uid()` với `kudos_hearts.user_id`; `kudos_my_stats` luôn một dòng (mọi số 0 nếu không khớp). *[INFERRED]* Vì sao quyền chủ sở hữu thay cho `security_invoker`: đếm tim của mọi người cần đọc mọi dòng `kudos_hearts`, mà `security_invoker` buộc phải mở SELECT toàn bảng (cùng bảng `sunners` có `email`) cho client; chính sách chỉ-dòng-của-mình thì đếm sai. Khung nhìn quyền chủ sở hữu giữ bảng gốc đóng và chỉ cho ra cột đã chọn. Đánh đổi: bộ lint của Supabase sẽ cảnh báo "security definer view" (chấp nhận, ghi rõ ở migration) và thêm cột vào khung nhìn là quyết định bảo mật, nên pgTAP kiểm danh sách cột (SC-006, SC-008). Cả A1-A21 đều dựa trên cổng này (các trang của A18 đọc đúng khung nhìn và cột an toàn có sẵn, không thêm cột); **không phải quy tắc riêng của một action**. Người chưa đăng nhập bị từ chối, khi máy chủ trả 401 thì xem `FR-602` ở A1.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/SupabaseKudosRepository.kt:19-102` → `backend/supabase/migrations/20261209201000_create_kudos_read_views.sql:1-122` → `backend/supabase/migrations/20261209093416_create_kudos_base_tables.sql:56-109`

**A0 · FR-001 / FR-002 / FR-003 / FR-004 / FR-005 / FR-006 / FR-007 / FR-008 — dữ liệu nền, ràng buộc và chỉ mục.** Các bảng và khung nhìn ở § 4.2, ràng buộc ở DB (`content`, `full_name`, `hashtags.name`, `gift_name_vn` không trống; `sunners.email` duy nhất; CHECK `sender_id <> receiver_id`) và seed theo tên Figma (đủ để thấy 5 trang Highlight, ≥3 hashtag, ≥3 phòng ban, ≥10 hộp quà mở, Sunner có mã phòng ban và danh hiệu, và một ngày đặc biệt mẫu của F006). Bảng tạo rỗng bằng migration và chỉ được nạp bởi seed, nên không có vấn đề đồng bộ migration và seed. Từ bản cập nhật All Kudos thêm chỉ mục `kudos_created_at_id_idx` trên `kudos(created_at giảm dần, id)` (FR-008) bằng migration `backend/supabase/migrations/20261211091500_add_kudos_created_at_id_index.sql` kèm kiểm thử pgTAP `backend/supabase/tests/database/kudos_feed_keyset_index.test.sql` (11 test); chỉ mục không đổi cột hay quyền nên SC-006 và SC-008 vẫn đúng.
**Source:** `backend/supabase/migrations/20261209093416_create_kudos_base_tables.sql:29-109` → `backend/supabase/seed_kudos.sql:1-146`

**A0 · FR-214 / FR-401 — hiển thị dùng chung.** Ảnh đại diện luôn là chữ cái đầu trên nền tròn (chưa thêm thư viện ảnh); đổi ngôn ngữ chỉ dựng lại giao diện từ dữ liệu đã tải, tên quà chọn bằng `LocalizedText#pick` lùi về VN.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosCardUiMapper.kt:24-63` → `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosUiMapper.kt:69-82` → `android/app/src/main/java/com/thanhdnv/saa/content/LocalizedText.kt:6-25`

#### Bin 2 — used by ≥2 named actions

**BR-003 — Bộ lọc kết hợp bằng AND, phòng ban là của người nhận, chỉ áp Highlight và 3 Kudos mới nhất.**
Used in: **A5** · **A13** · **A14**. Hashtag lọc bằng `cs("hashtag_ids", [id])` trên cột mảng của khung nhìn; phòng ban lọc bằng `eq("receiver_department", mã)`; hai điều kiện cùng có thì nối AND. Spotlight, chỉ số và danh sách lọc không đọc bộ lọc; màn All Kudos (A18) cũng luôn không lọc. Bấm lại mục đang chọn là bỏ lọc; đổi lọc thì carousel về trang 1.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/SupabaseKudosRepository.kt:82-89` → `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosFilter.kt:7-16`
```text
filters = { hashtagId?, department? }
query(kudos_feed):
  if filters.hashtagId  -> add cs(hashtag_ids, [hashtagId])
  if filters.department -> add eq(receiver_department, department)
  order / limit per action (A5: hearts desc, A13: created_at desc)
```

### 4.5 Algorithms & Integrations

### Số sao từ số Kudos đã nhận (ALG-001)
**Linked FR:** FR-213
**Used in:** A7
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosStars.kt:4-16`
**Input:** `kudosReceived: Int` · **Output:** `0..3` · **Complexity:** O(1)
**Description:** trả 3 nếu `kudosReceived >= 50`, 2 nếu `>= 20`, 1 nếu `>= 10`, còn lại 0; ngưỡng bao gồm chính nó; mỗi Kudos có một người nhận nên không có đếm nhiều người nhận.

**Pseudocode:**
```text
stars(n):
  if n >= 50: return 3
  if n >= 20: return 2
  if n >= 10: return 1
  return 0
```

### Rải tên lên lưới có nhiễu cố định theo id (ALG-002)
**Linked FR:** FR-221
**Used in:** A9
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/SpotlightLayout.kt:14-52`
**Input:** danh sách người nhận (hàm tự sắp theo id), `seed` · **Output:** danh sách `(id, xFraction, yFraction)`, mỗi tỉ lệ nằm trong 0..1 (UI nhân với bề rộng và chiều cao đã đo) · **Complexity:** O(n log n) vì sắp theo id
**Description:** chia khung thành lưới đủ ô cho n tên, gán tên thứ i vào ô thứ i, cộng nhiễu lấy từ băm số nguyên (kiểu splitmix32) của `(seed, id)`; không dùng `kotlin.Random` để kết quả giống nhau ở mọi lần tải.

**Pseudocode:**
```text
layout(receivers, seed):
  sorted = receivers sorted by id
  cols = ceil(sqrt(n)) ; rows = ceil(n / cols)
  for i, item in enumerate(sorted):
    cell = (i % cols, i / cols)
    jx, jy = splitmix32(seed, item.id) -> [-1, 1)
    place(item.id, (cell.x + 0.5 + 0.4*jx) / cols, (cell.y + 0.5 + 0.4*jy) / rows)
```

### Kẹp dịch chuyển Spotlight theo mức phóng (ALG-003)
**Linked FR:** FR-222
**Used in:** A10
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/SpotlightTransform.kt:8-34`
**Input:** `scale`, `offset`, kích thước khung · **Output:** `scale` trong `1..4` và `offset` trong biên · **Complexity:** O(1)
**Description:** biên dịch chuyển tối đa là `w*(scale-1)/2` theo x và `h*(scale-1)/2` theo y; ở `scale == 1` thì `offset = 0`.

**Pseudocode:**
```text
clamp(scale, offset, w, h):
  s = min(max(scale, 1), 4)
  mx = w * (s - 1) / 2 ; my = h * (s - 1) / 2
  return s, (clamp(offset.x, -mx, mx), clamp(offset.y, -my, my))
```

### Lấy con trỏ trang kế, nối trang và nhận biết hết của danh sách All Kudos (ALG-004)
**Linked FR:** FR-272
**Used in:** A20
**Source:** TBD (draft)
**Input:** `items` (thẻ đang hiện, mới nhất trước), `page` (tối đa 10 dòng vừa đọc) · **Output:** con trỏ trang kế, `items` mới, đuôi chờ hoặc đã hết · **Complexity:** O(1) để lấy con trỏ, O(số dòng của trang) để nối
**Description:** con trỏ của trang kế là cặp `(created_at, id)` của thẻ cuối đang hiện nên không phải đếm vị trí; trang ít hơn 10 dòng là hết; thứ tự `(created_at giảm dần, id tăng dần)` là toàn phần nên trang kế không trùng và không bỏ sót thẻ nào so với trang trước, nên trang kế không lặp theo thiết kế; client vẫn bỏ dòng có id đã hiện khi nối trang (`AllKudosLoaders.kt`, `withNextPage`) như lớp phòng thủ vì danh sách khoá theo id.

**Pseudocode:**
```text
cursor(items):
  last = items.last
  return (last.createdAt, last.id)

append(items, page):
  items = items + page
  tail  = End if page.size < PAGE_SIZE else Idle
```

### Đọc dữ liệu Kudos từ Supabase qua supabase-kt (INT-001)
**Linked FR:** FR-001, FR-005
**Used in:** A5, A8, A11, A13, A16, A18
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/SupabaseKudosRepository.kt:19-102` → `android/app/src/main/java/com/thanhdnv/saa/content/LoadResult.kt:23-45`
**Type:** api-call
**Target:** PostgREST của Supabase, các tài nguyên `kudos_feed`, `kudos_spotlight_receivers`, `kudos_my_stats`, `kudos_recent_gifts`, `kudos_filter_departments`, `hashtags`
**Payload:** chỉ tham số truy vấn (`select`, `order`, `limit`, lọc `cs`/`eq`/`or`/`and`/`lt`/`gt`, `count`), kèm JWT của phiên; không có thân yêu cầu
**Failure handling:** `loadCatching` quy mọi ngoại lệ về `LoadResult.Failure`, riêng `RestException` có `statusCode == 401` thành `Unauthorized` (chỉ ghi log tên lớp và mã HTTP, không ghi thân phản hồi); khối chuyển `Failed` (chưa có dữ liệu) hoặc `RefreshFailed` (đã có dữ liệu); app không tự retry và không cache offline, nhưng `install(Postgrest)` không cấu hình (`SupabaseClientFactory.kt`) nên mọi lần GET dùng retry dựng sẵn của postgrest-kt 3.9.0: `maxRetries` mặc định 3 cho GET/HEAD gặp lỗi mạng (kể cả hết hạn yêu cầu) hoặc HTTP 503/520, lùi 1 s, 2 s, 4 s, gửi lại cùng yêu cầu với header `x-retry-count: <n>`; ghi (tim) không retry. Hệ quả mong đợi: một lần tải lỗi hiện ra chậm hơn và máy chủ thấy nhiều yêu cầu cùng con trỏ (không phải lỗi tải đôi của app, không thêm dòng trùng). Tắt cho một yêu cầu bằng `retry = false` trong khối request hoặc cho cả client bằng `maxRetries = 0`; chưa làm, vì chưa có quyết định

### Chép chuỗi vào clipboard hệ thống Android (INT-002)
**Linked FR:** FR-260, FR-261
**Used in:** A17
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosRoute.kt:130-147`
**Type:** api-call
**Target:** `ClipboardManager` của Android qua `LocalClipboard` (API cục bộ của máy, không qua mạng)
**Payload:** một `ClipData` văn bản thuần chứa đường dẫn chia sẻ
**Failure handling:** `setClipEntry` lỗi (không phải huỷ coroutine) thì chỉ ghi log tên lớp ngoại lệ; toast xác nhận vẫn hiện vì đã gọi trước khi chép xong (theo `FR-261`); link không dựng được (tiền tố hoặc id trống) thì bỏ qua cả chép lẫn toast

### 4.6 Configuration

```text
KUDOS_SHARE_URL_PREFIX = http://localhost  # mặc định của bản debug; BuildConfig từ local.properties/-P/biến môi trường như SUPABASE_URL; host thật cấp sau (A17); task verifyReleaseKudosShareUrlPrefix dừng build release nếu không bắt đầu bằng https://
HIGHLIGHT_LIMIT = 5                     # LIMIT truy vấn Highlight (A5)
ALL_KUDOS_LIMIT = 3                     # LIMIT truy vấn 3 Kudos mới nhất (A13)
GIFT_LIST_LIMIT = 10                    # LIMIT danh sách quà (A11)
SPOTLIGHT_MAX_NAMES = 100               # số tên tối đa trên Spotlight (A8, D004)
SPOTLIGHT_ZOOM_RANGE = 1..4             # khoảng phóng (A10, ALG-003)
SPOTLIGHT_LAYOUT_SEED = 2025            # hạt giống cố định của bố cục tên (A9, ALG-002; KudosRoute.kt)
STAR_THRESHOLDS = 10, 20, 50            # ngưỡng sao (ALG-001)
SPECIAL_DAY_TIME_ZONE = Asia/Ho_Chi_Minh  # múi giờ ngày đặc biệt, do F006 sở hữu (A12)
ALL_KUDOS_PAGE_SIZE = 10                # số dòng mỗi trang của màn All Kudos (A18, A20, BR-012)
ALL_KUDOS_LOAD_AHEAD = 3                # tải trang kế khi còn tối đa 3 thẻ nữa là tới cuối (A20; chưa đo trên máy)
```

**Client behavior:** see behavior-logic.md, permissions.md, architecture.md

## 5. Verification & Technical Notes

### 5.1 Technical Verification

- **SC-001** *(A1, A2, A3)* mở tab lần đầu thì mọi khối ra spinner rồi nội dung; làm một khối lỗi thì chỉ khối đó trống, popup có Đóng và Thử lại, Thử lại không tải lại khối thành công (covers FR-202, FR-203, DEC-001, SM-001)
- **SC-002** *(A5, A13, A14)* chọn bộ lọc thì Highlight và 3 Kudos thu hẹp, đổi lọc thì carousel về "1/m", Spotlight không đổi (covers FR-251, FR-252, BR-003)
- **SC-003** *(A7)* số sao đúng ở 9, 10, 19, 20, 49, 50 và thời gian đúng "HH:mm - MM/DD/YYYY" ở múi giờ máy (covers FR-212, FR-213, BR-004, BR-005, ALG-001)
- **SC-004** *(A9, A10)* bố cục tên giống nhau qua hai lần tải; kẹp phóng và dịch đúng biên (covers FR-221, FR-222, BR-009, ALG-002, ALG-003)
- **SC-005** *(A11, A12)* tài khoản không khớp Sunner thì mọi số bằng 0; "Số tim bạn nhận được" bằng tổng trọng số (covers FR-231, FR-232, BR-006, BR-007)
- **SC-006** *(A0)* pgTAP: `anon` bị từ chối trên mọi khung nhìn, `authenticated` đọc được khung nhìn và `hashtags`, không ghi được bảng của F005, các khung nhìn không bật `security_invoker` (quyền chủ sở hữu), `kudos_my_stats` chỉ trả dòng của người gọi (covers FR-601, FR-603, BR-011)
- **SC-007** *(A17)* clipboard chứa đường dẫn đúng và toast luôn hiện (covers FR-260, FR-261, BR-010)
- **SC-009** *(A18, A20)* đọc trang theo con trỏ: với 25 Kudos seed trong đó có nhiều Kudos cùng `created_at`, trang 1 có 10 thẻ mới nhất trước, trang 2 có 10, trang 3 có 5 rồi đuôi đã hết, mỗi thẻ đúng một lần theo đúng thứ tự; thêm một Kudos mới hơn giữa hai lần tải trang không làm lặp hay sót thẻ; mốc thời gian micro giây của con trỏ đi qua PostgREST đúng; truy vấn không mang điều kiện lọc (covers FR-271, FR-272, BR-012, ALG-004, SM-003)
- **SC-010** *(A19, A20)* trạng thái: mở lại bỏ thẻ cũ và về đầu; lỗi trang đầu có popup, Thử lại, Đóng; lỗi trang sau giữ thẻ, phát toast lỗi tải, không popup, không hàng thử lại, và lần cuộn tới cuối kế tiếp lấy lại đúng trang đó; làm mới huỷ lần tải trang kế; 401 thành `SessionRejected` (covers FR-271, FR-273, FR-274, FR-275, FR-276, FR-602, BR-013, SM-001, SM-003)
- **SC-011** *(A22)* điều hướng: nút back, Back hệ thống và bấm lại tab Kudos về tab Kudos giữ cuộn, bộ lọc, trang carousel và không tải lại; bấm tab khác rời All Kudos; nút nổi "S", ABOUT KUDOS, "Chi tiết" mở tab Kudos (covers FR-103, FR-104, FR-241, DEC-005)
- **SC-012** *(A21)* thả tim ở All Kudos đổi tim ở tab ngay; bấm hashtag chỉ hiện "Sắp ra mắt" và không đổi bộ lọc; Copy Link có toast; thanh trên và khối tiêu đề đứng yên khi cuộn; ảnh chụp máy thử so với Figma j_a2GQWKDJ theo chính sách visual-contract (covers FR-270, FR-277, FR-278, DEC-004)
- **SC-013** *(A0, A18)* pgTAP cho lược đồ mới (thay đổi lược đồ nên kiểm thử DB chạy đủ): bảng `kudos` có chỉ mục `kudos_created_at_id_idx` theo `(created_at giảm dần, id)`; truy vấn con trỏ trả cùng thứ tự với truy vấn đầy đủ và không trùng, không sót ở ranh giới trang kể cả khi nhiều dòng cùng `created_at`; các khung nhìn, cột và quyền không đổi (covers FR-008, FR-272, BR-012)
- **SC-008** *(A0)* pgTAP riêng tư: `authenticated` chạy `select` trên `sunners` (kể cả cột `email`), `kudos`, `kudos_hashtags`, `secret_boxes` đều bị từ chối `42501`; không khung nhìn nào có cột `email` hay `user_id` (`hasnt_column`); `kudos_feed.hearts_count` đếm đủ tim của mọi người trong khi `select` trực tiếp trên `kudos_hearts` chỉ trả dòng của chính người gọi (covers FR-601, FR-603, BR-011)

#### US001_SeeKudosBoardState *(A1, A2, A3)*

**Independent Test:** Ép một khối lỗi (ngắt mạng giả hoặc khối giả `Failed`) rồi bấm Đóng, kéo để làm mới; quan sát khối khác không đổi.

**Acceptance Scenarios:**

1. **Given** phiên mới, **When** mở tab Kudos, **Then** mỗi khối hiện spinner rồi nội dung.
2. **Given** khối 3 Kudos mới nhất lỗi, **When** bấm Đóng, **Then** vùng khối trống kèm "Kéo xuống để tải lại" và các khối khác giữ nguyên.

#### US002_BrowseHighlightKudos *(A5, A6, A7)*

**Independent Test:** Seed ≥5 Kudos có số tim khác nhau; kiểm thứ tự và chỉ báo.

**Acceptance Scenarios:**

1. **Given** có từ 5 Kudos, **When** mở màn, **Then** carousel có 5 thẻ theo số tim giảm dần, "1/5".
2. **Given** chỉ có 3 Kudos, **When** mở màn, **Then** "1/3" và nút sau vô hiệu ở thẻ thứ 3.
3. **Given** người gửi và người nhận có mã phòng ban, số Kudos nhận và danh hiệu, **When** mở màn, **Then** cạnh mỗi tên hiện mã phòng ban, số sao và chip danh hiệu; người không có danh hiệu thì không có chip.

#### US003_ExploreSpotlightBoard *(A8, A9, A10)*

**Independent Test:** Kiểm hàm bố cục bằng unit test; cử chỉ kiểm tay trên máy A22.

**Acceptance Scenarios:**

1. **Given** bảng ở 1x, **When** chụm để phóng rồi kéo, **Then** bảng phóng và dịch trong biên.
2. **Given** bảng đã phóng, **When** nhấn đúp, **Then** về 1x.

#### US004_SeePersonalKudosStats *(A11, A12)*

**Independent Test:** Đăng nhập bằng email có và không có trong `sunners`; so các số.

**Acceptance Scenarios:**

1. **Given** email khớp Sunner đã nhận 12 Kudos, **When** mở màn, **Then** số Kudos nhận là 12.
2. **Given** email không khớp, **When** mở màn, **Then** mọi số bằng 0 và không popup.
3. **Given** chưa có hộp quà nào được mở, **When** mở màn, **Then** tiêu đề "10 SUNNER NHẬN QUÀ MỚI NHẤT" còn đó và hiện "Chưa có dữ liệu" thay cho danh sách.

#### US005_SeeNewestKudos *(A13)*

**Independent Test:** Seed >3 Kudos; kiểm 3 dòng mới nhất và "View all Kudos" mở màn All Kudos.

**Acceptance Scenarios:**

1. **Given** hơn 3 Kudos, **When** mở màn, **Then** đúng 3 Kudos mới nhất.
2. **Given** hashtag lọc không có Kudos, **When** áp lọc, **Then** hiện "Hiện tại chưa có Kudos nào.".

#### US006_FilterKudos *(A14, A15, A16)*

**Independent Test:** Chọn hashtag rồi phòng ban, bỏ từng cái; kiểm kết quả và trang carousel.

**Acceptance Scenarios:**

1. **Given** carousel ở trang 3, **When** chọn hashtag, **Then** về trang 1, chỉ Kudos có hashtag.
2. **Given** dropdown mở, **When** bấm Back, **Then** chỉ dropdown đóng.

#### US007_CopyKudosLink *(A17)*

**Independent Test:** Đọc clipboard sau khi bấm Copy Link.

**Acceptance Scenarios:**

1. **Given** tiền tố cấu hình và id "k-1", **When** bấm Copy Link, **Then** clipboard chứa tiền tố + "/kudos/k-1" và toast hiện.

#### US009_BrowseAllKudos *(A18, A20, A21)*

**Independent Test:** Seed 25 Kudos; mở All Kudos, cuộn tới cuối; kiểm số thẻ mỗi lần, thứ tự, tim đồng bộ với tab (logic phân trang bằng unit test RED-first, giao diện bằng ảnh chụp máy thử).

**Acceptance Scenarios:**

1. **Given** 25 Kudos, **When** mở All Kudos rồi cuộn tới cuối, **Then** 10 thẻ, thêm 10, thêm 5, rồi không tải nữa.
2. **Given** hashtag đã chọn ở tab, **When** mở All Kudos, **Then** vẫn đủ mọi Kudos; bấm hashtag chỉ hiện "Sắp ra mắt".
3. **Given** cùng Kudos ở Highlight và All Kudos, **When** thả tim ở All Kudos rồi về tab, **Then** tim ở Highlight đã đổi.

#### US010_LeaveAllKudos *(A22)*

**Independent Test:** Cuộn tab Kudos, chọn hashtag, mở All Kudos rồi rời bằng từng cách; kiểm vị trí và bộ lọc (logic vỏ bằng unit test RED-first; đoạn E2E trên máy thử: Kudos → View all Kudos → cuộn tải thêm → back).

**Acceptance Scenarios:**

1. **Given** All Kudos đang mở, **When** bấm nút back, Back hệ thống hoặc tab Kudos, **Then** về tab Kudos đúng vị trí cuộn, bộ lọc, trang carousel, không tải lại.
2. **Given** All Kudos đang mở, **When** bấm tab Awards rồi tab Kudos, **Then** thấy tab Kudos.

#### US011_SeeAllKudosLoadState *(A19, A20, A21)*

**Independent Test:** Ép lỗi trang đầu và lỗi trang sau (khối giả `Failed`); xoá hết Kudos; kiểm từng trạng thái.

**Acceptance Scenarios:**

1. **Given** trang đầu lỗi, **When** bấm Đóng rồi kéo xuống, **Then** vùng trống kèm "Kéo xuống để tải lại" rồi tải từ trang đầu.
2. **Given** trang kế lỗi, **When** toast lỗi hiện rồi Sunner cuộn rời và tới cuối lần nữa, **Then** thẻ cũ còn, không popup, không hàng thử lại; trang lỗi được tải lại.
3. **Given** bảng Kudos rỗng, **When** mở All Kudos, **Then** "Hiện tại chưa có Kudos nào." và không popup.

#### US008_TryUnbuiltAction *(A4)*

**Independent Test:** Bấm lần lượt các nút chưa có màn.

**Acceptance Scenarios:**

1. **Given** màn Kudos đang mở, **When** bấm "Mở quà", **Then** toast "Sắp ra mắt" hiện và màn không đổi.

### 5.2 Assumptions

- *(A5, A13)* Một khung nhìn `kudos_feed` gộp được số tim (chỉ số đếm), "mình đã tim", "Kudos do mình gửi", hashtag, mã phòng ban và danh hiệu của hai bên và số Kudos đã nhận để một truy vấn phục vụ cả Highlight và 3 Kudos mới nhất; thay thế là nhúng bảng nền bằng `!inner` (kém hơn vì PostgREST không sắp theo số phần tử quan hệ nhiều-nhiều). Chưa chạy thử, ghi nhận từ nghiên cứu.
- *(A11)* Email trong JWT là trường cấp ngoài `email`, không phải `user_metadata`; so khớp email không phân biệt hoa thường.
- *(A8)* Mỗi Kudos có đúng một người nhận nên tổng Kudos bằng số dòng `kudos`; chưa có Kudos nhiều người nhận.
- *(A17)* Tiền tố đường dẫn chia sẻ được đặt ở thời điểm build (`KUDOS_SHARE_URL_PREFIX`); host thật cấp sau nên giá trị mặc định `http://localhost` chỉ để chạy thử và không bao giờ vào bản release (task `verifyReleaseKudosShareUrlPrefix`).
- *(A7)* Ảnh đại diện luôn là chữ cái đầu, `avatar_url` chưa được đọc; thêm ảnh thật sẽ cần thư viện ảnh (Coil) và quyết định riêng.
- *(A18, A20)* Phân trang theo con trỏ (keyset) `(created_at giảm dần, id tăng dần)`, đã chốt (D029): điều kiện trang kế là `created_at < mốc` hoặc `created_at = mốc` và `id > id cuối`, dựng bằng `or { lt; and { eq; gt } }` của supabase-kt 3.9.0 (đọc từ nguồn ở tag 3.9.0: `or`, `and`, `lt`, `eq`, `gt` có trên `PostgrestFilterBuilder`; trong biểu thức logic thư viện tự bọc nháy kép giá trị có `:` hay `.`). So với phân trang theo vị trí (`range`, tức `offset` kèm `limit`): con trỏ không lặp, không sót khi có Kudos thêm vào lúc đang cuộn và đọc trang sâu không chậm dần nhờ chỉ mục (FR-008); đổi lại phải giữ mốc thời gian đúng tới micro giây (UTC dạng `Z`, tránh `+` trong URL) và truy vấn có nhánh `or`. Thứ tự toàn phần nên trang kế không lặp; client vẫn bỏ id đã hiện khi nối trang như lớp phòng thủ. Truy vấn gửi thêm cận thừa `created_at <= mốc` cạnh nhánh `or` để Postgres dùng chỉ mục làm cận bắt đầu (pgTAP `kudos_feed_keyset_index.test.sql` kiểm Index Cond trên truy vấn của bảng `kudos`, và duyệt keyset qua `kudos_feed` đủ mọi dòng đúng một lần, kể cả khi trùng `created_at` ở ranh giới trang). Chưa đo trên bảng lớn.
- *(A19, A22)* Lệnh mở màn là sự kiện bấm "View all Kudos" (lambda ở `SignedInShellRoute`, cùng kiểu `openAwards`), không phải `LaunchedEffect` của composable: xoay máy hay dựng lại giao diện không tải lại, `LazyListState` lưu được nên vị trí cuộn sống qua xoay máy; lần mở mới thì danh sách là `Loading` nên cuộn từ đầu. *[INFERRED]*
- *(A19, A21)* Danh sách All Kudos nằm trong `KudosState` của `KudosViewModel` dùng chung, không ViewModel mới: kho tim chỉ có một `hearts` và một `recordOrNull`; phương án thay thế là ViewModel riêng cộng một kho tim tách ra dùng chung, nhiều chỗ hơn mà không được thêm gì. Tên khối `allKudos` hiện có là 3 Kudos mới nhất, nên trường mới phải đặt tên khác (ví dụ `allKudosList`). *[INFERRED]*
- *(A19)* Popup lỗi của All Kudos tách khỏi `showErrorPopup` của tab (chỉ tính năm khối của tab); `isSessionRejected` của tab tính thêm trạng thái của danh sách để thao tác trên tab chờ hộp thoại F001; khi phiên sang `Rejected`, `AllKudosLoaders#leave` bỏ trang kế đang bay nhưng giữ thẻ đã có. Kéo để làm mới và lỗi làm mới theo luật tải-lỗi của tab (thẻ cũ giữ, popup, sau Đóng vẫn thẻ cũ) vì clarifications chỉ nêu "kéo để làm mới tải từ trang đầu". *[INFERRED]*
- *(A20)* `ALL_KUDOS_LOAD_AHEAD` = 3 thẻ là con số khởi điểm, chưa đo trên máy thử.
- *(A0)* Màn All Kudos đọc đúng khung nhìn `kudos_feed` với cột an toàn có sẵn: không cột mới, không đổi quyền; chỉ thêm chỉ mục `kudos_created_at_id_idx` trên `kudos(created_at giảm dần, id)` bằng migration `20261211091500_add_kudos_created_at_id_index.sql` (FR-008, D028), nên đây là thay đổi lược đồ và kiểm thử DB chạy đủ; SC-006 và SC-008 vẫn là cổng riêng tư. pgTAP kiểm kế hoạch trên truy vấn của bảng `kudos`; kế hoạch của chính khung nhìn `kudos_feed` (nối `sunners`, các truy vấn con) có dùng chỉ mục hay không thì chưa kiểm. *[UNVERIFIED]*
- *(A22)* Ghi chú liên feature, không sửa feature khác: F001_SunnerAuthentication sở hữu cờ màn con, nút back, Back hệ thống, bấm lại tab Kudos, ẩn header của vỏ, vị trí cuộn của tab và chỗ hiện toast chung (nay cũng nhận toast lỗi trang kế của All Kudos); F006_KudosHeart có quy tắc đồng bộ tim giữa hai danh sách, nay phủ cả danh sách All Kudos; F002_DisplayLanguage sở hữu chuỗi "All Kudos" (giữ tiếng Anh); không có chuỗi mới vì toast lỗi trang kế và nhãn nút back dùng lại chuỗi có sẵn (D027).
- *(A0)* Postgres local là 17, minSdk 26, supabase-kt 3.9.0 (không lên 4.0 alpha); `kudos_hearts` và `special_days` đã có (F006) trước khi khung nhìn tạo.
- *(A0)* Khung nhìn quyền chủ sở hữu vẫn thấy `auth.uid()` và claim `email` của người gọi vì chúng đọc từ cài đặt phiên yêu cầu, không từ vai trò chạy; cần pgTAP xác nhận khi đổi vai bằng `set local role authenticated` kèm `request.jwt.claims`.

### 5.3 Unresolved Questions

1. ~~**Tên trường của ngoại lệ supabase-kt 3.9.0** *(A5, A11)*~~ **Đã chốt**: `RestException.statusCode` (401 → `Unauthorized`) trong `loadCatching`; `PostgrestRestException.code` mang SQLSTATE cho lần ghi tim của F006.
2. ~~**Dạng URL của `cs` khi mảng rỗng** *(A5, A13)*~~ **Không còn áp dụng**: `SupabaseKudosRepository#feed` chỉ gọi `cs("hashtag_ids", listOf(id))` khi có hashtag đang chọn, luôn một phần tử.
3. ~~**Hàm đếm của lần đọc tổng Kudos** *(A8)*~~ **Đã chốt**: `select(Columns.list("id")) { count(Count.EXACT); head = true }` trên `kudos_feed`, tổng lấy từ `countOrNull()`; thiếu thì cả khối Spotlight lỗi.
4. ~~**`LocalClipboard` so với `LocalClipboardManager`** *(A17)*~~ **Đã chốt**: dùng `LocalClipboard` và `setClipEntry` (`KudosRoute.kt`).
5. ~~**Gom ba trạng thái cuộn** *(A1)*~~ **Đã chốt**: `ShellScrollStates` (`ui/shell/ShellScrollStates.kt`) gom cuộn của Home, Awards, Kudos; thuộc F001.
6. ~~**Một hay hai khung nhìn cho Spotlight** *(A8)*~~ **Đã chốt**: giữ `kudos_spotlight_receivers` (100 người nhận khác nhau gần nhất) cộng đếm trên `kudos_feed` và một dòng mới nhất, không dùng RPC (KISS).
7. ~~**Cách lấy danh sách phòng ban** *(A16)*~~ **Đã chốt**: khung nhìn `kudos_filter_departments` (mã phòng ban khác nhau từ `sunners`), vì client không đọc trực tiếp `sunners` (D013).
8. **Cử chỉ lồng nhau** *(A10)*: kéo Spotlight trong màn cuộn dọc còn mở: `adb input` không gửi được cử chỉ chụm nên chưa có ảnh chụp Spotlight đã phóng trên A22 (tester-261209-kudos-visual-validation.md, G3); phần logic kẹp phóng và dịch có test (`SpotlightTransformTest`, `KudosRouteGestureTest`).
9. **Khung ghim cho danh sách lười** *(A21)*: `PinnedHeaderScreen` nhận `ScrollState` và nội dung dạng cột nên không dùng cho `LazyColumn`; chưa chốt viết khung riêng cho All Kudos (đề xuất, KISS) hay tổng quát hoá `PinnedHeaderScreen`; người giao việc quyết khi đọc mã.
10. **Mã hoá mốc thời gian của con trỏ** *(A18)*: supabase-kt 3.9.0 tự bọc nháy kép giá trị có `:` hay `.` trong biểu thức `or`/`and` (đọc từ nguồn); chưa chạy thử trên PostgREST thật với mốc dạng `Z` và micro giây; SC-009 phải kiểm trước khi coi là xong.

### 5.4 Source References

Đối chiếu với mã trên nhánh `feat/home-kudos` (2026-12-10). Dòng nguồn của từng action, SM, ALG, INT nằm ở `**Source:**` của khối đó; bảng dưới gom theo thành phần.

| Action | Symbol | Path | Purpose |
|---|---|---|---|
| A1, A2, A3 | `KudosViewModel#onOpened`, `onPullToRefresh`, `onErrorRetry`, `onErrorClose` | `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosViewModel.kt:56-68` | Mở tab lần đầu, làm mới, Thử lại, Đóng popup |
| A1, A2, A3 | `KudosLoaders` | `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosLoaders.kt:21-80` | Năm `BlockLoader` độc lập trên một `KudosState`, chờ phiên sẵn sàng, đổi lọc thì huỷ và tải lại hai danh sách |
| A1, A3 | `KudosState#showErrorPopup` | `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosState.kt:20-47` | Popup chung khi có khối `Failed` và không khối nào đang chạy |
| A5, A8, A11, A13, A16 | `SupabaseKudosRepository` | `android/app/src/main/java/com/thanhdnv/saa/kudos/SupabaseKudosRepository.kt:19-102` | Các lần đọc khung nhìn và `hashtags`, thứ tự và LIMIT ở server |
| A6 | `HighlightCarousel`, `HighlightPaging` | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/components/HighlightCarousel.kt:53-103` | Pager, chỉ báo "n/m", nút trước và sau |
| A7 | `KudosCardUiMapper#card` | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosCardUiMapper.kt:24-63` | Dựng thẻ: thời gian, sao, chữ cái đầu, hashtag, nút tim |
| A7 | `KudosStars#of` | `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosStars.kt:4-16` | ALG-001, ngưỡng 10, 20, 50 |
| A9 | `SpotlightLayout#layout` | `android/app/src/main/java/com/thanhdnv/saa/kudos/SpotlightLayout.kt:14-41` | ALG-002, lưới có nhiễu cố định theo id |
| A10 | `SpotlightTransform#applied`, `SpotlightTransformState` | `android/app/src/main/java/com/thanhdnv/saa/kudos/SpotlightTransform.kt:8-34` | ALG-003, kẹp phóng 1..4 và dịch chuyển; nhấn đúp đặt lại |
| A12 | `KudosUiMapper#toUi` | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosUiMapper.kt:36-93` | Khu thống kê, danh sách quà, bộ lọc, bố cục Spotlight |
| A14 | `KudosFilter` | `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosFilter.kt:7-16` | Chọn, bỏ chọn, bấm hashtag trên thẻ |
| A15 | `KudosFilterDropdown` | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/components/KudosFilterDropdown.kt:40-112`, `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/components/KudosFilterMenu.kt:52-134`, `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/components/KudosFilterMenuPositioning.kt:16-34` | Nút lọc và menu `Popup` neo dưới nút |
| A17 | `copyShareLink`, `KudosShareLink#of` | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosRoute.kt:123-147` | Dựng link, chép clipboard, toast |
| A0 | Khung nhìn đọc | `backend/supabase/migrations/20261209201000_create_kudos_read_views.sql:1-122` | Năm khung nhìn quyền chủ sở hữu, cột an toàn |
| A0 | Bảng nền và seed | `backend/supabase/migrations/20261209093416_create_kudos_base_tables.sql:29-109` | Năm bảng, RLS, grant, ràng buộc |
| A18 | `SupabaseKudosRepository#feed` | `android/app/src/main/java/com/thanhdnv/saa/kudos/SupabaseKudosRepository.kt:81-89` | Truy vấn dùng chung cột và bộ lọc của Highlight và 3 Kudos mới nhất; điểm mà A18 mở rộng (bỏ lọc, thêm `range`) |
| A19 | `BlockLoader`, `BlockState` | `android/app/src/main/java/com/thanhdnv/saa/home/BlockLoader.kt:17-59`, `android/app/src/main/java/com/thanhdnv/saa/home/BlockState.kt:4-55` | Khuôn tải và chuyển trạng thái một khối mà trang đầu dùng lại |
| A19, A20 | `KudosLoaders#listRequest`, `KudosHeartStore#onServerRecords` | `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosLoaders.kt:73-79`, `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosHeartStore.kt:63-73` | Cách một lần đọc danh sách lấy tem rồi đưa dòng vào kho tim; các trang All Kudos làm theo |
| A21 | `KudosState#recordOrNull`, `KudosHeartStore#onHeartTap` | `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosState.kt:55-57`, `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosHeartStore.kt:41-61` | Chỉ tìm Kudos trong Highlight và 3 Kudos mới nhất; cần tìm thêm trong danh sách All Kudos để nút tim hoạt động |
| A21 | `KudosCard` | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/components/KudosCard.kt:36-93` | Thẻ dùng lại nguyên cho All Kudos |
| A22 | `ViewAllButton`, `AllKudosList` | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/components/KudosAllSection.kt:60-96` | Nút "View all Kudos" hiện nối `onComingSoon`; đổi sang `onViewAllKudos` |
| A22 | `SignedInShellViewModel#onTabSelected`, `onBack` | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellViewModel.kt:34-74` | Trạng thái vỏ và chọn tab, Back hiện tại; chỗ thêm cờ màn con |
| A22 | `SignedInShellRoute`, `SignedInShellTabBody`, `ShellScrollStates` | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:60-78`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellTabBody.kt:73-82`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ShellScrollStates.kt:9-23` | Lambda mở tab (`openKudos`, `openAwards`), `BackHandler`, nhánh thân tab Kudos, vị trí cuộn do vỏ giữ |

Phần All Kudos (A18 tới A22) và migration chỉ mục (FR-008) nay đã có mã, nhưng các hàng mới ở trên vẫn chỉ trỏ vào điểm tích hợp cũ; số dòng `path:N-M` của mã mới chưa được bổ sung (chạy `/tkm:rebuild-spec --artifact F005`).

**Lệch đã chấp nhận (clarifications.md, RP3 2026-12-09, RP5 và RP6 2026-12-10):** nút "Mở quà" bị vô hiệu khi `boxes_unopened = 0` với màu Material3 vô hiệu (container `onSurface` 12%, chữ 38%) vì thiết kế không có biến thể vô hiệu (`KudosStatsCard.kt:121-148`); dropdown hashtag là `Popup` neo rộng 129 theo V5GRjAdJyb, tên dài xuống dòng đủ (G4 đã đối chiếu lại với V5GRjAdJyb và sửa 2026-12-10, RP6: luôn mở dưới nút, cao tối đa 252dp, quá thì cuộn trong menu; hàng 40dp theo thiết kế, thấp hơn khuyến nghị vùng chạm 48dp của Android, người dùng chấp nhận); chip danh hiệu cắt "…" ở cỡ chữ 1.3; vuốt bắt đầu trong hộp chevron 48dp không chuyển trang (A1); huy hiệu "x2" dạng ngọn lửa (A2); toast Copy Link nằm dưới khung "Copied" của Android 13+ (A3); chữ phủ Spotlight rất nhỏ; tim xám trên Kudos của mình; câu nhắc gửi bản EN xuống dòng; thẻ cao hơn thiết kế 8dp so với vùng chạm 48dp. Ngoài mã: khung nhìn chạy bằng quyền chủ sở hữu (lint Supabase "security definer view" đã chấp nhận, ký duyệt 2026-12-10), W3 (chỉ mục `kudos(created_at, id)`) nay được thêm ở bản cập nhật All Kudos (FR-008), W4 xem `docs/system/permissions.md` § 3.

#### Data Flow

```text
Mở tab lần đầu -> KudosViewModel#onOpened -> 5 BlockLoader song song -> SupabaseKudosRepository (INT-001) -> BlockState từng khối -> KudosState (derived from § 3, A1)
Highlight/3 Kudos mới nhất: kudos_feed (lọc cs/eq, order, limit) -> KudosFeedRow -> KudosCardUiMapper (giờ, sao, hashtag) -> thẻ (derived from § 3, A5, A7, A13)
Spotlight: đếm kudos_feed + kudos_spotlight_receivers + kudos_feed limit 1 -> SpotlightLayout#layout -> bảng; cử chỉ -> clamp -> graphicsLayer (derived from § 3, A8, A9, A10)
Chỉ số: kudos_my_stats (khớp email JWT, kèm is_special_day) + kudos_recent_gifts -> KudosUiMapper -> khu thống kê, danh sách quà (derived from § 3, A11, A12)
Đổi bộ lọc -> KudosViewModel#changeFilter -> KudosLoaders#reloadLists (cancel/load) Highlight + 3 Kudos mới nhất, trang 1 (derived from § 3, A14)
Copy Link -> tiền tố cấu hình + /kudos/ + id -> clipboard -> toast chung của vỏ (derived from § 3, A17)
Bấm "View all Kudos" -> lambda openAllKudos -> KudosViewModel#onAllKudosOpened (danh sách Loading) + SignedInShellViewModel#onOpenAllKudos (cờ màn con) -> AllKudosRoute (derived from § 3, A19, A22)
Trang đầu: BlockLoader -> loadAllKudosPage(không con trỏ) -> kudos_feed (order created_at desc, id asc; limit 10) -> danh sách + kho tim (derived from § 3, A18, A19)
Cuộn gần cuối -> onAllKudosLoadMore -> loadAllKudosPage(con trỏ = created_at, id của thẻ cuối; điều kiện or/and) -> ALG-004 (nối trang, nhận biết hết) -> đuôi chờ hoặc đã hết; lỗi -> KudosEvent.AllKudosPageFailed -> toast chung của vỏ (derived from § 3, A20, A21)
Thả tim ở thẻ All Kudos -> KudosViewModel#onHeartTap -> KudosHeartStore -> KudosState#hearts (một mục theo id) -> tab Kudos và All Kudos cùng đổi (derived from § 3, A21)
Back, nút back hoặc bấm lại tab Kudos -> SignedInShellViewModel (tắt cờ màn con) -> KudosRoute ở vị trí cuộn cũ (derived from § 3, A22)
```

### 5.5 Artifact References

| Artifact | File | Codes Used | Reviewed |
|----------|------|------------|----------|
| System Overview | TBD (draft) | TBD (draft) | [ ] |
| Architecture | TBD (draft) | TBD (draft) | [ ] |
| Feature List | [feature-list.md](../feature-list.md) | F005 | [x] |
| Entities | TBD (draft) | TBD (draft) | [ ] |
| Screens | [functional-spec.md § 6](./functional-spec.md#6-screens) | SCR005_Kudos, SCR006_AllKudos (tên nháp, mã SCR### cấp lúc promote) | [ ] |
| Permissions Matrix | TBD (draft) | TBD (draft) | [ ] |
| User Stories | [functional-spec.md § 7](./functional-spec.md#7-user-stories) | US001, US002, US003, US004, US005, US006, US007, US008, US009, US010, US011 | [x] |
| Migration chỉ mục Kudos | `backend/supabase/migrations/20261211091500_add_kudos_created_at_id_index.sql` | FR-008 | [x] |
| Kiểm thử pgTAP chỉ mục Kudos | `backend/supabase/tests/database/kudos_feed_keyset_index.test.sql` | FR-008, FR-272, BR-012 | [x] |
