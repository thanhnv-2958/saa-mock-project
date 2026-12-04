-- F004_AwardCatalog (Awards screen): award quantity and unit, prize value rows, description line breaks.
-- Supersedes "Award count and value are not stored (FR-003)" in 20261202061513_create_awards_table.sql: both are
-- now stored and shown on the Awards screen (not on Home).
--   FR-004  awards.quantity + quantity_unit_vn/en/ja
--   FR-005  award_prizes: 0..n value rows per award, in sort_order (amount in whole VND + note)
--   FR-006  descriptions use "\n" for a line break and "\n\n" for a blank line where each award's Figma render
--           breaks (Top Talent per the web render); EN/JA follow the same paragraph structure
--   FR-007  quantity NOT NULL and > 0, quantity_unit_vn NOT NULL and non-blank, amount_vnd > 0, note_vn non-blank;
--           an award with no prize row is valid
-- Text columns: `_vn` is the fallback language (NOT NULL, non-blank), `_en` / `_ja` nullable (app falls back to VN).
--
-- Runs on both database states:
--   - `supabase db reset`: awards is still empty here, so the backfill UPDATEs and the prize INSERT touch 0 rows;
--     supabase/seed.sql then loads the same final content.
--   - a database seeded before this change (`supabase migration up`): the 6 awards are backfilled by sort_order + image_key.
-- The content below must stay identical to supabase/seed.sql. VN is verbatim from the design
-- (plans/261202-1026-home-screen/momorph/award-texts-from-figma.md); EN/JA units, notes and descriptions are an
-- agent draft: pending native review.
--
-- Matching: every backfill statement joins on sort_order AND image_key, so on a database whose awards were reordered
-- or renamed the row stays unmatched instead of receiving another award's content. An unmatched award keeps NULL
-- quantity, so `SET NOT NULL` in step 3 aborts the whole migration; an unmatched prize target makes the check after
-- step 5 raise. Both abort atomically (migrations run in one transaction).
--
-- Down path (no down migration is shipped; run by hand, then delete this version from supabase_migrations):
--   drop table public.award_prizes;
--   alter table public.awards
--     drop constraint awards_quantity_positive,
--     drop constraint awards_quantity_unit_vn_not_blank,
--     drop column quantity, drop column quantity_unit_vn, drop column quantity_unit_en, drop column quantity_unit_ja;
-- The pre-change Signature/MVP descriptions (single paragraph, no line breaks) are restored from
--   git show 24668f1:backend/supabase/seed.sql
-- The description rewrite only touches rows that still have no line break, so it never overwrites later edits.

-- 1. New award columns, nullable until the backfill below has run.
alter table public.awards
  add column quantity         integer,
  add column quantity_unit_vn text,
  add column quantity_unit_en text,
  add column quantity_unit_ja text;

-- 2. Backfill quantity + unit, and rewrite the descriptions that break into lines (5 Signature, 6 MVP, only while they have
--    no line break yet); awards 1-4 render as one paragraph and keep their text. EN/JA draft: pending native review.
update public.awards a
   set quantity = v.quantity,
       quantity_unit_vn = v.unit_vn,
       quantity_unit_en = v.unit_en,
       quantity_unit_ja = v.unit_ja
  from (values
    (1, 'top_talent', 10, 'Cá nhân', 'Individuals', '個人'),
    (2, 'top_project', 2, 'Tập thể', 'Teams', '団体'),
    (3, 'top_project_leader', 3, 'Cá nhân', 'Individuals', '個人'),
    (4, 'best_manager', 1, 'Cá nhân', 'Individual', '個人'),
    (5, 'signature_2025_creator', 1, 'Cá nhân hoặc tập thể', 'Individual or team', '個人または団体'),
    (6, 'mvp', 1, 'Cá nhân', 'Individual', '個人')
  ) as v (sort_order, image_key, quantity, unit_vn, unit_en, unit_ja)
 where a.sort_order = v.sort_order and a.image_key = v.image_key;

update public.awards a
   set description_vn = v.description_vn,
       description_en = v.description_en,
       description_ja = v.description_ja
  from (values
    (5, 'signature_2025_creator',
     E'Giải thưởng Signature vinh danh cá nhân hoặc tập thể thể hiện tinh thần đặc trưng mà Sun* hướng tới trong từng thời kỳ.\n\nTrong năm 2025, giải thưởng Signature vinh danh Creator - cá nhân/tập thể mang tư duy chủ động và nhạy bén, luôn nhìn thấy cơ hội trong thách thức và tiên phong trong hành động. Họ là những người nhạy bén với vấn đề, nhanh chóng nhận diện và đưa ra những giải pháp thực tiễn, mang lại giá trị rõ rệt cho dự án, khách hàng hoặc tổ chức. Với tư duy kiến tạo và tinh thần “Creator” đặc trưng của Sun*, họ không chỉ phản ứng tích cực trước sự thay đổi mà còn chủ động tạo ra cải tiến, góp phần định hình chuẩn mực mới cho cách mà người Sun* tạo giá trị.',
     E'The Signature award honors an individual or team that embodies the defining spirit Sun* aims for in each period.\n\nIn 2025, the Signature award honors the Creator - an individual or team with a proactive, sharp mindset who always sees opportunity in challenge and leads the way in action. They are quick to sense problems, identify them fast and come up with practical solutions that bring clear value to the project, the client or the organization. With a constructive mindset and the distinctive “Creator” spirit of Sun*, they not only respond positively to change but also take the initiative to drive improvement, helping shape new standards for how Sun* people create value.',
     E'Signature賞は、Sun*が各時期に目指す特徴的な精神を体現した個人またはチームを称える賞です。\n\n2025年のSignature賞は「Creator」を称えます。主体的で鋭い発想を持ち、困難の中に機会を見いだし、率先して行動する個人・チームです。課題に敏感で、素早く問題を見極めて実践的な解決策を打ち出し、プロジェクト、顧客、組織に明確な価値をもたらします。創造的な発想とSun*ならではの「Creator」精神によって、変化に前向きに対応するだけでなく、自ら改善を生み出し、Sun*の人々が価値を生み出す新たな基準づくりに貢献しています。'),
    (6, 'mvp',
     E'Giải thưởng MVP vinh danh cá nhân xuất sắc nhất năm – gương mặt tiêu biểu đại diện cho toàn bộ tập thể Sun*.\nHọ là người đã thể hiện năng lực vượt trội, tinh thần cống hiến bền bỉ, và tầm ảnh hưởng sâu rộng, để lại dấu ấn mạnh mẽ trong hành trình của Sun* suốt năm qua.\n\nKhông chỉ nổi bật bởi hiệu suất và kết quả công việc, họ còn là nguồn cảm hứng lan tỏa – thông qua suy nghĩ, hành động và ảnh hưởng tích cực của mình đối với tập thể.\nMVP là người hội tụ đầy đủ phẩm chất của người Sun* ưu tú, đồng thời mang trên mình trọng trách lớn lao: trở thành hình mẫu đại diện cho con người và tinh thần Sun*, góp phần dẫn dắt tập thể vươn tới những đỉnh cao mới.',
     E'The MVP award honors the most outstanding individual of the year – the face that represents the whole Sun* community.\nThey have shown exceptional ability, steadfast dedication and far-reaching influence, leaving a strong mark on Sun*''s journey over the past year.\n\nStanding out not only for their performance and results, they are also a source of inspiration that spreads – through their thinking, their actions and their positive influence on the team.\nThe MVP brings together every quality of an outstanding Sun* member and carries a great responsibility: to be the role model of Sun*''s people and spirit, helping lead the whole team to new heights.',
     E'MVP賞は、その年に最も活躍した個人、すなわちSun*全体を代表する顔となる人を称える賞です。\n卓越した能力、粘り強い献身、そして幅広い影響力を発揮し、この1年のSun*の歩みに強い足跡を残しました。\n\n業務の成果や実績で際立つだけでなく、その考え方や行動、チームへの前向きな影響を通じて、周囲にインスピレーションを広げています。\nMVPは優れたSun*メンバーとしての資質をすべて兼ね備え、Sun*の人と精神を体現する模範となり、チームをさらなる高みへ導くという大きな責任を担っています。')
  ) as v (sort_order, image_key, description_vn, description_en, description_ja)
 where a.sort_order = v.sort_order and a.image_key = v.image_key
   and a.description_vn !~ E'\n';

-- 3. FR-007 on awards, now that every existing row has a value.
alter table public.awards
  alter column quantity set not null,
  alter column quantity_unit_vn set not null,
  add constraint awards_quantity_positive check (quantity > 0),
  add constraint awards_quantity_unit_vn_not_blank check (quantity_unit_vn ~ '\S');

-- 4. Prize value rows. The FK lets PostgREST embed them: awards?select=*,award_prizes(*).
--    on delete cascade: a prize row means nothing without its award (no API path deletes awards anyway).
--    The unique (award_id, sort_order) index leads with award_id, so it also serves the FK and the nested read.
create table public.award_prizes (
  id         uuid primary key default gen_random_uuid(),
  award_id   uuid not null references public.awards (id) on delete cascade,
  sort_order integer not null,
  amount_vnd bigint not null constraint award_prizes_amount_vnd_positive check (amount_vnd > 0),
  note_vn    text not null constraint award_prizes_note_vn_not_blank check (note_vn ~ '\S'),
  note_en    text,
  note_ja    text,
  constraint award_prizes_award_id_sort_order_key unique (award_id, sort_order)
);

comment on table public.award_prizes is
  'Prize value rows of an award (F004), shown on the Awards screen in sort_order. Read-only for authenticated, 0 rows for anon.';

-- 5. Prize rows of the awards seeded before this change, matched by award sort_order and image_key (0 rows on reset).
--    EN/JA draft: pending native review.
insert into public.award_prizes (award_id, sort_order, amount_vnd, note_vn, note_en, note_ja)
select a.id, v.sort_order, v.amount_vnd, v.note_vn, v.note_en, v.note_ja
  from (values
    (1, 'top_talent', 1, 7000000, 'cho mỗi giải thưởng', 'per award', '1賞あたり'),
    (2, 'top_project', 1, 15000000, 'cho mỗi giải thưởng', 'per award', '1賞あたり'),
    (3, 'top_project_leader', 1, 7000000, 'cho mỗi giải thưởng', 'per award', '1賞あたり'),
    (4, 'best_manager', 1, 10000000, 'cho mỗi giải thưởng', 'per award', '1賞あたり'),
    (5, 'signature_2025_creator', 1, 5000000, 'cho giải cá nhân', 'for the individual award', '個人賞の場合'),
    (5, 'signature_2025_creator', 2, 8000000, 'cho giải tập thể', 'for the team award', '団体賞の場合'),
    (6, 'mvp', 1, 15000000, 'cho giải cá nhân', 'for the individual award', '個人賞の場合')
  ) as v (award_sort_order, award_image_key, sort_order, amount_vnd, note_vn, note_en, note_ja)
  join public.awards a on a.sort_order = v.award_sort_order and a.image_key = v.award_image_key;

-- A database that has awards must end up with exactly the 7 prize rows above; fewer means an award did not match
-- (0 awards = `supabase db reset`, where seed.sql loads the prizes later).
do $$
begin
  if exists (select 1 from public.awards) and (select count(*) from public.award_prizes) <> 7 then
    raise exception 'award_prizes backfill inserted % rows, expected 7: an award did not match by sort_order and image_key',
      (select count(*) from public.award_prizes);
  end if;
end $$;

-- 6. Layer 1: RLS with a single read policy, same as awards. No INSERT/UPDATE/DELETE policy exists, and anon has no
--    policy at all, so anon SELECT returns 0 rows rather than an error. Without this policy the nested read would
--    return every award with an empty prize list and no error.
alter table public.award_prizes enable row level security;

create policy award_prizes_select_authenticated on public.award_prizes
  for select
  to authenticated
  using (true);

-- Layer 2: table grants. Supabase grants ALL on new public tables to the API roles by default; keep SELECT only,
-- so writes fail with "permission denied" before RLS is even consulted.
revoke all on table public.award_prizes from anon, authenticated;
grant select on table public.award_prizes to anon, authenticated;
