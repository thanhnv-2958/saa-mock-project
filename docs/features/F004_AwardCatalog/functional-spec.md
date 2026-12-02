---
status: draft
authored_by: takumi
created: 2026-12-02
lang: vi
---

**Priority**: P1
**Type**: mixed

## 1. Overview

**Problem:** Sunner mở Home của SAA 2025 muốn nắm ngay hệ thống giải thưởng của sự kiện (có những giải nào, mỗi giải vinh danh ai) mà không phải tìm ở nơi khác.
**Solution:** Một vùng "Hệ thống giải thưởng" trên Home gồm header và danh sách thẻ cuộn ngang; mỗi thẻ có ảnh, tên, mô tả (cắt 3 dòng) và link "Chi tiết". Nội dung lấy từ Supabase một lần khi vào app đã đăng nhập, hiện theo ngôn ngữ đang chọn; lỗi tải báo bằng popup chung của Home, danh sách rỗng báo ngay trong vùng.
**Scope:** 6 giải thưởng seed sẵn (Top Talent, Top Project, Top Project Leader, Best Manager, Signature 2025 - Creator, MVP); tên và mô tả ba ngôn ngữ; ảnh đóng gói trong app theo image key; trạng thái tải, lỗi, thử lại, rỗng; gợi ý "Kéo xuống để tải lại" sau khi đóng popup lỗi; "Chi tiết" hiện snackbar "Sắp ra mắt"; quyền đọc cho người đã đăng nhập.
**Non-Scope:** Khung màn Home, header, tab dưới, thao tác kéo để làm mới, popup lỗi chung và cơ chế snackbar dùng chung (F003_HomeEventOverview); lớp vỏ đã đăng nhập, lệnh tải đầu tiên và xử lý lỗi 401 (F001_SunnerAuthentication); chọn ngôn ngữ (F002_DisplayLanguage); màn Award Detail (chưa làm); số lượng giải và giá trị giải (không lưu, thêm cùng màn Award Detail); nội dung Kudos; bộ nhớ đệm offline; tagline ngắn của web Homepage.

**Actors**

| Actor | Description | Primary goal |
|-------|--------------|---------------|
| Sunner đã đăng nhập | Nhân viên Sun* đã vào được Home | Xem nhanh các giải của SAA 2025 bằng ngôn ngữ mình chọn |

## 2. Functional Capabilities

| ID | Capability | What the user can do | User Stories | Requirements | Business Rules | Screens |
|----|------------|------------------------|-----------------|---------------|-------------------|---------|
| CAP-01 | Duyệt hệ thống giải thưởng trên Home | Xem danh sách thẻ giải theo ngôn ngữ đang chọn, thấy trạng thái tải/lỗi/rỗng và tải lại được, bấm "Chi tiết" để biết tính năng sắp ra mắt | US001, US002, US003 | FR-001, FR-002, FR-003, FR-101, FR-201, FR-202, FR-203, FR-204, FR-205, FR-206, FR-207, FR-401, FR-402, FR-403, FR-404, FR-405, FR-406, FR-407, FR-601, FR-602 | BR-001, BR-002, BR-003, BR-004, DEC-001, SM-001 | SCR002/REG002 |

**Single-capability rationale:** US001, US002 và US003 cùng phục vụ một kết quả duy nhất là Sunner nắm được hệ thống giải thưởng ngay trên Home, theo ngôn ngữ mình chọn.

## 3. Open Decisions

| D### | Decision | Default proposal | Rationale | Blocks work |
|------|----------|-------------------|-----------|--------------|
| D001 | Khi nào tải lại danh sách giải | **Đã chốt** (clarifications.md, Session 2026-12-02 spec gaps): tải một lần khi vào lớp vỏ đã đăng nhập (sau đăng nhập hoặc mở app); tải lại khi kéo để làm mới trên Home (F003 sở hữu thao tác, tải lại cả hai khối) hoặc khi bấm Thử lại; chuyển tab Home ↔ Profile giữ dữ liệu và vị trí cuộn; không tải lại khi app về foreground | Đơn giản, khớp "không cache offline"; dữ liệu giải gần như không đổi | no |
| D002 | Cách báo lỗi tải giải thưởng | **Đã chốt** (cùng phiên): popup có "Đóng" và "Thử lại" do F003 sở hữu, gộp một popup khi cả event và giải thưởng cùng lỗi; Thử lại chỉ tải lại phần lỗi; lời nhắn VN "Không tải được dữ liệu. Vui lòng thử lại." (EN/JA agent soạn). Sau "Đóng", vùng danh sách rỗng kèm gợi ý nhỏ "Kéo xuống để tải lại" (VN/EN/JA). Danh sách rỗng không phải lỗi, hiện "Chưa có giải thưởng" ngay trong vùng | Một popup chung giữ giao diện nhất quán giữa hai khối; gợi ý cho biết cách tải lại sau khi đóng | no |
| D003 | Nhãn trợ năng (TalkBack) của link "Chi tiết ↗" | **Đã chốt** (cùng phiên): đọc "Chi tiết" kèm tên giải, ví dụ "Chi tiết Top Talent" | Nhiều link "Chi tiết" giống nhau trên cùng một màn nên cần tên giải để phân biệt | no |
| D004 | Bản EN/JA của tên, mô tả giải và các chuỗi mới (lỗi, gợi ý, "Chưa có giải thưởng", "Sắp ra mắt") chưa có người bản ngữ duyệt | Dùng bản agent soạn; các dòng seed EN/JA mang chú thích SQL "pending native review" | Đã chốt trong clarifications; chưa phải bản cuối | no |
| D005 | Kéo để làm mới lỗi khi danh sách đang có dữ liệu thì hiện gì | **Đã chốt** (clarifications.md, câu hỏi Pull-to-refresh fails while data is already shown): giữ dữ liệu cũ; trong lúc làm mới chỉ có chỉ báo kéo để làm mới ở đầu trang, danh sách vẫn hiện; lỗi thì popup "Đóng"/"Thử lại" hiện; sau "Đóng" danh sách cũ vẫn ở đó, không trạng thái rỗng, không gợi ý. Trạng thái rỗng kèm "Kéo xuống để tải lại" chỉ áp dụng khi chưa có dữ liệu | Không làm mất thứ người dùng đang xem chỉ vì một lần tải lại lỗi | no |

## 4. Requirements

### Foundation (0xx)

- **FR-001** Dữ liệu giải thưởng nằm trong bảng `awards` của Supabase; mỗi giải lưu tên và mô tả bằng VN, EN, JA, image key và thứ tự hiển thị.
- **FR-002** Dữ liệu seed gồm đúng 6 giải theo thứ tự Top Talent, Top Project, Top Project Leader, Best Manager, Signature 2025 - Creator, MVP; tên và mô tả VN lấy nguyên văn từ Figma (tên giải thứ 6 giữ như màn Figma, "MVP (Most Valuable Person)"); bản EN/JA do agent soạn, mang chú thích SQL "pending native review".
- **FR-003** Số lượng giải và giá trị giải không được lưu hay hiển thị trên Home.

### Navigation (1xx)

- **FR-101** Vùng giải thưởng nằm trên Home, giữa đoạn giới thiệu Root Further và khối Kudos; dữ liệu đã được tải khi Sunner vào app đã đăng nhập nên không phải đi đâu thêm để thấy nó.

### Home — vùng Awards (2xx)

- **FR-201** Header vùng hiện nhãn "Sun* Annual Awards 2025" và tiêu đề "Hệ thống giải thưởng" dưới dạng chữ tĩnh chỉ để đọc, luôn hiện kể cả khi đang tải hay lỗi.
- **FR-202** Các thẻ xếp thành danh sách cuộn ngang, vuốt trái/phải để xem, theo đúng thứ tự hiển thị của dữ liệu.
- **FR-203** Mỗi thẻ gồm ảnh giải, tên giải, mô tả đầy đủ bị cắt ở dòng thứ 3 kèm dấu "…" khi dài hơn, và link "Chi tiết ↗".
- **FR-204** Ảnh của thẻ là ảnh đóng gói sẵn trong app, tra theo image key; key không nhận ra thì dùng nền giải thưởng chung.
- **FR-205** Tên và mô tả hiện theo ngôn ngữ đang chọn; trường nào thiếu bản dịch thì dùng bản VN của trường đó.
- **FR-206** Khi chưa có dữ liệu mà tải lỗi, sau khi đóng popup vùng danh sách vẫn rỗng và hiện gợi ý nhỏ "Kéo xuống để tải lại" bằng ngôn ngữ đang chọn; khi đã có dữ liệu thì không có trạng thái rỗng và không có gợi ý.
- **FR-207** TalkBack đọc link "Chi tiết ↗" là "Chi tiết" kèm tên giải đang hiển thị.

### Interaction (4xx)

- **FR-401** Bấm "Chi tiết" trên một thẻ thì hiện snackbar "Sắp ra mắt" (bản địa hoá) và vẫn ở Home.
- **FR-402** Trong lúc tải, vùng danh sách hiện spinner.
- **FR-403** Khi tải lỗi, popup chung của Home (do F003 sở hữu) hiện với nút "Đóng" và "Thử lại"; bấm "Thử lại" chỉ tải lại phần giải thưởng khi chính phần này lỗi.
- **FR-404** Khi không có giải nào, vùng danh sách hiện dòng "Chưa có giải thưởng" ngay trong vùng; đây không phải lỗi nên không có popup.
- **FR-405** Không có bộ nhớ đệm offline: dữ liệu giải luôn lấy từ Supabase và chỉ giữ trong bộ nhớ lúc app chạy; mất mạng ở lần tải thì báo lỗi.
- **FR-406** Đổi ngôn ngữ thì mọi thẻ hiện lại ngay bằng ngôn ngữ mới, không tải lại dữ liệu.
- **FR-407** Danh sách tải một lần khi vào app đã đăng nhập, tải lại khi kéo để làm mới trên Home hoặc khi bấm "Thử lại"; chuyển tab Home và Profile giữ nguyên dữ liệu và vị trí cuộn; không tải lại khi app về foreground. Khi kéo để làm mới lúc đã có dữ liệu, danh sách cũ vẫn hiện, chỉ có chỉ báo kéo để làm mới ở đầu trang; tải lại lỗi thì vẫn giữ danh sách cũ.

### Security (6xx)

- **FR-601** Chỉ người đã đăng nhập đọc được dữ liệu giải thưởng; người chưa đăng nhập đọc được 0 dòng và không ai ghi được qua API.
- **FR-602** Khi Supabase trả 401 lúc tải giải thưởng và app xác nhận phiên bị từ chối (F001 FR-108), không hiện popup lỗi và vùng không hiện lỗi riêng; luồng chuyển cho hộp thoại phiên hết hạn của F001. Chưa xác nhận thì là lỗi tải thường (popup Đóng / Thử lại).

## 5. Business Rules

- Mỗi trường (tên, mô tả) lấy theo ngôn ngữ đang chọn; trống hoặc thiếu thì lấy bản VN của đúng trường đó (BR-001)
- Ảnh tra theo image key trong ánh xạ có sẵn trong app; key không có trong ánh xạ thì dùng nền giải thưởng chung (BR-002)
- Thẻ xếp theo thứ tự hiển thị tăng dần của dữ liệu, app không tự sắp lại (BR-003)
- Dữ liệu giải chỉ đọc: người đã đăng nhập đọc được, người chưa đăng nhập đọc 0 dòng, không vai trò nào ghi được qua API (BR-004)
- Vùng danh sách hiện spinner khi tải, danh sách thẻ khi có giải, "Chưa có giải thưởng" khi rỗng, vùng rỗng khi lỗi (kèm gợi ý "Kéo xuống để tải lại" sau khi đóng popup) và không hiện gì thêm khi 401; header luôn hiện (DEC-001)
- Việc tải danh sách đi qua các trạng thái: đang tải, có giải, rỗng, lỗi, lỗi đã đóng popup, đang làm mới (đã có dữ liệu), làm mới lỗi, phiên bị từ chối; từ lỗi chỉ tải lại khi bấm "Thử lại" hoặc kéo để làm mới, còn khi đã có dữ liệu thì dữ liệu cũ luôn được giữ (SM-001)

## 6. Screens

| Screen Name | SCR### | What User Sees | What User Can Do |
|-------------|--------|-----------------|-------------------|
| Home — vùng Awards (khung màn thuộc F003_HomeEventOverview) | SCR002/REG002 | Header "Sun* Annual Awards 2025" / "Hệ thống giải thưởng", rồi danh sách thẻ giải cuộn ngang; mỗi thẻ có ảnh, tên, mô tả cắt 3 dòng và "Chi tiết ↗"; hoặc spinner, dòng "Chưa có giải thưởng", hoặc (chỉ khi chưa có dữ liệu) vùng rỗng kèm gợi ý "Kéo xuống để tải lại" sau khi đóng popup lỗi | Vuốt ngang xem các thẻ; bấm "Chi tiết ↗" thì thấy snackbar "Sắp ra mắt"; kéo để làm mới Home (thao tác của F003) |

Vùng gồm hai phần theo thiết kế MoMorph Home: header vùng (mục 4.1, chỉ để đọc) và danh sách thẻ cuộn ngang (mục 4.2). Popup lỗi do F003 hiện chứ không nằm trong vùng. Không mô tả giá trị hình ảnh ở đây; so khớp hình ảnh với Figma do tester thực hiện.

### User Journey

1. Sunner đăng nhập xong (hoặc mở app khi còn phiên); app tải danh sách giải một lần ở nền.
2. Sunner ở Home, cuộn xuống phần "Hệ thống giải thưởng", dưới đoạn giới thiệu Root Further. Nếu dữ liệu còn đang tải thì vùng danh sách hiện spinner; header vẫn hiện.
3. Tải xong, Sunner thấy các thẻ Top Talent, Top Project, Top Project Leader… và vuốt ngang xem tiếp tới MVP.
4. Sunner đổi ngôn ngữ ở header Home — tên và mô tả các thẻ đổi theo ngay.
5. Sunner bấm "Chi tiết ↗" trên một thẻ — snackbar "Sắp ra mắt" hiện lên, Sunner vẫn ở Home.
6. Sunner sang tab Profile rồi quay lại Home — danh sách và vị trí cuộn vẫn như cũ, không tải lại.
7. Nếu tải lỗi, popup chung hiện với "Đóng" và "Thử lại". Bấm "Thử lại" thì vùng quay lại đang tải; bấm "Đóng" thì vùng giữ trống kèm gợi ý "Kéo xuống để tải lại", và Sunner kéo Home xuống để tải lại.

## 7. User Stories

### US001_BrowseAwardCatalog — Xem hệ thống giải thưởng trên Home

**Actor:** Sunner đã đăng nhập
**Goal:** Xem danh sách các giải của SAA 2025 ngay trên Home, bằng ngôn ngữ mình đã chọn.
**Business value:** Sunner hiểu sự kiện trao những giải nào mà không phải tìm ở nơi khác.

**Acceptance Criteria:**
- [ ] Vùng giải thưởng nằm giữa đoạn Root Further và khối Kudos, có header "Sun* Annual Awards 2025" và "Hệ thống giải thưởng".
- [ ] Có đúng 6 thẻ theo thứ tự Top Talent, Top Project, Top Project Leader, Best Manager, Signature 2025 - Creator, MVP; vuốt ngang xem được hết.
- [ ] Mỗi thẻ có ảnh, tên, mô tả cắt 3 dòng kèm "…" khi dài hơn, và "Chi tiết ↗".
- [ ] Đổi ngôn ngữ thì tên và mô tả đổi theo ngay; trường thiếu bản dịch hiện bản VN.
- [ ] Thẻ có image key lạ vẫn hiện, với nền giải thưởng chung.
- [ ] TalkBack đọc mỗi link là "Chi tiết" kèm tên giải.

### US002_SeeAwardListState — Thấy trạng thái tải danh sách giải

**Actor:** Sunner đã đăng nhập
**Goal:** Biết danh sách giải đang tải, tải lỗi, hay chưa có giải, và tải lại được khi lỗi.
**Business value:** Sunner không phải đoán một vùng trống là lỗi hay là chưa có dữ liệu.

**Acceptance Criteria:**
- [ ] Đang tải thì vùng danh sách hiện spinner, header vẫn hiện.
- [ ] Tải lỗi thì popup chung hiện với "Đóng" và "Thử lại"; "Thử lại" chỉ tải lại phần giải thưởng khi phần này lỗi.
- [ ] Khi chưa có dữ liệu, sau "Đóng" vùng danh sách rỗng kèm gợi ý "Kéo xuống để tải lại"; kéo để làm mới thì tải lại.
- [ ] Khi đã có danh sách, kéo để làm mới giữ nguyên danh sách cũ (chỉ có chỉ báo kéo để làm mới); nếu lỗi thì popup hiện và sau "Đóng" danh sách cũ vẫn hiện, không rỗng, không gợi ý.
- [ ] Không có giải nào thì hiện "Chưa có giải thưởng" trong vùng, không popup.
- [ ] Nếu Supabase từ chối vì phiên hết hạn thì chỉ hiện hộp thoại phiên hết hạn của F001, không popup lỗi.
- [ ] Chuyển tab Home và Profile không làm tải lại; không có dữ liệu lưu offline.

### US003_OpenAwardDetailTeaser — Bấm "Chi tiết" trên thẻ giải

**Actor:** Sunner đã đăng nhập
**Goal:** Bấm "Chi tiết" để xem thêm về một giải.
**Business value:** Sunner biết màn chi tiết sắp có, không tưởng app bị treo.

**Acceptance Criteria:**
- [ ] Bấm "Chi tiết ↗" trên bất kỳ thẻ nào thì hiện snackbar "Sắp ra mắt" bằng ngôn ngữ đang chọn.
- [ ] Vẫn ở Home, không chuyển màn.
- [ ] Bấm liên tiếp không xếp chồng nhiều snackbar.

## 8. Scenarios

### US001_BrowseAwardCatalog — Happy Path

**Given** Sunner đã đăng nhập và Home đang ở VN, **When** Sunner tới Home sau khi dữ liệu tải xong, **Then** vùng giải thưởng hiện 6 thẻ theo thứ tự seed, mỗi thẻ có ảnh, tên, mô tả cắt 3 dòng và "Chi tiết ↗".

### US001_BrowseAwardCatalog — Error: thiếu bản dịch của một trường

**Given** một giải thiếu mô tả bản EN, **When** Sunner đổi ngôn ngữ sang EN, **Then** tên giải hiện bằng EN còn mô tả của giải đó hiện bằng VN, không có chỗ trống.

### US002_SeeAwardListState — Happy Path

**Given** Sunner vào app đã đăng nhập khi mạng bình thường, **When** dữ liệu đang tải, **Then** vùng danh sách hiện spinner rồi chuyển thành danh sách thẻ khi tải xong.

### US002_SeeAwardListState — Error: tải lần đầu lỗi, đóng popup rồi kéo để làm mới

**Given** lần tải đầu giải thưởng lỗi (chưa có dữ liệu) nên popup chung hiện với "Đóng" và "Thử lại", **When** Sunner bấm "Đóng", **Then** popup tắt và vùng danh sách trống kèm "Kéo xuống để tải lại"; khi mạng có lại và Sunner kéo Home xuống, vùng hiện spinner rồi danh sách thẻ.

### US002_SeeAwardListState — Error: kéo để làm mới lỗi khi đã có dữ liệu

**Given** danh sách đang hiện 6 thẻ, **When** Sunner kéo để làm mới và lần tải lỗi rồi bấm "Đóng" trên popup, **Then** trong lúc tải 6 thẻ vẫn hiện, và sau "Đóng" 6 thẻ cũ vẫn ở đó, không trạng thái rỗng, không gợi ý.

### US002_SeeAwardListState — Error: tải lỗi rồi bấm Thử lại

**Given** popup lỗi đang hiện chỉ vì phần giải thưởng lỗi, **When** mạng có lại và Sunner bấm "Thử lại", **Then** chỉ phần giải thưởng tải lại và hiện danh sách thẻ.

### US002_SeeAwardListState — Error: chưa có giải nào

**Given** dữ liệu giải thưởng đang trống, **When** tải xong, **Then** vùng hiện "Chưa có giải thưởng", không có popup.

### US002_SeeAwardListState — Error: phiên hết hạn

**Given** phiên đã hết hạn, **When** Supabase trả 401 lúc tải giải thưởng, **Then** chỉ hộp thoại phiên hết hạn của F001 hiện lên và popup lỗi không hiện.

### US003_OpenAwardDetailTeaser — Happy Path

**Given** danh sách thẻ đã hiện, **When** Sunner bấm "Chi tiết ↗" trên thẻ Top Project, **Then** snackbar "Sắp ra mắt" hiện lên và Sunner vẫn ở Home.

### US003_OpenAwardDetailTeaser — Error: bấm liên tiếp

**Given** snackbar "Sắp ra mắt" đang hiện, **When** Sunner bấm "Chi tiết ↗" thêm vài lần, **Then** vẫn chỉ có một snackbar, không xếp chồng.

## 9. Edge Cases

| Scenario | What Happens | User-Facing Message |
|----------|--------------|----------------------|
| Mất mạng hoặc máy chủ lỗi khi tải | Popup chung của Home hiện; vùng danh sách trống; header và các phần khác của Home vẫn hiện | "Không tải được dữ liệu. Vui lòng thử lại." kèm "Đóng" và "Thử lại" |
| Sunner bấm "Đóng" trên popup lỗi của lần tải đầu (chưa có dữ liệu) | Popup tắt; vùng danh sách trống kèm gợi ý | "Kéo xuống để tải lại" |
| Bảng giải thưởng không có dòng nào | Vùng danh sách hiện trạng thái rỗng, không popup | "Chưa có giải thưởng" |
| Supabase trả 401 lúc tải | Phiên xác nhận bị từ chối: không popup, không lỗi riêng, F001 hiện hộp thoại phiên hết hạn. Chưa xác nhận: popup lỗi thường | Hộp thoại phiên hết hạn của F001 |
| Cả event và giải thưởng cùng lỗi | Một popup chung; "Thử lại" chỉ tải lại phần lỗi | "Không tải được dữ liệu. Vui lòng thử lại." |
| Kéo để làm mới hoặc bấm "Thử lại" khi đang tải | Bỏ qua, không sinh thêm lần tải | "None — silent handling" |
| Chuyển tab Home ↔ Profile hoặc app về foreground | Không tải lại; dữ liệu và vị trí cuộn giữ nguyên | "None — silent handling" |
| Một giải thiếu tên hoặc mô tả ở ngôn ngữ đang chọn | Trường thiếu dùng bản VN, trường còn lại vẫn theo ngôn ngữ đang chọn | "None — silent handling" |
| Image key không có trong app (hoặc để trống) | Thẻ dùng nền giải thưởng chung | "None — silent handling" |
| Mô tả dài hơn 3 dòng, hoặc ngắn hơn 3 dòng | Dài thì cắt ở dòng 3 kèm "…"; ngắn thì hiện đủ, không thêm "…" | "None — silent handling" |
| Đổi ngôn ngữ khi đang tải hoặc đang lỗi | Chữ tĩnh, popup và gợi ý đổi ngay; tải xong thì thẻ theo ngôn ngữ đang chọn | Chữ hiện bằng ngôn ngữ vừa chọn |
| Bấm "Chi tiết ↗" liên tiếp | Một snackbar, không xếp chồng; vẫn ở Home | "Sắp ra mắt" |
| Kéo để làm mới khi đang có dữ liệu | Danh sách cũ vẫn hiện trong lúc làm mới, chỉ có chỉ báo kéo để làm mới ở đầu trang | "None — silent handling" |
| Kéo để làm mới lỗi khi đang có dữ liệu | Popup hiện; danh sách cũ vẫn hiện; sau "Đóng" vẫn là danh sách cũ, không trạng thái rỗng, không gợi ý | "Không tải được dữ liệu. Vui lòng thử lại." |

## 10. Edge Behaviours to Verify

- **FR-001** → Dữ liệu giải có tên và mô tả đủ ba ngôn ngữ, image key và thứ tự.
- **FR-002** → Có đúng 6 giải theo thứ tự quy định; tên và mô tả VN trùng văn bản Figma (không còn khoảng trắng thừa); dòng seed EN/JA có chú thích "pending native review".
- **FR-003** → Không có chỗ nào trên Home hiện số lượng hay giá trị giải.
- **FR-101** → Vùng giải thưởng nằm giữa đoạn Root Further và khối Kudos; vào Home thì dữ liệu đã sẵn hoặc đang tải.
- **FR-201** → Header vùng luôn hiện, kể cả khi đang tải hay lỗi, và không bấm được.
- **FR-202** → Vuốt ngang xem được cả 6 thẻ theo đúng thứ tự.
- **FR-203** → Mô tả dài bị cắt đúng 3 dòng kèm "…"; mô tả ngắn hiện đủ.
- **FR-204** → Mỗi giải hiện đúng ảnh của mình; key lạ hiện nền chung.
- **FR-205** → Chuyển VN/EN/JA thì tên và mô tả đổi đúng; trường thiếu hiện bản VN.
- **FR-206** → Sau "Đóng" popup lỗi của lần tải đầu, thấy "Kéo xuống để tải lại" ở vùng giải thưởng bằng đúng ngôn ngữ đang chọn; sau "Đóng" lỗi làm mới khi đã có dữ liệu thì không thấy gợi ý.
- **FR-207** → TalkBack đọc link là "Chi tiết" kèm tên giải.
- **FR-401** → Bấm "Chi tiết ↗" thì hiện "Sắp ra mắt" và vẫn ở Home.
- **FR-402** → Trong lúc tải thấy spinner ở vùng danh sách.
- **FR-403** → Tải lỗi thì popup chung hiện với "Đóng" và "Thử lại"; "Thử lại" chỉ tải lại phần giải thưởng khi phần này lỗi.
- **FR-404** → Dữ liệu trống thì thấy "Chưa có giải thưởng" trong vùng, không popup.
- **FR-405** → Mất mạng ở lần tải thì thấy lỗi, không thấy dữ liệu cũ từ lần chạy trước.
- **FR-406** → Đổi ngôn ngữ thì thẻ đổi ngay, không có spinner.
- **FR-407** → Chỉ tải khi vào app đã đăng nhập, khi kéo để làm mới, khi bấm "Thử lại"; chuyển tab và về foreground không tải lại; làm mới lúc đã có dữ liệu thì danh sách cũ không biến mất, kể cả khi lỗi.
- **FR-601** → Chưa đăng nhập thì đọc được 0 dòng; người đã đăng nhập không thêm/sửa/xoá được qua API.
- **FR-602** → Khi 401 lúc tải chỉ thấy hộp thoại phiên hết hạn của F001, không popup lỗi.

## 11. Risks & Known Issues

| ID | Type | Description | Impact | Status |
|----|------|--------------|--------|--------|
| RISK-01 | risk | Bản EN/JA của tên, mô tả giải và chuỗi mới do agent soạn, chưa có người bản ngữ duyệt (xem D004) | Người dùng EN/JA có thể thấy câu chữ chưa tự nhiên | [UNVERIFIED] |
| RISK-02 | risk | Dữ liệu Figma nhập từ MoMorph V1, chưa đối chiếu lại với khung Figma hiện tại; tên và mô tả lấy từ nhiều màn khác nhau | Chữ hoặc ảnh trong app có thể lệch thiết kế mới nhất | [UNVERIFIED] |
| RISK-03 | risk | Khung Home iOS chỉ vẽ 3 thẻ (Top Talent, Top Project, Top Project Leader, thẻ thứ 3 bị cắt); 3 thẻ còn lại dùng cùng component nhưng chưa có hình thiết kế riêng cho khung Home | Thẻ Best Manager, Signature, MVP có thể lệch chút so với kỳ vọng của designer | [INFERRED] |
| RISK-04 | risk | Chữ EN/JA dài hoặc ngắn hơn VN nên chỗ cắt 3 dòng khác nhau giữa các ngôn ngữ | Thẻ có thể cao thấp khác nhau hoặc lệch bố cục khi đổi ngôn ngữ | [INFERRED] |
| RISK-05 | risk | Tên giải thứ 6 giữ đúng như Figma là "MVP (Most Valuable Person)", dài hơn các tên còn lại; clarifications chỉ gọi tắt "MVP" | Tên có thể xuống dòng hoặc chiếm nhiều chỗ hơn trên thẻ | [INFERRED] |

## 12. Dependencies

| Dependency | Type | Why this feature needs it | Evidence |
|------------|------|-----------------------------|----------|
| F003_HomeEventOverview | feature | Giữ khung màn Home chứa vùng Awards, thao tác kéo để làm mới, popup lỗi chung (đọc trạng thái tải của F004) và cơ chế snackbar "Sắp ra mắt" dùng chung | SCR002_Home, FR-101, FR-403, FR-407, FR-401 |
| F002_DisplayLanguage | feature | Cung cấp ngôn ngữ đang chọn và chuỗi tĩnh VN/EN/JA (header vùng, gợi ý, "Chưa có giải thưởng", "Sắp ra mắt") | FR-205, FR-206, FR-406 |
| F001_SunnerAuthentication | feature | Giữ lớp vỏ đã đăng nhập (phát lệnh tải đầu tiên, giữ dữ liệu khi chuyển tab) và xử lý 401 bằng hộp thoại phiên hết hạn; quyền đọc dữ liệu giải gắn với phiên | FR-407, FR-601, FR-602 |
| Supabase local stack | infrastructure | Lưu bảng giải thưởng, chính sách chỉ đọc và dữ liệu seed | FR-001, FR-002, FR-601 |
| Văn bản giải thưởng từ Figma (award-texts-from-figma.md) | data | Nguồn nguyên văn tên và mô tả VN của 6 giải | FR-002 |
| Ảnh giải thưởng xuất từ Figma vào app | data | Mỗi image key cần một ảnh có sẵn trong app, cộng một nền chung | FR-204, BR-002 |

## 13. Configuration

```text
FALLBACK_LANGUAGE = VN            # ngôn ngữ dùng khi thiếu bản dịch của một trường
DESCRIPTION_MAX_LINES = 3         # mô tả giải bị cắt sau số dòng này, kèm "…"
SEEDED_AWARD_COUNT = 6            # số giải seed sẵn, theo thứ tự quy định ở FR-002
```
