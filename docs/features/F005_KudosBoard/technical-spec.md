---
status: implemented
fcode: F005
authored_by: takumi
created: 2026-12-09
lang: vi
---

# F005_KudosBoard

## 1. Technical Overview

Feature chạy trên app Android (Kotlin + Jetpack Compose) và backend Supabase local (Postgres 17). Màn Kudos là tab Kudos của vỏ đã đăng nhập, dựng từ năm lần đọc độc lập qua supabase-kt: Highlight (top 5 theo số người tim), Spotlight (tổng, tên người nhận, Kudos mới nhất), chỉ số cá nhân kèm 10 hộp quà mở gần nhất, 3 Kudos mới nhất và danh sách lọc (hashtag, phòng ban). Mọi lần đọc là SELECT từ khung nhìn chạy bằng quyền chủ sở hữu (và bảng `hashtags`, không phải dữ liệu cá nhân), giới hạn ngay trong truy vấn (LIMIT), sắp xếp và lọc ở server; app không ghi bảng nào của feature này. Số tim (chỉ dạng số đếm), "mình đã tim", "Kudos do mình gửi", "Số tim bạn nhận được" và cờ `is_special_day` do các khung nhìn tính từ bảng của F006_KudosHeart; app không đọc trực tiếp `sunners` hay `kudos_hearts` nên không bao giờ nhận `email` hay biết ai đã tim.

Mỗi khối có một `BlockLoader` và một `BlockState` riêng trong cùng một `KudosViewModel` (cùng kiểu `HomeViewModel`); popup lỗi là một popup chung khi có khối lỗi và không khối nào đang chạy. Đổi bộ lọc thì huỷ và tải lại Highlight, 3 Kudos mới nhất, các khối còn lại không đổi. Số sao, định dạng thời gian và bố cục tên Spotlight là hàm thuần chạy ở client trên dữ liệu đã tải, nên đổi ngôn ngữ chỉ dựng lại giao diện mà không gọi mạng.

Feature sở hữu: khung màn Kudos (bare ref `SCR005_Kudos`), `KudosViewModel` và các lần đọc của nó, các bảng nền `sunners`, `kudos`, `hashtags`, `kudos_hashtags`, `secret_boxes` và khung nhìn đọc, bộ lọc, Copy Link, bố cục và cử chỉ Spotlight, quy tắc số sao và thời gian. Không thuộc feature: tab Kudos, Back, giữ vị trí cuộn, kiểm tra phiên, chỗ hiện toast chung (F001_SunnerAuthentication); chuỗi và ô chọn ngôn ngữ (F002_DisplayLanguage); nút nổi "S", ABOUT KUDOS, "Chi tiết" trên Home (F003_HomeEventOverview), "Chi tiết" trên Awards (F004_AwardCatalog); bảng `kudos_hearts`, `special_days`, nút tim, trigger và luật tim (F006_KudosHeart).

Mã đã có trên nhánh `feat/home-kudos` và mọi tên handler dưới đây khớp mã (đối chiếu 2026-12-10), mỗi khối có `**Source:**` trỏ tới đường dẫn và dòng. Tên bảng, cột và khung nhìn là tên thật trong migration `20261209093416_*`, `20261209164000_*` và `20261209201000_*` (`backend/supabase/migrations/`); `MODEL###` cấp lúc promote.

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
    A1 --> A5 & A8 & A11 & A13 & A16
    A14 --> A5 & A13
    A5 & A13 --> V[(kudos_feed)]
    A8 --> S[(spotlight + kudos_feed)]
    A11 --> M[(my_stats + recent_gifts)]
    A16 --> H[(hashtags + kudos_filter_departments)]
```

## 2. Action Index

| # | Action (handler) | Method · Path | Codes | Writes | Detail |
|---|---|---|---|---|---|
| **A0** | *cross-cutting — belongs to no single action* | — | FR-001, FR-002, FR-003, FR-004, FR-005, FR-006, FR-007, FR-214, FR-401, FR-601, FR-603, BR-011 | — | § 4.4 |
| **A1** | `KudosViewModel#onOpened` — chạy năm `BlockLoader` khi mở tab lần đầu trong phiên | — | FR-101, FR-102, FR-201, FR-202, FR-203, FR-204, FR-602, DEC-001, SM-001, US001 | — *(read-only)* | § 3.1 |
| **A2** | `KudosViewModel#onPullToRefresh` / `onErrorRetry` | — | FR-202, FR-203, SM-001, US001 | — *(read-only)* | § 3.1 |
| **A3** | `KudosViewModel#onErrorClose` | — | FR-203, SM-001, US001 | — *(read-only)* | § 3.1 |
| **A4** | `KudosRoute` — tham số `onComingSoon` (chuyển xuống `KudosBodyActions`) | — | FR-201, FR-224, FR-235, FR-241, FR-402, US008 | — *(read-only)* | § 3.1 |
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

## 3. Actions

### 3.1 CAP-01 — Khung màn và tải dữ liệu độc lập

#### A1 · Tải các khối khi mở tab Kudos lần đầu trong phiên
`—` → `KudosViewModel#onOpened`
`FR-101` `FR-102` `FR-201` `FR-202` `FR-203` `FR-204` `FR-602` `DEC-001` `SM-001` `US001` · `SCR005_Kudos`

**Who** · Sunner đã đăng nhập; lệnh do `KudosRoute` phát khi tab Kudos lên màn hình lần đầu trong phiên *(gate A0 — § 4.4)*
**FE** · `KudosRoute` bọc `PinnedHeaderScreen` (header ghim của F003) và dựng, từ trên xuống: banner "Hệ thống ghi nhận và cảm ơn", ô gửi Kudos (`FR-201`, bấm thì A4), khối Highlight, Spotlight, ALL KUDOS (khu thống kê, danh sách quà, 3 Kudos mới nhất). Mở từ tab, nút nổi "S", ABOUT KUDOS hoặc hai "Chi tiết" đều chạy cùng `onOpened` rồi cuộn lên đầu, giữ bộ lọc và trang carousel (`FR-101`); rời tab rồi quay lại thì giữ cuộn, bộ lọc, trang carousel vì trạng thái nằm trong `KudosViewModel` và vỏ (`FR-102`).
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
`FR-201` `FR-224` `FR-235` `FR-241` `FR-402` `US008` · `SCR005_Kudos`

**Who** · Sunner đã đăng nhập *(gate A0 — § 4.4)*
**FE** · Các điểm chạm tới màn chưa xây (`FR-402`): ô "Hôm nay, bạn muốn gửi kudos đến ai?" (`FR-201`), người gửi, người nhận, thẻ và "Xem chi tiết" trên thẻ, ô tìm Sunner của Spotlight (`FR-224`), "Mở quà" (`FR-235`, chỉ bấm được khi còn hộp chưa mở), "View all Kudos" (`FR-241`). Đều gọi cùng một lambda `onComingSoon` do vỏ truyền vào.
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
**FE** · Danh sách tối đa 3 thẻ dựng bởi A7, dưới tiêu đề "ALL KUDOS", kèm "View all Kudos" (A4) (`FR-240`).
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

### 3.8 Edge cases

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
| A1-A17 | Gọi khi chưa đăng nhập | DB từ chối `anon` vì không được cấp quyền (cross-cutting, xem A0 § 4.4) |
| A1-A17 | Gọi thẳng PostgREST vào `sunners`, `kudos`, `secret_boxes` hoặc `kudos_hearts` của người khác | `sunners`, `kudos`, `secret_boxes` bị từ chối; `kudos_hearts` chỉ trả dòng của chính mình; không khung nhìn nào có cột `email` hay `user_id` |
| A1-A17 | Máy chủ trả 401 | `SessionRejected` nếu phiên xác nhận hết hạn, không popup (`FR-602`) |

## 4. Shared Foundation

### 4.1 Components

| Component | Responsibility | Used in | File |
|---|---|---|---|
| `KudosRoute` | Khung màn trong `PinnedHeaderScreen`, nhận lambda mở, toast, quay lại | A1-A4, A17 | TBD (draft) |
| `KudosViewModel`, `KudosLoaders`, `KudosState` | Năm `BlockLoader`, `KudosState`, bộ lọc, đặt lại khi đăng xuất | A1-A3, A5, A8, A11, A13, A14, A16 | TBD (draft) |
| `SupabaseKudosRepository` | Các lần đọc qua supabase-kt trả `LoadResult` | A5, A8, A11, A13, A16 | TBD (draft) |
| `KudosCardUiMapper`, `KudosUiMapper` | Hàm thuần dựng dữ liệu giao diện | A7, A12 | TBD (draft) |
| `HighlightCarousel` | Pager, chỉ báo "n/m", nút trước, sau | A6 | TBD (draft) |
| `SpotlightBoard`, `SpotlightLayout`, `SpotlightTransform` | Bảng phóng, dịch và bố cục tên | A9, A10 | TBD (draft) |
| `KudosFilter`, `KudosFilterDropdown` | Trạng thái bộ lọc và dropdown | A14, A15 | TBD (draft) |
| `KudosCardActions` (trong `KudosUiModels.kt`), `KudosShareLink` | Copy Link, bấm hashtag | A14, A17 | TBD (draft) |
| `HomeSectionHeader`, `PinnedHeaderScreen`, `HomeLoadingIndicator`, `LoadErrorDialog`, `LanguageSelector` | Dùng lại nguyên của F003, F002 | A1-A3 | TBD (draft) |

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
| TBD (draft) | `kudos` | `id`, `sender_id`, `receiver_id`, `title`, `content`, `created_at` | Một lời ghi nhận; một người gửi, một người nhận; client không đọc trực tiếp, chỉ qua khung nhìn |
| TBD (draft) | `hashtags` | `id`, `name` (duy nhất) | Danh sách hashtag cho bộ lọc và thẻ (client đọc trực tiếp được vì không phải dữ liệu cá nhân) |
| TBD (draft) | `kudos_hashtags` | `kudos_id`, `hashtag_id` (khoá chính kép) | Bảng nối nhiều-nhiều |
| TBD (draft) | `secret_boxes` | `id`, `sunner_id`, `opened_at` (rỗng nếu chưa mở), `gift_name_vn`, `gift_name_en`, `gift_name_ja` | Hộp quà seed chỉ đọc; client không đọc trực tiếp, chỉ qua `kudos_recent_gifts` |
| TBD (draft) | `kudos_feed` (khung nhìn quyền chủ sở hữu, không `security_invoker`) | các cột của `kudos`, `sender_name`, `receiver_name`, `sender_department`, `receiver_department`, `sender_title_badge`, `receiver_title_badge`, `sender_kudos_received`, `receiver_kudos_received`, `hashtag_ids uuid[]`, `hashtags jsonb`, `hearts_count` (chỉ số đếm), `hearted_by_me`, `sent_by_me`; không có `email`, không có `user_id` | Một nguồn cho thẻ Kudos (A5, A13, A8 dòng mới nhất và tổng) |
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
**Linked FR:** FR-202, FR-203
**Used in:** A1, A2, A3, A5, A8, A11, A13, A16
**Source:** `android/app/src/main/java/com/thanhdnv/saa/home/BlockState.kt:4-22` → `android/app/src/main/java/com/thanhdnv/saa/home/BlockLoader.kt:17-59` (ErrorDismissed = `BlockState.Dismissed`; Refreshing = `Loaded(refreshing = true)`; RefreshFailed = `Failed` có `stale`)

```mermaid
stateDiagram-v2
    Idle --> Loading : A1 mở tab lần đầu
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
    Loaded --> Loading : A14 đổi bộ lọc (chỉ Highlight, 3 Kudos mới nhất)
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

### 4.4 Shared Rules

#### Bin 3 — cross-cutting, belongs to no single action

**A0 · FR-601 / FR-603 / BR-011 — mọi lần đọc của feature là chỉ đọc theo phiên đăng nhập.**
App chỉ đọc qua các khung nhìn và `hashtags`; không đọc trực tiếp `sunners`, `kudos`, `kudos_hashtags`, `secret_boxes` hay `kudos_hearts` của người khác (không lộ `sunners.email`, không lộ ai đã tim gì). Thiết kế: `sunners`, `kudos`, `kudos_hashtags`, `secret_boxes` bật RLS, không có chính sách và `revoke all` khỏi `anon, authenticated` (client không có quyền đọc, `special_days` của F006 cùng luật); `hashtags` có chính sách SELECT `using (true)` cho `authenticated`; `kudos_hearts` chỉ trả dòng của chính người gọi (F006). Các khung nhìn `kudos_feed`, `kudos_spotlight_receivers`, `kudos_my_stats`, `kudos_recent_gifts`, `kudos_filter_departments` do chủ sở hữu (postgres) tạo và chạy bằng quyền chủ sở hữu (không `security_invoker`, ghi tường minh `security_invoker = false`), tham chiếu bảng bằng tên đầy đủ `public.`; chỉ chứa cột an toàn (không `email`, không `user_id`; tim chỉ là `hearts_count`, `hearted_by_me`, `sent_by_me`); `revoke all ... from anon, authenticated` rồi chỉ `grant select ... to authenticated` (mặc định của Supabase cấp rộng trên bảng mới nên phải thu hồi tường minh). `anon` bị từ chối vì không được cấp quyền, không ai ghi được qua API. Các cờ riêng của người gọi so `lower(sunners.email)` với claim `email` cấp ngoài của JWT và `auth.uid()` với `kudos_hearts.user_id`; `kudos_my_stats` luôn một dòng (mọi số 0 nếu không khớp). *[INFERRED]* Vì sao quyền chủ sở hữu thay cho `security_invoker`: đếm tim của mọi người cần đọc mọi dòng `kudos_hearts`, mà `security_invoker` buộc phải mở SELECT toàn bảng (cùng bảng `sunners` có `email`) cho client; chính sách chỉ-dòng-của-mình thì đếm sai. Khung nhìn quyền chủ sở hữu giữ bảng gốc đóng và chỉ cho ra cột đã chọn. Đánh đổi: bộ lint của Supabase sẽ cảnh báo "security definer view" (chấp nhận, ghi rõ ở migration) và thêm cột vào khung nhìn là quyết định bảo mật, nên pgTAP kiểm danh sách cột (SC-006, SC-008). Cả A1-A17 đều dựa trên cổng này; **không phải quy tắc riêng của một action**. Người chưa đăng nhập bị từ chối, khi máy chủ trả 401 thì xem `FR-602` ở A1.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/SupabaseKudosRepository.kt:19-102` → `backend/supabase/migrations/20261209201000_create_kudos_read_views.sql:1-122` → `backend/supabase/migrations/20261209093416_create_kudos_base_tables.sql:56-109`

**A0 · FR-001 / FR-002 / FR-003 / FR-004 / FR-005 / FR-006 / FR-007 — dữ liệu nền và ràng buộc.** Các bảng và khung nhìn ở § 4.2, ràng buộc ở DB (`content`, `full_name`, `hashtags.name`, `gift_name_vn` không trống; `sunners.email` duy nhất; CHECK `sender_id <> receiver_id`) và seed theo tên Figma (đủ để thấy 5 trang Highlight, ≥3 hashtag, ≥3 phòng ban, ≥10 hộp quà mở, Sunner có mã phòng ban và danh hiệu, và một ngày đặc biệt mẫu của F006). Bảng tạo rỗng bằng migration và chỉ được nạp bởi seed, nên không có vấn đề đồng bộ migration và seed.
**Source:** `backend/supabase/migrations/20261209093416_create_kudos_base_tables.sql:29-109` → `backend/supabase/seed_kudos.sql:1-146`

**A0 · FR-214 / FR-401 — hiển thị dùng chung.** Ảnh đại diện luôn là chữ cái đầu trên nền tròn (chưa thêm thư viện ảnh); đổi ngôn ngữ chỉ dựng lại giao diện từ dữ liệu đã tải, tên quà chọn bằng `LocalizedText#pick` lùi về VN.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosCardUiMapper.kt:24-63` → `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosUiMapper.kt:69-82` → `android/app/src/main/java/com/thanhdnv/saa/content/LocalizedText.kt:6-25`

#### Bin 2 — used by ≥2 named actions

**BR-003 — Bộ lọc kết hợp bằng AND, phòng ban là của người nhận, chỉ áp Highlight và 3 Kudos mới nhất.**
Used in: **A5** · **A13** · **A14**. Hashtag lọc bằng `cs("hashtag_ids", [id])` trên cột mảng của khung nhìn; phòng ban lọc bằng `eq("receiver_department", mã)`; hai điều kiện cùng có thì nối AND. Spotlight, chỉ số và danh sách lọc không đọc bộ lọc. Bấm lại mục đang chọn là bỏ lọc; đổi lọc thì carousel về trang 1.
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

### Đọc dữ liệu Kudos từ Supabase qua supabase-kt (INT-001)
**Linked FR:** FR-001, FR-005
**Used in:** A5, A8, A11, A13, A16
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/SupabaseKudosRepository.kt:19-102` → `android/app/src/main/java/com/thanhdnv/saa/content/LoadResult.kt:23-45`
**Type:** api-call
**Target:** PostgREST của Supabase, các tài nguyên `kudos_feed`, `kudos_spotlight_receivers`, `kudos_my_stats`, `kudos_recent_gifts`, `kudos_filter_departments`, `hashtags`
**Payload:** chỉ tham số truy vấn (`select`, `order`, `limit`, lọc `cs`/`eq`, `count`), kèm JWT của phiên; không có thân yêu cầu
**Failure handling:** `loadCatching` quy mọi ngoại lệ về `LoadResult.Failure`, riêng `RestException` có `statusCode == 401` thành `Unauthorized` (chỉ ghi log tên lớp và mã HTTP, không ghi thân phản hồi); khối chuyển `Failed` (chưa có dữ liệu) hoặc `RefreshFailed` (đã có dữ liệu); không retry tự động, không cache offline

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

**Independent Test:** Seed >3 Kudos; kiểm 3 dòng mới nhất và "View all Kudos".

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

**Lệch đã chấp nhận (clarifications.md, RP3 2026-12-09, RP5 và RP6 2026-12-10):** nút "Mở quà" bị vô hiệu khi `boxes_unopened = 0` với màu Material3 vô hiệu (container `onSurface` 12%, chữ 38%) vì thiết kế không có biến thể vô hiệu (`KudosStatsCard.kt:121-148`); dropdown hashtag là `Popup` neo rộng 129 theo V5GRjAdJyb, tên dài xuống dòng đủ (G4 đã đối chiếu lại với V5GRjAdJyb và sửa 2026-12-10, RP6: luôn mở dưới nút, cao tối đa 252dp, quá thì cuộn trong menu; hàng 40dp theo thiết kế, thấp hơn khuyến nghị vùng chạm 48dp của Android, người dùng chấp nhận); chip danh hiệu cắt "…" ở cỡ chữ 1.3; vuốt bắt đầu trong hộp chevron 48dp không chuyển trang (A1); huy hiệu "x2" dạng ngọn lửa (A2); toast Copy Link nằm dưới khung "Copied" của Android 13+ (A3); chữ phủ Spotlight rất nhỏ; tim xám trên Kudos của mình; câu nhắc gửi bản EN xuống dòng; thẻ cao hơn thiết kế 8dp so với vùng chạm 48dp. Ngoài mã: khung nhìn chạy bằng quyền chủ sở hữu (lint Supabase "security definer view" đã chấp nhận, ký duyệt 2026-12-10), W3 chưa có chỉ mục `kudos(created_at, id)` (thêm trước khi dữ liệu lớn dần), W4 xem `docs/system/permissions.md` § 3.

#### Data Flow

```text
Mở tab lần đầu -> KudosViewModel#onOpened -> 5 BlockLoader song song -> SupabaseKudosRepository (INT-001) -> BlockState từng khối -> KudosState (derived from § 3, A1)
Highlight/3 Kudos mới nhất: kudos_feed (lọc cs/eq, order, limit) -> KudosFeedRow -> KudosCardUiMapper (giờ, sao, hashtag) -> thẻ (derived from § 3, A5, A7, A13)
Spotlight: đếm kudos_feed + kudos_spotlight_receivers + kudos_feed limit 1 -> SpotlightLayout#layout -> bảng; cử chỉ -> clamp -> graphicsLayer (derived from § 3, A8, A9, A10)
Chỉ số: kudos_my_stats (khớp email JWT, kèm is_special_day) + kudos_recent_gifts -> KudosUiMapper -> khu thống kê, danh sách quà (derived from § 3, A11, A12)
Đổi bộ lọc -> KudosViewModel#changeFilter -> KudosLoaders#reloadLists (cancel/load) Highlight + 3 Kudos mới nhất, trang 1 (derived from § 3, A14)
Copy Link -> tiền tố cấu hình + /kudos/ + id -> clipboard -> toast chung của vỏ (derived from § 3, A17)
```

### 5.5 Artifact References

| Artifact | File | Codes Used | Reviewed |
|----------|------|------------|----------|
| System Overview | TBD (draft) | TBD (draft) | [ ] |
| Architecture | TBD (draft) | TBD (draft) | [ ] |
| Feature List | [feature-list.md](../feature-list.md) | F005 | [x] |
| Entities | TBD (draft) | TBD (draft) | [ ] |
| Screens | [functional-spec.md § 6](./functional-spec.md#6-screens) | SCR005_Kudos | [ ] |
| Permissions Matrix | TBD (draft) | TBD (draft) | [ ] |
| User Stories | [functional-spec.md § 7](./functional-spec.md#7-user-stories) | US001, US002, US003, US004, US005, US006, US007, US008 | [x] |
