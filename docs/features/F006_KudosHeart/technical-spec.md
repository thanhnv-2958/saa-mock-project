---
status: implemented
fcode: F006
authored_by: takumi
created: 2026-12-09
lang: vi
---

# F006_KudosHeart

## 1. Technical Overview

Feature chạy trên app Android (Kotlin + Jetpack Compose) và backend Supabase local (Postgres 17, PostgREST). Sunner bấm nút tim trên thẻ Kudos; app chờ máy chủ rồi cập nhật số tim và màu. Phía máy chủ có hai bảng mới `kudos_hearts` và `special_days`, một trigger BEFORE INSERT và chính sách RLS theo từng dòng; người dùng chỉ đọc được dòng tim của chính mình, số tim của mọi người ra ngoài chỉ dưới dạng số đếm qua khung nhìn của F005. Đây là đường ghi đầu tiên của app và chính sách theo từng người dùng đầu tiên, nên toàn bộ luật nằm ở DB; app chỉ gửi `kudos_id`, không gửi người thả và không gửi trọng số.

Luồng chính: bấm tim → `KudosHeartStore` quyết định thả hay bỏ (A1) → repository ghi qua supabase-kt (A2 chèn, A3 xoá) → trigger chặn tự thả tim và đặt trọng số theo ngày Asia/Ho_Chi_Minh (A5) → kết quả được gộp vào một nguồn trạng thái theo `kudosId` và báo lỗi qua chỗ hiện toast chung của vỏ (A4) → giao diện dựng nút tim từ nguồn đó (A6). Huy hiệu "x2" lấy cờ `is_special_day` từ dòng chỉ số cá nhân của F005, do máy chủ tính theo Asia/Ho_Chi_Minh (A7, A8).

Feature sở hữu: bảng `kudos_hearts` và `special_days`, trigger, RLS/grants của hai bảng, `KudosHeartStore` (trạng thái từng tim), repository ghi tim, nút tim và huy hiệu "x2" (vùng `SCR005/REG002`), định nghĩa "Số tim bạn nhận được". Không thuộc feature: khung màn Kudos, thẻ Kudos, khung nhìn `kudos_feed` (`hearts_count`, `hearted_by_me`, `sent_by_me`) và `kudos_my_stats` (`is_special_day`), thứ hạng Highlight, bảng `kudos`/`sunners` (F005_KudosBoard); chỗ hiện toast chung, hộp thoại phiên hết hạn, kiểm phiên (F001_SunnerAuthentication); chuỗi VN/EN/JA (F002_DisplayLanguage).

**Tên trong mã:** mã đã có trên nhánh `feat/home-kudos` (đối chiếu 2026-12-10): `KudosHeartStore`, `SupabaseKudosHeartRepository`, `HeartWriteResult` (`kudos/`), hàm SQL `public.kudos_hearts_before_insert` và `public.kudos_heart_weight_for` (migration `20261209164000_*`). Không có lớp `KudosHeartUiMapper` riêng: nút tim dựng trong `KudosCardUiMapper#card` (F005) và huy hiệu "x2" trong `KudosUiMapper#toUi` (nhánh chỉ số). Mỗi khối có `**Source:**` trỏ tới đường dẫn và dòng.

## 2. Action Index

| # | Action (handler) | Method · Path | Codes | Writes | Detail |
|---|---|---|---|---|---|
| **A0** | *cross-cutting — belongs to no single action* | — | FR-001, FR-002, FR-004, FR-407, FR-601, FR-603, BR-005, BR-006, BR-007, US007 | — | § 4.4 |
| **A1** | `KudosHeartStore#onHeartTap` | — | FR-401, FR-402, FR-404, BR-008, BR-009, DEC-002, SM-001, US001, US002 | — *(không ghi trực tiếp; gọi A2 hoặc A3)* | § 3.1 |
| **A2** | `SupabaseKudosHeartRepository#add` | `POST` `.../rest/v1/kudos_hearts` | FR-401, FR-405, FR-406, BR-001, INT-001, US001 | `kudos_hearts` | § 3.1 |
| **A3** | `SupabaseKudosHeartRepository#remove` | `DELETE` `.../rest/v1/kudos_hearts` | FR-402, FR-406, BR-004, INT-001, US002 | `kudos_hearts` | § 3.1 |
| **A4** | `KudosHeartStore#onHeartTap` (nhánh `written` và `settle`) | — | FR-205, FR-403, FR-405, FR-604, BR-001, BR-009, SM-001, US004, US005 | — *(chỉ cập nhật trạng thái trong app)* | § 3.1 |
| **A5** | `public.kudos_hearts_before_insert` *(trigger SQL, background, no FE)* | — | FR-003, FR-602, BR-002, BR-003, ALG-001, US001 | `kudos_hearts` | § 3.1 ▸ **diagram** |
| **A6** | `KudosCardUiMapper#card` (trường `heart`) | — | FR-101, FR-201, FR-202, FR-203, BR-002, DEC-001, SM-001, US003, US004 | — *(read-only)* | § 3.1 |
| **A7** | `KudosUiMapper#toUi` (`showDoubleBadge = isSpecialDay`) | — | FR-204, US006 | — *(read-only)* | § 3.2 |
| **A8** | `KudosStatsCard` (`StatRow` có `showDoubleBadge`) | — | FR-204, DEC-003, US006 | — *(read-only)* | § 3.2 |

## 3. Actions

### 3.1 CAP-01 — Thả tim và bỏ tim một Kudos

Luồng thả tim trải qua ba bên: app (A1 → A2), PostgREST và trigger của DB (A5), rồi app nhận kết quả (A4). Sơ đồ dưới giữ thứ tự và nhánh; sự kiện chi tiết từng bước nằm ở các block A1, A2, A4, A5.

```mermaid
sequenceDiagram
    actor U as Sunner
    participant S as KudosHeartStore
    participant R as SupabaseKudosHeartRepository
    participant P as PostgREST
    participant T as Trigger BEFORE INSERT
    participant D as kudos_hearts
    U->>S: bấm tim (mình chưa tim)
    S->>R: add(kudosId)
    R->>P: ghi một dòng chỉ có kudos_id
    P->>T: chèn dòng mới
    alt người gửi là chính mình
        T-->>P: từ chối
        P-->>R: lỗi
    else hợp lệ
        T->>D: ghi dòng, trọng số 1 hoặc 2
        D-->>R: đã ghi
    end
    R-->>S: kết quả
    S-->>U: cập nhật số và màu, hoặc toast lỗi
```

#### A1 · Bấm nút tim: chọn thả hay bỏ, giữ một yêu cầu chờ cho mỗi Kudos
Nội bộ app → `KudosHeartStore#onHeartTap`
`FR-401` `FR-402` `FR-404` `BR-008` `BR-009` `DEC-002` `SM-001` `US001` `US002` · `SCR005_Kudos`

**Who** · Sunner đã đăng nhập đang ở tab Kudos *(gate A0 — § 4.4)*
**FE** · nút tim trên thẻ Highlight và All Kudos gọi một lambda chung `onHeartTap(kudosId)`; hai danh sách dùng cùng một nguồn trạng thái nên không có nhánh riêng cho từng danh sách *(§ 3.1, A6)*.
**BE** · `KudosHeartStore#onHeartTap` đánh dấu `kudosId` đang chờ bằng một lần cập nhật nguyên tử trên `KudosState.hearts` (hai lần bấm đua nhau chỉ một lần được gửi), rồi trong coroutine của store (`written`): chờ phiên sẵn sàng (`awaitSessionReady`, tối đa 3 giây; chưa sẵn sàng thì tính là thất bại, không gửi yêu cầu), gọi A3 nếu đã tim hoặc A2 nếu chưa (`INT-001`: ghi `kudos_hearts` qua supabase-kt, § 4.5), rồi đọc lại Kudos từ `kudos_feed`; kết quả đi tiếp sang A4.
**Rule**
- **BR-008 — Mỗi Kudos có tối đa một yêu cầu thả hoặc bỏ tim đang chờ.** Khi `kudosId` đã ở trạng thái chờ (đang thả hoặc đang bỏ), lần bấm sau bị bỏ qua; không xếp hàng, không gửi thêm.
- `DEC-002` quyết định bấm tim làm gì (`SM-001` là trạng thái đang đọc, § 4.3):

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-002** | interaction | Kudos là của mình (cờ `sent_by_me` do khung nhìn của F005 trả) hoặc `kudosId` đang chờ | Không có gì xảy ra | `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosHeartStore.kt:41-61` |
| **DEC-002** | interaction | mình chưa tim (`hearted_by_me` = false) | Thả tim: nút sang spinner, gọi A2 | `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosHeartStore.kt:41-61` |
| **DEC-002** | interaction | mình đã tim (`hearted_by_me` = true) | Bỏ tim: nút sang spinner, gọi A3 | `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosHeartStore.kt:41-61` |

- `BR-009` trạng thái tim của một Kudos có một nguồn duy nhất theo `kudosId`; Highlight và All Kudos chỉ đọc từ nguồn đó nên trạng thái chờ hiện ở cả hai nơi cùng lúc *(§ 4.4)*.
**Result** · chuyển `kudosId` sang trạng thái chờ rồi gọi A2 hoặc A3; chưa đổi số tim và màu. Không ghi trực tiếp.
**State** · `SM-001`: `NotHearted`/`Hearted` → `Adding`/`Removing` là `HeartEntry.pending = true` đặt trong một `state.update` (`KudosHeartStore.kt:46-49`) *(§ 4.3)*
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosHeartStore.kt:41-61` → `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosHeartStore.kt:103-108`

---

#### A2 · Thả tim: ghi một dòng vào `kudos_hearts`
`POST .../rest/v1/kudos_hearts` → `SupabaseKudosHeartRepository#add`
`FR-401` `FR-405` `FR-406` `BR-001` `INT-001` `US001` · `SCR005_Kudos`

**Who** · Sunner đã đăng nhập; lệnh do A1 phát *(gate A0 — § 4.4)*
**FE** · không có giao diện riêng; trạng thái chờ do A1/A6 hiện.
**Request** · thân yêu cầu chỉ có `kudos_id` *(uuid)*; app không gửi `user_id` (mặc định `auth.uid()` ở DB) và không gửi `weight` (FR-004). Kèm phiên đăng nhập của Sunner qua supabase-kt.
**BE** · `SupabaseKudosHeartRepository#add` gọi `postgrest.from("kudos_hearts").insert(...)` qua `INT-001` (ghi qua supabase-kt, bọc `loadCatching`; kết quả `Unauthorized` (401) được repository đổi thành `Failure` vì ghi tim không đi vào hộp thoại phiên hết hạn, § 4.5), và trả `HeartWriteResult`. Việc đọc lại đúng dòng Kudos đó từ khung nhìn `kudos_feed` của F005 (`SupabaseKudosRepository#loadKudos`, lọc theo `id`) để lấy `hearts_count` và `hearted_by_me` từ máy chủ (FR-406) do `KudosHeartStore` làm ngay sau lần ghi. Trigger của DB chạy ở giữa (A5).
**Rule**
- **BR-001 — Mỗi Sunner có tối đa một tim cho mỗi Kudos.** Khoá chính `(kudos_id, user_id)` bảo đảm; DB trả lỗi trùng khoá (SQLSTATE `23505`) khi thả lần hai. Repository coi `23505` là "đã tim" và đọc lại từ khung nhìn thay vì báo lỗi (FR-405) *(§ 4.4)*.
**Result**
- Ghi `kudos_hearts` ← một dòng `(kudos_id, user_id = auth.uid(), weight do A5 đặt, created_at = now())`.
- Trả về cho A4: `Done` (store đọc lại số tim và cờ đã tim), `AlreadyHearted` (từ `23505`) hoặc `Failure` (mọi lỗi khác, kể cả 401 và trigger từ chối).
**State** · `SM-001`: `Adding` (`HeartEntry.pending = true` do A1) → `Hearted` khi `Done` hoặc `AlreadyHearted`, hoàn về `NotHearted` khi `Failure` *(§ 4.3)*
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/SupabaseKudosHeartRepository.kt:16-26` → `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosHeartStore.kt:78-90`

---

#### A3 · Bỏ tim: xoá dòng tim của chính mình
`DELETE .../rest/v1/kudos_hearts` → `SupabaseKudosHeartRepository#remove`
`FR-402` `FR-406` `BR-004` `INT-001` `US002` · `SCR005_Kudos`

**Who** · Sunner đã đăng nhập; lệnh do A1 phát *(gate A0 — § 4.4)*
**FE** · không có giao diện riêng.
**Request** · lọc `kudos_id = <id>`; không gửi `user_id`, vì chính sách RLS chỉ cho xoá dòng của người đang đăng nhập (BR-007).
**BE** · `SupabaseKudosHeartRepository#remove` gọi `postgrest.from("kudos_hearts").delete { filter { eq("kudos_id", ...) } }` (`INT-001`, § 4.5) trả `HeartWriteResult`; `KudosHeartStore` đọc lại dòng Kudos từ khung nhìn của F005 sau đó.
**Rule**
- **BR-004 — Bỏ tim xoá đúng dòng của mình và trừ đúng trọng số đã ghi của dòng đó.** Xoá không tính lại trọng số theo ngày bỏ; thả lại sau đó tạo dòng mới với trọng số theo ngày của lần thả lại (BR-003); xoá dòng của người khác ảnh hưởng 0 dòng vì RLS ẩn chúng.
**Result**
- Xoá một dòng của `kudos_hearts` (0 dòng nếu tim đã bị xoá từ nơi khác; vẫn là thành công, trạng thái sau cùng là chưa tim).
- Trả về cho A4: `Done` hoặc `Failure` (kể cả 401).
**State** · `SM-001`: `Removing` → `NotHearted` khi `Done`, hoàn về `Hearted` khi `Failure` *(§ 4.3)*
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/SupabaseKudosHeartRepository.kt:28-32` → `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosHeartStore.kt:78-90`

---

#### A4 · Áp kết quả thả/bỏ tim vào nguồn trạng thái và báo lỗi
Nội bộ app → `KudosHeartStore#onHeartTap` (nhánh `written` và `settle`)
`FR-205` `FR-403` `FR-405` `FR-604` `BR-001` `BR-009` `SM-001` `US004` `US005` · `SCR005_Kudos`

**Who** · Sunner đã đăng nhập; kết quả do A2 hoặc A3 trả *(gate A0 — § 4.4)*
**FE** · số tim, màu và spinner ở cả Highlight lẫn All Kudos đổi cùng lúc vì cùng đọc nguồn trạng thái theo `kudosId` (FR-403). Toast lỗi hiện ở chỗ hiện toast chung do F001 sở hữu (`ShellToast#show(message)`, thay cho `ComingSoonSnackbar` hiện chỉ phục vụ "Sắp ra mắt"; toast mới khác chữ thay toast đang hiện, cùng chữ thì bỏ qua, không hàng đợi).
**BE** · Trong `KudosHeartStore#onHeartTap`, `written` ghi rồi đọc lại Kudos và `settle` gộp kết quả vào bản ghi của `kudosId` trong `KudosState.hearts` theo `SM-001` (trạng thái nút tim, § 4.3): `Done` → `Hearted` hoặc `NotHearted` kèm số tim và cờ từ lần đọc lại; `AlreadyHearted` → đọc lại rồi hiện theo máy chủ (đã tim); `Failure` (kể cả 401, đã được repository đổi sang `Failure`; lần đọc lại lỗi hoặc không thấy Kudos cũng vậy) → trở về trạng thái trước lúc chờ và phát một sự kiện toast lỗi (`KudosEvent.HeartFailed`, hiện qua `ShellToast` ở `KudosRoute`); không gọi `AuthRepository#validateSession` và không mở hộp thoại phiên hết hạn từ lần ghi này (FR-604; các lần đọc của màn vẫn giữ cách xử lý 401 của F001). Các danh sách không ghi đè bản ghi đang chờ, và không ghi đè bản ghi vừa xong nếu yêu cầu của chúng rời đi trước lần ghi đó (`listRequestStamp`, `onServerRecords`).
**Rule**
- `BR-001` thả trùng (`AlreadyHearted`) không phải lỗi: hiện đã tim, không toast *(§ 4.4)*.
- `BR-009` mọi danh sách đọc trạng thái từ một nguồn theo `kudosId`, nên cập nhật ở đây là cập nhật cho mọi thẻ *(§ 4.4)*.
**Result**
- Không ghi DB. Cập nhật trạng thái trong app; lỗi thì phát một sự kiện toast qua chỗ hiện toast chung.
**State** · `SM-001`: các cạnh `Adding`/`Removing` → `Hearted`/`NotHearted` và cạnh hoàn tác khi lỗi đều do `settle` (`KudosHeartStore.kt:93-100`), kể cả khi huỷ (spinner không kẹt) *(§ 4.3)*
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosHeartStore.kt:51-60` → `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosHeartStore.kt:92-100` → `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosViewModel.kt:40-47` → `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosRoute.kt:96-104`

---

#### A5 · Trigger trước khi chèn: chặn tự thả tim và đặt trọng số *(background, no FE)*
`— (trigger BEFORE INSERT on kudos_hearts)` → `public.kudos_hearts_before_insert`
`FR-003` `FR-602` `BR-002` `BR-003` `ALG-001` `US001` · `SCR005_Kudos` *(không có giao diện)*

**Who** · *không có người dùng — DB tự chạy mỗi lần chèn từ A2*
**FE** · *none*
**Request** · *không có yêu cầu HTTP riêng* — dòng mới `NEW` từ A2: `kudos_id`, `user_id`, `weight` do client gửi (nếu có, sẽ bị ghi đè).
**BE** · hàm `kudos_hearts_before_insert` là SECURITY DEFINER, chạy với `search_path = ''` và gọi bảng bằng tên đầy đủ (`public.kudos`, `public.sunners`, `public.special_days`); phải chạy quyền chủ sở hữu vì `authenticated` không có quyền đọc trực tiếp ba bảng này (không lộ `sunners.email` cho client); `revoke execute from public`.
**Rule**
- **BR-002 — Người gửi không được tự thả tim Kudos của mình.** Hàm so email của người gửi Kudos (qua `sunners`) với claim `email` ở cấp ngoài của JWT (`auth.jwt() ->> 'email'`); khớp thì raise lỗi, không chèn. Tuyệt đối không đọc `user_metadata` vì người dùng tự sửa được nó. JWT không có email, hoặc email không khớp Sunner nào thì không coi là người gửi (tim vẫn ghi theo `auth.uid()`) *(§ 4.4)*.
- **BR-003 — Trọng số tim do DB đặt theo ngày thả, không theo giá trị client gửi; mỗi lần thả (kể cả thả lại sau khi bỏ) tính theo ngày của lần chèn đó.** Hàm gán `NEW.created_at := now()` (client không chọn được ngày) rồi `NEW.weight` = 2 nếu ngày Asia/Ho_Chi_Minh của `created_at` có trong `special_days`, ngược lại 1 (qua `kudos_heart_weight_for`); giá trị do client gửi bị ghi đè hoàn toàn (`ALG-001`: tính ngày Asia/Ho_Chi_Minh từ `now()` rồi tra `special_days`, § 4.5).
**Result**
- Ghi `kudos_hearts` ← cùng dòng đang chèn, với `weight` đã đặt; hoặc huỷ lệnh chèn bằng một lỗi khi người gửi tự thả tim. Chính sách RLS (WITH CHECK `user_id = auth.uid()`) vẫn chạy sau trigger nên giả `user_id` bị từ chối với `42501`.
**State** · `SM-001`: không đổi trạng thái giao diện; chỉ ghi dòng `kudos_hearts` hoặc từ chối chèn (lỗi sang A4) *(§ 4.3)*
**Source:** `backend/supabase/migrations/20261209164000_create_kudos_hearts_and_special_days.sql:54-98`

---

#### A6 · Dựng nút tim từ nguồn trạng thái
Nội bộ app → `KudosCardUiMapper#card` (trường `heart`)
`FR-101` `FR-201` `FR-202` `FR-203` `BR-002` `DEC-001` `SM-001` `US003` `US004` · `SCR005_Kudos`

**Who** · Sunner đã đăng nhập *(gate A0 — § 4.4)*
**FE** · hàm thuần của giao diện: nhận bản ghi tim của một Kudos (số tim, cờ mình đã tim, cờ Kudos do mình gửi, đang chờ) và trả mô hình nút tim cho thẻ ở Highlight và All Kudos (F005 dựng thẻ, F006 dựng nút). Màu xám/đỏ lấy từ mã màu của giao diện, không đặt màu cứng ở đây.
**Rule**
- **BR-002 — Người gửi không tự thả tim Kudos của mình** (DB là rào thật, A5); giao diện thêm một lớp bằng cách làm nút vô hiệu *(§ 4.4)*.
- `DEC-001` quyết định nút hiện thế nào (`SM-001` cho biết trạng thái chờ, § 4.3):

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-001** | render | Kudos do mình gửi | Số tim hiện, icon xám, vô hiệu | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosCardUiMapper.kt:25-36` |
| **DEC-001** | render | `SM-001` ở `Adding` hoặc `Removing` | Spinner nhỏ thay icon; số và màu như trước | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosCardUiMapper.kt:25-36` |
| **DEC-001** | render | `SM-001` ở `Hearted` | Icon đỏ, số tim | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosCardUiMapper.kt:25-36` |
| **DEC-001** | render | `SM-001` ở `NotHearted` | Icon xám, số tim, bấm được | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosCardUiMapper.kt:25-36` |

**Result** · read-only — **không ghi DB**. Mô hình nút chỉ phục vụ vẽ giao diện; số hiện luôn là số người đã tim do máy chủ trả (BR-006).
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosCardUiMapper.kt:25-36` → `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/components/KudosHeartButton.kt:34-72`

---

### 3.2 CAP-02 — Tim nhân đôi vào ngày đặc biệt

#### A7 · Lấy cờ "hôm nay là ngày đặc biệt" từ dòng chỉ số cá nhân
Nội bộ app → `KudosUiMapper#toUi` (`showDoubleBadge = isSpecialDay`)
`FR-204` `US006` · `SCR005_Kudos`

**Who** · Sunner đã đăng nhập; chạy mỗi khi khối chỉ số kèm quà của F005 có dữ liệu mới *(gate A0 — § 4.4)*
**FE** · không có giao diện riêng; kết quả đi tới A8.
**BE** · hàm thuần đọc cột `is_special_day` của dòng `kudos_my_stats` mà F005 đã tải. App không đọc `special_days` và không tính ngày ở máy: máy chủ tính "hôm nay" theo Asia/Ho_Chi_Minh trong khung nhìn. Khối chỉ số chưa tải xong hoặc lỗi thì cờ coi là `false` (huy hiệu ẩn).
**Result** · read-only — **không ghi DB**. Trọng số tim thật luôn do A5 đặt, nên huy hiệu lệch chỉ là lệch hiển thị.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosUiMapper.kt:69-82` → `android/app/src/main/java/com/thanhdnv/saa/kudos/SupabaseKudosRepository.kt:60-69` → `backend/supabase/migrations/20261209201000_create_kudos_read_views.sql:71-87`

---

#### A8 · Hiện huy hiệu "x2"
Nội bộ app → `KudosStatsCard` (`StatRow` có `showDoubleBadge`)
`FR-204` `DEC-003` `US006` · `SCR005_Kudos`

**Who** · Sunner đã đăng nhập *(gate A0 — § 4.4)*
**FE** · huy hiệu "x2" ở vùng thống kê cá nhân theo thiết kế iOS (mục S); đã chốt đặt cạnh "Số tim bạn nhận được"; F005 dựng khối thống kê (functional § 3 D005).
**Rule**
- `DEC-003` quyết định huy hiệu "x2" hiện hay ẩn:

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-003** | render | cờ `is_special_day` bằng `true` | Huy hiệu "x2" hiện | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosUiMapper.kt:69-82` |
| **DEC-003** | render | cờ `false`, khối chỉ số lỗi hoặc chưa tải | Huy hiệu ẩn | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosUiMapper.kt:69-82` |

**Result** · read-only — **không ghi DB**.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/components/KudosStatsCard.kt:62-90` → `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosUiMapper.kt:74`

---

### 3.3 Edge cases

| Action | Scenario | Behavior |
|---|---|---|
| A1 | Bấm liên tiếp trên một Kudos khi đang chờ | Lần bấm sau bị bỏ qua (BR-008) |
| A1 · A6 | Kudos do mình gửi | A1 không làm gì, A6 dựng nút xám vô hiệu (DEC-001, DEC-002) |
| A2 · A4 | Thả trùng từ máy khác (SQLSTATE `23505`) | Coi là đã tim, đọc lại số từ khung nhìn, không toast (BR-001) |
| A2 · A4 | Kudos bị xoá trong lúc thả (vi phạm khoá ngoại, `23503`) | `Failure`: trạng thái trước giữ nguyên, toast lỗi |
| A2 · A5 | Gọi thẳng API để tự thả tim | Trigger raise lỗi, không có dòng nào được chèn |
| A2 | Ghi `user_id` của người khác | RLS từ chối với `42501` |
| A2 | Client gửi `weight` | Trigger ghi đè, giá trị client bị bỏ qua |
| A3 · A4 | Tim đã bị xoá từ nơi khác | Xoá 0 dòng vẫn là thành công; trạng thái sau cùng là chưa tim |
| A5 | Chèn đúng lúc qua nửa đêm Asia/Ho_Chi_Minh | Trọng số theo ngày tại `now()` của lệnh chèn (ALG-001) |
| A5 | JWT không có email, hoặc email không khớp Sunner nào | Không coi là người gửi; tim ghi theo `auth.uid()` |
| A7 · A8 | Khối chỉ số của F005 lỗi hoặc chưa tải | Huy hiệu ẩn; lỗi báo theo popup chung của F005, tim không thêm popup riêng; thả tim vẫn bình thường |
| A4 | 401 khi ghi | Coi như `Failure`: trạng thái giữ nguyên, một toast lỗi, không hộp thoại phiên hết hạn (FR-604) |
| A2 · A3 | Bỏ tim rồi thả lại vào ngày khác loại (thường ↔ đặc biệt) | Dòng cũ bị xoá cùng trọng số đã lưu; dòng mới nhận trọng số theo ngày của lần thả lại (BR-003, BR-004) |
| A2 | Gọi thẳng PostgREST đọc `kudos_hearts` | Chỉ thấy dòng của chính mình (RLS SELECT theo chủ dòng), không thấy ai khác đã tim |
| A1-A8 | Người chưa đăng nhập (`anon`) | Ghi và đọc `kudos_hearts`/`special_days` đều bị từ chối vì không được cấp quyền (A0 — § 4.4, BR-007) |

## 4. Shared Foundation

### 4.1 Components

| Component | Responsibility | Used in | File |
|---|---|---|---|
| `KudosHeartStore` | Giữ nguồn trạng thái tim theo `kudosId` (`KudosState.hearts`), chọn thả hay bỏ, chống gửi trùng, đọc lại Kudos sau khi ghi, phát sự kiện toast lỗi | A1, A4 | `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosHeartStore.kt:21-110` |
| `SupabaseKudosHeartRepository` | Ghi và xoá dòng tim qua supabase-kt, phân loại kết quả thành `Done`, `AlreadyHearted`, `Failure` (đọc lại Kudos là việc của `KudosHeartStore` qua `SupabaseKudosRepository#loadKudos`) | A2, A3 | `android/app/src/main/java/com/thanhdnv/saa/kudos/SupabaseKudosHeartRepository.kt:15-48` |
| `KudosCardUiMapper#card`, `KudosUiMapper#toUi`, `KudosHeartButton`, `KudosStatsCard` | Dựng mô hình và nút tim (trường `heart`), huy hiệu "x2" từ cờ `is_special_day` của dòng chỉ số F005 | A6, A7, A8 | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosCardUiMapper.kt:25-36` |
| `kudos_hearts_before_insert` *(SQL, SECURITY DEFINER)*, `kudos_heart_weight_for` | Chặn tự thả tim, đặt `weight` và `created_at` | A5 | `backend/supabase/migrations/20261209164000_create_kudos_hearts_and_special_days.sql:54-98` |

### 4.2 Data Model

```mermaid
erDiagram
    KUDOS ||--o{ KUDOS_HEARTS : "nhận tim"
    AUTH_USERS ||--o{ KUDOS_HEARTS : "thả tim"
    KUDOS_HEARTS {
        uuid kudos_id PK
        uuid user_id PK
        smallint weight
        timestamptz created_at
    }
    SPECIAL_DAYS {
        date day PK
    }
```

`kudos` và `sunners` do F005 sở hữu; `kudos_hearts.kudos_id` có khoá ngoại tới `kudos(id)` (`ON DELETE CASCADE`, đã chốt — § 5.3), `user_id` tham chiếu `auth.users`. `special_days` không có quan hệ khoá ngoại; trigger và khung nhìn `kudos_my_stats` của F005 (đều chạy quyền chủ sở hữu) tra theo ngày, client không đọc trực tiếp.

#### Key Entities

| Entity | Table | Key Columns | Purpose |
|--------|-------|-------------|---------|
| KudosHeart | `kudos_hearts` | `kudos_id`, `user_id` (mặc định `auth.uid()`), `weight` (1 hoặc 2, NOT NULL, do trigger đặt), `created_at` (mặc định `now()`); khoá chính `(kudos_id, user_id)` | Một tim của một Sunner cho một Kudos (A2, A3, A5); client chỉ đọc được dòng của chính mình |
| SpecialDay | `special_days` | `day` (date, khoá chính; ngày theo Asia/Ho_Chi_Minh) | Danh sách ngày đặc biệt do quản trị seed; client không có quyền đọc, chỉ trigger (A5) và khung nhìn chỉ số của F005 (cờ cho A7) đọc |

#### Polymorphic Behavior

N/A — no discriminator fields in Key Entities.

### 4.3 State Management

### Trạng thái nút tim của một Kudos gồm NotHearted, Adding, Hearted, Removing và Disabled (SM-001)
**kind:** ui
**Linked FR:** FR-203
**Used in:** A1, A4, A6
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosState.kt:13-14` → `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosHeartStore.kt:41-61` → `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosCardUiMapper.kt:35` (Adding/Removing = `HeartEntry.pending` kèm cờ `hearted` trước đó; Disabled = `KudosHeartUi.enabled = false` khi `sentByMe`)

```mermaid
stateDiagram-v2
    [*] --> NotHearted
    NotHearted --> Adding : A1 bấm tim
    Adding --> Hearted : A4 thả thành công hoặc đã tồn tại
    Adding --> NotHearted : A4 lỗi, hoàn về trạng thái trước
    Hearted --> Removing : A1 bấm tim
    Removing --> NotHearted : A4 bỏ thành công
    Removing --> Hearted : A4 lỗi, hoàn về trạng thái trước
    [*] --> Disabled : Kudos do mình gửi
```

`Disabled` không có cạnh ra: Kudos do mình gửi giữ trạng thái này trong suốt thời gian hiển thị. Số tim luôn lấy từ máy chủ (FR-406); trạng thái này chỉ lưu cờ đã tim, đang chờ và cờ của mình.

**Action transitions:** guard và hệ quả của từng cạnh nằm ở Rule/Result của action ghi trên cạnh (§ 3.1) — không lặp lại ở đây.

### 4.4 Shared Rules

#### Bin 3 — cross-cutting, belongs to no single action

**A0 · FR-001 / FR-002 / FR-004 — Dữ liệu tim nằm ở `kudos_hearts` và `special_days`; người thả mặc định là người đang đăng nhập.**
Nền dữ liệu cho A2, A3, A5, A7, không thuộc riêng action nào: `kudos_hearts(kudos_id, user_id default auth.uid(), weight, created_at)` khoá chính `(kudos_id, user_id)`; `special_days(day)` do quản trị seed (qua `backend/supabase/seed_kudos.sql` khi `supabase db reset`, có một ngày đặc biệt mẫu cố định; E2E tự thêm ngày hôm nay bằng quyền quản trị ngoài app, functional § 3 D007), app không đọc trực tiếp. App không bao giờ gửi `user_id` hay `weight`.
**Source:** `backend/supabase/migrations/20261209164000_create_kudos_hearts_and_special_days.sql:28-44` → `backend/supabase/migrations/20261209164000_create_kudos_hearts_and_special_days.sql:100-124`

**A0 · FR-407 / BR-005 / BR-006 — "Số tim bạn nhận được" là tổng trọng số; số trên thẻ và thứ hạng Highlight đếm số người tim.**
Hai cách đếm cùng tồn tại và không được nhầm: (1) số trên thẻ và thứ hạng top 5 của Highlight = số dòng `kudos_hearts` của Kudos (BR-006); (2) "Số tim bạn nhận được" ở chỉ số cá nhân = tổng `weight` của mọi dòng tim trên các Kudos có người gửi là Sunner khớp email của mình (BR-005). Việc tính nằm ở khung nhìn đọc của F005 (cùng migration của F005 sau bảng của feature này); feature này chỉ định nghĩa hai luật và bảo đảm cột `weight` đúng. Tài khoản không khớp Sunner nào hoặc chưa ai tim cho kết quả 0 (US007). Bỏ tim rồi thả lại: dòng cũ mất cùng trọng số đã lưu, dòng mới có trọng số theo ngày của lần thả lại.
**Source:** `backend/supabase/migrations/20261209201000_create_kudos_read_views.sql:71-87` → `backend/supabase/migrations/20261209201000_create_kudos_read_views.sql:31-56`
```text
so_tim_tren_the(kudos)      = count(dong kudos_hearts cua kudos)
xep_hang_highlight          = so_tim_tren_the giam dan, hoa thi kudos moi hon truoc, roi theo id
so_tim_ban_nhan_duoc(sunner) = sum(weight cua moi dong kudos_hearts tren cac kudos do sunner da gui)
```

**A0 · FR-601 / FR-603 / BR-007 — Mỗi người chỉ đọc, thêm và xoá dòng tim của mình; `special_days` không cho client đọc; người chưa đăng nhập bị từ chối.**
Áp dụng cho mọi action của feature và là chính sách theo từng người dùng đầu tiên của app (mục còn mở "phân quyền theo từng người dùng" của `docs/system/permissions.md`, cập nhật khi promote). `kudos_hearts`: bật RLS; SELECT cho `authenticated` với `using (user_id = (select auth.uid()))` (chỉ dòng của mình; cần để xoá có lọc và đọc lại, và để không lộ ai đã tim gì); INSERT `with check (user_id = (select auth.uid()))`; DELETE `using (user_id = (select auth.uid()))`; không có chính sách UPDATE nên không sửa được `weight`. Bảng grant: `revoke all` khỏi `anon, authenticated`, rồi `grant select, insert, delete` cho `authenticated`, không cho `anon`. `special_days`: bật RLS, không có chính sách nào và `revoke all` khỏi `anon, authenticated` (không cấp lại) nên client không đọc được; trigger (SECURITY DEFINER) và khung nhìn `kudos_my_stats` của F005 (quyền chủ sở hữu) đọc thay. Số tim của mọi người chỉ ra ngoài dưới dạng đếm `hearts_count` cùng cờ `hearted_by_me` qua khung nhìn `kudos_feed` của F005; không đường nào trả `user_id` của người khác. Hàm trigger: SECURITY DEFINER, `set search_path = ''`, `revoke execute from public`. `anon` bị từ chối. *[INFERRED]* Chọn khung nhìn quyền chủ sở hữu thay cho `security_invoker`: đếm tim của mọi người cần đọc mọi dòng `kudos_hearts`, mà `security_invoker` buộc phải mở SELECT toàn bảng cho client (lộ ai đã tim gì); giữ bảng đóng và chỉ cho ra số đếm là cách duy nhất vừa đếm đúng vừa không lộ; lý do đầy đủ và pgTAP kiểm cột trả ra nằm ở F005 § 4.4.
**Source:** `backend/supabase/migrations/20261209164000_create_kudos_hearts_and_special_days.sql:100-124`
```text
bat RLS tren kudos_hearts va special_days
kudos_hearts: SELECT cho authenticated, using user_id = auth.uid() (chi dong cua minh)
kudos_hearts: INSERT cho authenticated, with check user_id = auth.uid()
kudos_hearts: DELETE cho authenticated, using user_id = auth.uid()
khong co chinh sach UPDATE
special_days: khong cap quyen cho client; chi trigger va khung nhin (chu so huu) doc
REVOKE ALL khoi anon va authenticated roi GRANT dung quyen o tren
```

#### Bin 2 — used by ≥2 named actions

**BR-001 — Mỗi Sunner có tối đa một tim cho mỗi Kudos; thả trùng là "đã tim", không phải lỗi.**
Used in: **A2** · **A4**. Khoá chính `(kudos_id, user_id)` làm DB từ chối dòng thứ hai bằng `23505`; A2 nhận `23505` và trả `AlreadyHearted`, A4 hiện trạng thái đã tim mà không phát toast.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/SupabaseKudosHeartRepository.kt:22-25` → `backend/supabase/migrations/20261209164000_create_kudos_hearts_and_special_days.sql:34-41`
```text
chen(kudos_id) -> neu da co dong (kudos_id, user_id): loi 23505
23505 -> AlreadyHearted -> doc lai tu khung nhin -> hien da tim, khong toast
```

**BR-002 — Người gửi một Kudos không được tự thả tim Kudos đó.**
Used in: **A5** · **A6**. DB là rào thật: A5 raise lỗi khi email người gửi khớp claim `email` cấp ngoài của JWT; A6 thêm lớp giao diện bằng nút xám vô hiệu để người dùng hiểu, nhưng không thay được lớp DB.
**Source:** `backend/supabase/migrations/20261209164000_create_kudos_hearts_and_special_days.sql:70-93` → `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosCardUiMapper.kt:35`
```text
nguoi_gui_email = sunners.email cua kudos.sender_id
neu lower(nguoi_gui_email) = lower(auth.jwt() ->> 'email'): raise loi, khong chen
khong doc user_metadata
```

**BR-009 — Trạng thái tim của một Kudos có một nguồn duy nhất theo `kudosId`.**
Used in: **A1** · **A4**. Highlight và All Kudos đọc cùng một bản ghi nên số tim, màu và trạng thái chờ khớp nhau; không sao chép trạng thái theo từng danh sách. A1 chống gửi trùng dựa trên chính bản ghi này (BR-008), A4 ghi kết quả vào nó.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosState.kt:13-65` → `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosHeartStore.kt:63-73`
```text
nguon_trang_thai: Map<kudosId, BanGhiTim>
danh_sach_highlight va danh_sach_all_kudos chi doc nguon_trang_thai
ghi ket qua -> cap nhat mot ban ghi -> ca hai danh sach doi theo
```

### 4.5 Algorithms & Integrations

### Xác định ngày Asia/Ho_Chi_Minh của lúc chèn và tra bảng ngày đặc biệt để ra trọng số (ALG-001)
**Linked FR:** FR-003
**Used in:** A5
**Source:** `backend/supabase/migrations/20261209164000_create_kudos_hearts_and_special_days.sql:54-67` → `backend/supabase/migrations/20261209164000_create_kudos_hearts_and_special_days.sql:70-93`
**Input:** thời điểm chèn (`now()`), bảng `special_days` · **Output:** trọng số 1 hoặc 2 · **Complexity:** O(1) (tra theo khoá chính)
**Description:** đổi thời điểm chèn sang ngày theo múi giờ Asia/Ho_Chi_Minh rồi tra `special_days`; có thì 2, không thì 1. Dùng thời điểm của DB chứ không dùng giờ client, nên người dùng không chọn được ngày; mỗi lần chèn (kể cả thả lại sau khi bỏ) tính lại theo ngày của chính lần chèn đó. Ranh giới nửa đêm Asia/Ho_Chi_Minh phải có test riêng (pgTAP).

**Pseudocode:**
```text
ngay = (now() at time zone 'Asia/Ho_Chi_Minh')::date
neu ton_tai dong special_days voi day = ngay: weight = 2
nguoc lai: weight = 1
gan weight vao dong dang chen (ghi de gia tri client)
```

### Ghi và xoá tim, đọc ngày đặc biệt từ app qua supabase-kt và PostgREST (INT-001)
**Linked FR:** FR-401
**Used in:** A2, A3
**Source:** `android/app/src/main/java/com/thanhdnv/saa/kudos/SupabaseKudosHeartRepository.kt:15-48` → `android/app/src/main/java/com/thanhdnv/saa/content/LoadResult.kt:23-45`
**Type:** api-call
**Target:** PostgREST của Supabase local: bảng `kudos_hearts` (chèn, xoá) và khung nhìn `kudos_feed` của F005 (đọc lại sau khi ghi)
**Payload:** chèn chỉ có `kudos_id`; xoá lọc theo `kudos_id`. Không gửi `user_id`, `weight`, khoá bí mật nào.
**Failure handling:** không thử lại tự động. `loadCatching` (đã có) phân loại 401 → `Unauthorized`, lỗi khác → `Failure`; riêng đường ghi tim đổi `Unauthorized` thành `Failure` (toast lỗi, không hộp thoại phiên hết hạn — functional § 3 D006), còn các lần đọc của F005 giữ cách xử lý 401 của F001. Thêm phân loại `23505` thành `AlreadyHearted` ở A2. Lần đọc lại khung nhìn lỗi sau khi ghi thành công thì coi cả thao tác là `Failure` để hoàn về trạng thái trước và để người dùng thử lại. *(đây là đường ghi đầu tiên của app; `loadCatching` hiện mang hình đọc, xem § 5.3)*

### 4.6 Configuration

```text
HEART_TIMEZONE = Asia/Ho_Chi_Minh   # múi giờ tính ngày đặc biệt trong trigger (A5) và trong khung nhìn `kudos_my_stats` của F005 (cờ cho A7)
HEART_WEIGHT_NORMAL = 1             # trọng số một tim ngày thường (A5)
HEART_WEIGHT_SPECIAL = 2            # trọng số một tim ngày đặc biệt (A5)
```

Không có biến môi trường mới, không có khoá mới trong BuildConfig.

**Client behavior:** see behavior-logic.md, permissions.md, architecture.md

## 5. Verification & Technical Notes

### 5.1 Technical Verification

- **SC-001** *(A0, A2)* người chưa đăng nhập (`anon`) không đọc được và không ghi được `kudos_hearts`, `special_days`; `authenticated` không đọc được `special_days` trực tiếp (covers FR-601, BR-007)
- **SC-002** *(A5)* tim thả vào ngày thường có `weight` 1, vào ngày có trong `special_days` có `weight` 2; bỏ tim rồi thả lại vào ngày khác loại lấy trọng số theo ngày của lần thả lại (covers FR-003, BR-003, BR-004)
- **SC-003** *(A2, A5)* giá trị `weight` do client gửi bị ghi đè bằng giá trị do trigger đặt (covers FR-004, FR-603)
- **SC-004** *(A5)* người gửi tự thả tim Kudos của mình bị trigger từ chối; email lấy từ claim cấp ngoài của JWT, không từ `user_metadata` (covers FR-602, BR-002)
- **SC-005** *(A2)* thả lần hai cùng Kudos trả `23505` (covers FR-405, BR-001)
- **SC-006** *(A2)* chèn với `user_id` của người khác bị RLS từ chối `42501` (covers FR-603, BR-007)
- **SC-007** *(A3)* xoá tim của người khác ảnh hưởng 0 dòng (covers FR-603, BR-004)
- **SC-008** *(A5)* ranh giới nửa đêm Asia/Ho_Chi_Minh: chèn trước và sau 00:00 cho trọng số theo đúng ngày (covers BR-003)
- **SC-009** *(A0)* khung nhìn `kudos_feed` của F005 (quyền chủ sở hữu) đếm đúng tim của mọi người ở `hearts_count`, `hearted_by_me` đúng theo người gọi, và không có cột `user_id` hay `email` (bài kiểm này nằm ở F005, F006 chỉ cung cấp dữ liệu; covers BR-006)
- **SC-010** *(A1, A4, A6)* test đơn vị của store: chống gửi trùng khi đang chờ, hoàn về trạng thái trước khi lỗi, đồng bộ hai danh sách theo `kudosId`, `23505` thành đã tim, nút vô hiệu trên Kudos của mình (covers FR-202, FR-403, FR-404, FR-405, BR-008, BR-009)
- **SC-011** *(A1-A8)* E2E A22 trên thiết bị: Home → Kudos → lọc → thả tim (mở rộng test có sẵn); huy hiệu "x2" kiểm bằng dữ liệu ngày đặc biệt do chính test thêm (functional § 3 D007)
- **SC-012** *(A0, A2)* pgTAP: `authenticated` đọc `kudos_hearts` chỉ thấy dòng của chính mình (dòng của người khác không đọc được, đếm hàng bằng đúng số tim của mình), `select` trên `special_days` bị từ chối, và không khung nhìn nào của F005 trả ra `user_id` của người khác (covers FR-601, FR-603, BR-007)

#### US001 *(A1, A2, A5)*

**Independent Test:** thả tim trên Kudos của người khác, kiểm bảng `kudos_hearts` có đúng một dòng với `user_id` của mình và trọng số đúng ngày.

**Acceptance Scenarios:**

1. **Given** mình chưa tim, **When** bấm tim, **Then** có một dòng mới trong `kudos_hearts` với `user_id = auth.uid()` và `weight` 1 (hoặc 2 vào ngày đặc biệt); số tim trên thẻ tăng 1.
2. **Given** mình đã tim từ máy khác, **When** bấm tim, **Then** DB trả `23505`, app hiện đã tim, không toast.

#### US002 *(A1, A3)*

**Independent Test:** bỏ tim đã thả, kiểm dòng tương ứng biến mất và các dòng khác còn nguyên.

**Acceptance Scenarios:**

1. **Given** mình đã tim, **When** bấm tim, **Then** dòng của mình bị xoá và số tim giảm 1.
2. **Given** tim đã bị xoá từ nơi khác, **When** bấm tim, **Then** xoá 0 dòng, app hiện chưa tim, không toast.

#### US003 *(A6)*

**Independent Test:** dựng thẻ của Kudos do mình gửi, kiểm mô hình nút là vô hiệu.

**Acceptance Scenarios:**

1. **Given** Kudos do mình gửi, **When** dựng nút, **Then** nút xám vô hiệu và vẫn có số tim.
2. **Given** nút vô hiệu, **When** bấm, **Then** `onHeartTap` không gọi A2 hay A3.

#### US004 *(A4, A6)*

**Independent Test:** cho cùng một `kudosId` ở hai danh sách, đổi trạng thái qua store, kiểm cả hai mô hình nút đổi.

**Acceptance Scenarios:**

1. **Given** cùng Kudos ở Highlight và All Kudos, **When** thả tim ở một nơi, **Then** cả hai nút cùng đổi spinner rồi đỏ, cùng số.
2. **Given** một nơi đang chờ, **When** bấm nơi kia, **Then** không gửi yêu cầu thứ hai.

#### US005 *(A4)*

**Independent Test:** giả lập repository trả `Failure`, kiểm trạng thái hoàn về và có đúng một sự kiện toast.

**Acceptance Scenarios:**

1. **Given** repository trả `Failure`, **When** bấm tim, **Then** trạng thái và số như trước khi bấm, một toast lỗi.
2. **Given** máy chủ trả 401 cho lần ghi (repository trả `Failure`), **When** bấm tim, **Then** trạng thái như trước, một toast lỗi, không có hộp thoại phiên hết hạn từ lần ghi này.

#### US006 *(A7, A8)*

**Independent Test:** cho dòng chỉ số có `is_special_day` bằng `true` hoặc `false`, kiểm huy hiệu hiện hoặc ẩn.

**Acceptance Scenarios:**

1. **Given** dòng chỉ số có `is_special_day` = true (hôm nay là ngày đặc biệt), **When** mở màn Kudos, **Then** huy hiệu "x2" hiện cạnh "Số tim bạn nhận được".
2. **Given** `is_special_day` = false hoặc khối chỉ số lỗi, **When** mở màn Kudos, **Then** huy hiệu ẩn.

#### US007 *(A0)*

**Independent Test:** chèn tim ngày thường và ngày đặc biệt trên cùng Kudos của mình, kiểm tổng trọng số do khung nhìn của F005 trả.

**Acceptance Scenarios:**

1. **Given** một tim trọng số 1 và một tim trọng số 2 trên Kudos mình gửi, **When** xem chỉ số, **Then** "Số tim bạn nhận được" là 3.
2. **Given** chưa Kudos nào được tim, **When** xem chỉ số, **Then** giá trị là 0.

### 5.2 Assumptions

- *(A5)* Trigger là SECURITY DEFINER có `search_path = ''` vì `authenticated` không có quyền đọc trực tiếp `kudos`, `sunners`, `special_days` (đã chốt cùng F005: app chỉ đọc qua khung nhìn, không lộ `email`).
- *(A2)* BEFORE trigger chạy trước khi RLS WITH CHECK được tính, nên giả `user_id` vẫn đi qua trigger rồi bị `42501` ở bước RLS; trigger không dựa vào `NEW.user_id`.
- *(A7)* Cờ `is_special_day` do khung nhìn `kudos_my_stats` tính theo Asia/Ho_Chi_Minh ở máy chủ, nên app không có múi giờ riêng và không lệch với trigger.
- *(A2)* Khung nhìn `kudos_feed` của F005 có `hearts_count`, `hearted_by_me` và `sent_by_me`, đủ để đọc lại một Kudos theo `kudosId`.

### 5.3 Unresolved Questions

1. ~~**Mã lỗi khi tự thả tim** *(A5)*~~ **Đã chốt** (orchestrator, clarifications.md): `RAISE EXCEPTION` mặc định (SQLSTATE `P0001`) với thông điệp cố định; test pgTAP dùng `throws_ok` với mã này.
2. ~~**Trường lỗi của supabase-kt 3.9.0** *(A2)*~~ **Đã chốt**: `PostgrestRestException.code` mang SQLSTATE; `SupabaseKudosHeartRepository#add` so với `23505` (`SupabaseKudosHeartRepositoryTest`).
3. ~~**Hình dạng `loadCatching` cho ghi** *(A2, A3)*~~ **Đã chốt**: dùng lại `loadCatching` qua `heartWrite`, `Unauthorized` và `Failure` cùng thành `HeartWriteResult.Failure`.
4. ~~**Hợp đồng với F005** *(A1, A2, A6)*~~ **Đã chốt**: khung nhìn `kudos_feed` có `hearts_count`, `hearted_by_me` và `sent_by_me` ( `sent_by_me` do máy chủ so email, orchestrator); đọc lại một dòng theo `kudosId` bằng lọc `id` trên `kudos_feed`; F005 sở hữu khung nhìn, F006 chỉ dùng.
5. ~~**Hợp đồng chỗ hiện toast chung** *(A4)*~~ **Đã chốt**: F001 cung cấp `ShellToast#show(message)` (tên thiết kế); F006 chỉ gọi nó khi lỗi; quy tắc mới thay cũ, cùng chữ bỏ qua, không hàng đợi.
6. ~~**`ON DELETE` của `kudos_hearts.kudos_id`** *(A0)*~~ **Đã chốt** *[INFERRED]*: `CASCADE`, vì không có đường xoá Kudos qua API nên không ảnh hưởng người dùng; dòng tim đi theo Kudos.
7. ~~**`grant insert (cột)` cho riêng `kudos_id`** *(A0)*~~ **Đã chốt** *[INFERRED]*: không dùng (KISS); trigger ghi đè `weight` và RLS ép `user_id`, đã có SC-003 và SC-006 chứng minh.
8. ~~**Ghi tim có qua cổng phiên sẵn sàng không** *(A2, A3)*~~ **Đã chốt theo mã (khác bản dự kiến [INFERRED] trước đây là "không")**: có; `KudosHeartStore#written` gọi `awaitSessionReady` trước khi ghi, chưa sẵn sàng (quá 3 giây hoặc không còn phiên) thì không gửi yêu cầu, kết quả là thất bại và toast lỗi (`KudosHeartStore.kt:79-81`).

### 5.4 Source References

Đối chiếu với mã trên nhánh `feat/home-kudos` (2026-12-10). Dòng nguồn của từng action, SM, ALG, INT nằm ở `**Source:**` của khối đó.

| Action | Symbol | Path | Purpose |
|---|---|---|---|
| A1, A4 | `KudosHeartStore#onHeartTap`, `written`, `settle` | `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosHeartStore.kt:41-100` | Chọn thả hay bỏ, một yêu cầu chờ mỗi Kudos, ghi rồi đọc lại, hoàn về khi lỗi |
| A2, A3 | `SupabaseKudosHeartRepository#add`, `remove` | `android/app/src/main/java/com/thanhdnv/saa/kudos/SupabaseKudosHeartRepository.kt:15-48` | Chèn `{kudos_id}` và xoá theo `kudos_id`; `23505` thành `AlreadyHearted` |
| A4 | `KudosEvent.HeartFailed` | `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosState.kt:49-53` | Sự kiện toast lỗi một lần |
| A6 | `KudosCardUiMapper#card`, `KudosHeartButton` | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosCardUiMapper.kt:25-36` | Mô hình và nút tim (vô hiệu khi `sentByMe`) |
| A7, A8 | `KudosUiMapper#toUi`, `KudosStatsCard` | `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudosUiMapper.kt:69-82` | Cờ `is_special_day` thành huy hiệu "x2" |
| A5 | `kudos_hearts_before_insert`, `kudos_heart_weight_for` | `backend/supabase/migrations/20261209164000_create_kudos_hearts_and_special_days.sql:54-98` | Chặn tự tim (`P0001`), ghi đè `weight` và `created_at` |
| A0 | RLS và grant `kudos_hearts`, `special_days` | `backend/supabase/migrations/20261209164000_create_kudos_hearts_and_special_days.sql:100-124` | Chỉ dòng của mình; `special_days` đóng; không cấp gì cho `anon` |
| A0 | `kudos_my_stats`, `kudos_feed` | `backend/supabase/migrations/20261209201000_create_kudos_read_views.sql:31-87` | `hearts_received` là tổng trọng số, `hearts_count` đếm người |

Lệch so với bản thiết kế, đã chấp nhận hoặc đã ghi: ghi tim chờ cổng phiên sẵn sàng (mục 8 ở § 5.3); trigger ghi đè thêm `created_at`; `is_special_day` của khung nhìn viết thẳng quy tắc của trigger thay vì gọi `kudos_heart_weight_for` (hàm trong khung nhìn chạy bằng quyền người gọi mà client không có EXECUTE), pgTAP kiểm hai nơi khớp nhau; `seed_kudos.sql` tạo `auth.users` không mật khẩu làm người thả tim mẫu (không bao giờ nạp bằng `db push --include-seed` hay trên nhánh preview). Mục đã ghi cho triển khai: W4, danh tính người gửi tin claim `email` cấp ngoài của JWT nên provider email của Supabase đã host phải giữ tắt (xem `docs/system/permissions.md` § 3).

#### Data Flow

```text
Bấm tim -> KudosHeartStore#onHeartTap (DEC-002: thả hay bỏ; BR-008 chống gửi trùng) -> trạng thái Adding/Removing (derived from § 3, A1)
Adding -> SupabaseKudosHeartRepository#add -> chèn {kudos_id} qua PostgREST (INT-001) -> trigger đặt weight, chặn tự thả tim (ALG-001) -> dòng kudos_hearts (derived from § 3, A2, A5)
Removing -> SupabaseKudosHeartRepository#remove -> xoá theo kudos_id, chỉ dòng của mình (RLS) (derived from § 3, A3)
Kết quả -> KudosHeartStore#written đọc lại dòng Kudos từ kudos_feed (loadKudos) -> KudosHeartStore#settle -> nguồn trạng thái theo kudosId -> cả hai danh sách (derived from § 3, A4)
Lỗi (kể cả 401) -> hoàn về trạng thái trước + sự kiện toast qua chỗ hiện toast chung của F001, không hộp thoại phiên hết hạn (derived from § 3, A4)
Khối chỉ số của F005 tải xong -> KudosUiMapper#toUi (is_special_day của kudos_my_stats) -> huy hiệu "x2" hiện hoặc ẩn (derived from § 3, A7, A8)
```

### 5.5 Artifact References

| Artifact | File | Codes Used | Reviewed |
|----------|------|------------|----------|
| System Overview | TBD (draft) | TBD (draft) | [ ] |
| Architecture | TBD (draft) | TBD (draft) | [ ] |
| Feature List | [feature-list.md](../feature-list.md) | F006 | [x] |
| Entities | TBD (draft) | TBD (draft) | [ ] |
| Screens | [functional-spec.md § 6](./functional-spec.md#6-screens) | SCR005_Kudos | [ ] |
| Permissions Matrix | TBD (draft) | TBD (draft) | [ ] |
| User Stories | [functional-spec.md § 7](./functional-spec.md#7-user-stories) | US001, US002, US003, US004, US005, US006, US007 | [x] |
