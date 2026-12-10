-- Seed content for the Kudos screen (F005): sunners, hashtags, kudos with their hashtags, and Secret Boxes.
-- `supabase db reset` loads it after supabase/seed.sql (config.jsonc seed.sql_paths order), after the migrations
-- created the tables empty, as the table owner, not through the API. The app never writes these tables.
--
-- Text is verbatim from the Figma design (MoMorph file 9ypp4enmFmdK3YAFJLIu6C), including the design's own spelling:
--   names, department code CECV10, title badges, kudos title and content: [iOS] Sun*Kudos fO0Kt19sZZ and
--     Sun* Kudos - Live board MaZUn5xHXZ (the content's trailing "..." is the design's truncation mark and is dropped;
--     cards clamp the text themselves)
--   department codes CEVC1-CEVC4, OPD, Infra: Dropdown Phòng ban WXK5AYB_rG
--   hashtags (stored without "#", the app draws it): Dedicated, Inspring from the card and Dropdown Hashtag filter
--     JWpsISMAaM; the rest from Dropdown list hashtag p9zO-c4a4x
--   gift line: "10 SUNNER NHẬN QUÀ MỚI NHẤT" rows; EN/JA gift text is an agent draft: pending native review
-- Shape (FR-006, checked by tests/database/kudos_base_tables.test.sql): 388 kudos (Spotlight total "388 KUDOS"),
-- newest one at 08:30PM (+07) to Nguyễn Bá Chức (the Spotlight latest line), received counts on both sides of each
-- star threshold (9/10, 19/20, 49/50), 7 departments, 10 hashtags (WASSHOI on no kudos: an empty filter result),
-- sunners with and without a badge, 12 opened boxes (one more than the 10-row gift list) and 6 unopened.
-- Emails are @example.invalid only: never a real account. The E2E account is linked at test time by phase 11.
-- Ids are derived from md5 of a fixed key, so every reset gives the same ids (stable Spotlight layout and links).

-- Sunners. avatar_url stays null: the app draws initials.
insert into public.sunners (id, full_name, department_code, title_badge, email)
select md5('kudos-seed:sunner:' || v.seed_key)::uuid, v.full_name, v.department_code, v.title_badge, v.email
  from (values
    ('xuan_nhat', 'Huỳnh Dương Xuân Nhật', 'CECV10', 'Legend Hero', 'huynh.duong.xuan.nhat@example.invalid'),
    ('xuan', 'Huỳnh Dương Xuân', 'CECV10', 'Rising Hero', 'huynh.duong.xuan@example.invalid'),
    ('hiep', 'Đỗ hoàng Hiệp', 'CEVC1', 'Super Hero', 'do.hoang.hiep@example.invalid'),
    ('an', 'Dương thúy An', 'CEVC2', 'New Hero', 'duong.thuy.an@example.invalid'),
    ('thuy', 'Mai phương Thúy', 'CEVC3', null, 'mai.phuong.thuy@example.invalid'),
    ('trang', 'Lê Kiều Trang', 'CEVC4', 'Legend Hero', 'le.kieu.trang@example.invalid'),
    ('quy', 'Nguyễn Văn Quy', 'OPD', null, 'nguyen.van.quy@example.invalid'),
    ('chuc', 'Nguyễn Bá Chức', 'Infra', 'Rising Hero', 'nguyen.ba.chuc@example.invalid'),
    ('linh', 'Nguyễn Hoàng Linh', 'CEVC2', 'New Hero', 'nguyen.hoang.linh@example.invalid')
  ) as v (seed_key, full_name, department_code, title_badge, email);

insert into public.hashtags (id, name)
select md5('kudos-seed:hashtag:' || v.name)::uuid, v.name
  from (values
    ('Dedicated'), ('Inspring'), ('High-perorming'), ('BE PROFESSIONAL'), ('BE OPTIMISTIC'), ('BE A TEAM'),
    ('THINK OUTSIDE THE BOX'), ('GET RISKY'), ('GO FAST'), ('WASSHOI')
  ) as v (name);

-- One row per kudos, numbered n = 1 (newest) .. 388, used by the two inserts below; dropped at the end of this file.
-- Each receiver gets exactly `received` kudos; slots are shuffled by md5 (fixed order), except the newest, which
-- goes to Nguyễn Bá Chức. The sender is another sunner chosen by n (offset 1..8 of 9 positions, never the receiver).
create temporary table kudos_seed_rows as
with receivers (pos, seed_key, received) as (
  values (1, 'xuan_nhat', 100), (2, 'xuan', 70), (3, 'hiep', 49), (4, 'an', 20), (5, 'thuy', 19),
         (6, 'trang', 50), (7, 'quy', 10), (8, 'chuc', 61), (9, 'linh', 9)
), numbered as (
  select r.pos, r.seed_key,
         row_number() over (order by (r.seed_key = 'chuc' and s.i = 1) desc, md5(r.seed_key || ':' || s.i))::int as n
    from receivers r
    cross join generate_series(1, r.received) as s (i)
)
select nb.n, nb.seed_key as receiver_key, sender.seed_key as sender_key
  from numbered nb
  join receivers sender on sender.pos = (nb.pos - 1 + 1 + nb.n % 8) % 9 + 1;

-- Newest at 2025-10-30 20:30 +07, the next at 10:00 the same day (the card time in the design), then every 90 min back.
insert into public.kudos (id, sender_id, receiver_id, title, content, created_at)
select md5('kudos-seed:kudos:' || k.n)::uuid,
       md5('kudos-seed:sunner:' || k.sender_key)::uuid,
       md5('kudos-seed:sunner:' || k.receiver_key)::uuid,
       'IDOL GIỚI TRẺ',
       'Cảm ơn người em bình thường nhưng phi thường :D Cảm ơn sự chăm chỉ, cần mẫn của em đã tạo động lực rất nhiều cho team, để luôn nhắc mình luôn phải nỗ lực hơn nữa trong công việc. <3 và cuộc sống',
       case when k.n = 1 then timestamptz '2025-10-30 20:30:00+07'
            else timestamptz '2025-10-30 10:00:00+07' - interval '90 minutes' * (k.n - 2) end
  from kudos_seed_rows k;

-- Every 7th kudos gets no hashtag; the others get Dedicated (odd n), Inspring (n not divisible by 3) and one of seven
-- more tags picked by n % 8 (none when 0), so n divisible by 24 ends up without a tag too: 69 untagged cards in all.
-- WASSHOI is left unused on purpose.
insert into public.kudos_hashtags (kudos_id, hashtag_id)
select md5('kudos-seed:kudos:' || k.n)::uuid, md5('kudos-seed:hashtag:' || t.name)::uuid
  from kudos_seed_rows k
  cross join lateral (
    select 'Dedicated' where k.n % 2 = 1
    union all
    select 'Inspring' where k.n % 3 <> 0
    union all
    select (array['High-perorming', 'BE PROFESSIONAL', 'BE OPTIMISTIC', 'BE A TEAM', 'THINK OUTSIDE THE BOX',
                  'GET RISKY', 'GO FAST'])[k.n % 8]
     where k.n % 8 <> 0
  ) as t (name)
 where k.n % 7 <> 0;

drop table kudos_seed_rows;

-- Secret Boxes: 12 opened (newest first: Huỳnh Dương Xuân, as the first row of the design's gift list) and 6 unopened.
-- EN/JA draft: pending native review.
insert into public.secret_boxes (sunner_id, opened_at, gift_name_vn, gift_name_en, gift_name_ja)
select md5('kudos-seed:sunner:' || v.seed_key)::uuid, v.opened_at,
       'Nhận được 1 áo phông SAA', 'Received 1 SAA T-shirt', 'SAA Tシャツを1枚獲得'
  from (values
    ('xuan', timestamptz '2025-10-30 18:00:00+07'),
    ('xuan_nhat', timestamptz '2025-10-30 15:30:00+07'),
    ('chuc', timestamptz '2025-10-30 11:15:00+07'),
    ('trang', timestamptz '2025-10-29 21:40:00+07'),
    ('hiep', timestamptz '2025-10-29 17:05:00+07'),
    ('an', timestamptz '2025-10-29 09:20:00+07'),
    ('thuy', timestamptz '2025-10-28 20:10:00+07'),
    ('quy', timestamptz '2025-10-28 14:45:00+07'),
    ('linh', timestamptz '2025-10-27 19:30:00+07'),
    ('xuan', timestamptz '2025-10-27 10:00:00+07'),
    ('chuc', timestamptz '2025-10-26 16:25:00+07'),
    ('trang', timestamptz '2025-10-25 08:50:00+07'),
    ('xuan_nhat', null),
    ('xuan_nhat', null),
    ('hiep', null),
    ('an', null),
    ('quy', null),
    ('linh', null)
  ) as v (seed_key, opened_at);

-- ── F006_KudosHeart (phase 03): special days, heart givers, hearts ──────────────────────────────────────────────
-- One fixed sample special day, in the past (the day of the newest seeded kudos), so it is never "today": every seeded
-- heart weighs 1 and the "x2" badge stays hidden until a test adds today itself (E2E fixture, phase 11).
insert into public.special_days (day) values (date '2025-10-30');

-- Heart givers: one auth account per sunner, with the sunner's @example.invalid email and a fixed id
-- md5('kudos-seed:user:<key>'). No password and no identity, so nobody can sign in as them. GoTrue reads the four
-- token columns below as plain strings, so they are '' rather than NULL (a NULL breaks its user listing).
insert into auth.users (id, instance_id, aud, role, email, raw_app_meta_data, raw_user_meta_data,
                        confirmation_token, recovery_token, email_change_token_new, email_change, created_at, updated_at)
select md5('kudos-seed:user:' || v.seed_key)::uuid, '00000000-0000-0000-0000-000000000000', 'authenticated',
       'authenticated', s.email, '{"provider":"email","providers":["email"]}', '{}', '', '', '', '', now(), now()
  from (values ('xuan_nhat'), ('xuan'), ('hiep'), ('an'), ('thuy'), ('trang'), ('quy'), ('chuc'), ('linh')) as v (seed_key)
  join public.sunners s on s.id = md5('kudos-seed:sunner:' || v.seed_key)::uuid;

-- Hearts, inserted as the owner without a JWT: the trigger skips the self-heart check and sets weight (1) and
-- created_at itself, so the seed picks givers that never include the kudos' sender (BR-002). Counts by kudos number
-- n (1 = newest): the newest kudos has none, so the Highlight order (heart count desc, then newer kudos, then id) is
-- visibly not the date order: n5 8, n12 6, n2 5, n30 4, n9 3 | n17 3 -> the top 5 differ in count, and the 3-3 tie at
-- the 5th/6th place goes to the newer kudos (n9). 29 hearts in all.
insert into public.kudos_hearts (kudos_id, user_id)
select k.id, giver.id
  from (values (5, 8), (12, 6), (2, 5), (30, 4), (9, 3), (17, 3)) as h (n, hearts)
  join public.kudos k on k.id = md5('kudos-seed:kudos:' || h.n)::uuid
  cross join lateral (
    select u.id
      from auth.users u
      join public.sunners s on s.email = u.email
     where s.id <> k.sender_id
     order by u.id
     limit h.hearts
  ) as giver;
