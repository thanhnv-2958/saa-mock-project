---
status: draft
authored_by: takumi
created: 2026-12-02
lang: vi
---

**Priority**: P0
**Type**: mixed

## 1. Overview

**Problem:** Sunner đã đăng nhập cần một điểm xuất phát duy nhất để nắm tình hình sự kiện SAA 2025 (còn bao lâu, ở đâu, khi nào, xem tường thuật ở đâu) và đi tới các mục khác của app. Home tạm hiện tại chỉ có email và nút đăng xuất nên không phục vụ được nhu cầu này.
**Solution:** Home chính thức dựng theo thiết kế MoMorph: hero ROOT FURTHER với bộ đếm ngược, thời gian, địa điểm, ghi chú tường thuật (lấy từ dữ liệu sự kiện trên Supabase), đoạn giới thiệu chủ đề, khối Kudos, header, nút nổi và thanh tab dưới. Lỗi tải dữ liệu hiện trong một popup có "Đóng" và "Thử lại"; kéo xuống trên Home để tải lại. Mọi đích chưa xây hiện thông báo "Sắp ra mắt" và để Sunner ở lại Home.
**Scope:** Khung màn Home (header, hero và đếm ngược, đoạn Root Further, khối Kudos, nút nổi, thanh tab dưới, thông báo "Sắp ra mắt") cùng dữ liệu sự kiện: bảng `event` một dòng, chỉ đọc cho người đã đăng nhập. Feature này cũng sở hữu thao tác kéo để làm mới của Home (tải lại cả khối event lẫn khối Awards) và popup lỗi tải dùng chung cho hai khối. Khung màn này thay thế Home tạm cũ (SCR002_Home).
**Non-Scope:** Khối Awards (thuộc F004; F004 chỉ đưa trạng thái tải của mình vào popup lỗi chung), ô chọn ngôn ngữ trong header (thuộc F002), lớp vỏ đã đăng nhập, trạng thái tab đang chọn, nút Back, màn Profile tạm, đăng xuất, kiểm tra phiên khi quay lại foreground và hộp thoại phiên hết hạn (thuộc F001); mọi màn đích chưa có (Awards, Kudos, tìm kiếm, thông báo, gửi Kudos); hệ thống thông báo thật; bộ nhớ đệm ngoại tuyến cho dữ liệu sự kiện.

**Actors**

| Actor | Description | Primary goal |
|-------|--------------|---------------|
| Sunner | Nhân sự Sun* đã đăng nhập vào app (có phiên hợp lệ) | Nắm tình hình sự kiện SAA 2025 và đi tới các mục khác từ Home |

## 2. Functional Capabilities

| ID | Capability | What the user can do | User Stories | Requirements | Business Rules | Screens |
|----|------------|------------------------|-----------------|---------------|-------------------|---------|
| CAP-01 | Event Info and Countdown | Xem hero sự kiện với đếm ngược, thời gian, địa điểm, ghi chú tường thuật; xử lý lỗi tải bằng popup (Đóng hoặc Thử lại) | US001, US002, US003 | FR-001, FR-002, FR-201, FR-202, FR-203, FR-204, FR-205, FR-206, FR-213, FR-214, FR-215, FR-601 | BR-001, BR-002, BR-003, BR-005, BR-006, BR-007, DEC-001, DEC-002, DEC-006, DEC-007, SM-001 | SCR002_Home |
| CAP-02 | Home Navigation Shell and Intro Content | Đọc đoạn giới thiệu chủ đề và Kudos; dùng header, nút nổi, thanh tab dưới; kéo xuống để tải lại; thấy "Sắp ra mắt" khi bấm đích chưa có | US004, US005, US006, US007 | FR-101, FR-102, FR-103, FR-104, FR-207, FR-208, FR-209, FR-210, FR-211, FR-212, FR-401, FR-402, FR-403 | BR-004, BR-008, DEC-003, DEC-004, DEC-005 | — |

## 3. Open Decisions

None — no unresolved domain confirmations.

Các điểm D001 đến D007 của bản nháp trước đã được chốt trong `clarifications.md` (Session 2026-12-02, spec gaps) và đã áp vào các mục bên dưới.

## 4. Requirements

### Foundation (0xx)
- **FR-001** Thông tin sự kiện nằm trong đúng một bản ghi event gồm thời điểm bắt đầu, địa điểm và ghi chú tường thuật theo VN/EN/JA.
- **FR-002** Bản ghi event có dữ liệu mẫu sẵn: bắt đầu 26/12/2026 00:00 (UTC+7), địa điểm "Âu Cơ Art Center", ghi chú "Tường thuật trực tiếp tại Group Facebook Sun* Family" (EN/JA do agent soạn, chờ người bản ngữ duyệt).

### Navigation (1xx)
- **FR-101** Home là màn Sunner thấy đầu tiên sau khi đăng nhập thành công hoặc khi mở app có phiên đã lưu.
- **FR-102** Tab "SAA 2025" luôn ở trạng thái đang chọn trên Home; bấm vào không có tác dụng gì (trạng thái tab đang chọn do F001 giữ).
- **FR-103** Tab Profile mở màn Profile tạm (do F001 cung cấp).
- **FR-104** Nút Back trên Home thoát app; Back trên Profile tạm về Home (do F001 xử lý).

### Home (2xx)
- **FR-201** Hero hiện logo ROOT FURTHER, nhãn "Coming soon", ba ô DAYS / HOURS / MINUTES, dòng Thời gian, dòng Địa điểm, ghi chú tường thuật, nút ABOUT AWARD và nút ABOUT KUDOS.
- **FR-202** Đếm ngược chạy tới thời điểm bắt đầu sự kiện, hiện DAYS / HOURS / MINUTES với ít nhất hai chữ số và cập nhật mỗi phút.
- **FR-203** Tới hoặc quá thời điểm bắt đầu thì ba ô hiện 00 và nhãn "Coming soon" ẩn đi.
- **FR-204** Thời gian, địa điểm, ghi chú tường thuật lấy từ bản ghi event; ngày hiển thị là ngày theo UTC+7 bất kể múi giờ của máy, theo định dạng của ngôn ngữ đang chọn và không kèm giờ.
- **FR-205** Chữ của khối event theo ngôn ngữ đang chọn, thiếu bản dịch thì dùng VN; đổi ngôn ngữ thì Home vẽ lại ngay.
- **FR-206** Khi chưa có dữ liệu và đang tải, spinner thay cho ba ô đếm ngược và ba dòng thông tin (logo và nhãn "Coming soon" vẫn hiện); khi đã có dữ liệu và đang làm mới, nội dung giữ nguyên và chỉ có chỉ báo kéo để làm mới ở đầu trang; khi tải lỗi thì hiện popup có nút "Đóng" và "Thử lại"; nếu cả khối event và khối Awards cùng lỗi thì chỉ một popup chung, và Thử lại chỉ tải lại phần đã lỗi.
- **FR-207** Đoạn mô tả chủ đề Root Further hiển thị tĩnh theo ngôn ngữ đang chọn.
- **FR-208** Khối Sun* Kudos luôn hiện: nhãn "Phong trào ghi nhận", tiêu đề "Sun* Kudos", banner KUDOS, "ĐIỂM MỚI CỦA SAA 2025", đoạn mô tả (giữ nguyên văn thiết kế) và nút Chi tiết.
- **FR-209** Header hiện logo SAA, ô chọn ngôn ngữ (F002), nút tìm kiếm và chuông thông báo, cuộn cùng nội dung; chấm đỏ của chuông ẩn.
- **FR-210** Home chừa một vùng cho khối Awards do F004 cung cấp, nằm giữa đoạn chủ đề và khối Kudos.
- **FR-211** Nút nổi gồm hai phần (bút và biểu tượng Kudos) chỉ có trên Home, luôn nằm đè lên nội dung khi cuộn; Profile tạm không có nút nổi.
- **FR-212** Thanh tab dưới cố định, gồm bốn tab: SAA 2025, Awards, Kudos, Profile.
- **FR-213** Dữ liệu event và Awards được tải một lần khi vào lớp vỏ đã đăng nhập, sau đó chỉ tải lại khi kéo để làm mới hoặc bấm Thử lại; chuyển tab Home và Profile giữ nguyên dữ liệu cùng vị trí cuộn; quay lại app từ nền không tải lại.
- **FR-214** Khi máy chủ trả về lỗi phiên hết hạn trong lúc tải, app chuyển sang hộp thoại phiên hết hạn của F001 và không hiện popup lỗi tải.
- **FR-215** Nếu lỗi khi chưa có dữ liệu, sau khi bấm "Đóng" phần đã lỗi vẫn trống: ba ô đếm ngược hiện "--", ba dòng thông tin để trống, kèm gợi ý nhỏ "Kéo xuống để tải lại" tại khối đó; nếu làm mới lỗi khi đang có dữ liệu thì sau "Đóng" dữ liệu cũ vẫn hiển thị, không có trạng thái trống và không có gợi ý; lần lỗi mới hiện lại popup.

### Interaction (4xx)
- **FR-401** Bấm bất kỳ đích chưa có (ABOUT AWARD, ABOUT KUDOS, Chi tiết của Kudos, Chi tiết của thẻ giải, hai phần nút nổi, tìm kiếm, chuông, tab Awards, tab Kudos) thì hiện thông báo "Sắp ra mắt" và ở lại Home.
- **FR-402** Bấm lặp lại khi thông báo "Sắp ra mắt" đang hiện thì không xếp chồng thêm thông báo; đổi ngôn ngữ trong lúc thông báo đang hiện thì thông báo giữ nguyên chữ cũ.
- **FR-403** Kéo xuống trên Home thì tải lại cả khối event lẫn khối Awards; trong lúc tải, nội dung đang hiển thị giữ nguyên.

### Security (6xx)
- **FR-601** Chỉ người đã đăng nhập đọc được bản ghi event; không ai ghi được bản ghi này từ app.

## 5. Business Rules

- Còn lại bao lâu = thời điểm bắt đầu trừ giờ hiện tại của máy; tách thành số ngày nguyên, giờ (0 đến 23) và phút (0 đến 59), làm tròn xuống; không hiện giây; số ngày lớn hơn 99 hiện đủ chữ số; từ 0 trở xuống thì cả ba là 00 (BR-001)
- Ngày sự kiện luôn là ngày theo UTC+7, không phụ thuộc múi giờ của máy; định dạng theo ngôn ngữ đang chọn (VN 26/12/2026, EN Dec 26, 2026, JA 2026年12月26日), không hiện giờ (BR-002)
- Chữ lấy từ event dùng ngôn ngữ đang chọn; thiếu bản dịch thì dùng VN (BR-003)
- Thông báo "Sắp ra mắt" chỉ có một cái tại một thời điểm; bấm thêm khi đang hiện thì không tạo thêm, và đổi ngôn ngữ không làm đổi chữ của thông báo đang hiện (BR-004)
- Bảng event giữ đúng một dòng và app chỉ đọc dòng đó (BR-005)
- Một popup lỗi duy nhất cho cả khối event và khối Awards; Thử lại chỉ tải lại phần đã lỗi; Đóng thì phần chưa có dữ liệu để trống kèm gợi ý kéo xuống, phần đang có dữ liệu cũ giữ nguyên dữ liệu cũ; lỗi mới hiện lại popup (BR-006)
- Dữ liệu tải khi vào lớp vỏ đã đăng nhập, rồi chỉ khi kéo để làm mới hoặc Thử lại; không tải lại khi chuyển tab hay khi quay lại từ nền (BR-007)
- Kéo để làm mới luôn tải lại cả hai khối, kể cả khối đang hiển thị ổn, và giữ nguyên nội dung đang hiển thị trong lúc tải; bỏ qua nếu đang có lần tải chạy (BR-008)
- Khối event chưa có dữ liệu: đang tải hiện spinner; lỗi hoặc không có bản ghi hiện popup; sau khi Đóng hiện "--" và dòng trống kèm gợi ý. Khối event đã có dữ liệu: đang làm mới giữ nguyên nội dung (chỉ có chỉ báo kéo để làm mới); làm mới lỗi hiện popup và sau khi Đóng vẫn hiện dữ liệu cũ, không trống, không gợi ý; chữ tĩnh luôn hiện (DEC-001)
- Nhãn "Coming soon" ẩn khi đếm ngược về 0 và hiện lại ở mọi trường hợp khác (DEC-002)
- Đích chưa có cho ra thông báo "Sắp ra mắt"; các đích đã có (tab Profile) chuyển màn (DEC-003)
- Chấm đỏ của chuông chỉ hiện khi cờ chưa đọc bật; hiện tại cờ luôn tắt nên chấm đỏ ẩn (DEC-004)
- Bấm tab đang chọn thì không làm gì; tab Profile mở Profile tạm; tab Awards và Kudos cho ra "Sắp ra mắt" (DEC-005)
- Lỗi phiên hết hạn trong lúc tải đi vào hộp thoại phiên hết hạn của F001 và không có popup lỗi; mọi lỗi tải khác (mạng, máy chủ, không có bản ghi) hiện popup lỗi (DEC-006)
- Popup lỗi gồm cả phần event lẫn phần Awards đã lỗi; Thử lại tải lại đúng các phần đó; Đóng chỉ ẩn popup (DEC-007)
- Khối event đi qua sáu trạng thái: Loading, Loaded, Refreshing, ErrorPopup, ErrorDismissed, RefreshErrorPopup; Loading, ErrorPopup, ErrorDismissed dành cho lúc chưa có dữ liệu; kéo để làm mới đưa Loaded về Refreshing và ErrorDismissed về Loading; Refreshing lỗi sang RefreshErrorPopup rồi Đóng thì về Loaded với dữ liệu cũ (SM-001)

## 6. Screens

| Screen Name | SCR### | What User Sees | What User Can Do |
|-------------|--------|-----------------|-------------------|
| Home | SCR002_Home | Header, hero ROOT FURTHER với đếm ngược cùng thời gian, địa điểm, ghi chú tường thuật; đoạn chủ đề; khối Awards (F004); khối Sun* Kudos; nút nổi; thanh tab dưới | Cuộn dọc; kéo xuống để tải lại; Đóng hoặc Thử lại ở popup lỗi; bấm các đích chưa có để thấy "Sắp ra mắt"; mở Profile tạm bằng tab Profile; đổi ngôn ngữ ở header (F002) |

Home thay thế Home tạm của F001; mã SCR002_Home được dùng lại khi promote, quyền sở hữu khung màn chuyển từ F001 sang feature này.

### User Journey

1. Sunner đăng nhập xong (hoặc mở app có phiên đã lưu) và vào Home; thấy header, hero ROOT FURTHER, đoạn chủ đề, khối Awards, khối Sun* Kudos, nút nổi và thanh tab dưới.
2. Trong lúc thông tin sự kiện đang tải, spinner thay cho ba ô đếm ngược và ba dòng thông tin; tải xong thì hiện ba ô đếm ngược, Thời gian, Địa điểm và ghi chú tường thuật.
3. Nếu tải lỗi, popup hiện ra với "Đóng" và "Thử lại". Bấm Thử lại để tải lại phần đã lỗi; bấm Đóng thì khối chưa có dữ liệu để trống kèm gợi ý "Kéo xuống để tải lại" (nếu đang làm mới mà lỗi thì dữ liệu cũ vẫn hiển thị), Sunner kéo xuống để thử lại.
4. Sunner cuộn xuống đọc đoạn chủ đề và khối Kudos.
5. Sunner bấm một đích chưa có (ví dụ ABOUT AWARD) và thấy thông báo "Sắp ra mắt", vẫn ở Home.
6. Sunner bấm tab Profile để sang Profile tạm; bấm tab "SAA 2025" hoặc Back ở đó để quay về Home, dữ liệu và vị trí cuộn vẫn như cũ.

## 7. User Stories

### US001 — View event overview
**Actor:** Sunner
**Goal:** Xem thời gian, địa điểm và nơi xem tường thuật của sự kiện SAA 2025 ngay khi vào Home.
**Business value:** Sunner biết ngay thông tin thực tế của sự kiện mà không phải hỏi ai.

**Acceptance Criteria:**
- [ ] Hero hiện dòng Thời gian, dòng Địa điểm và ghi chú tường thuật lấy từ bản ghi event.
- [ ] Ngày hiện theo UTC+7 dù múi giờ của máy khác, theo định dạng của ngôn ngữ đang chọn, không kèm giờ.
- [ ] Đổi ngôn ngữ thì ngày, địa điểm và ghi chú tường thuật đổi theo; thiếu bản dịch thì hiện bản VN.

### US002 — Follow the countdown
**Actor:** Sunner
**Goal:** Biết còn bao nhiêu ngày, giờ, phút tới khi sự kiện bắt đầu.
**Business value:** Tạo sự háo hức và nhắc Sunner chuẩn bị tham dự.

**Acceptance Criteria:**
- [ ] Ba ô DAYS / HOURS / MINUTES cập nhật mỗi phút mà không cần thao tác.
- [ ] Mỗi ô có ít nhất hai chữ số.
- [ ] Khi tới thời điểm bắt đầu, ba ô hiện 00 và nhãn "Coming soon" ẩn đi.

### US003 — Recover from data load failure
**Actor:** Sunner
**Goal:** Tải lại dữ liệu sự kiện khi lần tải thất bại.
**Business value:** Một lần mất mạng thoáng qua không làm Home mất hết ý nghĩa, Sunner tự khắc phục được.

**Acceptance Criteria:**
- [ ] Khi chưa có dữ liệu và đang tải, spinner thay cho ba ô đếm ngược và ba dòng thông tin; logo và "Coming soon" vẫn hiện. Khi đang làm mới với dữ liệu cũ, nội dung giữ nguyên và chỉ có chỉ báo kéo để làm mới.
- [ ] Khi lỗi, popup hiện với "Đóng" và "Thử lại"; nếu cả hai khối lỗi thì chỉ một popup và Thử lại chỉ tải lại phần đã lỗi.
- [ ] Sau khi Đóng, nếu chưa có dữ liệu thì ba ô hiện "--", ba dòng thông tin để trống và có gợi ý "Kéo xuống để tải lại"; nếu làm mới lỗi khi đang có dữ liệu thì dữ liệu cũ vẫn hiển thị, không trống, không gợi ý.
- [ ] Phiên hết hạn trong lúc tải đi vào hộp thoại phiên hết hạn, không có popup lỗi.

### US004 — Read theme and Kudos introduction
**Actor:** Sunner
**Goal:** Đọc ý nghĩa chủ đề Root Further và phần giới thiệu Sun* Kudos.
**Business value:** Sunner hiểu tinh thần SAA 2025 và biết có hoạt động Kudos mới.

**Acceptance Criteria:**
- [ ] Đoạn chủ đề và khối Kudos hiện đủ nội dung theo ngôn ngữ đang chọn.
- [ ] Hai nội dung này vẫn hiện khi không có mạng.

### US005 — See "Coming soon" for unbuilt destinations
**Actor:** Sunner
**Goal:** Biết một mục chưa có thay vì thấy app không phản hồi.
**Business value:** Tránh cảm giác app hỏng khi bấm vào mục chưa làm.

**Acceptance Criteria:**
- [ ] Mỗi đích chưa có (xem FR-401) cho ra thông báo "Sắp ra mắt" theo ngôn ngữ đang chọn.
- [ ] Sunner vẫn ở Home sau khi bấm.
- [ ] Bấm liên tiếp không tạo nhiều thông báo xếp chồng.

### US006 — Switch section from the bottom tab bar
**Actor:** Sunner
**Goal:** Chuyển giữa các mục chính bằng thanh tab dưới.
**Business value:** Sunner luôn thấy cấu trúc app và đi được tới Profile từ Home.

**Acceptance Criteria:**
- [ ] Tab "SAA 2025" luôn được tô là đang chọn trên Home và bấm vào không làm gì.
- [ ] Tab Profile mở màn Profile tạm; quay lại Home thì dữ liệu và vị trí cuộn như cũ.
- [ ] Tab Awards và Kudos cho ra "Sắp ra mắt".

### US007 — Refresh Home by pulling down
**Actor:** Sunner
**Goal:** Tải lại thông tin sự kiện và danh sách giải thưởng bằng cách kéo xuống.
**Business value:** Sunner cập nhật dữ liệu mới nhất mà không phải thoát và mở lại app.

**Acceptance Criteria:**
- [ ] Kéo xuống trên Home tải lại cả khối event lẫn khối Awards.
- [ ] Khi đang tải, kéo thêm không khởi động lần tải thứ hai.
- [ ] Khi đang làm mới, nội dung đang hiển thị giữ nguyên và chỉ có chỉ báo kéo để làm mới; làm mới lỗi thì giữ dữ liệu cũ.

## 8. Scenarios

### US001 — Happy Path
**Given** Sunner đã đăng nhập và có mạng, **When** Home mở ra, **Then** hero hiện Thời gian, Địa điểm và ghi chú tường thuật theo ngôn ngữ đang chọn.

### US001 — Error: Thiết bị đặt múi giờ khác UTC+7
**Given** múi giờ của máy là UTC-5 và thời điểm bắt đầu sự kiện là 00:00 ngày 26/12/2026 (UTC+7), **When** Home hiển thị ngày, **Then** ngày vẫn là ngày 26/12/2026 (VN), Dec 26, 2026 (EN) hoặc 2026年12月26日 (JA), không bị lệch sang ngày 25.

### US002 — Happy Path
**Given** Home đã tải xong event và thời điểm bắt đầu còn 24 ngày 3 giờ 15 phút nữa, **When** Sunner nhìn hero, **Then** ba ô hiện 24, 03 và 15; sau mỗi phút các ô tự cập nhật.

### US002 — Error: Đếm ngược về 0
**Given** Home đang mở và tới đúng thời điểm bắt đầu, **When** phút cuối trôi qua, **Then** ba ô hiện 00 và nhãn "Coming soon" ẩn đi, không hiện số âm.

### US003 — Happy Path
**Given** popup lỗi đang hiện vì khối event tải lỗi, **When** Sunner bấm Thử lại và lần tải này thành công, **Then** popup đóng, spinner hiện ngắn rồi khối event hiện nội dung đầy đủ.

### US003 — Error: Đóng popup khi chưa có dữ liệu
**Given** chưa có dữ liệu và popup lỗi đang hiện, **When** Sunner bấm Đóng, **Then** ba ô đếm ngược hiện "--", ba dòng thông tin để trống và gợi ý "Kéo xuống để tải lại" hiện tại khối đó; kéo xuống mà vẫn lỗi thì popup hiện lại.

### US003 — Error: Làm mới thất bại khi đang có dữ liệu
**Given** Home đang hiển thị dữ liệu đã tải, **When** Sunner kéo xuống để làm mới và lần tải thất bại, **Then** trong lúc tải nội dung giữ nguyên với chỉ báo kéo để làm mới, rồi popup lỗi hiện; sau khi Đóng dữ liệu cũ vẫn hiển thị, không có "--" và không có gợi ý.

### US003 — Error: Phiên hết hạn trong lúc tải
**Given** phiên đăng nhập đã bị thu hồi, **When** Home tải dữ liệu và máy chủ trả lỗi phiên hết hạn, **Then** hộp thoại phiên hết hạn của F001 hiện lên và không có popup lỗi tải.

### US004 — Happy Path
**Given** Sunner đang ở Home, **When** Sunner cuộn xuống, **Then** đoạn chủ đề Root Further và khối Sun* Kudos hiện đủ nội dung.

### US004 — Error: Không có mạng
**Given** máy không có mạng, **When** Home mở ra, **Then** đoạn chủ đề và khối Kudos vẫn hiện bình thường, chỉ phần event hiện popup lỗi.

### US005 — Happy Path
**Given** Sunner đang ở Home, **When** Sunner bấm ABOUT AWARD, **Then** thông báo "Sắp ra mắt" hiện lên và Sunner ở lại Home.

### US005 — Error: Bấm liên tiếp
**Given** thông báo "Sắp ra mắt" đang hiện, **When** Sunner bấm thêm một đích chưa có, **Then** vẫn chỉ có một thông báo trên màn hình, không xếp chồng.

### US006 — Happy Path
**Given** Sunner đang ở Home đã cuộn xuống giữa trang, **When** Sunner bấm tab Profile rồi bấm tab "SAA 2025", **Then** Home hiện lại đúng vị trí cuộn và dữ liệu cũ, không tải lại.

### US006 — Error: Bấm tab đang chọn
**Given** Sunner đang ở Home, **When** Sunner bấm tab "SAA 2025", **Then** không có gì thay đổi, không có thông báo, không tải lại.

### US007 — Happy Path
**Given** Sunner đang ở Home với dữ liệu đã tải, **When** Sunner kéo xuống, **Then** cả khối event lẫn khối Awards tải lại và hiện dữ liệu mới.

### US007 — Error: Kéo khi đang tải
**Given** một lần tải đang chạy, **When** Sunner kéo xuống thêm lần nữa, **Then** không có lần tải thứ hai được khởi động.

## 9. Edge Cases

| Scenario | What Happens | User-Facing Message |
|----------|--------------|----------------------|
| Mất mạng hoặc máy chủ lỗi khi tải event | Popup lỗi hiện; sau khi Đóng, ba ô "--", dòng thông tin trống, có gợi ý kéo xuống | "Không tải được dữ liệu. Vui lòng thử lại." (VN; EN/JA do agent soạn) |
| Cả event lẫn awards cùng lỗi | Chỉ một popup chung; Thử lại tải lại cả hai | "Không tải được dữ liệu. Vui lòng thử lại." |
| Chỉ một trong hai khối lỗi | Popup hiện; Thử lại chỉ tải lại khối lỗi | "Không tải được dữ liệu. Vui lòng thử lại." |
| Bảng event không có bản ghi | Xử lý như lỗi tải | "Không tải được dữ liệu. Vui lòng thử lại." |
| Máy chủ trả lỗi phiên hết hạn lúc tải | Chuyển vào hộp thoại phiên hết hạn của F001; không có popup lỗi | "Phiên đăng nhập của bạn đã hết hạn. Vui lòng đăng nhập lại." (hộp thoại của F001) |
| Đóng popup rồi lỗi mới xảy ra khi kéo để làm mới | Popup hiện lại | "Không tải được dữ liệu. Vui lòng thử lại." |
| Làm mới (kéo hoặc Thử lại) thất bại khi đang có dữ liệu | Giữ dữ liệu cũ; popup hiện; sau Đóng vẫn hiện dữ liệu cũ, không "--", không gợi ý | "Không tải được dữ liệu. Vui lòng thử lại." |
| Đang làm mới khi đã có dữ liệu | Chỉ có chỉ báo kéo để làm mới ở đầu trang; nội dung giữ nguyên | None — silent handling |
| Đếm ngược chạm 0 khi Home đang mở | Ba ô chuyển thành 00, nhãn "Coming soon" ẩn | None — thay đổi hiển thị, không có thông báo |
| Sự kiện đã qua từ trước khi mở Home | Ba ô hiện 00 ngay, nhãn "Coming soon" ẩn | None — thay đổi hiển thị, không có thông báo |
| Số ngày còn lại lớn hơn 99 | Ô DAYS hiện đủ số chữ số, không cắt | None — silent handling |
| Múi giờ của máy khác UTC+7 | Ngày sự kiện vẫn là ngày theo UTC+7 | None — silent handling |
| Đồng hồ máy sai hoặc bị chỉnh tay | Đếm ngược theo giờ của máy nên lệch theo | None — silent handling |
| Quay lại app sau thời gian dài ở nền | Không tải lại dữ liệu; đếm ngược tính lại từ giờ hiện tại | None — silent handling |
| Bấm Thử lại hoặc kéo xuống nhiều lần liên tiếp | Chỉ một lần tải chạy tại một thời điểm | None — silent handling |
| Bấm nhiều đích chưa có liên tiếp | Chỉ một thông báo "Sắp ra mắt" trên màn hình | "Sắp ra mắt" (VN; EN: "Coming soon"; JA do agent soạn) |
| Đổi ngôn ngữ khi thông báo "Sắp ra mắt" đang hiện | Thông báo giữ chữ cũ cho tới khi tự biến mất | "Sắp ra mắt" (chữ của ngôn ngữ lúc bấm) |
| Event thiếu bản dịch cho ngôn ngữ đang chọn | Dùng bản VN cho trường đó | None — silent handling |
| Back trên Home | Thoát app (do F001 xử lý) | None — silent handling |
| Người chưa đăng nhập cố đọc event | Không đọc được dữ liệu; app không cho vào Home khi chưa có phiên | None — người dùng bị đưa về Login |

## 10. Edge Behaviours to Verify

- **FR-001** → Bảng event có đúng một dòng với đủ thời điểm bắt đầu, địa điểm và ghi chú tường thuật cho cả VN, EN, JA.
- **FR-002** → Sau khi dựng backend, Home hiện đúng "Âu Cơ Art Center", ngày 26/12/2026 và ghi chú tường thuật bằng tiếng Việt.
- **FR-101** → Đăng nhập xong hoặc mở app có phiên đã lưu thì thấy Home trước tiên.
- **FR-102** → Bấm tab "SAA 2025" trên Home không đổi gì và không có thông báo.
- **FR-103** → Bấm tab Profile mở màn Profile tạm.
- **FR-104** → Back trên Home thoát app; Back trên Profile tạm về Home.
- **FR-201** → Hero có đủ logo, nhãn, ba ô, ba dòng thông tin và hai nút.
- **FR-202** → Chờ qua ranh giới một phút thì ô MINUTES giảm một; ngày và giờ đổi đúng khi tới ranh giới của chúng.
- **FR-203** → Với thời điểm bắt đầu đã qua, ba ô hiện 00 và không có nhãn "Coming soon".
- **FR-204** → Đổi múi giờ máy thì ngày hiển thị không đổi; ngày đúng định dạng của từng ngôn ngữ và không có giờ.
- **FR-205** → Đổi ngôn ngữ thì địa điểm và ghi chú đổi ngay; xoá một bản dịch thì hiện bản VN.
- **FR-206** → Khi chưa có dữ liệu và đang tải thấy spinner thay ba ô và ba dòng, khi đang làm mới với dữ liệu cũ thì nội dung giữ nguyên; khi lỗi thấy popup có Đóng và Thử lại; cả hai khối lỗi thì chỉ một popup và Thử lại chỉ tải lại phần lỗi.
- **FR-207** → Đoạn chủ đề hiện đủ và đúng ngôn ngữ đang chọn.
- **FR-208** → Khối Kudos hiện đủ năm thành phần: nhãn, tiêu đề, banner, "ĐIỂM MỚI CỦA SAA 2025" cùng đoạn mô tả, nút Chi tiết.
- **FR-209** → Header có logo, ô ngôn ngữ, tìm kiếm, chuông; cuộn đi cùng nội dung; không có chấm đỏ.
- **FR-210** → Khối Awards của F004 nằm giữa đoạn chủ đề và khối Kudos.
- **FR-211** → Nút nổi vẫn thấy khi cuộn tới đầu và cuối trang Home; không có trên Profile tạm.
- **FR-212** → Thanh tab dưới cố định và đủ bốn tab.
- **FR-213** → Chuyển Home sang Profile rồi về thì dữ liệu và vị trí cuộn giữ nguyên, không tải lại; quay lại app từ nền không tải lại.
- **FR-214** → Khi máy chủ báo phiên hết hạn lúc tải thì hiện hộp thoại phiên hết hạn và không có popup lỗi.
- **FR-215** → Chưa có dữ liệu: sau khi Đóng popup, ba ô hiện "--", dòng thông tin trống và có gợi ý "Kéo xuống để tải lại"; đang có dữ liệu cũ: sau khi Đóng vẫn thấy dữ liệu cũ, không "--", không gợi ý; lỗi mới thì popup hiện lại.
- **FR-401** → Từng đích chưa có trong danh sách đều cho ra "Sắp ra mắt" và không rời Home.
- **FR-402** → Bấm nhanh nhiều lần chỉ thấy một thông báo; đổi ngôn ngữ khi đang hiện thì chữ thông báo không đổi.
- **FR-403** → Kéo xuống trên Home tải lại cả khối event lẫn khối Awards, nội dung đang hiển thị giữ nguyên trong lúc tải.
- **FR-601** → Người chưa đăng nhập không đọc được bản ghi event; người đã đăng nhập thử ghi thì bị từ chối.

## 11. Risks & Known Issues

| ID | Type | Description | Impact | Status |
|----|------|--------------|--------|--------|
| RISK-01 | risk | Đếm ngược tính theo đồng hồ của máy nên máy chỉnh sai giờ sẽ ra số sai | Sunner có thể thấy số ngày giờ lệch so với thực tế | [EXPECTED] |
| RISK-02 | risk | Đoạn mô tả Kudos trong thiết kế ghi "tháng 11/2025", lệch so với sự kiện 26/12/2026; đã quyết giữ nguyên văn | Nội dung hiển thị có thể đã lỗi thời | confirmed |
| RISK-03 | risk | Dữ liệu thiết kế MoMorph nhập từ V1 và chưa đồng bộ lại với Figma | Bố cục hoặc chữ có thể khác bản Figma hiện hành | [UNVERIFIED] |
| RISK-04 | risk | Bản EN/JA của chữ tĩnh, thông báo, gợi ý và dữ liệu event do agent soạn, chưa qua người bản ngữ | Có thể sai sắc thái hoặc từ ngữ | [EXPECTED] |

## 12. Dependencies

| Dependency | Type | Why this feature needs it | Evidence |
|------------|------|-----------------------------|----------|
| F001_SunnerAuthentication | feature | Sở hữu lớp vỏ đã đăng nhập, trạng thái tab đang chọn, nút Back, Profile tạm cho tab Profile, kiểm tra phiên khi quay lại foreground và hộp thoại phiên hết hạn mà lỗi phiên lúc tải đi vào | FR-101, FR-103, FR-104, FR-214 |
| F002_DisplayLanguage | feature | Cung cấp ô chọn ngôn ngữ trong header và ngôn ngữ đang dùng để chọn chữ hiển thị | FR-205, FR-209 |
| F004_AwardCatalog | feature | Cung cấp khối Awards đặt trong khung Home và đưa trạng thái tải của mình vào popup lỗi chung; được tải lại cùng lúc khi kéo để làm mới | FR-206, FR-210, FR-403 |
| Supabase local (backend) | infrastructure | Chứa bảng event và quyền chỉ đọc cho người đã đăng nhập | FR-001, FR-601 |
| Hình ảnh thiết kế (logo SAA, ROOT FURTHER, banner KUDOS, ảnh nền hero) | data | Xuất từ Figma và đóng gói trong app; app không tải ảnh từ mạng | FR-201, FR-208, FR-209 |

## 13. Configuration

```text
EVENT_START_TIME = 2026-12-26 00:00 (UTC+7)   # thời điểm bắt đầu sự kiện, dữ liệu mẫu trong bản ghi event
DISPLAY_TIME_ZONE = UTC+7                      # múi giờ cố định để xác định ngày sự kiện
COUNTDOWN_UNITS = DAYS, HOURS, MINUTES         # không hiển thị giây; cập nhật mỗi phút
```
