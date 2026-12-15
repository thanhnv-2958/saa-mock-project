---
status: implemented
fcode: F007
authored_by: takumi
created: 2026-12-13
lang: vi
---

# F007_KudosCompose

## 1. Technical Overview

Feature chạy trên app Android (Kotlin + Jetpack Compose) và backend Supabase local (Postgres, PostgREST, Storage). Sunner mở màn Viết Kudo từ ô gửi Kudos của tab Kudos, điền form, bấm "Gửi đi"; app gọi một hàm SQL `send_kudos` (quyền chủ sở hữu, nhận mã Kudos do app sinh một lần cho mỗi form nên gửi lại không tạo trùng) để tạo Kudos và liên kết hashtag trong một giao dịch, rồi nén từng ảnh thành JPEG, tải lên bucket riêng tư `kudos-images` và gọi hàm `record_kudos_images` để ghi bảng ảnh. Một màn tĩnh Tiêu chuẩn cộng đồng mở từ thanh công cụ của form.

Luồng chính: mở form (A1) → đọc danh sách người nhận và hashtag (A2, A3) → sửa form và kiểm tra (A4, A5, A10) → bấm gửi (A6) → app gọi hàm gửi (A7, A8) → tải ảnh và ghi bảng ảnh (A11, A12) → về tab Kudos, toast, tải lại các khối (A9). Mã mới ở app dùng cùng khuôn với màn con sẵn có (cờ trong vỏ, `loadCatching`, `ShellToast`); mã mới ở DB gồm một migration (hàm, khung nhìn, chính sách Storage, ràng buộc độ dài).

Feature sở hữu: màn Viết Kudo và màn Tiêu chuẩn cộng đồng, trạng thái form, kiểm tra form, repository ghi Kudos và ảnh, `send_kudos`, `record_kudos_images`, khung nhìn người nhận, chính sách INSERT của Storage. Không thuộc feature: bảng Kudos và khung nhìn đọc, thẻ và chi tiết Kudos (F005), cờ màn con và toast chung của vỏ, hộp thoại phiên hết hạn (F001), chuỗi ngôn ngữ (F002). Feature đã có mã (nhánh `feat/home-write-kudo`); tên lớp, hàm, khung nhìn và chính sách dưới đây đã đối chiếu với mã và migration `20261214015313_add_send_kudos_and_kudos_image_upload.sql`.

## 2. Action Index

| # | Action (handler) | Method · Path | Codes | Writes | Detail |
|---|---|---|---|---|---|
| **A0** | *cross-cutting — belongs to no single action* | — | FR-012, FR-013, FR-016, FR-605 | — | § 4.4 |
| **A1** | `SignedInShellViewModel#onOpenWriteKudo` (qua `ShellKudosNavigation#openWriteKudo`) | — | FR-116, FR-117, FR-419, US022 | — *(chỉ cờ và trạng thái trong app)* | § 3.1 |
| **A2** | `WriteKudoViewModel#onRecipientFieldTap` | `GET` `.../rest/v1/kudos_recipient_options` | FR-014, FR-312, ALG-006, INT-004, US017 | — *(read-only)* | § 3.1 |
| **A3** | `WriteKudoViewModel#onAddHashtagTap` | `GET` `.../rest/v1/hashtags` | FR-015, INT-004, US017 | — *(read-only)* | § 3.1 |
| **A4** | `WriteKudoViewModel#onTitleChange` (cùng `onContentChange`, `onNicknameChange`, `onAnonymousChange`, `onFieldBlur`) | — | FR-310, FR-311, FR-313, FR-314, FR-315, FR-318, FR-319, FR-320, FR-420, BR-019, BR-024, BR-025, DEC-014, DEC-015, US018, US020, US024 | — *(chỉ trạng thái trong app)* | § 3.1 |
| **A5** | `WriteKudoViewModel#onHashtagPicked` (và `onRemoveHashtag`) | — | FR-316, DEC-016, US017 | — *(chỉ trạng thái trong app)* | § 3.1 |
| **A6** | `WriteKudoViewModel#onSend` | — | FR-413, FR-416, FR-417, FR-421, BR-026, BR-029, DEC-017, SM-005, US021 | — *(không ghi trực tiếp; gọi A7 và A11)* | § 3.1 ▸ **diagram** |
| **A7** | `SupabaseKudosComposeRepository#sendKudos` | `POST` `.../rest/v1/rpc/send_kudos` | FR-413, INT-004, US017 | — *(ghi qua A8)* | § 3.1 |
| **A8** | `public.send_kudos` *(SQL, background, no FE)* | — | FR-606, FR-609, BR-020, BR-021, BR-022, BR-023, BR-030, US017, US018 | `kudos`, `kudos_hashtags` | § 3.1 ▸ **diagram** |
| **A9** | `ShellKudosNavigation#onWriteKudoSent` | — | FR-415, US017 | — *(chỉ trạng thái trong app; gọi tải lại tab Kudos)* | § 3.1 |
| **A10** | `WriteKudoViewModel#onImagesPicked` | — | FR-317, BR-027, DEC-019, US019 | — *(chỉ trạng thái trong app)* | § 3.2 |
| **A11** | `SupabaseKudosComposeRepository#uploadImages` | `POST` `.../storage/v1/object/kudos-images/{mã Kudos}/{vị trí}.jpg` | FR-414, FR-418, FR-607, DEC-018, ALG-005, INT-005, US019 | `storage.objects` | § 3.2 ▸ **diagram** |
| **A12** | `public.record_kudos_images` *(SQL, background, no FE)* | — | FR-608, BR-028, US019 | `kudos_images` | § 3.2 ▸ **diagram** |
| **A13** | `SignedInShellViewModel#onOpenCommunityStandards` | — | FR-118, FR-350, FR-351, FR-352, US023 | — *(read-only, màn tĩnh)* | § 3.3 |

## 3. Actions

### 3.1 CAP-01 — Soạn và gửi một Kudos

Luồng gửi trải qua app (A6, A7), PostgREST, hàm `send_kudos` (A8) và DB. Sơ đồ giữ thứ tự và nhánh của lần gọi tạo Kudos; bước ảnh nằm ở CAP-02.

```mermaid
sequenceDiagram
    actor U as Sunner
    participant S as WriteKudoViewModel
    participant R as SupabaseKudosComposeRepository
    participant P as PostgREST
    participant F as send_kudos
    participant D as "kudos, kudos_hashtags"
    U->>S: bấm Gửi đi khi form hợp lệ
    S->>R: sendKudos(dữ liệu form kèm mã Kudos)
    R->>P: gọi hàm send_kudos
    P->>F: chạy với quyền chủ sở hữu
    alt không khớp Sunner, dữ liệu sai hoặc mã thuộc người gửi khác
        F-->>R: lỗi, không ghi gì
    else mã đã có của cùng người gửi
        F-->>R: trả lại mã Kudos đã có, không ghi thêm
    else hợp lệ và mã mới
        F->>D: ghi Kudos mang mã đó và hashtag trong một giao dịch
        F-->>R: mã Kudos
    end
    R-->>S: kết quả
    S-->>U: tiếp bước ảnh hoặc toast lỗi, form giữ nguyên
```

#### A1 · Mở màn Viết Kudo từ tab Kudos và thoát bỏ form
Nội bộ app → `SignedInShellViewModel#onOpenWriteKudo`
`FR-116` `FR-117` `FR-419` `US022` · `SCR008_WriteKudo`

**Who** · Sunner đã đăng nhập đang ở tab Kudos hoặc ở Home *(gate A0 — § 4.4)*
**FE** · ô "Hôm nay, bạn muốn gửi kudos đến ai?" của màn Kudos và phần bút của nút nổi trên Home (`SignedInShellFab#onOpenWriteKudo`) cùng gọi lambda mở (thay toast "Sắp ra mắt"); màn Viết Kudo dùng thanh trên có nút back và "New Kudo", header của vỏ ẩn, thanh tab dưới giữ Kudos. Nút back, "Huỷ" và Back hệ thống cùng gọi thao tác đóng; bấm tab khác hoặc tab Kudos cũng đóng.
**BE** · vỏ thêm một cờ màn con `writeKudoOpen` cạnh `allKudosOpen` và `kudoDetailId` của `SignedInShellUiState` (cùng khuôn: tab giữ `Kudos` khi cờ bật, đổi tab hoặc đăng xuất thì xoá cờ). Mở từ Home (tab đang chọn là Home) thì đặt thêm cờ `writeKudoFromHome`: Back, nút back và Huỷ (`SignedInShellViewModel#onBack`) về Home thay vì tab Kudos; gửi xong (`onCloseWriteKudo`) xoá cờ này và để lại tab Kudos, nên Kudo mới hiện sau khi tải lại; đổi tab cũng xoá cờ. Đóng màn xoá cờ và gọi `WriteKudoViewModel#reset`; `ShellKudosNavigation#back` (dùng cho Back hệ thống, nút back và Huỷ) bỏ qua khi `WriteKudoViewModel` đang gửi (FR-421), đóng bảng chọn đang mở trước (bảng là popup không nhận Back), rồi mới đóng màn. Khi bàn phím đang hiện, Back hệ thống đến bàn phím trước (hành vi chuẩn của Android): lần đầu chỉ ẩn bàn phím, nên `WriteKudoRoute#CloseRecipientPickerWithItsKeyboard` đóng luôn bảng người nhận khi bàn phím chuyển từ hiện sang ẩn, để lần Back kế tiếp rời màn. Trạng thái form nằm ở `WriteKudoViewModel` sống trong vỏ như `KudosViewModel`, để màn Tiêu chuẩn cộng đồng (A13) mở lên rồi quay lại không mất dữ liệu.
**Result** · không ghi DB. Mở: cờ bật, form trống. Đóng hoặc đăng xuất hoặc bấm OK ở hộp thoại phiên hết hạn: cờ tắt, `reset` đưa form về trống (không có bản nháp).
**Source:** TBD (draft)

---

#### A2 · Đọc danh sách người nhận từ khung nhìn không có email
`GET .../rest/v1/kudos_recipient_options` → `WriteKudoViewModel#onRecipientFieldTap` → `WriteKudoSender#recipients` → `SupabaseKudosComposeRepository#loadRecipientOptions`
`FR-014` `FR-312` `ALG-006` `INT-004` `US017` · `SCR008_WriteKudo`

**Who** · Sunner đã đăng nhập; chạy khi mở danh sách người nhận lần đầu của một lần soạn *(gate A0 — § 4.4)*
**FE** · bảng thả ngay dưới ô Người nhận hiện spinner trong lúc tải, danh sách khi xong (mỗi dòng gồm tên và mã phòng ban), "Không tìm thấy Sunner nào." khi lọc không ra; gõ vào ô để lọc. Đọc lỗi thì chỉ có toast lỗi, ô vẫn dùng được.
**Request** · đọc khung nhìn `kudos_recipient_options` qua supabase-kt, chọn cột `id`, `full_name` và `department_code`, sắp theo `full_name`; không gửi tham số nào về người dùng.
**BE** · `WriteKudoViewModel#onRecipientFieldTap` (qua `WriteKudoSender#recipients`) chờ phiên sẵn sàng (`awaitSessionReady`) rồi gọi `INT-004` trong `loadCatching`; kết quả thành công giữ trong trạng thái form cho tới khi thoát (không tải lại khi mở bảng lần hai). Khung nhìn chạy quyền chủ sở hữu, đọc `sunners` và loại dòng có email trùng email trong phiên (không phân biệt hoa thường), chỉ trả `id`, `full_name`, `department_code`; không có cột `email`. Khung nhìn chỉ trả dòng khi chính người gọi cũng là một Sunner (điều kiện `exists` trên `sunners`): tài khoản Google không khớp Sunner nào đọc ra 0 dòng thay vì cả danh bạ. Khung nhìn không kiểm `is_anonymous` (chỉ `send_kudos` và `is_kudos_sender` kiểm), nên phiên ẩn danh mang email Sunner vẫn đọc được danh sách nhưng không gửi được. 401 chuyển cho vỏ như các lần tải của Kudos (hộp thoại phiên hết hạn); lỗi khác phát toast lỗi tải qua `ShellToast` (chuỗi lỗi tải có sẵn), không giữ kết quả lỗi nên mở lại bảng là gọi tải lại.
**Result** · read-only, không ghi DB. Danh sách người nhận (không có mình) sẵn để lọc.
**Source:** TBD (draft)
**Shared structure:** `ALG-006` — lọc danh sách đã tải theo chữ người dùng gõ, không phân biệt hoa thường và dấu, full detail *(§ 4.5)*

---

#### A3 · Đọc danh sách hashtag có sẵn
`GET .../rest/v1/hashtags` → `WriteKudoViewModel#onAddHashtagTap` → `WriteKudoSender#hashtags` → `SupabaseKudosComposeRepository#loadHashtagOptions`
`FR-015` `INT-004` `US017` · `SCR008_WriteKudo`

**Who** · Sunner đã đăng nhập; chạy khi mở bảng chọn hashtag lần đầu *(gate A0 — § 4.4)*
**FE** · bảng chọn hashtag cùng kiểu danh sách của bộ lọc hashtag ở tab Kudos: spinner, danh sách tên; lỗi tải thì toast lỗi và mở lại bảng sẽ thử tải lại; hashtag đã chọn không hiện lại trong danh sách.
**Request** · đọc bảng `hashtags` (cột `id`, `name`) sắp theo `name`, qua supabase-kt; bảng này `authenticated` đã được SELECT (F005).
**BE** · `WriteKudoViewModel#onAddHashtagTap` gọi `INT-004` trong `loadCatching`, giữ kết quả thành công cho tới khi thoát (lỗi thì toast và không giữ). Tên hàm mới thay vì dùng `KudosRepository#loadFilterOptions` để không phải tải cả danh sách phòng ban mà form không cần.
**Result** · read-only. Không có hashtag mới nào được tạo (FR-015).
**Source:** TBD (draft)

---

#### A4 · Sửa các trường form và kiểm tra để bật "Gửi đi"
Nội bộ app → `WriteKudoViewModel#onTitleChange` và các hàm cùng nhóm
`FR-310` `FR-311` `FR-313` `FR-314` `FR-315` `FR-318` `FR-319` `FR-320` `FR-420` `BR-019` `BR-024` `BR-025` `DEC-014` `DEC-015` `US018` `US020` `US024` · `SCR008_WriteKudo`

**Who** · Sunner đã đăng nhập đang ở màn Viết Kudo *(gate A0 — § 4.4)*
**FE** · `WriteKudoRoute` dựng form theo thứ tự thiết kế (FR-311) trên thanh trên và thanh tab dưới của vỏ (FR-310): ô Danh hiệu, Nội dung và Nickname vẫn nhận chữ vượt giới hạn (rồi báo lỗi), hộp ẩn danh, ô Nickname, sáu nút công cụ, dòng gợi ý "@", hai nút cuối thẻ (FR-319). Trường đã chạm rồi rời mà còn trống, toàn khoảng trắng hoặc vượt giới hạn hiện viền đỏ và một dòng thông báo; không hiện lúc mới mở (FR-320). Đổi ngôn ngữ hoặc xoay máy giữ nguyên dữ liệu vì nó nằm trong `WriteKudoViewModel` (FR-420).
**BE** · `WriteKudoViewModel#onTitleChange`, `onContentChange`, `onNicknameChange`, `onAnonymousChange` và `onFieldBlur` cập nhật `WriteKudoFormState` rồi `validateWriteKudo` (`WriteKudoValidator.kt`, hàm thuần) tính danh sách trường lỗi và cờ `canSend`; `WriteKudoFormState` giữ thêm cờ "đã chạm" của từng trường để chỉ hiện thông báo cho trường đã chạm rồi rời. Sáu nút công cụ chỉ phát `ShellToast#show("Sắp ra mắt")` và không động tới nội dung (FR-315).
**Rule**
- **BR-019 — Form chỉ hợp lệ khi đủ người nhận, danh hiệu, nội dung, hashtag và nickname (nếu ẩn danh) theo giới hạn.** Người nhận phải được chọn; danh hiệu và nội dung không trắng sau khi cắt khoảng trắng hai đầu, tối đa 100 và 1000 ký tự; 1 đến 5 hashtag; nickname không trắng và tối đa 50 ký tự khi bật ẩn danh; vượt giới hạn là không hợp lệ chứ ô không chặn gõ. Quy tắc 30 ký tự của Tiêu chuẩn cộng đồng không áp dụng.
- **BR-024 — Bật ẩn danh thì gửi cờ và nickname; tắt thì gửi công khai và không gửi nickname.** Giá trị nickname đã gõ vẫn được giữ trong form khi tắt rồi bật lại, nhưng không được gửi khi cờ tắt.
- **BR-025 — Nội dung là văn bản thuần.** Không có định dạng, "@" không bật gợi ý nào và được lưu như chữ thường.
- `DEC-014` quyết định trạng thái nút "Gửi đi" và `DEC-015` quyết định ô Nickname hiện hay ẩn:

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-014** | render | `WriteKudoValidator` báo có lỗi, hoặc chưa đủ trường | "Gửi đi" tắt | TBD |
| **DEC-014** | render | form hợp lệ và không đang gửi | "Gửi đi" bật | TBD |
| **DEC-014** | render | đang gửi (SM-005 ở `SendingKudo` hoặc `UploadingImages`) | "Gửi đi" hiện spinner, bấm không có tác dụng | TBD |
| **DEC-015** | render | hộp chọn ẩn danh đang bật | hiện nhãn "Nickname ẩn danh *" và ô nhập | TBD |
| **DEC-015** | render | hộp chọn ẩn danh đang tắt | ô Nickname ẩn | TBD |

**Result** · không ghi DB. Trạng thái form và cờ `canSend` đổi; trường lỗi hiện viền đỏ theo FR-320.
**Source:** TBD (draft)

---

#### A5 · Thêm và bỏ hashtag đã chọn
Nội bộ app → `WriteKudoViewModel#onHashtagPicked` và `#onRemoveHashtag`
`FR-316` `DEC-016` `US017` · `SCR008_WriteKudo`

**Who** · Sunner đã đăng nhập đang ở màn Viết Kudo *(gate A0 — § 4.4)*
**FE** · hàng chip "#tên" kèm dấu x; nút "+ Hashtag (Tối đa 5)" mở bảng chọn (A3). Chọn một hashtag thêm chip; bấm x bỏ chip.
**BE** · `WriteKudoViewModel#onHashtagPicked` thêm và `#onRemoveHashtag` bỏ mã hashtag trong `WriteKudoFormState`, giữ thứ tự chọn, không nhận mã đã có và không nhận thêm khi đã đủ 5.
**Rule**
- `DEC-016` quyết định nút thêm hashtag hiện hay ẩn:

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-016** | render | số hashtag đã chọn dưới 5 | nút "+ Hashtag (Tối đa 5)" hiện | TBD |
| **DEC-016** | render | đã chọn đủ 5 | nút thêm ẩn; chip vẫn bỏ được | TBD |

**Result** · không ghi DB. Danh sách hashtag đã chọn đổi; "Gửi đi" bật hoặc tắt theo A4.
**Source:** TBD (draft)

---

#### A6 · Bấm "Gửi đi": kiểm lại, gọi gửi, ghép kết quả và điều phối bước ảnh
Nội bộ app → `WriteKudoViewModel#onSend`
`FR-413` `FR-416` `FR-417` `FR-421` `BR-026` `BR-029` `DEC-017` `SM-005` `US021` · `SCR008_WriteKudo`

**Who** · Sunner đã đăng nhập đang ở màn Viết Kudo *(gate A0 — § 4.4)*
**FE** · "Gửi đi" hiện spinner, các trường khoá; "Huỷ" tắt, Back và nút back không làm gì cho tới khi xong (FR-421; bước ảnh tối đa 60 giây, xem A11). Lỗi hiện toast qua `ShellToast`; thành công chuyển cho A9.
**BE** · `WriteKudoViewModel#onSend` đánh dấu đang gửi bằng một lần cập nhật nguyên tử trên trạng thái (hai lần bấm đua nhau chỉ một lần đi tiếp), gọi lại `validateWriteKudo` rồi (qua `WriteKudoSender#send`) chờ phiên sẵn sàng, gọi A7. `WriteKudoRoute` bỏ focus và ẩn bàn phím trước khi gọi `onSend`, để bàn phím không bật lại đè toast khi form mở khoá sau lỗi. Có mã Kudos thì: không có ảnh → thành công; có ảnh → gọi A11 và đợi kết quả; sau đó gọi A9. Mã Kudos (UUID) do `WriteKudoFormState` sinh một lần khi form được tạo hoặc reset, giữ nguyên qua mọi lần gửi lại và truyền cho A7 lẫn A11 (xem A8 về việc máy chủ dùng mã này). Chạy trong coroutine của view model nên xoay máy không huỷ lần gửi.
**Rule**
- **BR-026 — Một lần bấm tạo tối đa một Kudos.** Khi form đang ở `SendingKudo` hoặc `UploadingImages`, mọi lần bấm "Gửi đi", "Huỷ" hoặc Back đều bị bỏ qua; không xếp hàng.
- **BR-029 — Gửi xong thì xoá form; gửi lỗi thì giữ nguyên toàn bộ form để gửi lại.** Lỗi không tự thử lại; người dùng bấm "Gửi đi" lần nữa.
- `DEC-017` quyết định kết quả của một lần gửi (`SM-005` là trạng thái của form, § 4.3):

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-017** | flow | A7 trả mã Kudos | tiếp bước ảnh nếu có, rồi về tab Kudos với toast thành công (A9) | TBD |
| **DEC-017** | flow | A7 báo mất mạng, lỗi máy chủ hoặc không khớp Sunner | toast "Không gửi được Kudos. Vui lòng thử lại.", ở lại form, dữ liệu giữ nguyên | TBD |
| **DEC-017** | flow | A7 báo 401 | hộp thoại phiên hết hạn của F001; bấm OK thì xoá phiên, về Login, form bị bỏ | TBD |

**Result** · không ghi trực tiếp. Chuyển `SM-005` qua các trạng thái; phát toast lỗi hoặc gọi A9.
**Source:** TBD (draft)

---

#### A7 · Gọi hàm gửi Kudos qua supabase-kt
`POST .../rest/v1/rpc/send_kudos` → `SupabaseKudosComposeRepository#sendKudos`
`FR-413` `INT-004` `US017` · `SCR008_WriteKudo`

**Who** · Sunner đã đăng nhập; lệnh do A6 phát *(gate A0 — § 4.4)*
**FE** · không có giao diện riêng; trạng thái đang gửi do A4 và A6 hiện.
**Request** · gọi hàm `send_kudos` qua `postgrest.rpc` với tham số `p_id` *(uuid, mã Kudos do app sinh một lần cho mỗi form)*, `p_receiver_id` *(uuid)*, `p_title`, `p_content` *(text, đã cắt khoảng trắng hai đầu)*, `p_hashtag_ids` *(mảng uuid)*, `p_is_anonymous` *(boolean)*, `p_anonymous_name` *(text, null khi không ẩn danh)*. Không gửi người gửi hay thời gian: do máy chủ đặt; mã Kudos do app sinh nên gửi lại cùng mã không tạo Kudos mới. Kèm phiên của Sunner qua supabase-kt.
**BE** · `SupabaseKudosComposeRepository#sendKudos` gọi `INT-004` trong `loadCatching` và trả một kết quả có mã Kudos (uuid) hoặc `Unauthorized` (401) hoặc `Failure` (mọi lỗi khác, kể cả máy chủ từ chối vì không khớp Sunner). Khác với ghi tim của F006, 401 ở đây được giữ là `Unauthorized` để đi vào hộp thoại phiên hết hạn (D007).
**Result** · trả mã Kudos cho A6. Việc ghi do A8 làm.
**Source:** TBD (draft)

---

#### A8 · Hàm SQL tạo Kudos và hashtag trong một giao dịch *(background, no FE)*
`POST .../rest/v1/rpc/send_kudos` → `public.send_kudos`
`FR-606` `FR-609` `BR-020` `BR-021` `BR-022` `BR-023` `BR-030` `US017` `US018` · `SCR008_WriteKudo` *(không có giao diện)*

**Who** · *không có người dùng — DB chạy khi PostgREST nhận lần gọi từ A7*
**FE** · *none*
**Request** · *không có yêu cầu HTTP riêng* — bảy tham số của A7 (kể cả `p_id`).
**BE** · hàm `public.send_kudos` là SECURITY DEFINER, `search_path = ''`, gọi bảng bằng tên đầy đủ (`public.sunners`, `public.kudos`, `public.kudos_hashtags`, `public.hashtags`); phải chạy quyền chủ sở hữu vì `authenticated` không có quyền trên các bảng này (F005). Quyền thực thi: thu của `public` và `anon`, cấp cho `authenticated` (FR-605; Supabase mặc định cấp EXECUTE cho cả `anon`, nên phải thu tường minh).
**Rule**
- **BR-021 — Người gửi luôn do máy chủ suy ra từ email trong phiên.** Hàm lấy `auth.jwt() ->> 'email'` (claim cấp ngoài, không bao giờ đọc `user_metadata` vì người dùng tự sửa được) đối chiếu `sunners.email` không phân biệt hoa thường; không khớp thì raise `P0001` `sender_not_found`, không ghi gì (FR-606). Phiên đăng nhập ẩn danh của Supabase (`is_anonymous` đúng trong JWT) bị coi như không có email: cũng `sender_not_found` dù JWT mang email của một Sunner. Lớp chặn này nằm trong hàm (không dựa vào cấu hình Auth), nhưng danh tính vẫn tin claim `email`, nên provider email và đăng nhập ẩn danh của Supabase phải TẮT ở môi trường đích (danh mục kiểm trước phát hành ở `docs/system/permissions.md` § 3).
- **BR-020 — Không gửi Kudos cho chính mình.** Hàm từ chối khi `receiver` trùng người gửi; ràng buộc `sender_id <> receiver_id` sẵn có của F005 là lớp phòng thủ thứ hai. Danh sách ở A2 đã loại mình nên đây chỉ là rào máy chủ.
- **BR-023 — Hashtag của một Kudos từ 1 đến 5 sau khi bỏ trùng, đều có trong `hashtags`.** Hàm bỏ các mã trùng trong mảng rồi kiểm số phần tử còn lại trước khi ghi; mã không tồn tại làm lệnh ghi liên kết vi phạm khoá ngoại và cả hàm thất bại.
- **BR-030 — Mỗi mã Kudos tạo tối đa một Kudos; gửi lại cùng mã của cùng người gửi trả lại Kudos đã có.** Hàm ghi `kudos` với `id = p_id` bằng chèn có xử lý xung đột theo `id` (không làm gì khi đã có); nếu không chèn được thì đọc dòng mang mã đó: người gửi trùng người gọi thì trả lại mã và không ghi thêm gì (kể cả hashtag, các tham số khác bị bỏ qua); người gửi khác thì raise lỗi chung, không lộ gì về Kudos đó.
- **BR-022 — Kudos và các liên kết hashtag cùng được lưu hoặc cùng không.** Cả hai lệnh ghi nằm trong một lần gọi hàm (một giao dịch); ảnh nằm ngoài giao dịch này.
- Hàm cũng tái kiểm các giới hạn của FR-609: người nhận có trong `sunners`, danh hiệu và nội dung không trắng và trong 100 và 1000 ký tự, nickname hợp lệ khi `p_is_anonymous`; các ràng buộc CHECK mới và sẵn có ở bảng `kudos` (FR-013) là lớp cuối.
**Result**
- Ghi `kudos` ← một dòng `(id = p_id, sender_id = sunner khớp phiên, receiver_id, title, content, is_anonymous, anonymous_name, created_at = now())`.
- Ghi `kudos_hashtags` ← một dòng cho mỗi hashtag đã chọn.
- Trả về mã Kudos (mới hoặc đã có từ lần gửi trước của cùng người gửi); hoặc lỗi và không ghi gì.
**Source:** TBD (draft)

---

#### A9 · Gửi xong: về tab Kudos, toast, xoá form, tải lại các khối
Nội bộ app → `ShellKudosNavigation#onWriteKudoSent`
`FR-415` `US017` · `SCR008_WriteKudo`

**Who** · Sunner đã đăng nhập; lệnh do A6 phát sau khi A7 (và A11 nếu có ảnh) xong *(gate A0 — § 4.4)*
**FE** · màn Viết Kudo đóng, tab Kudos hiện đúng vị trí cũ, toast thành công (hoặc toast báo ảnh lỗi, A11) ở chỗ hiện toast chung của vỏ; các khối của tab hiện spinner làm mới rồi hiện Kudos mới.
**BE** · `WriteKudoViewModel` đã xoá form và phát sự kiện `Sent(failedImages)` trước đó; `ShellKudosNavigation#onWriteKudoSent` tắt cờ `writeKudoOpen` (`SignedInShellViewModel#onCloseWriteKudo`), phát toast qua `ShellToast#show` (chữ chốt theo ngôn ngữ lúc gửi xong: không ảnh lỗi thì `write_kudo_sent`, có thì `getQuantityString` của `write_kudo_images_failed`, tài nguyên `<plurals>`) và gọi `KudosViewModel#onPullToRefresh` sẵn có (`loaders.refreshOpenedBlocks()`, bị bỏ qua nếu phiên đang bị từ chối). Không thêm đường đọc mới.
**Result** · không ghi DB. Form xoá, tab Kudos tải lại các khối đã mở nên Highlight, ALL KUDOS và chỉ số cá nhân thấy Kudos mới (D017).
**Source:** TBD (draft)

---

### 3.2 CAP-02 — Đính kèm ảnh vào Kudos

Bước ảnh chạy sau khi A8 đã trả mã Kudos: app tải lần lượt từng ảnh, mỗi ảnh lỗi không dừng các ảnh sau, rồi ghi bảng ảnh một lần cho các ảnh đã lên. Hai bước nằm ngoài giao dịch của `send_kudos`, nên Kudos vẫn tồn tại dù ảnh lỗi.

```mermaid
sequenceDiagram
    participant S as WriteKudoViewModel
    participant R as SupabaseKudosComposeRepository
    participant O as "Storage kudos-images"
    participant F as record_kudos_images
    participant D as kudos_images
    S->>R: uploadImages(mã Kudos, ảnh đã chọn)
    loop mỗi ảnh theo thứ tự đã chọn
        R->>O: tải lên mã Kudos, vị trí, đuôi
        O-->>R: xong hoặc lỗi, ảnh lỗi bị bỏ qua
    end
    R->>F: ghi đường dẫn các ảnh đã lên
    F->>D: ghi các dòng ảnh
    F-->>R: xong hoặc lỗi
    R-->>S: số ảnh không lên được
```

#### A10 · Chọn và bỏ ảnh đính kèm
Nội bộ app → `WriteKudoViewModel#onImagesPicked`
`FR-317` `BR-027` `DEC-019` `US019` · `SCR008_WriteKudo`

**Who** · Sunner đã đăng nhập đang ở màn Viết Kudo *(gate A0 — § 4.4)*
**FE** · hàng ô ảnh thu nhỏ có dấu x; nút "+ Image (Tối đa 5)" mở Android Photo Picker (`ActivityResultContracts.PickMultipleVisualMedia` chỉ ảnh, số tối đa bằng số chỗ còn trống), không cần quyền đọc bộ nhớ. Ảnh thu nhỏ dựng bằng Coil sẵn có từ địa chỉ cục bộ.
**BE** · `WriteKudoViewModel#onImagesPicked` thêm các địa chỉ ảnh vào `WriteKudoFormState` theo thứ tự trả về, cắt phần vượt quá 5; `#onRemoveImage` bỏ một ảnh. Địa chỉ ảnh là địa chỉ của bộ chọn (chỉ cấp quyền đọc tạm), nên ảnh chỉ đọc lúc tải lên (A11).
**Rule**
- **BR-027 — Ảnh từ 0 đến 5, thứ tự chọn thành vị trí 1 đến n, mọi ảnh lưu dạng JPEG.** App giải mã và nén lại từng ảnh thành JPEG (cạnh dài tối đa khoảng 1920 px) ở bước tải (A11); vị trí 1 đến 5 khớp ràng buộc của bảng ảnh (D009).
- `DEC-019` quyết định nút thêm ảnh hiện hay ẩn:

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-019** | render | số ảnh đã chọn dưới 5 | nút "+ Image (Tối đa 5)" hiện | TBD |
| **DEC-019** | render | đã chọn đủ 5 | nút thêm ẩn; ảnh thu nhỏ vẫn bỏ được | TBD |

**Result** · không ghi DB hay Storage. Danh sách ảnh đã chọn đổi.
**Source:** TBD (draft)

---

#### A11 · Tải ảnh lên bucket riêng tư và gọi ghi bảng ảnh
`POST .../storage/v1/object/kudos-images/{mã Kudos}/{vị trí}.jpg` → `SupabaseKudosComposeRepository#uploadImages`
`FR-414` `FR-418` `FR-607` `DEC-018` `ALG-005` `INT-005` `US019` · `SCR008_WriteKudo`

**Who** · Sunner đã đăng nhập; lệnh do A6 phát sau khi A7 trả mã Kudos *(gate A0 — § 4.4)*
**FE** · không có giao diện riêng; trạng thái đang tải ảnh nằm trong spinner của "Gửi đi" (A4, A6).
**Request** · với mỗi ảnh theo thứ tự: tải tệp lên đối tượng `kudos-images/<mã Kudos>/<vị trí>.jpg` qua `INT-005`, không cho ghi đè; cuối cùng gọi A12 với các đường dẫn đã lên.
**BE** · `WriteKudoSender#send` bọc cả bước này trong một thời hạn chung 60 giây (`withTimeoutOrNull`, `IMAGE_PHASE_TIMEOUT_MS`): hết hạn thì mọi ảnh chưa xong tính là lỗi (toast đếm theo số ảnh đã chọn), vì bước ghi `kudos_images` nằm cuối nên chưa ảnh nào được tham chiếu; không có thời hạn này thì ảnh treo có thể khoá màn nhiều phút (mỗi ảnh có thể chờ tới `transferTimeout` của supabase-kt, mặc định 120 giây [UNVERIFIED — lấy từ tài liệu và jar, chưa đo trên máy]). `SupabaseKudosComposeRepository#uploadImages` thực hiện `ALG-005`: giải mã từng ảnh, thu nhỏ nếu cạnh dài hơn khoảng 1920 px, nén thành JPEG, tải lên tuần tự (ảnh không giải mã được tính là ảnh lỗi), ghi nhận ảnh nào lên được; xong thì gọi A12 một lần với danh sách đường dẫn thành công và trả số ảnh không lên được (ảnh lỗi tải cộng ảnh nếu A12 lỗi cả lần).
**Rule**
- `DEC-018` quyết định kết quả của bước ảnh:

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-018** | flow | mọi ảnh lên được và A12 xong | toast thành công như thường | TBD |
| **DEC-018** | flow | có ảnh không lên được, hoặc A12 lỗi | Kudos vẫn đã gửi; về tab Kudos; toast "Kudos đã gửi, nhưng N ảnh không tải lên được." | TBD |

- Chính sách Storage: một chính sách INSERT mới trên `storage.objects` cho `authenticated`, điều kiện `bucket_id = 'kudos-images'` và thư mục đầu của đường dẫn là mã của một Kudos do người gọi gửi (gọi hàm trợ giúp `public.is_kudos_sender` (SECURITY DEFINER; chính sách tên `kudos_images_objects_insert_own_kudos`), vì `authenticated` không đọc được `kudos` và `sunners`) và tên tệp đúng dạng `<vị trí 1..5>.jpg`. Không có chính sách UPDATE hay DELETE: không ghi đè, không xoá được (FR-607).
**Result**
- Ghi `storage.objects` ← một tệp cho mỗi ảnh tải thành công, tại `<mã Kudos>/<vị trí>.jpg`.
- Trả số ảnh lỗi cho A6; A6 truyền cho A9 để chọn chữ toast.
**Source:** TBD (draft)
**Shared structure:** `ALG-005` — tải lần lượt từng ảnh, gom ảnh lên được và đếm ảnh lỗi, full detail *(§ 4.5)*

---

#### A12 · Hàm SQL ghi các dòng ảnh của Kudos mình đã gửi *(background, no FE)*
`POST .../rest/v1/rpc/record_kudos_images` → `public.record_kudos_images`
`FR-608` `BR-028` `US019` · `SCR008_WriteKudo` *(không có giao diện)*

**Who** · *không có người dùng — DB chạy khi PostgREST nhận lần gọi cuối của A11*
**FE** · *none*
**Request** · *không có yêu cầu HTTP riêng* — tham số `p_kudos_id` *(uuid)* và `p_storage_paths` *(mảng text)*; vị trí không được gửi riêng.
**BE** · hàm `public.record_kudos_images` là SECURITY DEFINER, `search_path = ''`; quyền thực thi thu của `public` và `anon`, cấp cho `authenticated` (FR-605). Nhận diện người gọi qua `public.is_kudos_sender` (email trong phiên đối chiếu `sunners`, trả sai cho phiên ẩn danh) và kiểm Kudos đó do người gọi gửi. Tham số là đường dẫn đầy đủ `<mã Kudos>/<vị trí>.jpg`, không phải vị trí; vị trí lấy từ tên tệp.
**Rule**
- **BR-028 — Chỉ ghi ảnh đã tải lên và vị trí luôn lấy từ tên tệp.** Mỗi đường dẫn phải đúng dạng `<p_kudos_id>/<vị trí 1..5>.jpg`, vị trí đọc từ tên tệp, và đối tượng tương ứng đã có trong `storage.objects` của bucket `kudos-images` dưới thư mục `<p_kudos_id>/` của Kudos do người gọi gửi; thiếu một điều kiện thì cả lần gọi bị từ chối và không ghi gì.
**Result**
- Ghi `kudos_images` ← một dòng `(kudos_id, position, storage_path)` cho mỗi đường dẫn; vị trí trùng một dòng đã có làm cả lần gọi thất bại (khoá chính).
**Source:** TBD (draft)

---

### 3.3 CAP-03 — Xem Tiêu chuẩn cộng đồng

#### A13 · Mở màn tĩnh Tiêu chuẩn cộng đồng từ thanh công cụ và quay lại form
Nội bộ app → `SignedInShellViewModel#onOpenCommunityStandards`
`FR-118` `FR-350` `FR-351` `FR-352` `US023` · `SCR009_CommunityStandards`

**Who** · Sunner đã đăng nhập đang ở màn Viết Kudo *(gate A0 — § 4.4)*
**FE** · nút chữ "Tiêu chuẩn cộng đồng" trên thanh công cụ gọi thao tác mở; `CommunityStandardsRoute` dựng thanh trên (nút back, "Tiêu chuẩn chung"), nền key-visual, ảnh logo "ROOT FURTHER", hai mục nội dung cuộn và thanh tab dưới (FR-350, FR-351); chữ lấy từ chuỗi VN/EN/JA của F002.
**BE** · vỏ thêm cờ `communityStandardsOpen` chồng lên `writeKudoOpen`; Back hệ thống hoặc nút back xoá cờ này và để lại cờ của form, nên `WriteKudoViewModel` (A1) còn nguyên dữ liệu. Bấm tab Kudos hoặc tab khác theo khuôn của các màn con khác: xoá cả hai cờ và bỏ form. Không có lần đọc mạng nào (FR-352).
**Result** · read-only, không ghi gì; không có trạng thái riêng ngoài cờ.
**Source:** TBD (draft)

---

### 3.4 Edge cases

| Action | Scenario | Behavior |
|---|---|---|
| A6 · A7 | Mất mạng hoặc máy chủ lỗi khi gọi gửi | `Failure`: toast lỗi, về `Editing`, form giữ nguyên, không thử lại (FR-416) |
| A6 · A7 · A8 | Mất mạng đúng lúc máy chủ đã lưu | App thấy lỗi dù Kudos đã có; gửi lại cùng mã Kudos thì A8 trả lại Kudos đã có, không tạo thêm (BR-030, D011); chỉ khi người dùng sửa nội dung giữa hai lần thì bản sửa bị bỏ (RISK-01) |
| A6 · A7 | 401 khi gửi | `Unauthorized`: báo vỏ hiện hộp thoại phiên hết hạn; bấm OK xoá phiên và form (FR-417, FR-419) |
| A6 | Hai lần bấm "Gửi đi" liền nhau | Cập nhật nguyên tử đánh dấu đang gửi; lần thứ hai bị bỏ qua (BR-026) |
| A8 | Tài khoản không khớp Sunner | Hàm raise lỗi, không ghi gì; app hiện toast lỗi chung (FR-606) |
| A8 | Mảng hashtag rỗng, hơn 5 sau khi bỏ trùng, hoặc có mã không tồn tại | Hàm từ chối và không ghi gì; mã trùng trong mảng được bỏ trùng (BR-023, FR-609) |
| A8 | Mã Kudos đã thuộc người gửi khác | Hàm raise lỗi chung, không lộ gì về Kudos đó; app hiện toast lỗi (BR-030) |
| A11 · A12 | Một ảnh tải lỗi giữa chừng | Các ảnh sau vẫn được tải; A12 chỉ nhận ảnh đã lên; toast báo số ảnh lỗi (DEC-018) |
| A11 · A12 | A12 lỗi sau khi ảnh đã lên | Mọi ảnh tính là lỗi trong toast; tệp mồ côi còn trong bucket (RISK-02) |
| A11 | Ảnh không giải mã được hoặc quá lớn để xử lý | Ảnh đó tính là lỗi, các ảnh khác tiếp tục (BR-027, D009) |
| A1 · A13 | Đăng xuất hoặc hộp thoại phiên hết hạn khi form hoặc màn Tiêu chuẩn đang mở | Hai cờ màn con tắt, form xoá (FR-419) |
| A1 | Back hoặc "Huỷ" trong lúc đang gửi | Nút "Huỷ" tắt, Back và nút back không làm gì cho tới khi xong (FR-421, D010) |
| A2 · A3 | Đọc danh sách lỗi | Toast lỗi tải; ô vẫn dùng được và mở lại bảng là thử tải lại; "Gửi đi" tắt tới khi chọn xong |
| A1-A13 | Người chưa đăng nhập | Không có đường vào; hàm và khung nhìn từ chối `anon` (FR-605, A0 § 4.4) |

## 4. Shared Foundation

### 4.1 Components

| Component | Responsibility | Used in | File |
|---|---|---|---|
| `WriteKudoViewModel`, `WriteKudoFormState`, `WriteKudoSender` | Giữ trạng thái form cho tới khi thoát, danh sách người nhận và hashtag đã tải, chống gửi đúp, điều phối gửi và ảnh | A1-A6, A10 | TBD (draft) |
| `validateWriteKudo` (`WriteKudoValidator.kt`, hàm thuần) | Tính trường lỗi và `canSend` theo BR-019 | A4, A6 | TBD (draft) |
| `WriteKudoRoute`, `CommunityStandardsRoute` | Dựng hai màn Compose, dùng thanh tab dưới và toast chung của vỏ | A4, A5, A10, A13 | TBD (draft) |
| `KudosImageEncoder` (`AndroidKudosImageEncoder`, JPEG chất lượng 85) | Giải mã ảnh đã chọn, thu nhỏ nếu cạnh dài hơn khoảng 1920 px và nén thành JPEG | A11 | TBD (draft) |
| `SupabaseKudosComposeRepository` | Đọc người nhận và hashtag, gọi hai hàm SQL, tải ảnh lên Storage, phân loại kết quả bằng `loadCatching` | A2, A3, A7, A11 | TBD (draft) |
| `SignedInShellViewModel`, `ShellKudosNavigation` *(delta của F001)* | Hai cờ màn con `writeKudoOpen`, `communityStandardsOpen`; mở, đóng, về tab Kudos, tải lại tab | A1, A9, A13 | TBD (draft) |
| `public.send_kudos`, `public.record_kudos_images`, `public.is_kudos_sender` *(SQL)* | Tạo Kudos, ghi dòng ảnh, kiểm "Kudos này do người gọi gửi" cho chính sách Storage | A8, A11, A12 | TBD (draft) |
| `kudos_recipient_options` *(khung nhìn)* | Danh sách `id`, `full_name` và `department_code` của Sunner khác mình khi người gọi là Sunner, không email | A2 | TBD (draft) |
| Chính sách INSERT `kudos_images_objects_insert_own_kudos` trên `storage.objects` | Chỉ cho tải ảnh vào thư mục của Kudos người gọi đã gửi | A11 | TBD (draft) |
| Mô-đun `storage-kt` của supabase-kt *(thư viện mới, đã thêm)* | Tải tệp lên Storage; cùng bản với các mô-đun Supabase đã dùng | A11 | TBD (draft) |

### 4.2 Data Model

```mermaid
erDiagram
    SUNNERS ||--o{ KUDOS : "gửi"
    SUNNERS ||--o{ KUDOS : "nhận"
    KUDOS ||--o{ KUDOS_HASHTAGS : "gắn"
    HASHTAGS ||--o{ KUDOS_HASHTAGS : "được gắn"
    KUDOS ||--o{ KUDOS_IMAGES : "có ảnh"
    KUDOS {
        uuid id PK
        uuid sender_id
        uuid receiver_id
        text title
        text content
        boolean is_anonymous
        text anonymous_name
    }
    KUDOS_IMAGES {
        uuid kudos_id PK
        smallint position PK
        text storage_path
    }
```

Bảng `sunners`, `kudos`, `hashtags`, `kudos_hashtags`, `kudos_images` và bucket `kudos-images` do F005 tạo; feature này không thêm bảng, chỉ thêm ràng buộc độ dài trên `kudos.title` và `kudos.content`, hai hàm ghi, một hàm trợ giúp, một khung nhìn đọc và một chính sách INSERT trên `storage.objects`.

#### Key Entities

| Entity | Table | Key Columns | Purpose |
|--------|-------|-------------|---------|
| Kudos | `kudos` | `id` (do app sinh, gửi qua `p_id`), `sender_id`, `receiver_id`, `title` (nullable sẵn có; ràng buộc mới tối đa 100), `content` (không trắng sẵn có; ràng buộc mới tối đa 1000), `is_anonymous`, `anonymous_name` (không trắng và tối đa 50 khi ẩn danh, sẵn có), `created_at` | Dòng Kudos được A8 tạo |
| KudosHashtag | `kudos_hashtags` | khoá chính `(kudos_id, hashtag_id)` | Liên kết 1 đến 5 hashtag, A8 ghi |
| KudosImage | `kudos_images` | khoá chính `(kudos_id, position)`, `position` 1 đến 5, `storage_path` | Ảnh của Kudos, A12 ghi |
| Hashtag | `hashtags` | `id`, `name` | Nguồn danh sách chọn, chỉ đọc (A3) |
| Sunner | `sunners` | `id`, `full_name`, `email` (không bao giờ ra app) | Hàm SQL tra người gửi theo email trong phiên; khung nhìn người nhận đọc `id`, `full_name`, `department_code` (A2, A8) |

#### Polymorphic Behavior

N/A — no discriminator fields in Key Entities.

### 4.3 State Management

### Form Viết Kudo đi qua các trạng thái soạn, đang gửi Kudos, đang tải ảnh và đã gửi (SM-005)
**kind:** ui
**Linked FR:** FR-421
**Used in:** A4, A6, A11
**Source:** TBD (draft)

```mermaid
stateDiagram-v2
    [*] --> Editing
    Editing --> SendingKudo : A6 bấm Gửi đi khi hợp lệ
    SendingKudo --> Editing : A6 gửi lỗi, giữ form và mã Kudos
    SendingKudo --> UploadingImages : A6 có mã Kudos và có ảnh
    SendingKudo --> Sent : A6 có mã Kudos và không có ảnh
    UploadingImages --> Sent : A11 xong, kể cả ảnh lỗi một phần
    Sent --> [*]
```

`SendingKudo` và `UploadingImages` chặn "Gửi đi", "Huỷ" và Back (BR-026); trạng thái `Sent` chuyển ngay sang A9 nên form bị xoá. Mã Kudos sinh khi form tạo hoặc reset và giữ nguyên qua mọi lần quay về `Editing`, nên gửi lại cùng một form luôn dùng cùng mã (A8). Lỗi 401 đưa về `Editing` rồi hộp thoại phiên hết hạn xoá toàn bộ khi bấm OK.

**Action transitions:** guard và hệ quả của từng cạnh nằm ở Rule và Result của action ghi trên cạnh (§ 3.1, § 3.2) — không lặp lại ở đây.

### 4.4 Shared Rules

Không có luật dùng chung cho từ hai action: mỗi BR thuộc đúng một action nên nằm ở Rule của action đó (§ 3). Dưới đây chỉ là các luật không thuộc action nào.

#### Bin 3 — cross-cutting, belongs to no single action

**A0 · FR-012 / FR-013 / FR-016 — Dữ liệu Kudos mới đi vào các bảng sẵn có; DB giữ giới hạn độ dài; ảnh nằm ở bucket riêng tư theo mã Kudos và vị trí.**
Nền dữ liệu cho A8, A11, A12: không bảng mới; một migration mới thêm ràng buộc `title` tối đa 100 ký tự (cho phép rỗng vì Kudos cũ không có tiêu đề) và `content` tối đa 1000 ký tự, cùng ràng buộc tên ẩn danh sẵn có (tối đa 50). Đường dẫn ảnh mới luôn `<mã Kudos>/<vị trí 1..5>.jpg` (ảnh seed của F005 không đổi). Dữ liệu seed hiện có đã kiểm: tiêu đề dài nhất 13 ký tự và nội dung dài nhất 194 ký tự, nên các ràng buộc mới an toàn (clarifications.md 2026-12-13).
**Source:** TBD (draft)

**A0 · FR-605 — Chỉ người đã đăng nhập dùng được hàm gửi, hàm ghi ảnh, khung nhìn người nhận và chính sách tải ảnh.**
Áp dụng cho A2, A7, A8, A11, A12 và là phần quyền ghi đầu tiên của app (mục còn mở "phân quyền theo từng người dùng" của `docs/system/permissions.md`, cập nhật khi promote). `anon` không được gì; `authenticated` chỉ có quyền gọi hai hàm, SELECT khung nhìn người nhận và INSERT theo chính sách. Bảng `kudos`, `sunners`, `kudos_hashtags` vẫn đóng với app: mọi ghi đi qua hai hàm SECURITY DEFINER.
**Source:** TBD (draft)
```text
revoke all on function send_kudos, record_kudos_images from public, anon
grant execute on function send_kudos, record_kudos_images to authenticated
khung nhin kudos_recipient_options: chay quyen chu so huu, revoke tu anon va authenticated, grant select cho authenticated
storage.objects: them chinh sach insert cho authenticated, khong them update hay delete
bang kudos, sunners, kudos_hashtags: giu nguyen, khong cap quyen
```

### 4.5 Algorithms & Integrations

### Tải lần lượt từng ảnh, gom ảnh lên được và đếm ảnh lỗi (ALG-005)
**Linked FR:** FR-414
**Used in:** A11
**Source:** TBD (draft)
**Input:** mã Kudos và danh sách ảnh đã chọn theo thứ tự (tối đa 5) · **Output:** danh sách đường dẫn đã lên và số ảnh lỗi · **Complexity:** O(n), n tối đa 5
**Description:** gán vị trí theo thứ tự chọn (1 đến n), giải mã rồi nén từng ảnh thành JPEG (cạnh dài tối đa khoảng 1920 px) nên đuôi luôn là jpg, tải lần lượt không ghi đè; ảnh lỗi chỉ tăng bộ đếm, không dừng các ảnh sau; đường dẫn của ảnh lên được dồn vào danh sách gửi cho A12. Tuần tự thay vì song song để ít tốn bộ nhớ và dễ đoán. Cả đợt bị giới hạn 60 giây ở `WriteKudoSender#send`: hết hạn thì mọi ảnh chưa xong tính là lỗi.

**Pseudocode:**
```text
duong_dan_da_len = []; loi = 0
for (anh, i) in anh_da_chon (i bat dau tu 1):
    jpeg = nen_jpeg(giai_ma(anh), canh_dai_toi_da = 1920)   # loi giai ma tinh la anh loi
    duong_dan = ma_kudos + "/" + i + ".jpg"
    thu tai jpeg len duong_dan khong ghi de
    neu thanh cong: them duong_dan vao duong_dan_da_len, nguoc lai loi += 1
neu duong_dan_da_len khong rong: goi record_kudos_images; neu loi thi loi = so anh
tra ve (duong_dan_da_len, loi)
```

### Lọc danh sách người nhận đã tải theo chữ người dùng gõ (ALG-006)
**Linked FR:** FR-312
**Used in:** A2
**Source:** TBD (draft)
**Input:** danh sách `(id, full_name, department_code)` đã tải và chuỗi đã gõ · **Output:** danh sách rút gọn giữ thứ tự theo tên · **Complexity:** O(n)
**Description:** lọc phía app trên danh sách đã tải đủ: giữ người có tên chứa chuỗi gõ sau khi bỏ dấu và đổi chữ thường ở cả hai bên; chuỗi rỗng giữ toàn bộ. Không gọi mạng khi gõ.

**Pseudocode:**
```text
chuan_hoa(s) = bo_dau(s).chu_thuong().cat_khoang_trang_hai_dau()
loc(ds, go) = ds.giu(nguoi => chuan_hoa(nguoi.full_name).chua(chuan_hoa(go)))
```

### Đọc người nhận và hashtag, gọi hai hàm gửi qua supabase-kt và PostgREST (INT-004)
**Linked FR:** FR-413
**Used in:** A2, A3, A7, A12
**Source:** `android/app/src/main/java/com/thanhdnv/saa/content/LoadResult.kt:23-45`
**Type:** api-call
**Target:** PostgREST của Supabase local: khung nhìn `kudos_recipient_options`, bảng `hashtags`, hàm `send_kudos`, hàm `record_kudos_images`
**Payload:** đọc chỉ có cột chọn và thứ tự; `send_kudos` gửi bảy tham số của A7 (kể cả mã Kudos do app sinh); `record_kudos_images` gửi mã Kudos và mảng đường dẫn. Không gửi người gửi, thời gian hay khoá bí mật nào.
**Failure handling:** không thử lại tự động. `loadCatching` (đã có) phân loại 401 thành `Unauthorized`, lỗi khác thành `Failure`; khác với ghi tim, lần gửi giữ 401 để đi vào hộp thoại phiên hết hạn (D007).

### Tải tệp ảnh lên Storage qua supabase-kt (INT-005)
**Linked FR:** FR-414
**Used in:** A11
**Source:** TBD (draft)
**Type:** api-call
**Target:** Supabase Storage local, bucket riêng tư `kudos-images`, đường dẫn `<mã Kudos>/<vị trí>.<đuôi>`
**Payload:** nội dung tệp JPEG (loại nội dung image/jpeg, thuộc loại bucket cho phép); không ghi đè (không upsert). Kèm phiên của Sunner.
**Failure handling:** không thử lại. Một ảnh lỗi chỉ tăng bộ đếm ảnh lỗi (ALG-005); tệp đã lên mà bước ghi bảng ảnh lỗi thì còn lại mồ côi, không có đường xoá từ app (RISK-02).

### 4.6 Configuration

```text
KUDOS_TITLE_MAX_LENGTH = 100        # giới hạn danh hiệu, ô nhập (A4) và ràng buộc CHECK mới ở DB (A0)
KUDOS_CONTENT_MAX_LENGTH = 1000     # giới hạn nội dung, ô nhập (A4) và ràng buộc CHECK mới ở DB (A0)
KUDOS_HASHTAGS_MAX = 5              # số hashtag tối đa, A5 và kiểm tra trong send_kudos (A8)
KUDO_IMAGES_MAX = 5                 # số ảnh tối đa, A10 và ràng buộc vị trí 1 đến 5 sẵn có của kudos_images
KUDO_IMAGE_MAX_EDGE_PX = 1920       # cạnh dài tối đa của ảnh sau khi nén lại thành JPEG, xấp xỉ (A11)
ANONYMOUS_NAME_MAX_LENGTH = 50      # giới hạn nickname, ô nhập (A4) và CHECK sẵn có ở DB
```

Không có biến môi trường mới và không có khoá mới trong BuildConfig. Mô-đun Storage của supabase-kt thêm vào cùng BOM đang dùng.

**Client behavior:** see behavior-logic.md, permissions.md, architecture.md

## 5. Verification & Technical Notes

### 5.1 Technical Verification

- **SC-001** *(A0, A7, A8)* `anon` không gọi được `send_kudos`, `record_kudos_images` và không đọc được `kudos_recipient_options`; `authenticated` không đọc trực tiếp `kudos`, `sunners`, `kudos_hashtags` (covers FR-605)
- **SC-002** *(A8)* người gửi lấy từ email trong phiên (claim cấp ngoài), không từ tham số; tài khoản không khớp `sunners` và phiên ẩn danh mang email Sunner đều bị từ chối `sender_not_found` và không có dòng nào được ghi; người nhận là chính mình bị từ chối (covers FR-606, BR-020, BR-021)
- **SC-003** *(A8)* mảng hashtag rỗng, hơn 5 sau khi bỏ trùng, hoặc có mã không tồn tại bị từ chối và không để lại dòng `kudos` nào (nguyên tử); mã trùng trong mảng được bỏ trùng (covers FR-609, BR-022, BR-023)
- **SC-004** *(A0, A8)* biên độ dài: danh hiệu 100 và 101, nội dung 1000 và 1001, nickname 50 và 51 ký tự, nội dung toàn khoảng trắng; ghi thẳng vào bảng `kudos` bằng quyền quản trị cũng bị ràng buộc chặn (covers FR-013, FR-609)
- **SC-005** *(A2)* khung nhìn người nhận không có chính người gọi, không có cột `email`, kết quả khác nhau theo người gọi, và rỗng khi người gọi không phải Sunner (covers FR-014)
- **SC-006** *(A11)* tải vào thư mục của Kudos do mình gửi được; vào thư mục của Kudos người khác, đường dẫn sai dạng (kể cả đuôi khác jpg), ghi đè tệp đã có và xoá tệp đều bị từ chối (covers FR-607)
- **SC-007** *(A12)* ghi ảnh cho Kudos của người khác, vị trí không khớp tên tệp, vị trí thứ 6, tệp chưa có trong bucket và vị trí đã có đều bị từ chối và không ghi gì (covers FR-608, BR-028)
- **SC-008** *(A4)* test đơn vị `WriteKudoValidator`: bảng biên (trắng, đủ giới hạn, vượt giới hạn, 0 và 6 hashtag, nickname khi ẩn danh, người nhận chưa chọn) (covers BR-019, FR-313, FR-314, FR-316, FR-318)
- **SC-009** *(A6)* test đơn vị view model và `WriteKudoSender` (kể cả thời hạn 60 giây của bước ảnh): không gửi đúp, giữ form khi lỗi, xoá form khi thành công, 401 đi tới vỏ, Huỷ và Back bị bỏ qua khi đang gửi (covers BR-026, BR-029, DEC-017, FR-416, FR-417, FR-421)
- **SC-010** *(A11)* test đơn vị repository với tải giả lập: một ảnh lỗi không dừng các ảnh sau, A12 chỉ nhận ảnh đã lên, đếm ảnh lỗi đúng, ảnh được nén thành JPEG với cạnh dài không quá khoảng 1920 px, đuôi jpg và vị trí đúng (covers ALG-005, FR-414, FR-418, BR-027)
- **SC-011** *(A1, A13)* test đơn vị vỏ: thoát bỏ form, về form giữ dữ liệu sau màn Tiêu chuẩn cộng đồng, đăng xuất xoá cả hai cờ và form (covers FR-117, FR-118, FR-419)
- **SC-012** *(A1-A13)* chính sách kiểm thử là visual-contract cho phần giao diện: chụp màn thiết bị so với Figma 6885:9883 và 6885:10806; mở rộng E2E trên thiết bị: tab Kudos → Viết Kudo → gửi → thẻ mới ở ALL KUDOS (covers FR-310, FR-350, FR-415)
- **SC-013** *(A6, A7, A8)* gọi `send_kudos` hai lần cùng `p_id` bởi cùng người gửi chỉ có một dòng `kudos` và hàm trả cùng mã; cùng `p_id` bởi người gửi khác bị từ chối và không lộ gì; test đơn vị view model: gửi lỗi rồi gửi lại dùng cùng mã, form mới có mã mới (covers FR-413, FR-416, BR-030)

#### US017_SendKudos *(A2, A3, A5, A7, A8, A9)*

**Independent Test:** gọi `send_kudos` bằng tài khoản có hồ sơ Sunner với dữ liệu hợp lệ, kiểm có một dòng `kudos` đúng người gửi và các dòng `kudos_hashtags`.

**Acceptance Scenarios:**

1. **Given** tài khoản khớp một Sunner, **When** gọi `send_kudos` với người nhận khác mình, danh hiệu, nội dung và 2 hashtag hợp lệ, **Then** trả mã Kudos, có một dòng `kudos` với `sender_id` của mình và hai dòng `kudos_hashtags`.
2. **Given** tài khoản không khớp Sunner nào, **When** gọi `send_kudos`, **Then** lỗi và không có dòng nào được ghi.
3. **Given** một mã Kudos đã được gửi thành công bởi chính mình, **When** gọi lại `send_kudos` với cùng `p_id`, **Then** trả lại cùng mã và vẫn chỉ có một dòng `kudos` với đúng các hashtag của lần đầu.

#### US018_SendKudosAnonymously *(A4, A8)*

**Independent Test:** gọi `send_kudos` với `p_is_anonymous` đúng và kiểm `kudos_feed` che người gửi.

**Acceptance Scenarios:**

1. **Given** `p_is_anonymous` đúng và nickname hợp lệ, **When** gọi hàm, **Then** dòng `kudos` có `is_anonymous` đúng và `anonymous_name` đúng; `kudos_feed` trả cột người gửi rỗng.
2. **Given** `p_is_anonymous` đúng và nickname trắng hoặc dài 51 ký tự, **When** gọi hàm, **Then** bị từ chối.

#### US019_AttachImagesToKudos *(A10, A11, A12)*

**Independent Test:** tải 2 ảnh vào thư mục của Kudos vừa gửi rồi gọi `record_kudos_images`, kiểm 2 dòng `kudos_images` đúng vị trí.

**Acceptance Scenarios:**

1. **Given** Kudos do mình gửi và 2 tệp đã có trong bucket, **When** gọi `record_kudos_images` với hai đường dẫn đúng dạng, **Then** có hai dòng `kudos_images` vị trí 1 và 2.
2. **Given** một đường dẫn trỏ tới tệp chưa có, **When** gọi hàm, **Then** cả lần gọi bị từ chối và không ghi dòng nào.

#### US020_SeeSendDisabledUntilValid *(A4)*

**Independent Test:** cho `WriteKudoValidator` các tổ hợp trường, kiểm `canSend` và trường lỗi.

**Acceptance Scenarios:**

1. **Given** thiếu một trường bắt buộc, **When** tính, **Then** `canSend` sai và trường đó nằm trong danh sách lỗi.
2. **Given** mọi trường hợp lệ, **When** tính, **Then** `canSend` đúng.

#### US021_ResendAfterFailure *(A6)*

**Independent Test:** giả lập repository trả `Failure`, kiểm form giữ nguyên và có đúng một sự kiện toast lỗi.

**Acceptance Scenarios:**

1. **Given** repository trả `Failure`, **When** bấm gửi, **Then** trạng thái về `Editing`, dữ liệu form như trước, một toast lỗi.
2. **Given** lần gửi đang chạy, **When** bấm gửi thêm hai lần, **Then** repository chỉ được gọi một lần.

#### US022_LeaveWithoutSending *(A1)*

**Independent Test:** mở form, nhập vài trường, đóng, mở lại, kiểm form trống.

**Acceptance Scenarios:**

1. **Given** form đã nhập dữ liệu, **When** đóng bằng "Huỷ", **Then** cờ màn con tắt, `reset` đã chạy, mở lại thấy form trống.
2. **Given** đang gửi, **When** bấm Back, **Then** cờ màn con vẫn bật.

#### US023_ReadCommunityStandards *(A13)*

**Independent Test:** từ form có dữ liệu mở màn Tiêu chuẩn cộng đồng rồi back, kiểm dữ liệu còn nguyên.

**Acceptance Scenarios:**

1. **Given** form có người nhận và chữ đã nhập, **When** mở màn Tiêu chuẩn cộng đồng rồi back, **Then** form hiện lại với mọi dữ liệu như cũ.
2. **Given** đang ở màn Tiêu chuẩn cộng đồng, **When** bấm tab khác, **Then** sang tab đó và form bị bỏ.

#### US024_SeeComingSoonForFormatting *(A4)*

**Independent Test:** bấm từng nút công cụ trong test giao diện, kiểm toast và nội dung không đổi.

**Acceptance Scenarios:**

1. **Given** ô nội dung có chữ, **When** bấm nút "B", **Then** toast "Sắp ra mắt" hiện và chữ không đổi.
2. **Given** toast đang hiện, **When** bấm nút "I", **Then** không có toast thứ hai.

### 5.2 Assumptions

- *(đã chốt, clarifications.md 2026-12-13)* Ảnh luôn nén lại thành JPEG, cạnh dài tối đa khoảng 1920 px, bucket giữ nguyên (A11); ảnh lỗi một phần: giữ Kudos, toast số ảnh lỗi, tệp mồ côi chấp nhận ở bản đầu (A11, A12); mã Kudos do app sinh một lần mỗi form và `send_kudos` idempotent (A6, A8); 401 khi gửi đi vào hộp thoại phiên hết hạn (A6); lỗi trường hiện sau khi chạm rồi rời, kể cả vượt độ dài (A4); danh sách người nhận là bảng thả có tên và mã phòng ban, lọc không phân biệt hoa thường và dấu (A2); Huỷ tắt và Back không làm gì khi đang gửi (A6); lỗi tải danh sách là toast, mở lại thì thử lại (A2, A3).
- *(A2, A3)* Danh sách người nhận và hashtag tải một lần khi mở bảng chọn đầu tiên và giữ cho tới khi thoát form; số Sunner đủ nhỏ để tải trọn một lần rồi lọc phía app (ALG-006). Nếu số Sunner lớn thì phải chuyển sang lọc và phân trang phía máy chủ [INFERRED].
- *(A4, A8)* Danh hiệu, nội dung và nickname được cắt khoảng trắng hai đầu trước khi gửi; giới hạn đếm theo ký tự của chuỗi nhập (ô không chặn gõ, vượt giới hạn thì báo lỗi). Độ dài tính theo đơn vị UTF-16 của app luôn lớn hơn hoặc bằng số ký tự Unicode mà DB đếm, nên giới hạn ở app không bao giờ lỏng hơn DB [INFERRED].
- *(A9)* Sau khi gửi, tab Kudos tải lại bằng `KudosViewModel#onPullToRefresh` sẵn có thay vì một đường đọc riêng (D017) [INFERRED].
- *(A10)* `PickMultipleVisualMedia` yêu cầu số ảnh tối đa lớn hơn 1; khi chỉ còn 1 chỗ trống dùng bộ chọn một ảnh [UNVERIFIED — xác nhận trên bản `activity-compose` đang dùng].
- *(A11)* supabase-kt có mô-đun Storage cùng BOM bản 3.9 với các mô-đun đang dùng và hỗ trợ tải không ghi đè; Coil sẵn có hiện ảnh cục bộ [UNVERIFIED — kiểm khi thêm phụ thuộc].

### 5.3 Unresolved Questions

1. **Mã lỗi của hàm gửi** *(A6, A8)*: *(đã chốt khi triển khai)* mọi từ chối là `P0001` với thông điệp cố định `sender_not_found`, `invalid_kudos`, `kudos_id_unavailable`; app không phân biệt (một toast chung).
2. **Kiểm tệp trong bucket** *(A12)*: *(đã xác nhận 2026-12-14 trên stack local, CLI 3.4.0)* hàm SECURITY DEFINER đọc được tệp ngay sau khi tải và `name` không có tiền tố bucket (smoke thật: tải 200 rồi `record_kudos_images` 204).
3. **Hàm trợ giúp cho chính sách Storage** *(A11)*: *(đã chốt)* `public.is_kudos_sender(text)` trả đúng/sai như nhau cho chuỗi không phải uuid, mã không tồn tại và Kudos của người khác, nên không lộ sự tồn tại; phép ép kiểu uuid nằm trong hàm sau khi kiểm mẫu vì biểu thức chính sách không đoản mạch chắc chắn.
4. **Phạm vi `WriteKudoViewModel`** *(A1, A13)*: *(đã chốt)* ViewModel phạm vi Activity (`WriteKudoViewModel.Factory`, như `KudosViewModel`), sống qua màn Tiêu chuẩn cộng đồng, xoay máy và đổi ngôn ngữ; reset khi `SignedOut`, giữ khi `Rejected`.
5. **Chất lượng nén và giải mã ảnh** *(A11)*: chất lượng JPEG 85 và cạnh dài tối đa 1920 px (`KUDO_IMAGE_JPEG_QUALITY`, `KUDO_IMAGE_MAX_EDGE_PX`); ảnh có alpha được trải trên nền trắng, EXIF (kể cả vị trí) bị bỏ khi mã hoá lại. Giải mã HEIC hoặc WebP chưa kiểm trên mọi bản Android được hỗ trợ [UNVERIFIED].
6. **Đường tải ảnh của bản release (R8)** *(A11)*: chưa kiểm chạy thật: bản release từ chối backend không phải https nên không gửi được tới Supabase local; bản đã dựng (`:app:installRelease`) khởi động, đăng nhập và ánh xạ lỗi chạy đúng, nhưng tải multipart của `storage-kt` và DTO `@Serializable` của `send_kudos` chưa chạy dưới R8. Phải chạy một lần gửi kèm ảnh thật trên bản release với Supabase https trước khi phát hành (xem `docs/system/permissions.md` § 3).

### 5.4 Source References

Mã nằm ở `android/app/src/main/java/com/thanhdnv/saa/kudos/write/` (`WriteKudoViewModel`, `WriteKudoSender`, `WriteKudoFormState`, `WriteKudoValidator`, `RecipientFilter`, `KudosComposeRepository`, `SupabaseKudosComposeRepository`, `KudosImageEncoder`, `AndroidKudosImageEncoder`), `ui/kudos/write/` (`WriteKudoRoute`, `WriteKudoUiMapper`, `WriteKudoImagePicker`, `components/`), `ui/kudos/standards/` (`CommunityStandardsRoute`, `components/`) và vỏ (`ui/shell/ShellKudosNavigation.kt`, `SignedInShellKudosBranch.kt`, `SignedInShellViewModel` với cờ `writeKudoOpen`, `communityStandardsOpen`). Backend: migration `backend/supabase/migrations/20261214015313_add_send_kudos_and_kudos_image_upload.sql`; pgTAP `kudos_send_rpc.test.sql` (47), `kudos_recipient_options.test.sql` (16), `kudos_image_upload_policy.test.sql` (65). Cột `**Source:**` `path:N-M` của từng action vẫn `TBD (draft)` (chạy `/tkm:rebuild-spec --artifact F007`).

#### Data Flow

```text
form hop le (nguoi nhan, danh hieu, noi dung, hashtag, an danh) + ma Kudos do app sinh -> sendKudos goi rpc send_kudos (p_id) -> send_kudos tra sunner theo email trong phien, ma da co cua cung nguoi gui thi tra lai, nguoc lai ghi kudos va kudos_hashtags -> ma Kudos
ma Kudos + anh da chon -> uploadImages nen JPEG roi tai tung anh len kudos-images/ma/vi tri.jpg -> record_kudos_images ghi kudos_images -> so anh loi
ket qua -> onWriteKudoSent ve tab Kudos, toast, onPullToRefresh tai lai cac khoi
```

### 5.5 Artifact References

| Artifact | File | Codes Used | Reviewed |
|----------|------|------------|----------|
| System Overview | TBD (draft) | TBD (draft) | [ ] |
| Architecture | [architecture.md](../../system/architecture.md) | TBD (draft) | [ ] |
| Feature List | [feature-list.md](../../generated/feature-list.md) | F007 | [ ] |
| Screens | [functional-spec.md § 6](./functional-spec.md#6-screens) | SCR008_WriteKudo, SCR009_CommunityStandards | [ ] |
| Permissions | [permissions.md](../../system/permissions.md) | TBD (draft) | [ ] |
