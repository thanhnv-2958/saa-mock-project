---
status: draft
authored_by: takumi
created: 2026-12-09
lang: vi
---

**Priority**: P0
**Type**: mixed

## 1. Overview

**Problem:** Sunner đọc Kudos của đồng nghiệp muốn bày tỏ sự ủng hộ ngay trên thẻ, và muốn biết Kudos mình gửi được bao nhiêu người ủng hộ. Việc thả tim phải công bằng (mỗi người một tim cho mỗi Kudos, không tự thả tim Kudos của mình) và phải do máy chủ bảo đảm, không chỉ do app tự giữ, vì tim cộng vào chỉ số "Số tim bạn nhận được" và vào thứ hạng Highlight.
**Solution:** Nút tim trên thẻ Kudos (Highlight và All Kudos của màn Kudos). Bấm nút thì nút hiện spinner nhỏ, app chờ máy chủ, rồi cập nhật số tim và màu (xám khi chưa tim, đỏ khi đã tim); bấm lần nữa để bỏ tim. Lỗi thì giữ nguyên trạng thái cũ và hiện toast lỗi. Cùng một Kudos ở Highlight và All Kudos luôn đồng bộ. Kudos do chính mình gửi: vẫn thấy số tim, icon xám và vô hiệu. Luật nằm ở cơ sở dữ liệu: mỗi người một tim cho mỗi Kudos, người gửi không tự thả tim, trọng số tim là 2 vào ngày đặc biệt (do máy chủ đặt theo ngày, app không gửi được), người thả chỉ thêm hoặc xoá được dòng tim của chính mình. Huy hiệu "x2" nằm ở khu chỉ số cá nhân, cạnh "Số tim bạn nhận được", và hiện khi hôm nay là ngày đặc biệt (cờ do máy chủ tính, app không tự tính). Người dùng chỉ đọc được dòng tim của chính mình; số tim của mọi người ra ngoài chỉ dưới dạng số đếm.
**Scope:** Bảng tim, bảng ngày đặc biệt (quản trị seed, app không đọc trực tiếp mà nhận cờ qua khung nhìn chỉ số của F005), luật chặn tự thả tim và đặt trọng số ở máy chủ, quyền đọc/ghi theo từng người dùng, luồng bấm tim ở app (chờ máy chủ, đồng bộ hai danh sách, lỗi), huy hiệu "x2", và định nghĩa "Số tim bạn nhận được" là tổng trọng số các tim trên Kudos mình gửi.
**Non-Scope:** Khung màn Kudos, thẻ Kudos, số tim hiển thị trên thẻ, khung nhìn đọc dữ liệu, thứ hạng Highlight, bộ lọc, ô chỉ số cá nhân và việc hiển thị "Số tim bạn nhận được" (F005_KudosBoard; chỉ phần định nghĩa số này thuộc feature này); chỗ hiện toast chung, hộp thoại phiên hết hạn và vòng đời trạng thái tab (F001_SunnerAuthentication); chuỗi VN/EN/JA (F002_DisplayLanguage); màn hình chi tiết Kudos, danh sách người đã tim và thông báo cho người nhận tim (chưa làm); màn quản trị để nhập ngày đặc biệt (quản trị chỉ seed dữ liệu).

**Actors**

| Actor | Description | Primary goal |
|-------|--------------|---------------|
| Sunner đã đăng nhập | Nhân viên Sun* có phiên hợp lệ, đang ở màn Kudos; có thể là người gửi hoặc không phải người gửi của một Kudos | Ủng hộ Kudos của đồng nghiệp bằng một tim, rút tim khi đổi ý, và xem Kudos mình gửi được ủng hộ bao nhiêu |

## 2. Functional Capabilities

| ID | Capability | What the user can do | User Stories | Requirements | Business Rules | Screens |
|----|------------|------------------------|-----------------|---------------|-------------------|---------|
| CAP-01 | Thả tim và bỏ tim một Kudos | Bấm nút tim trên thẻ để thả hoặc bỏ tim, chờ kết quả từ máy chủ, thấy số và màu cập nhật đồng bộ ở cả Highlight lẫn All Kudos; thấy nút xám vô hiệu trên Kudos của mình; thấy toast khi lỗi | US001, US002, US003, US004, US005 | FR-001, FR-003, FR-004, FR-101, FR-201, FR-202, FR-203, FR-205, FR-401, FR-402, FR-403, FR-404, FR-405, FR-406, FR-601, FR-602, FR-603, FR-604 | BR-001, BR-002, BR-004, BR-007, BR-008, BR-009, DEC-001, DEC-002, SM-001 | SCR005_Kudos (vùng nút tim: TBD (draft)) |
| CAP-02 | Tim nhân đôi vào ngày đặc biệt | Thấy huy hiệu "x2" khi hôm nay là ngày đặc biệt; tim thả vào ngày đó tính trọng số 2 và cộng vào "Số tim bạn nhận được" của người gửi | US006, US007 | FR-002, FR-204, FR-407 | BR-003, BR-005, BR-006, DEC-003 | — |

**Quy ước ghi mã:** mỗi mã chỉ ghi ở một CAP (CAP chủ). Các action ở technical-spec.md § 2 ghi đủ nơi dùng. Huy hiệu "x2" cũng nằm trên màn Kudos nhưng mã màn chỉ ghi ở CAP-01.

## 3. Open Decisions

| D### | Decision | Default proposal | Rationale | Blocks work |
|------|----------|-------------------|-----------|--------------|
| D001 | Số tim trên thẻ và thứ hạng Highlight tính theo số người tim hay theo trọng số | **Đã chốt** (clarifications.md, Session 2026-12-09 sau Study): số người đã tim (đếm dòng); trọng số chỉ dùng cho "Số tim bạn nhận được" (BR-005, BR-006) | Số trên thẻ phải khớp số người tim nhìn thấy | no |
| D002 | Nút tim trên Kudos do chính mình gửi | **Đã chốt** (clarifications.md, câu cuối Session 2026-12-09): hiện số tim, icon xám, vô hiệu, bấm không làm gì (FR-202); DB vẫn chặn nếu có ai gọi thẳng (FR-602) | Người dùng hiểu vì sao không tim được; luật thật do DB giữ | no |
| D003 | Thả/bỏ tim lỗi mạng hoặc bấm nhanh | **Đã chốt** (clarifications.md, Session 2026-12-09): chờ máy chủ, spinner trên nút, rồi cập nhật số và màu; lỗi thì giữ nguyên và hiện toast lỗi; bấm thêm khi đang chờ thì bỏ qua (FR-203, FR-205, FR-401, FR-404) | Không đoán trước kết quả; số tim luôn khớp máy chủ | no |
| D004 | Bỏ tim rồi thả lại vào một ngày khác loại (thường ↔ đặc biệt) thì trọng số tính thế nào | **Đã chốt** (clarifications.md, Session 2026-12-09 (spec gaps, Stage 1.5 Step 3)): trọng số theo ngày của lần thả hiện tại; bỏ tim rút lại đúng trọng số đã lưu của dòng bị xoá. Một tim thả ngày thường, bỏ rồi thả lại vào ngày đặc biệt sẽ có trọng số 2, và ngược lại (BR-003, BR-004) | Luật đơn giản nhất cho trigger; chấp nhận khả năng "lách" x2 bằng cách bỏ rồi thả lại, ghi ở RISK-01 | no |
| D005 | Huy hiệu "x2" nằm ở đâu trên màn Kudos | **Đã chốt** (clarifications.md, cùng phiên, dòng "Where does the x2 badge sit"): khu chỉ số cá nhân (iOS mục S), cạnh "Số tim bạn nhận được"; F005 dựng huy hiệu, F006 cung cấp quy tắc hiện/ẩn (FR-204) | iOS là thiết kế chuẩn của màn | no |
| D006 | Ghi tim gặp lỗi 401 (phiên bị từ chối) | **Đã chốt** (clarifications.md, cùng phiên, quyết định của người dùng): chỉ toast lỗi, tim giữ trạng thái cũ, KHÔNG hiện hộp thoại phiên hết hạn từ lần ghi tim; các lần đọc giữ cách xử lý 401 hiện có của F001 (FR-604) | Lần ghi tim là thao tác nhỏ, phiên hỏng thật sẽ lộ ra ở lần đọc kế tiếp | no |
| D007 | Seed ngày đặc biệt nào | **Đã chốt** (clarifications.md, cùng phiên, mục "Remaining defaults" (6)): `seed.sql` có một ngày đặc biệt mẫu cố định (không phải ngày thật của người dùng); E2E kiểm "x2" bằng dữ liệu riêng do test tự thêm (ngày hôm nay, bằng quyền quản trị ngoài app) | Nội dung ngày đặc biệt do quản trị quyết định; test không phụ thuộc ngày chạy | no |
| D008 | Ai quyết định "hôm nay có phải ngày đặc biệt" để hiện huy hiệu | **Đã chốt** (clarifications.md, cùng phiên, mục "Remaining defaults" (7)): cờ `is_special_day` trong dòng chỉ số của F005, máy chủ tính theo Asia/Ho_Chi_Minh; app không đọc `special_days` và không tính ngày (FR-204) | Một nguồn ngày duy nhất ở máy chủ, khớp trigger; client không có quyền đọc `special_days` | no |

## 4. Requirements

### Foundation (0xx)

- **FR-001** Mỗi tim lưu trong bảng `kudos_hearts`: Kudos được thả, người thả, trọng số, thời điểm thả; mỗi cặp (Kudos, người thả) chỉ có tối đa một dòng.
- **FR-002** Ngày đặc biệt lưu trong bảng `special_days`, do quản trị seed; app không đọc trực tiếp (chỉ nhận cờ qua khung nhìn chỉ số của F005) và không có đường ghi từ app.
- **FR-003** Trước khi chèn một tim, máy chủ chặn người gửi tự thả tim Kudos của mình và tự đặt trọng số 1 hoặc 2 (BR-002, BR-003).
- **FR-004** Người thả mặc định là người đang đăng nhập; app không gửi người thả và không gửi trọng số.

### Navigation (1xx)

- **FR-101** Nút tim nằm trên thẻ Kudos của Highlight và All Kudos; không có màn hay lối vào mới.

### Kudos — vùng nút tim và huy hiệu (2xx)

- **FR-201** Nút tim hiện số người đã tim; icon xám khi mình chưa tim, đỏ khi mình đã tim.
- **FR-202** Trên Kudos do chính mình gửi, số tim vẫn hiện, icon xám và vô hiệu; bấm không có tác dụng.
- **FR-203** Khi đang chờ máy chủ, nút hiện spinner nhỏ thay icon; số và màu chưa đổi cho tới khi có kết quả.
- **FR-204** Huy hiệu "x2" nằm ở khu chỉ số cá nhân, cạnh "Số tim bạn nhận được"; hiện khi cờ `is_special_day` của dòng chỉ số (máy chủ tính theo Asia/Ho_Chi_Minh) bằng đúng, ẩn khi cờ sai hoặc khi khối chỉ số chưa tải được.
- **FR-205** Thả hoặc bỏ tim thất bại thì trạng thái giữ nguyên và hiện toast lỗi qua chỗ hiện toast chung của vỏ (VN/EN/JA).

### Interaction (4xx)

- **FR-401** Bấm tim khi mình chưa tim thì thả tim: nút hiện spinner, chờ máy chủ, rồi cập nhật số và màu.
- **FR-402** Bấm tim khi mình đã tim thì bỏ tim, cùng cách chờ máy chủ.
- **FR-403** Cùng một Kudos xuất hiện ở Highlight và All Kudos thì số tim, màu và trạng thái chờ luôn giống nhau ở cả hai nơi.
- **FR-404** Khi một Kudos đang chờ kết quả, bấm tiếp vào nút tim của nó không gửi thêm yêu cầu.
- **FR-405** Máy chủ báo tim đã tồn tại (thả trùng) thì coi là đã tim: hiện trạng thái đã tim, không báo lỗi.
- **FR-406** Sau mỗi lần thả hoặc bỏ tim thành công, số tim và trạng thái "mình đã tim" lấy lại từ máy chủ; app không tự cộng trừ.
- **FR-407** "Số tim bạn nhận được" ở chỉ số cá nhân (F005 hiển thị) bằng tổng trọng số các tim trên những Kudos mình đã gửi; bằng 0 khi tài khoản không khớp Sunner nào hoặc chưa ai tim.

### Security (6xx)

- **FR-601** Người chưa đăng nhập không đọc và không ghi được `kudos_hearts` và `special_days`; người đã đăng nhập cũng không đọc trực tiếp được `special_days`.
- **FR-602** Người gửi không tự thả tim Kudos của mình, kể cả khi bỏ qua app và gọi thẳng máy chủ; máy chủ từ chối.
- **FR-603** Mỗi người chỉ đọc, thêm hoặc xoá được dòng tim của chính mình (không thấy ai khác đã tim; số tim của mọi người chỉ ra ngoài dưới dạng số đếm qua khung nhìn của F005); ghi dòng mang tên người khác bị từ chối; trọng số do app gửi bị bỏ qua.
- **FR-604** Ghi tim gặp 401 thì xử lý như mọi lỗi ghi khác: tim giữ trạng thái cũ và hiện toast lỗi; không hiện hộp thoại phiên hết hạn của F001 từ lần ghi này.

## 5. Business Rules

- Mỗi Sunner có tối đa một tim cho mỗi Kudos; thả trùng không tạo thêm dòng và không phải lỗi (BR-001)
- Người gửi một Kudos không được tự thả tim Kudos đó; người gửi được nhận ra bằng email của tài khoản đang đăng nhập khớp email Sunner gửi (BR-002)
- Trọng số tim là 2 nếu ngày thả (múi giờ Asia/Ho_Chi_Minh) có trong danh sách ngày đặc biệt, ngược lại là 1; giá trị do app gửi bị bỏ qua; mỗi lần thả (kể cả thả lại sau khi bỏ) tính theo ngày của lần thả đó (BR-003)
- Bỏ tim xoá dòng tim của chính mình và trừ đúng trọng số đã ghi của dòng đó, không tính lại theo ngày bỏ; thả lại sau đó là dòng mới với trọng số theo ngày thả lại (BR-004)
- "Số tim bạn nhận được" của một Sunner là tổng trọng số của mọi tim trên các Kudos Sunner đó đã gửi (BR-005)
- Số tim hiện trên thẻ và thứ hạng Highlight đếm số người đã tim, không nhân trọng số (BR-006)
- Chỉ người đã đăng nhập dùng được tim; mỗi người chỉ đọc, ghi và xoá được dòng tim của mình, số tim của mọi người chỉ là số đếm (BR-007)
- Mỗi Kudos có tối đa một yêu cầu thả hoặc bỏ tim đang chờ tại một thời điểm (BR-008)
- Trạng thái tim của một Kudos có một nguồn duy nhất theo mã Kudos, mọi danh sách đọc từ đó (BR-009)
- Nút tim chọn giữa: vô hiệu (Kudos của mình), đang chờ, đã tim, chưa tim (DEC-001)
- Bấm tim khi chưa tim thì thả, khi đã tim thì bỏ (DEC-002)
- Huy hiệu "x2" hiện khi hôm nay là ngày đặc biệt, ẩn khi không (DEC-003)
- Nút tim của một Kudos đi qua các trạng thái chưa tim, đang thả, đã tim, đang bỏ, vô hiệu (SM-001)

## 6. Screens

| Screen Name | SCR### | What User Sees | What User Can Do |
|-------------|--------|-----------------|-------------------|
| Kudos — vùng nút tim trên thẻ Kudos và huy hiệu "x2" (khung màn và thẻ thuộc F005_KudosBoard) | SCR005/REG002 | Trên mỗi thẻ Highlight và All Kudos: icon tim kèm số người đã tim (xám nếu chưa tim, đỏ nếu đã tim); spinner nhỏ thay icon khi đang chờ máy chủ; trên Kudos của mình, icon xám mờ. Huy hiệu "x2" khi hôm nay là ngày đặc biệt (vị trí: D005) | Bấm tim để thả; bấm lần nữa để bỏ; trên Kudos của mình bấm không có tác dụng |

Nút tim là một phần của hàng thao tác dưới thẻ (cùng hàng với Copy Link của F005). Màn Kudos theo thiết kế iOS Sun*Kudos (fO0Kt19sZZ); luật tim lấy từ ghi chú của hàng hành động trên thẻ trong spec, vì phần mô tả iOS để trống. Màu tim xám sang đỏ theo ghi chú trạng thái của thiết kế.

### User Journey

1. Sunner mở tab Kudos, thấy thẻ Highlight có icon tim xám kèm số người đã tim.
2. Sunner bấm tim: icon đổi thành spinner nhỏ, số và màu giữ nguyên trong lúc chờ.
3. Máy chủ trả kết quả: icon đỏ, số tăng 1. Nếu Kudos đó cũng nằm trong All Kudos bên dưới thì tim ở đó cũng đỏ và số khớp.
4. Sunner bấm lần nữa để bỏ tim: lại spinner, rồi về xám và số giảm 1.
5. Sunner thấy Kudos do chính mình gửi: số tim vẫn hiện, icon xám mờ; bấm không có gì xảy ra.
6. Ngày đặc biệt: huy hiệu "x2" hiện; tim Sunner thả hôm đó tính trọng số 2 cho người gửi, thể hiện ở "Số tim bạn nhận được" của người gửi (do F005 hiển thị).
7. Mạng lỗi khi bấm: spinner dừng, tim giữ trạng thái cũ, toast lỗi hiện ở dưới màn.

## 7. User Stories

### US001_HeartAKudos — Thả tim một Kudos

**Actor:** Sunner đã đăng nhập
**Goal:** Thả tim cho Kudos của đồng nghiệp trên thẻ.
**Business value:** Bày tỏ sự ủng hộ nhanh, đồng thời tăng số ghi nhận cho người gửi Kudos đó.

**Acceptance Criteria:**
- [ ] Bấm tim trên Kudos của người khác mà mình chưa tim: nút hiện spinner, rồi icon đỏ và số tim tăng 1 theo máy chủ.
- [ ] Không có tim nào được ghi trước khi máy chủ xác nhận.

### US002_RemoveMyHeart — Bỏ tim đã thả

**Actor:** Sunner đã đăng nhập
**Goal:** Rút lại tim mình đã thả.
**Business value:** Cho người dùng sửa lại lựa chọn mà không cần hỗ trợ.

**Acceptance Criteria:**
- [ ] Bấm tim đang đỏ: nút hiện spinner, rồi icon xám và số tim giảm 1.
- [ ] Bỏ tim chỉ xoá tim của mình, không đụng tim người khác.

### US003_SeeDisabledHeartOnOwnKudos — Thấy nút tim vô hiệu trên Kudos của mình

**Actor:** Sunner đã đăng nhập
**Goal:** Hiểu rằng mình không thả tim cho Kudos mình gửi.
**Business value:** Tránh thao tác vô nghĩa và tránh lỗi từ máy chủ; vẫn thấy được số người ủng hộ.

**Acceptance Criteria:**
- [ ] Trên Kudos do mình gửi, số tim hiện, icon xám và vô hiệu.
- [ ] Bấm vào nút không gửi yêu cầu nào và không hiện toast.

### US004_SeeHeartSyncedAcrossLists — Thấy tim đồng bộ giữa Highlight và All Kudos

**Actor:** Sunner đã đăng nhập
**Goal:** Thấy cùng một Kudos có cùng số tim và màu tim ở mọi nơi trên màn.
**Business value:** Tránh số liệu mâu thuẫn trên cùng một màn, giữ niềm tin vào số tim.

**Acceptance Criteria:**
- [ ] Thả tim ở Highlight thì thẻ cùng Kudos trong All Kudos đổi theo, và ngược lại.
- [ ] Khi một bên đang chờ, bên kia cũng hiện spinner và không cho bấm thêm.

### US005_SeeHeartError — Thấy lỗi khi thả hoặc bỏ tim thất bại

**Actor:** Sunner đã đăng nhập
**Goal:** Biết khi thao tác tim không thành và không bị hiển thị sai.
**Business value:** Số tim luôn đúng với máy chủ, người dùng biết cần thử lại.

**Acceptance Criteria:**
- [ ] Khi máy chủ lỗi hoặc mất mạng: trạng thái tim và số giữ như trước khi bấm, toast lỗi hiện.
- [ ] Sau lỗi, bấm lại được.

### US006_SeeDoubleHeartBadge — Thấy huy hiệu x2 vào ngày đặc biệt

**Actor:** Sunner đã đăng nhập
**Goal:** Biết hôm nay tim được tính gấp đôi.
**Business value:** Khuyến khích ghi nhận đồng nghiệp vào ngày đặc biệt.

**Acceptance Criteria:**
- [ ] Hôm nay (Asia/Ho_Chi_Minh) là ngày đặc biệt: huy hiệu "x2" hiện ở khu chỉ số cá nhân, cạnh "Số tim bạn nhận được".
- [ ] Hôm nay không phải ngày đặc biệt: huy hiệu ẩn.

### US007_SeeHeartsReceivedWeighted — Thấy số tim nhận được theo trọng số

**Actor:** Sunner đã đăng nhập
**Goal:** Biết các Kudos mình đã gửi nhận được bao nhiêu tim, tim ngày đặc biệt tính gấp đôi.
**Business value:** Phản ánh đúng mức ghi nhận đồng nghiệp dành cho người gửi.

**Acceptance Criteria:**
- [ ] "Số tim bạn nhận được" bằng tổng trọng số các tim trên Kudos mình đã gửi (hiển thị bởi F005).
- [ ] Một tim thả ngày đặc biệt cộng 2, một tim ngày thường cộng 1; bỏ tim trừ đúng trọng số đã ghi; thả lại tính theo ngày của lần thả lại.

## 8. Scenarios

### US001_HeartAKudos — Happy Path

**Given** Kudos của đồng nghiệp có 5 tim và mình chưa tim, **When** mình bấm tim, **Then** nút hiện spinner, sau đó icon đỏ và số là 6.

### US001_HeartAKudos — Error: thả trùng

**Given** mình đã tim Kudos này từ máy khác và màn đang hiện icon xám, **When** mình bấm tim và máy chủ báo tim đã có, **Then** màn hiện icon đỏ với số đúng của máy chủ, không có toast lỗi.

### US002_RemoveMyHeart — Happy Path

**Given** mình đã tim Kudos có 6 tim, **When** mình bấm tim, **Then** nút hiện spinner, sau đó icon xám và số là 5.

### US002_RemoveMyHeart — Error: tim đã bị xoá từ máy khác

**Given** mình đã bỏ tim Kudos này từ máy khác và màn vẫn hiện icon đỏ, **When** mình bấm tim để bỏ, **Then** màn hiện icon xám với số đúng của máy chủ, không có toast lỗi.

### US003_SeeDisabledHeartOnOwnKudos — Happy Path

**Given** Kudos do mình gửi có 3 tim, **When** màn hiện thẻ đó, **Then** số 3 hiện kèm icon xám vô hiệu.

### US003_SeeDisabledHeartOnOwnKudos — Error: bấm vào nút vô hiệu

**Given** thẻ Kudos của mình, **When** mình bấm vào icon tim, **Then** không có spinner, không có yêu cầu, không có toast.

### US004_SeeHeartSyncedAcrossLists — Happy Path

**Given** cùng một Kudos nằm ở Highlight và ở All Kudos, **When** mình thả tim ở Highlight, **Then** cả hai thẻ hiện icon đỏ và cùng số tim.

### US004_SeeHeartSyncedAcrossLists — Error: bấm bên kia khi đang chờ

**Given** thẻ ở Highlight đang chờ kết quả, **When** mình bấm tim của cùng Kudos ở All Kudos, **Then** không gửi yêu cầu thứ hai.

### US005_SeeHeartError — Happy Path

**Given** mạng bình thường, **When** mình thả tim, **Then** không có toast lỗi nào hiện.

### US005_SeeHeartError — Error: mất mạng khi bấm

**Given** thiết bị mất mạng và mình chưa tim, **When** mình bấm tim, **Then** spinner dừng, icon vẫn xám, số không đổi và toast lỗi hiện.

### US005_SeeHeartError — Error: máy chủ trả 401 khi bấm

**Given** máy chủ trả 401 cho lần ghi tim của mình, **When** mình bấm tim, **Then** tim giữ trạng thái cũ và toast lỗi hiện; hộp thoại phiên hết hạn của F001 không hiện từ lần ghi này.

### US006_SeeDoubleHeartBadge — Happy Path

**Given** hôm nay có trong ngày đặc biệt, **When** mình mở màn Kudos, **Then** huy hiệu "x2" hiện.

### US006_SeeDoubleHeartBadge — Error: khối chỉ số không tải được

**Given** khối chỉ số cá nhân của màn Kudos tải lỗi, **When** mình mở màn Kudos, **Then** huy hiệu ẩn; lỗi báo theo popup chung của F005, tim không thêm popup riêng.

### US007_SeeHeartsReceivedWeighted — Happy Path

**Given** mình đã gửi một Kudos nhận một tim ngày thường và một tim ngày đặc biệt, **When** mình xem chỉ số cá nhân, **Then** "Số tim bạn nhận được" là 3.

### US007_SeeHeartsReceivedWeighted — Error: chưa ai tim

**Given** mình chưa gửi Kudos nào hoặc chưa Kudos nào được tim, **When** mình xem chỉ số cá nhân, **Then** "Số tim bạn nhận được" là 0.

## 9. Edge Cases

| Scenario | What Happens | User-Facing Message |
|----------|--------------|----------------------|
| Mất mạng hoặc máy chủ lỗi khi thả hoặc bỏ tim | Trạng thái và số giữ nguyên, spinner dừng | Toast lỗi thả/bỏ tim (VN/EN/JA, chuỗi chốt ở F002) |
| Bấm liên tiếp trên cùng một Kudos | Chỉ yêu cầu đầu được gửi, các lần bấm sau bị bỏ qua tới khi có kết quả | None — silent handling |
| Kudos đã bị xoá trong lúc đang thả tim | Máy chủ từ chối (Kudos không còn), trạng thái giữ nguyên | Toast lỗi thả/bỏ tim |
| Tài khoản đăng nhập không khớp Sunner nào | Không có Kudos "của mình"; mọi nút tim bấm được; tim vẫn ghi theo tài khoản | None — silent handling |
| Thả tim đúng lúc qua nửa đêm Asia/Ho_Chi_Minh | Trọng số theo ngày tại thời điểm máy chủ chèn dòng | None — silent handling |
| Khối chỉ số của F005 không tải được | Huy hiệu "x2" ẩn; thả tim vẫn bình thường, trọng số vẫn do máy chủ đặt; lỗi báo theo popup chung của F005 | Popup lỗi tải chung của F005 |
| Máy chủ trả 401 khi thả hoặc bỏ tim | Như mọi lỗi ghi: tim giữ nguyên, không hộp thoại phiên hết hạn | Toast lỗi thả/bỏ tim |
| Bỏ tim rồi thả lại vào ngày khác loại (thường ↔ đặc biệt) | Dòng cũ mất cùng trọng số đã lưu; dòng mới có trọng số theo ngày thả lại | None — silent handling |
| Gọi thẳng máy chủ để tự thả tim Kudos của mình, ghi tim mang tên người khác, hoặc đọc dòng tim của người khác | Máy chủ từ chối hoặc chỉ trả dòng của chính mình | None — chỉ xảy ra ngoài app |

## 10. Edge Behaviours to Verify

- **FR-401** → thả tim: có spinner, số và màu chỉ đổi sau khi có kết quả, số tăng đúng 1 theo máy chủ
- **FR-402** → bỏ tim: có spinner, số giảm đúng 1, màu về xám
- **FR-403** → thả tim ở Highlight thì thẻ cùng Kudos trong All Kudos đổi theo
- **FR-404** → bấm nhanh hai lần trên một nút chỉ gửi một yêu cầu
- **FR-405** → thả khi tim đã có ở máy chủ: không toast lỗi, hiện đã tim
- **FR-202** → Kudos của mình: icon xám, vô hiệu, bấm không có spinner
- **FR-205** → tắt mạng rồi bấm: trạng thái cũ giữ nguyên, toast lỗi hiện
- **FR-604** → máy chủ trả 401 khi bấm: tim giữ trạng thái cũ, toast lỗi hiện, không có hộp thoại phiên hết hạn
- **FR-204** → test tự thêm ngày hôm nay làm ngày đặc biệt: huy hiệu "x2" hiện cạnh "Số tim bạn nhận được"; xoá ngày đó: huy hiệu ẩn
- **FR-407** → một tim ngày đặc biệt cộng 2, tim ngày thường cộng 1, bỏ tim trừ đúng trọng số đã ghi; bỏ rồi thả lại ngày khác loại thì lấy trọng số theo ngày của lần thả lại
- **FR-602** → máy chủ từ chối tự thả tim Kudos của mình khi gọi thẳng
- **FR-603** → ghi dòng tim mang tên người khác bị từ chối; trọng số giả từ app bị bỏ qua; đọc `kudos_hearts` chỉ thấy dòng của mình
- **FR-601** → người chưa đăng nhập đọc ra 0 dòng và không ghi được

## 11. Risks & Known Issues

| ID | Type | Description | Impact | Status |
|----|------|--------------|--------|--------|
| RISK-01 | risk | Trọng số theo ngày của lần thả hiện tại (D004, đã chốt): thả ngày thường, bỏ, thả lại ngày đặc biệt thì thành trọng số 2 | Có thể "lách" x2 để tăng "Số tim bạn nhận được" của người gửi; ảnh hưởng thấp vì chỉ là chỉ số hiển thị | [EXPECTED] (đã chấp nhận) |
| RISK-02 | risk | Đây là bảng ghi đầu tiên và chính sách theo từng người dùng đầu tiên của app (mục "phân quyền theo từng người dùng" còn mở trong tài liệu phân quyền). Mọi tài khoản Google đăng nhập được đều thả tim được; nhận ra "người gửi" dựa vào email của tài khoản khớp email trong danh sách Sunner | Ai có email Google trùng email một Sunner được seed thì bị coi là người gửi đó (không thả tim được Kudos của họ, và được tính chỉ số của họ); chưa có cổng theo miền email | [UNVERIFIED] |
| RISK-03 | risk | Không giới hạn tần suất thả/bỏ tim lặp lại | Một người bấm lặp liên tục tạo nhiều ghi vào bảng tim; số tim cuối vẫn đúng | [UNVERIFIED] |

## 12. Dependencies

| Dependency | Type | Why this feature needs it | Evidence |
|------------|------|-----------------------------|----------|
| F005_KudosBoard | feature | Sở hữu thẻ Kudos mang nút tim, khung màn, bảng `kudos`/`sunners` mà tim tham chiếu và khung nhìn đọc đếm tim (`hearts_count`), cờ `hearted_by_me`, cờ `sent_by_me` và cờ `is_special_day` ở dòng chỉ số (không lộ `email` hay ai đã tim); hiển thị "Số tim bạn nhận được" và huy hiệu "x2" | FR-101, FR-407, SCR005_Kudos |
| F001_SunnerAuthentication | feature | Chỗ hiện toast chung của vỏ (toast lỗi tim, kể cả khi ghi bị 401; hộp thoại phiên hết hạn không dùng cho lần ghi tim) | FR-205, FR-604 |
| F002_DisplayLanguage | feature | Chuỗi toast lỗi tim VN/EN/JA | FR-205 |
| Phiên Supabase của tài khoản Google | infrastructure | Người thả và email người gửi lấy từ phiên đăng nhập, không từ app | FR-004, FR-602, BR-002 |
| Dữ liệu ngày đặc biệt | data | Quản trị seed vào `special_days` thì trọng số và huy hiệu mới đổi; seed có một ngày đặc biệt mẫu cố định, E2E tự thêm ngày hôm nay | FR-002, D007 |

## 13. Configuration

```text
HEART_TIMEZONE = Asia/Ho_Chi_Minh   # múi giờ để xác định "ngày đặc biệt" cho trọng số và huy hiệu
HEART_WEIGHT_NORMAL = 1             # trọng số một tim thả vào ngày thường
HEART_WEIGHT_SPECIAL = 2            # trọng số một tim thả vào ngày đặc biệt (huy hiệu "x2")
```
