---
status: implemented
authored_by: takumi
fcode: F007
created: 2026-12-13
lang: vi
---

# SCR008_WriteKudo — Screen Spec

**Screen**: SCR008_WriteKudo: Viết Kudo — Figma "[iOS] Sun*Kudos_Gửi lời chúc Kudos" 6885:9883 (MoMorph PV7jBVZU1N, fileKey 9ypp4enmFmdK3YAFJLIu6C; 23 hạng mục spec không có mô tả nên chỉ lấy cấu trúc, ảnh chụp ở `momorph/write-kudo-6885-9883.png`); hành vi lấy từ web "Viết Kudo" (ihQ26W78P2) và clarifications.md. Khung biến thể lỗi (5c7PkAibyD) và khung danh sách người nhận (QIMJNgFb8K) không có hạng mục spec nên chưa đối chiếu
**Feature**: F007_KudosCompose
**Type**: composite
**Route**: không có nav route (app không dùng thư viện điều hướng); là màn con của tab Kudos trong vỏ đã đăng nhập (mở được từ tab Kudos hoặc nút nổi ở Home), bật bằng một cờ trạng thái của vỏ (mã ROUTE### TBD (draft))
**Generated**: 2026-12-13

## 1. Overview

**Purpose:** Sunner đã đăng nhập dùng màn này để soạn và gửi một Kudos cho đồng nghiệp: chọn người nhận, đặt danh hiệu, viết nội dung, chọn hashtag, đính ảnh và tuỳ chọn gửi ẩn danh; mở từ ô "Hôm nay, bạn muốn gửi kudos đến ai?" của tab Kudos (E03 của SCR005_Kudos) hoặc từ phần bút của nút nổi trên Home (E21 của SCR002_Home).
**Actors:** Sunner
**Entry Conditions:** Đã đăng nhập, và hoặc đang ở tab Kudos và bấm ô gửi Kudos, hoặc đang ở Home và bấm phần bút của nút nổi. Mỗi lần mở đều bắt đầu với form trống.
**Exit Conditions:** Gửi thành công thì về tab Kudos kèm toast thành công (kể cả khi mở từ Home, để thấy Kudo mới); bấm "Huỷ", nút back hoặc Back hệ thống thì về nơi đã mở form (tab Kudos, hoặc Home nếu mở từ nút nổi) và bỏ hết dữ liệu; bấm tab khác thì sang tab đó; bấm "Tiêu chuẩn cộng đồng" thì sang màn tĩnh và quay lại được với dữ liệu nguyên vẹn; phiên bị từ chối thì hộp thoại phiên hết hạn của F001 hiện và về Login sau khi bấm OK.

**Bản có định dạng nội dung và nhắc tên (nhánh feat/home-kudo-rich-text-mention, 2026-12-17)**: E09 thành sáu nút bật hoặc tắt thật, E11 thành trình soạn trực quan, E12 dẫn tới bảng gợi ý "@", thêm hộp thoại Liên kết (E25), bảng gợi ý (E26) và hai chữ báo lỗi mới; nội dung lưu là Markdown nên màn không còn dùng toast "Sắp ra mắt". Đã có mã, JVM 773 test xanh (sau các vòng sửa theo review 2026-12-17), lint, dựng gói và biên dịch androidTest xanh; bộ instrumented trên thiết bị và E2E trên thiết bị (`WriteKudoE2ETest`, gồm ca rich text: đậm, nhắc tên và liên kết; thẻ và chi tiết không còn ký tự đánh dấu; bấm liên kết mở trình duyệt) đã chạy xanh. **Chưa kiểm**: đối chiếu thị giác của tester với Figma (6885:9883, 6885:10806); phần nhìn của trạng thái nút bật, thụt lề trích dẫn, hộp thoại và bảng gợi ý không có trong Figma (dùng lại token có sẵn của app) nên chưa có gì để đối chiếu. Chuỗi EN/JA mới là bản agent soạn, chờ người bản ngữ duyệt (D015).

Quyền sở hữu: F007_KudosCompose sở hữu nội dung màn (thẻ form, bảng chọn người nhận và hashtag, hàng ảnh, trạng thái gửi). Cờ màn con, hành vi back, thanh tab dưới, chỗ hiện toast chung và hộp thoại phiên hết hạn thuộc F001_SunnerAuthentication; chuỗi VN/EN/JA thuộc F002_DisplayLanguage; kiểu spinner thuộc F003_HomeEventOverview; ô gửi Kudos ở lối vào thuộc F005_KudosBoard.

## 2. Screen Layout

### Layout Sketch

Màn dọc, nền hình key-visual trải phía sau. Thanh trên (R1: nút back bên trái, tiêu đề "New Kudo" ở giữa) ghim ở trên; một thẻ form sáng màu (R2) nằm dưới, cuộn khi dài, chứa các trường theo thứ tự thiết kế và hai nút Huỷ, Gửi đi ở cuối; thanh tab dưới của vỏ (R3) cố định ở đáy, Kudos đang chọn. Header chung của vỏ không hiện. Bảng chọn người nhận hoặc hashtag (R4), toast (R5) nổi tạm; bộ chọn ảnh (R6) do hệ thống hiện phủ lên app.

```
┌─────────────────────────────────────────┐
│ R1: Thanh trên (ghim)                   │
│   ◀ back              New Kudo          │
├─────────────────────────────────────────┤
│ R2: Thẻ form (cuộn)                     │
│  Gửi lời cám ơn và ghi nhận đến đồng đội│
│  Người nhận *   [ tên đã chọn      ▾ ]  │
│  Danh hiệu *    [ Dành tặng một ...  ]  │
│    Ví dụ / Danh hiệu sẽ hiển thị ...    │
│  [B][I][S][1.][🔗][❝]  Tiêu chuẩn cộng đồng│
│  [ ô nội dung nhiều dòng             ]  │
│    Bạn có thể “@ + tên” ...             │
│  Hashtag *  [#TAG ✕][#TAG ✕] [+ Hashtag]│
│  Image      [▣✕][▣✕]...    [+ Image]    │
│  [☐] Gửi lời cám ơn ... ẩn danh         │
│  Nickname ẩn danh * [ ... ]  (khi bật)  │
│  [ Huỷ ✕ ]            [ Gửi đi ➤ ]      │
├─────────────────────────────────────────┤
│ R3: Thanh tab dưới (fixed)  Kudos ●     │
└─────────────────────────────────────────┘
 nền key-visual phía sau · R4 bảng chọn · R5 toast · R6 bộ chọn ảnh hệ thống: nổi tạm
```

### Layout Regions

| Region ID | Name | Position | Scrollable | Key Components |
|-----------|------|----------|------------|----------------|
| R1 | Thanh trên (nút back, "New Kudo") | fixed-top | no | TBD (draft) |
| R2 | Thẻ form: tiêu đề thẻ, Người nhận, Danh hiệu, thanh công cụ và nội dung, Hashtag, Image, ẩn danh, Nickname, Huỷ và Gửi đi | static | yes | TBD (draft) |
| R3 | Thanh tab dưới | fixed-bottom | no | TBD (draft) |
| R4 | Bảng chọn người nhận hoặc hashtag | floating | yes | TBD (draft) |
| R5 | Toast | floating | no | TBD (draft) |
| R6 | Bộ chọn ảnh của hệ thống | floating | no | TBD (draft) |

Phần cuộn chỉ là R2; R1 đứng yên. Thiết kế liệt kê theo thứ tự: thanh trên, nền, thẻ (tiêu đề, người nhận, danh hiệu, chú thích, thanh công cụ, nội dung, gợi ý, hashtag, image, hộp ẩn danh, nickname, hai nút), thanh tab dưới.

## 3. UI Elements

| ID | Element | Type | Required | Default | Visibility | Action | Source | Format | Empty Behavior | Cross-ref |
|----|---------|------|----------|---------|------------|--------|--------|--------|-----------------|-----------|
| E01 | Nút back ở thanh trên | button | — | Enabled (không làm gì khi đang gửi) | Always | Thoát về nơi đã mở form (tab Kudos, hoặc Home nếu mở từ nút nổi), bỏ form | static | — | — | N/A |
| E02 | Tiêu đề thanh trên "New Kudo" (luôn tiếng Anh ở cả ba ngôn ngữ) | display field | — | Hiện | Always | — | static | — | — | N/A |
| E03 | Nền hình key-visual | image | — | Hiện | Always | — | static | trang trí | — | N/A |
| E04 | Tiêu đề thẻ "Gửi lời cám ơn và ghi nhận đến đồng đội" | display field | — | Hiện | Always | — | static | đậm, giữa | — | N/A |
| E05 | Người nhận: nhãn "Người nhận" với dấu * đỏ và ô tìm-chọn (tên đã chọn kèm mũi tên xuống) | text input | yes | Trống, chữ gợi ý "Chọn người nhận" | Always | Bấm mở bảng E06; gõ để lọc | store state | tên đầy đủ, một dòng | placeholder text | binding: `send_kudos.p_receiver_id` |
| E06 | Bảng thả ngay dưới E05: spinner khi tải, danh sách (mỗi dòng gồm tên và mã phòng ban), "Không tìm thấy Sunner nào." khi lọc không ra | list | — | Ẩn | Conditional | Chọn một dòng thì điền E05 và đóng bảng | API field | tên đầy đủ kèm mã phòng ban, theo tên tăng dần | placeholder text | binding: `kudos_recipient_options.id`, `full_name`, `department_code` |
| E07 | Danh hiệu: nhãn "Danh hiệu" với dấu * đỏ và ô một dòng | text input | yes | Trống, chữ gợi ý "Dành tặng một danh hiệu cho..." | Always | Nhập; vượt 100 ký tự thì báo lỗi | store state | raw | placeholder text | binding: `send_kudos.p_title` → `kudos.title` |
| E08 | Chú thích dưới E07: "Ví dụ: Người truyền động lực cho tôi." và "Danh hiệu sẽ hiển thị làm tiêu đề Kudos của bạn." | display field | — | Hiện | Always | — | static | hai dòng, nhạt | — | N/A |
| E09 | Thanh công cụ định dạng: đậm, nghiêng, gạch ngang, danh sách số, liên kết, trích dẫn (6 nút) | button | — | Enabled (tắt khi đang gửi); nút đang bật được tô nền bằng màu viền của thanh | Always | Năm nút kiểu là nút bật hoặc tắt (vai trò hộp kiểm): áp hoặc bỏ định dạng cho vùng chọn, hoặc cho chữ gõ tiếp khi không chọn gì; nút Liên kết mở hộp thoại E25 | computed | biểu tượng; trạng thái "Đang bật" hoặc "Đang tắt" đọc được | — | binding: định dạng đang có ở vùng chọn hoặc con trỏ của E11 |
| E10 | Nút chữ "Tiêu chuẩn cộng đồng" (gạch chân, màu nhấn) | link | — | Enabled | Always | Mở màn Tiêu chuẩn cộng đồng | static | — | — | N/A |
| E11 | Ô nội dung nhiều dòng | textarea | yes | Trống, chữ gợi ý "Hãy gửi gắm lời cám ơn và ghi nhận đến đồng đội tại đây nhé!" | Always | Chạm bất kỳ chỗ nào trong vùng trắng của ô (không chỉ dòng chữ đầu) là vào ô và bật bàn phím; trình soạn trực quan: đậm, nghiêng, gạch ngang, danh sách số, liên kết, trích dẫn (thụt lề kèm thanh nhấn trái) và nhắc tên hiện ngay trong ô, không lộ ký tự đánh dấu; dán chỉ nhận chữ thường; vượt 1000 ký tự nhìn thấy hoặc 4000 ký tự thô thì báo lỗi | store state | Markdown (chuỗi lưu), nhiều dòng | placeholder text | binding: `send_kudos.p_content` → `kudos.content` |
| E12 | Dòng gợi ý dưới E11 "Bạn có thể “@ + tên” để nhắc tới đồng nghiệp khác" | display field | — | Hiện | Always | — | static | nhạt; gõ "@" thì mở bảng E26 | — | N/A |
| E13 | Hashtag: nhãn "Hashtag" với dấu * đỏ và hàng chip "#tên" mỗi chip có dấu x | list | yes | Chưa có chip | Always | Bấm x bỏ chip | store state | "#" + tên | hidden (không chip, chỉ còn nhãn và E14) | binding: `send_kudos.p_hashtag_ids` |
| E14 | Nút "+ Hashtag (Tối đa 5)" | button | — | Enabled | Conditional | Mở bảng chọn E15 | static | — | — | N/A |
| E15 | Bảng chọn hashtag (bảng thả cùng kiểu danh sách của bộ lọc hashtag): spinner, danh sách tên chưa chọn | list | — | Ẩn | Conditional | Chọn một hashtag thì thêm chip E13 | API field | "#" + tên | placeholder text | binding: `hashtags.id`, `name` |
| E16 | Image: nhãn "Image" và hàng ô ảnh thu nhỏ (0 đến 5), mỗi ô có dấu x | list | — | Chưa có ảnh | Always | Bấm x bỏ ảnh | store state | ô vuông cùng cỡ, theo thứ tự chọn | hidden (không ô) | binding: ảnh đã chọn, `kudos_images.position` |
| E17 | Nút "+ Image (Tối đa 5)" | button | — | Enabled | Conditional | Mở bộ chọn ảnh hệ thống (R6) | static | — | — | N/A |
| E18 | Hộp chọn "Gửi lời cám ơn và ghi nhận ẩn danh" | checkbox | — | Tắt | Always | Bật hoặc tắt chế độ ẩn danh | store state | — | — | binding: `send_kudos.p_is_anonymous` |
| E19 | Nickname ẩn danh: nhãn "Nickname ẩn danh" với dấu * đỏ và ô nhập | text input | yes (khi bật E18) | Trống | Conditional | Nhập; vượt 50 ký tự thì báo lỗi | store state | raw | placeholder text | binding: `send_kudos.p_anonymous_name` |
| E20 | Thông báo lỗi dưới trường (viền đỏ kèm một dòng chữ): trống, toàn khoảng trắng (với nội dung: không có chữ nhìn thấy) hoặc vượt giới hạn độ dài (với nội dung có hai chữ báo: quá 1000 ký tự nhìn thấy, hoặc chuỗi Markdown thô quá 4000) | message | — | Ẩn | Conditional | — | computed | một dòng, chữ đỏ | hidden | N/A |
| E21 | Nút "Huỷ" (viền, biểu tượng x) | button | — | Enabled; tắt khi đang gửi | Always | Thoát về nơi đã mở form (tab Kudos, hoặc Home nếu mở từ nút nổi), bỏ form | static | — | — | N/A |
| E22 | Nút "Gửi đi" (nền nhấn, biểu tượng gửi; spinner khi đang gửi) | button | — | Disabled | Always | Gửi Kudos (cần form hợp lệ) | computed | — | — | N/A |
| E23 | Toast (lỗi tải danh sách Người nhận hoặc hashtag, lỗi gửi, thành công, báo ảnh lỗi) | message | — | Ẩn | Conditional | — | static | raw | hidden | N/A |
| E24 | Thanh tab dưới (SAA 2025, Awards, Kudos, Profile; Kudos đang chọn) | region label | — | Hiện | Always | Chuyển tab; bấm lại Kudos thì về tab Kudos | static | — | — | N/A |
| E25 | Hộp thoại "Chèn liên kết": một ô địa chỉ, dòng báo lỗi, "Huỷ" và "Chèn" | message | — | Ẩn | Conditional | Gõ địa chỉ; "Chèn" chỉ bật khi địa chỉ hợp lệ (http hoặc https, có tên miền, không có khoảng trắng); "Chèn" hoặc nút Xong của bàn phím biến vùng chọn của E11 thành chữ liên kết (không chọn gì thì chèn chính địa chỉ làm chữ liên kết); "Huỷ", Back hoặc bấm ra ngoài đóng mà không đổi gì; hộp thoại cũng đóng khi trình soạn bị dựng lại (xoay máy, đổi ngôn ngữ) và địa chỉ đã gõ mất | store state | một dòng; địa chỉ được cắt khoảng trắng hai đầu | hidden | N/A |
| E26 | Bảng gợi ý "@" dưới E11 (mỗi dòng gồm tên và mã phòng ban; spinner khi danh sách chưa tải xong; một dòng lỗi không bấm được khi danh sách không tải được) | list | — | Ẩn | Conditional | Chọn một dòng thì chữ "@..." đang gõ được thay bằng khối "@Tên đầy đủ" màu nhấn kèm một dấu cách; không nhận focus nên bàn phím và con trỏ ở lại E11 | API field | tên đầy đủ kèm mã phòng ban, lọc theo chữ sau "@" như E06 | hidden (không Sunner nào khớp thì bảng ẩn, không có câu "Không tìm thấy"); tải lỗi thì dòng lỗi `home_load_error_message`, tag `writeKudoMentionError`, đọc ra khi xuất hiện (mức lịch sự) | binding: `kudos_recipient_options.id`, `full_name`, `department_code` (cùng danh sách với E06) |

Dấu * đỏ đứng cạnh nhãn của Người nhận, Danh hiệu, Hashtag và Nickname ẩn danh; nhãn Image không có dấu * vì ảnh không bắt buộc. Thiết kế iOS vẽ sẵn mẫu "Dương Huỳnh Xuân Nhật", "#BE OPTIMISTIC", "#WASSHOI", "#BE A TEAM", 5 ảnh và "Doraemon" làm dữ liệu minh hoạ: màn thật bắt đầu với form trống. Hai nút Huỷ và Gửi đi nằm cuối thẻ, cuộn cùng nội dung (D014 của functional-spec.md, đã chốt).

### Chuỗi mới của màn (do F002 sở hữu; EN và JA là bản agent soạn, chờ người bản ngữ duyệt, D015)

| Khoá | VN | EN | JA | Ghi chú |
|------|----|----|----|---------|
| `write_kudo_title` | New Kudo | New Kudo | New Kudo | E02, luôn tiếng Anh ở cả ba ngôn ngữ như "Kudo" và "All Kudos" |
| `write_kudo_card_title` | Gửi lời cám ơn và ghi nhận đến đồng đội | Send thanks and recognition to your teammates | チームメイトへの感謝と称賛を送りましょう | E04 |
| `write_kudo_recipient_label` | Người nhận | Recipient | 宛先 | E05 |
| `write_kudo_recipient_placeholder` | Chọn người nhận | Choose a recipient | 宛先を選択 | E05, chữ do agent soạn (thiết kế chỉ có tên mẫu) |
| `write_kudo_recipient_empty` | Không tìm thấy Sunner nào. | No Sunner found. | 該当するSunnerが見つかりません。 | E06 |
| `write_kudo_award_label` | Danh hiệu | Title | 称号 | E07 |
| `write_kudo_award_placeholder` | Dành tặng một danh hiệu cho... | Give a title to... | 称号を贈る… | E07 |
| `write_kudo_award_hint` | Ví dụ: Người truyền động lực cho tôi.\nDanh hiệu sẽ hiển thị làm tiêu đề Kudos của bạn. | Example: The person who motivates me.\nThe title will be shown as the headline of your Kudos. | 例：私にやる気をくれる人。\n称号はKudosの見出しとして表示されます。 | E08 |
| `write_kudo_content_placeholder` | Hãy gửi gắm lời cám ơn và ghi nhận đến đồng đội tại đây nhé! | Write your thanks and recognition to your teammate here! | ここにチームメイトへの感謝と称賛を書きましょう！ | E11, chữ từ spec web |
| `write_kudo_mention_hint` | Bạn có thể “@ + tên” để nhắc tới đồng nghiệp khác | You can type “@ + name” to mention another colleague | 「@ + 名前」で他の同僚をメンションできます | E12, nay dẫn tới bảng E26 |
| `write_kudo_community_standards` | Tiêu chuẩn cộng đồng | Community Standards | コミュニティ基準 | E10 |
| `write_kudo_hashtag_label` | Hashtag | Hashtag | Hashtag | E13, giữ tiếng Anh như nhãn nút lọc hashtag của tab Kudos |
| `write_kudo_hashtag_add` | Hashtag (Tối đa 5) | Hashtag (Max 5) | Hashtag（最大5） | E14 |
| `write_kudo_image_label` | Image | Image | Image | E16, giữ tiếng Anh theo thiết kế |
| `write_kudo_image_add` | Image (Tối đa 5) | Image (Max 5) | Image（最大5） | E17 |
| `write_kudo_anonymous_label` | Gửi lời cám ơn và ghi nhận ẩn danh | Send thanks and recognition anonymously | 匿名で感謝と称賛を送る | E18 |
| `write_kudo_nickname_label` | Nickname ẩn danh | Anonymous nickname | 匿名ニックネーム | E19 |
| `write_kudo_cancel` | Huỷ | Cancel | キャンセル | E21 |
| `write_kudo_send` | Gửi đi | Send | 送信 | E22 |
| `write_kudo_error_recipient` | Vui lòng chọn người nhận. | Please choose a recipient. | 宛先を選択してください。 | E20, chữ do agent soạn (D012) |
| `write_kudo_error_award` | Vui lòng nhập danh hiệu. | Please enter a title. | 称号を入力してください。 | E20 |
| `write_kudo_error_content` | Vui lòng nhập nội dung. | Please enter your message. | メッセージを入力してください。 | E20 |
| `write_kudo_error_hashtag` | Vui lòng chọn ít nhất 1 hashtag. | Please choose at least 1 hashtag. | ハッシュタグを1つ以上選択してください。 | E20 |
| `write_kudo_error_nickname` | Vui lòng nhập nickname ẩn danh. | Please enter an anonymous nickname. | 匿名ニックネームを入力してください。 | E20 |
| `write_kudo_error_award_too_long` | Danh hiệu tối đa 100 ký tự. | The title can be up to 100 characters. | 称号は100文字以内で入力してください。 | E20, chữ do agent soạn |
| `write_kudo_error_content_too_long` | Nội dung tối đa 1000 ký tự. | The message can be up to 1000 characters. | メッセージは1000文字以内で入力してください。 | E20, chữ do agent soạn; 1000 đếm ký tự nhìn thấy |
| `write_kudo_error_nickname_too_long` | Nickname tối đa 50 ký tự. | The nickname can be up to 50 characters. | ニックネームは50文字以内で入力してください。 | E20, chữ do agent soạn |
| `write_kudo_error_content_raw_too_long` | Nội dung có quá nhiều định dạng hoặc liên kết quá dài. | Your message has too much formatting or a link that is too long. | 書式が多すぎるか、リンクが長すぎます。 | E20, chỉ cho E11 khi chữ nhìn thấy còn trong 1000 nhưng chuỗi Markdown thô quá 4000; chữ do agent soạn |
| `write_kudo_link_dialog_title` | Chèn liên kết | Insert link | リンクを挿入 | E25, tiêu đề |
| `write_kudo_link_url_hint` | Địa chỉ liên kết | Link address | リンクのURL | E25, chữ gợi ý và nhãn đọc của ô địa chỉ |
| `write_kudo_link_insert` | Chèn | Insert | 挿入 | E25, nút xác nhận (nút huỷ dùng lại `write_kudo_cancel`) |
| `write_kudo_error_link_url` | Địa chỉ phải bắt đầu bằng http:// hoặc https://. | The address must start with http:// or https://. | URLは http:// または https:// で始めてください。 | E25, chỉ hiện sau khi đã gõ địa chỉ sai |
| `a11y_write_kudo_format_on`, `a11y_write_kudo_format_off` | Đang bật; Đang tắt | On; Off | オン；オフ | trạng thái đọc sau nhãn của nút E09 |
| `write_kudo_sent` | Đã gửi Kudos thành công! | Kudos sent! | Kudosを送信しました！ | E23, chữ do agent soạn |
| `write_kudo_send_failed` | Không gửi được Kudos. Vui lòng thử lại. | Couldn't send your Kudos. Please try again. | Kudosを送信できませんでした。もう一度お試しください。 | E23, chữ do agent soạn |
| `write_kudo_images_failed` (`<plurals>`) | Kudos đã gửi, nhưng %1$d ảnh không tải lên được. (chỉ dạng `other`) | `one`: Kudos sent, but %1$d image couldn't be uploaded. / `other`: Kudos sent, but %1$d images couldn't be uploaded. | Kudosは送信されましたが、%1$d枚の画像をアップロードできませんでした。 (chỉ dạng `other`) | E23, chữ do agent soạn (D008); tài nguyên số nhiều để EN đọc đúng 1 ảnh và nhiều ảnh, N lấy từ `getQuantityString` |
| `a11y_write_kudo_remove_hashtag` | Bỏ hashtag %1$s | Remove hashtag %1$s | ハッシュタグ %1$s を削除 | nhãn đọc dấu x của E13 |
| `a11y_write_kudo_remove_image` | Bỏ ảnh %1$d | Remove image %1$d | 画像 %1$d を削除 | nhãn đọc dấu x của E16 |
| `a11y_write_kudo_format_*` | Đậm; Nghiêng; Gạch ngang; Danh sách số; Liên kết; Trích dẫn | Bold; Italic; Strikethrough; Numbered list; Link; Quote | 太字；斜体；取り消し線；番号付きリスト；リンク；引用 | nhãn đọc sáu nút của E09 (kèm trạng thái ở dòng trên) |

Bảy khoá mới của bản có định dạng nội dung là `write_kudo_error_content_raw_too_long`, bốn khoá của hộp thoại E25 và hai khoá trạng thái nút; chuỗi EN/JA của chúng là bản agent soạn, chờ người bản ngữ duyệt (D015). Dùng lại chuỗi có sẵn: lỗi tải danh sách của E06 và E15 là toast, của E26 là một dòng trong bảng (không toast), cùng chuỗi `home_load_error_message` "Không tải được dữ liệu. Vui lòng thử lại."; nhãn đọc nút back E01 là `a11y_all_kudos_back`; hộp thoại phiên hết hạn là của F001.

## 4. User Actions

### Available Actions

| Action | Element | Trigger | Condition | Result on this screen | Source |
|--------|---------|---------|-----------|------------------------|--------|
| Chọn người nhận | E05, E06 | tap E05, gõ, tap một dòng | — | Bảng E06 mở dưới ô (tải danh sách lần đầu, tải lỗi trước đó thì thử lại); gõ thì lọc theo tên, không phân biệt hoa thường và dấu; chọn một dòng thì tên điền vào E05 và bảng đóng; đóng bảng mà không chọn thì giữ lựa chọn cũ | TBD (draft) |
| Nhập danh hiệu | E07 | gõ | — | Nhận chữ; vượt 100 ký tự thì rời ô sẽ báo lỗi và E22 tắt | TBD (draft) |
| Nhập nội dung | E11 | gõ, dán | Không đang gửi | Nhận chữ và hiện định dạng ngay; dán chỉ nhận chữ thường (không tự thành liên kết hay nhắc tên); địa chỉ gõ tay không tự thành liên kết; trong đoạn trích dẫn, Enter ở dòng rỗng kế dòng rỗng khác thì thoát khỏi trích dẫn; vượt 1000 ký tự nhìn thấy hoặc 4000 ký tự thô thì rời ô sẽ báo lỗi và E22 tắt | `WriteKudoViewModel#onContentChange`, `WriteKudoRichEditorAdapter.kt` |
| Bật hoặc tắt định dạng | E09 | tap một trong năm nút kiểu | Không đang gửi | Đậm, nghiêng, gạch ngang: áp hoặc bỏ cho vùng chọn (không chọn thì cho chữ gõ tiếp); danh sách số và trích dẫn áp cho đoạn chứa con trỏ hoặc mọi đoạn trong vùng chọn và loại trừ nhau (bật cái này thì cái kia tắt); nút sáng theo định dạng ở vùng chọn hoặc con trỏ | `WriteKudoEditorController#toggle` |
| Chèn liên kết | E09, E25 | tap nút Liên kết, gõ địa chỉ, tap "Chèn" | Không đang gửi | Hộp thoại E25 mở với ô trống, "Chèn" tắt, chưa có lỗi; gõ địa chỉ sai thì hiện dòng lỗi; địa chỉ hợp lệ thì "Chèn" bật; "Chèn" đóng hộp thoại và vùng chọn (nhớ từ lúc mở) thành chữ liên kết, hoặc chèn chính địa chỉ khi không chọn gì; "Huỷ" đóng mà không đổi gì; xoay máy hoặc đổi ngôn ngữ cũng đóng hộp thoại (vùng chọn đã nhớ mất theo trình soạn cũ) và địa chỉ đã gõ mất | `WriteKudoViewModel#onLinkTap`, `#onLinkConfirm`, `WriteKudoEditorController#insertLink` |
| Nhắc tên đồng nghiệp | E11, E26 | gõ "@", tap một dòng | "@" ở đầu dòng hoặc sau khoảng trắng | Bảng E26 mở ngay (đầy đủ danh sách, lần đầu thì tải), gõ thêm chữ thì lọc không phân biệt hoa thường và dấu, không khớp thì ẩn; tải lỗi thì bảng vẫn mở với một dòng lỗi không bấm được (không toast, bàn phím và con trỏ giữ nguyên, gõ tiếp không tải lại, "@" mới thì thử tải lại); chọn một dòng thì "@chữ-đang-gõ" thành khối "@Tên đầy đủ" màu nhấn và một dấu cách; khối là một mảnh nguyên (Backspace ngay sau xoá cả khối); bảng đóng khi ô mất focus, khi mở bảng người nhận hoặc hashtag, khi mở hộp thoại E25 hoặc khi gửi | `WriteKudoViewModel#onMentionQueryChange`, `#onMentionPicked`, `WriteKudoEditorController#insertMention` |
| Mở Tiêu chuẩn cộng đồng | E10 | tap | — | Sang màn Tiêu chuẩn cộng đồng; form giữ nguyên | TBD (draft) |
| Thêm hashtag | E14, E15 | tap "+ Hashtag", tap một dòng | Dưới 5 hashtag | Chip mới ở E13; hashtag đã chọn không còn trong E15 | TBD (draft) |
| Bỏ hashtag | E13 | tap dấu x của chip | — | Chip biến mất; hashtag trở lại danh sách E15; nếu đã đủ 5 trước đó thì E14 hiện lại | TBD (draft) |
| Thêm ảnh | E17, R6 | tap "+ Image", chọn ảnh | Dưới 5 ảnh | Bộ chọn ảnh hệ thống mở, cho chọn tối đa số chỗ còn trống; ảnh chọn xong hiện ở E16 theo thứ tự | TBD (draft) |
| Bỏ ảnh | E16 | tap dấu x của ô ảnh | — | Ô ảnh biến mất; nếu đã đủ 5 trước đó thì E17 hiện lại | TBD (draft) |
| Bật hoặc tắt ẩn danh | E18 | tap | — | Bật thì hiện E19; tắt thì E19 ẩn (chữ đã gõ được giữ nhưng không gửi) | TBD (draft) |
| Gửi Kudos | E22 | tap | Form hợp lệ, không đang gửi | Bỏ focus và ẩn bàn phím trước (để bàn phím không bật lại đè toast khi form mở khoá sau lỗi); E22 hiện spinner, các trường khoá; thành công thì về tab Kudos; lỗi thì toast và form giữ nguyên; nếu trình soạn không đọc được lần sửa cuối (lỗi mã, bản release) thì bị từ chối bằng chính toast lỗi gửi, không gọi máy chủ, và lần sửa đọc được kế tiếp bỏ trạng thái đó | `WriteKudoRoute#onSend`, `WriteKudoViewModel#onSend` |
| Huỷ | E21, E01, Back hệ thống | tap hoặc Back | Không đang gửi (đang gửi thì E21 tắt, E01 và Back không làm gì) | Thoát về nơi đã mở form đúng vị trí cũ (tab Kudos, hoặc Home nếu mở từ nút nổi), bỏ dữ liệu, không hỏi | TBD (draft) |
| Back hệ thống khi bàn phím đang hiện | Back hệ thống | Back | Bàn phím đang hiện | Lần Back đầu chỉ đóng bàn phím (bàn phím nhận Back trước, hành vi chuẩn của Android), vẫn ở màn; Back kế tiếp mới thoát. Nút back E01 và Huỷ E21 không bị bàn phím chặn: bấm là thoát ngay, không cần ẩn bàn phím trước. Nếu bảng người nhận E06 đang mở thì lần Back đầu đóng cả bàn phím lẫn bảng (E06 là popup không nhận Back), Back kế tiếp mới thoát; bảng hashtag E15 đang mở (không có bàn phím) thì Back, nút back và Huỷ đều đóng bảng trước, lần sau mới thoát | `WriteKudoRoute#CloseRecipientPickerWithItsKeyboard` |
| Đổi tab | E24 | tap | Không đang gửi | Sang tab đã bấm (tab Kudos thì về tab Kudos); form bị bỏ | TBD (draft) |

### Happy Path

1. Sunner bấm ô gửi Kudos ở tab Kudos (hoặc phần bút của nút nổi ở Home); màn mở với R1, R3 và thẻ R2 trống, E22 tắt.
2. Sunner bấm E05, gõ vài chữ, chọn một đồng nghiệp ở E06; tên hiện trong E05.
3. Sunner nhập E07 và E11 (có thể bôi đen chữ rồi bấm nút định dạng ở E09, chèn liên kết qua E25 hoặc gõ "@" rồi chọn đồng nghiệp ở E26).
4. Sunner bấm E14, chọn một hashtag ở E15; chip hiện ở E13. Có thể chọn thêm đến 5.
5. Sunner bấm E17, chọn ảnh ở bộ chọn của hệ thống; ô ảnh hiện ở E16 (không bắt buộc).
6. Khi E05, E07, E11 và E13 đã đủ, E22 bật; Sunner bấm E22, nút hiện spinner.
7. Gửi xong, màn đóng về tab Kudos; E23 hiện "Đã gửi Kudos thành công!".

### Branches

| Decision point | Condition | Outcome on this screen | Source |
|----------------|-----------|------------------------|--------|
| Bước 2 | Danh sách người nhận tải lỗi khi bảng E06 đang mở (lỗi của lần tải do gõ "@" không có toast, xem bước 3) | Toast lỗi tải; E05 và các trường khác vẫn dùng được; mở lại E06 thì thử tải lại | TBD (draft) |
| Bước 2 | Gõ tên không có trong danh sách | E06 hiện "Không tìm thấy Sunner nào." | TBD (draft) |
| Bước 2 | Tài khoản Google không khớp Sunner nào | Khung nhìn người nhận chỉ trả dòng cho người gọi là một Sunner, nên ở đây trả 0 dòng và E06 hiện "Không tìm thấy Sunner nào." dù không gõ gì; gửi cũng bị từ chối | `kudos_recipient_options` |
| Bước 3 | Gõ "@" khi danh sách người nhận chưa tải và tải lỗi | Không toast: E26 vẫn mở với đúng một dòng lỗi "Không tải được dữ liệu. Vui lòng thử lại." không bấm được; bàn phím và con trỏ giữ nguyên, "@" vẫn gõ được; gõ thêm chữ không tải lại; dòng lỗi mất khi hết truy vấn, "@" mới thì thử tải lại. Nếu "@" đã hết truy vấn (Backspace, xuống dòng, ô mất focus) trước khi lỗi về thì không toast và không có dòng lỗi | `WriteKudoViewModel#onMentionQueryChange`, `WriteKudoEditorAssist#recipientsFailedEvent` |
| Bước 3 | Nhắc tên rồi xoá dấu cách ngay sau khối và chọn gợi ý của bàn phím Gboard | Khối có thể bị thay bằng chữ thường (mất màu nhấn, mã Sunner mất); giới hạn đã biết, chấp nhận: người dùng nhắc lại được; app luôn chèn dấu cách sau khối nhắc tên | clarifications.md của plan 261215-1500-kudo-rich-text-mention |
| Bước 4 | Danh sách hashtag tải lỗi | Toast lỗi tải; mở lại E15 thì thử tải lại | TBD (draft) |
| Bước 5 | Đã chọn đủ 5 ảnh | E17 ẩn | TBD (draft) |
| Bước 6 | Bật E18 | E19 hiện; "Gửi đi" cần cả nickname | TBD (draft) |
| Bước 7 | Gửi lỗi (mạng, máy chủ, không khớp Sunner, phiên đăng nhập ẩn danh của Supabase) | E23 "Không gửi được Kudos. Vui lòng thử lại."; ở lại màn, form giữ nguyên. Máy chủ coi phiên ẩn danh (`is_anonymous` trong JWT) là không có người gửi (`sender_not_found`) dù phiên đó mang email của một Sunner | `send_kudos` |
| Bước 7 | Gửi xong nhưng một số ảnh không tải được, hoặc cả đợt tải ảnh quá 60 giây | Về tab Kudos; E23 "Kudos đã gửi, nhưng N ảnh không tải lên được." (N là số ảnh lỗi; quá 60 giây thì mọi ảnh chưa xong tính là lỗi). Ảnh lỗi không có dòng ảnh, nên chi tiết Kudo chỉ hiện ảnh đã lên (có thể thiếu vị trí giữa chừng, chi tiết sắp theo vị trí và chấp nhận khoảng trống); tệp đã lên mà chưa ghi là tệp mồ côi, chấp nhận ở bản đầu | `WriteKudoSender#send`, `SupabaseKudosComposeRepository#uploadImages` |
| Bước 7 | Máy chủ từ chối phiên | Hộp thoại phiên hết hạn của F001; bấm OK về Login | TBD (draft) |

## 5. UI States

| State | Trigger | Visual Behavior | User Action Available | Source |
|-------|---------|----------------|-----------------------|--------|
| empty | Mở màn | Form trống: chữ gợi ý trong các ô, không chip, không ảnh, E19 ẩn, E22 tắt | Nhập, chọn, Huỷ | TBD (draft) |
| loading (người nhận) | Mở E06 lần đầu | Spinner trong E06 | Đóng bảng, gõ | TBD (draft) |
| loading (hashtag) | Mở E15 lần đầu | Spinner trong E15 | Đóng bảng | TBD (draft) |
| error (người nhận hoặc hashtag) | Đọc lỗi | Bỏ focus và ẩn bàn phím trước, rồi toast lỗi tải (toast nổi dưới bàn phím sẽ bị che); bảng đóng lại, các trường vẫn dùng được | Mở lại bảng để thử tải lại | `WriteKudoRoute#WriteKudoEffects` |
| link dialog | Bấm nút Liên kết | E25 mở với ô trống, "Chèn" tắt, không lỗi; gõ địa chỉ sai thì có dòng lỗi và viền đỏ; địa chỉ hợp lệ thì "Chèn" bật | Gõ, Chèn, Huỷ | `WriteKudoViewModel#onLinkTap` |
| mention popup | Gõ "@" ở đầu dòng hoặc sau khoảng trắng | E26 hiện danh sách, hoặc spinner khi danh sách người nhận chưa tải xong; ẩn khi không khớp ai | Chọn một dòng, gõ tiếp, rời ô | `WriteKudoViewModel#onMentionQueryChange` |
| mention popup error | Danh sách người nhận tải lỗi trong phiên "@" đang mở | E26 còn mở, đúng chỗ cũ, với một dòng lỗi không bấm được; không toast, bàn phím và focus giữ nguyên | Gõ tiếp (không tải lại), xoá "@" (dòng lỗi mất), gõ "@" mới (thử tải lại). Lỗi về sau khi truy vấn "@" đã hết thì không toast, không dòng lỗi | `WriteKudoEditorAssist#onMentionQueryChange`, `WriteKudoPickerMenu` (tag `writeKudoMentionError`) |
| invalid | Trường đã chạm rồi rời mà trống, toàn khoảng trắng hoặc vượt giới hạn độ dài | Viền đỏ và E20 dưới trường; E22 tắt | Nhập tiếp | TBD (draft) |
| saving | Đang gửi Kudos hoặc tải ảnh | E22 hiện spinner, các trường khoá, E21 tắt, E01 và Back không làm gì. Bước tải ảnh bị giới hạn 60 giây cho cả đợt: hết hạn thì ảnh chưa xong tính là lỗi, màn mở khoá và đóng như trường hợp ảnh lỗi một phần (Kudos đã lưu) | Không có | `WriteKudoSender#send` (`IMAGE_PHASE_TIMEOUT_MS`) |
| error (gửi) | Gửi lỗi | Toast lỗi; form như trước khi bấm | Sửa, bấm Gửi đi lại, Huỷ | TBD (draft) |
| success | Gửi xong | Màn đóng về tab Kudos; toast thành công (hoặc toast báo ảnh lỗi) | Không còn ở màn này | TBD (draft) |
| session rejected | Máy chủ từ chối phiên | Hộp thoại phiên hết hạn của F001 đè lên màn | OK | TBD (draft) |

## 6. Validation & Feedback

| Element | Rule | Feedback | Trigger |
|---------|------|----------|---------|
| E05 | Bắt buộc chọn một người nhận | "Vui lòng chọn người nhận." | blur (đóng bảng mà chưa chọn) |
| E07 | Bắt buộc, không toàn khoảng trắng, tối đa 100 ký tự | "Vui lòng nhập danh hiệu." hoặc, khi vượt giới hạn, "Danh hiệu tối đa 100 ký tự." | blur, change (sau khi đã chạm) |
| E11 | Bắt buộc có chữ nhìn thấy (chỉ có dấu đánh dấu định dạng, dòng trống, khoảng trắng hoặc ký tự vô hình là trống; ký tự vô hình gồm ký tự định dạng Unicode như U+200B và ký tự độn trống như U+3164, U+2800); tối đa 1000 ký tự nhìn thấy (ký tự đánh dấu, tiền tố danh sách và trích dẫn, địa chỉ liên kết không tính; nhắc tên tính bằng tên không có "@"; ngắt dòng tính 1); chuỗi Markdown thô tối đa 4000 ký tự | "Vui lòng nhập nội dung."; khi vượt 1000 ký tự nhìn thấy: "Nội dung tối đa 1000 ký tự."; khi chữ nhìn thấy còn trong 1000 mà chuỗi thô quá 4000: "Nội dung có quá nhiều định dạng hoặc liên kết quá dài." (quá 1000 ký tự nhìn thấy thì chỉ hiện chữ của giới hạn đó, không hiện chữ thô) | blur, change (sau khi đã chạm) |
| E25 | Địa chỉ liên kết: http hoặc https không phân biệt hoa thường, có tên miền, không khoảng trắng hay ký tự điều khiển | Ô trống: "Chèn" tắt, không lỗi; địa chỉ sai: "Chèn" tắt kèm "Địa chỉ phải bắt đầu bằng http:// hoặc https://." | change |
| E13 | Từ 1 đến 5 hashtag, không trùng | "Vui lòng chọn ít nhất 1 hashtag." | change (khi bỏ hết chip) |
| E19 | Khi bật ẩn danh: bắt buộc, không toàn khoảng trắng, tối đa 50 ký tự | "Vui lòng nhập nickname ẩn danh." hoặc, khi vượt giới hạn, "Nickname tối đa 50 ký tự." | blur, change (sau khi đã chạm) |
| E22 | Chỉ bật khi mọi quy tắc trên đều thoả | Nút tắt (không có chữ riêng) | change |
| E22 | Máy chủ trả lỗi khi gửi | "Không gửi được Kudos. Vui lòng thử lại." | server response |
| E16, E22 | Có ảnh không tải lên được sau khi Kudos đã lưu, hoặc đợt tải ảnh quá 60 giây | "Kudos đã gửi, nhưng N ảnh không tải lên được." | server response, hết hạn 60 giây |

Thời điểm hiện lỗi dưới trường (sau khi chạm rồi rời, kể cả vượt độ dài; không hiện lúc mới mở) đã chốt ở D012 của functional-spec.md; chữ thông báo do agent soạn, chờ người bản ngữ duyệt.

## 7. Conditional UI

| Condition | Type | Element(s) | Visible when | Hidden when | Notes |
|-----------|------|------------|--------------|-------------|-------|
| Bảng người nhận được mở | configuration | E06 | Sunner bấm E05 | Chọn xong hoặc bấm ra ngoài hoặc đóng | Mở lần đầu thì tải danh sách |
| Bảng hashtag được mở | configuration | E15 | Sunner bấm E14 | Chọn xong hoặc bấm ra ngoài hoặc đóng | Hashtag đã chọn không hiện lại trong bảng |
| Chưa đủ 5 hashtag | configuration | E14 | Mới chọn dưới 5 hashtag | Đã đủ 5 hashtag | Bỏ một chip thì nút hiện lại; áp dụng mặc định D018 |
| Chưa đủ 5 ảnh | configuration | E17 | Mới chọn dưới 5 ảnh | Đã đủ 5 ảnh | Bỏ một ảnh thì nút hiện lại |
| Hộp ẩn danh được bật | configuration | E19 | E18 đang bật | E18 đang tắt | Chữ đã gõ trong E19 được giữ khi tắt nhưng không gửi |
| Trường đã chạm và không hợp lệ | configuration | E20 | Rời một trường còn trống, toàn khoảng trắng hoặc vượt giới hạn | Trường đã hợp lệ | Kèm viền đỏ của trường |
| Có thông báo cần hiện | configuration | E23 | Tải danh sách lỗi, hoặc có kết quả gửi | Hết thời gian của toast chung | Toast mới khác chữ thay toast đang hiện, cùng chữ thì bỏ qua |
| Hộp thoại Liên kết được mở | configuration | E25 | Sunner bấm nút Liên kết của E09 | "Chèn", "Huỷ", Back hoặc bấm ra ngoài | Mở hộp thoại thì bảng E26 đóng |
| Đang có truy vấn "@" | configuration | E26 | "@" ở đầu dòng hoặc sau khoảng trắng và còn Sunner khớp (hoặc danh sách đang tải, hoặc đã tải lỗi thì một dòng lỗi) | Chọn xong, không còn truy vấn, ô mất focus, mở bảng khác hoặc hộp thoại, không khớp ai, đang gửi | Dùng chung danh sách người nhận với E06, chỉ tải một lần |
| Vùng chọn hoặc con trỏ đang mang định dạng | configuration | E09 (từng nút) | Định dạng của nút đang có ở vùng chọn hoặc con trỏ | Không có định dạng đó; nút Liên kết không bao giờ sáng | Nút sáng được tô nền màu viền và đọc "Đang bật" |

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
| SCR005_Kudos | Bấm ô gửi Kudos "Hôm nay, bạn muốn gửi kudos đến ai?" (E03 của màn Kudos, thay "Sắp ra mắt") | Đã đăng nhập | TBD (draft) |
| SCR002_Home | Bấm phần bút của nút nổi (E21 của màn Home, thay "Sắp ra mắt"); thanh tab dưới chọn Kudos | Đã đăng nhập | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellViewModel.kt#onOpenWriteKudo` |
| SCR009_CommunityStandards | Bấm back hoặc Back hệ thống | Màn Tiêu chuẩn cộng đồng đang mở từ form này | TBD (draft) |

### Exits

| Action | Element | Condition | Destination | Result | Source |
|--------|---------|-----------|-------------|--------|--------|
| Huỷ, back, Back hệ thống | E21, E01 | Không đang gửi | SCR005_Kudos, hoặc SCR002_Home nếu form mở từ nút nổi của Home | redirect về nơi đã mở form đúng vị trí cũ, bỏ form | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellViewModel.kt#onBack` |
| Gửi thành công | E22 | Máy chủ trả mã Kudos (ảnh xong hoặc lỗi từng phần) | SCR005_Kudos | toast then redirect, các khối tab Kudos tải lại | TBD (draft) |
| Mở Tiêu chuẩn cộng đồng | E10 | — | SCR009_CommunityStandards | redirect (form giữ nguyên ở phía sau) | TBD (draft) |
| Bấm tab Kudos | E24 | Không đang gửi | SCR005_Kudos | redirect về tab Kudos, bỏ form | TBD (draft) |
| Bấm tab khác | E24 | Không đang gửi | SCR002_Home, SCR004_Awards hoặc SCR003_Profile | redirect, bỏ form | TBD (draft) |
| Phiên bị máy chủ từ chối | — | Gửi hoặc tải danh sách trả 401 | SCR001_Login | modal (hộp thoại phiên hết hạn) then redirect sau khi bấm OK | TBD (draft) |

## 9. Accessibility

| Aspect | Status | Notes |
|--------|--------|-------|
| ARIA roles/labels | [EXPECTED] | Nhãn đọc cho nút back, sáu nút định dạng (năm nút kiểu có vai trò hộp kiểm kèm "Đang bật" hoặc "Đang tắt"; nút Liên kết là nút), dấu x của chip và của ô ảnh, hộp chọn ẩn danh và hai nút cuối (xem bảng chuỗi mới); mỗi ô nhập có nhãn đọc trùng nhãn hiển thị; ô nội dung đọc chữ gợi ý làm nhãn; ô địa chỉ của E25 đọc `write_kudo_link_url_hint` |
| Keyboard navigation | [EXPECTED] | Thứ tự duyệt theo thứ tự các trường từ trên xuống; bàn phím mềm không che ô đang nhập (cuộn theo) |
| Focus management | [EXPECTED] | Mở bảng người nhận thì focus vào ô gõ; đóng bảng thì trả focus về ô đã mở; mở màn không tự bật bàn phím |
| Screen reader compatibility | [EXPECTED] | Trạng thái chọn của hộp ẩn danh, số hashtag và số ảnh đã chọn được đọc; nút "Gửi đi" tắt được đọc là không khả dụng |
| Error announcement | [EXPECTED] | Thông báo dưới trường và toast được đọc khi xuất hiện; dòng lỗi của bảng E26 cũng vậy (mức lịch sự) |

## 10. Responsive Behavior

N/A — no responsive behavior found in source.
