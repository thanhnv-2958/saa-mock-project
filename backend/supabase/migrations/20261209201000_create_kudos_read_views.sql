-- F005_KudosBoard + F006_KudosHeart (Kudos screen): the five read views, the app's ONLY door to Kudos data. Base tables
-- (sunners, kudos, kudos_hashtags, secret_boxes, special_days) stay closed and kudos_hearts stays own-rows-only, so
-- these views run with their OWNER's rights (security_invoker = false, written explicitly): counting everybody's
-- hearts needs every kudos_hearts row, which security_invoker would have to open to clients. Supabase's linter flags
-- them as "security definer view": accepted (plans/261209-1000-kudos-screen/clarifications.md, Rest Point 1.5b).
--   FR-601 / FR-603 / BR-011  signed-in reads only: SELECT for authenticated, nothing for anon, no writes.
--           Safe columns only: never sunners.email, never kudos_hearts.user_id; hearts leave the database only as
--           hearts_count, hearted_by_me, sent_by_me (kudos_feed) and the weighted sum hearts_received (kudos_my_stats).
--           SECURITY: every column here is public to any signed-in Google account. Adding or renaming one is a security
--           decision: update integration-contract.md § 3 and the exact column list in kudos_views_privacy.test.sql.
--   Caller identity  auth.uid() and the top-level JWT `email` claim (never user_metadata, the user can edit it) are
--           request settings, so an owner-rights view still sees the caller; lower(sunners.email) = lower(email) picks
--           the caller's sunner (unique index sunners_email_lower_key). No claim or no match = nobody (zeros, false).
--   BR-001 / BR-006  hearts_count = number of heart rows (people), the Highlight rank; weight never changes it.
--   BR-005 / BR-007  hearts_received = sum of weights of every heart on the kudos the caller's sunner sent.
--   BR-006 (F005) / A11  kudos_my_stats is ALWAYS exactly one row (a SELECT with no FROM): zeros when no sunner matches.
--   BR-008  boxes opened = opened_at set, unopened = null; kudos_recent_gifts lists opened boxes of every sunner.
--   is_special_day  the heart trigger's rule (public.kudos_heart_weight_for: today in Asia/Ho_Chi_Minh is in
--           special_days), written out here because a function called inside a view runs with the CALLER's rights and
--           client roles cannot EXECUTE kudos_heart_weight_for; pgTAP checks the two agree on ordinary and special days.
-- Order and LIMIT come from the client (integration-contract.md § 3); every column it orders by is non-null.
-- Columns frozen in integration-contract.md § 3; kudos_feed = Android KudosFeedRow FEED_COLUMNS + hashtag_ids (filter).
--
-- Down path (no down migration is shipped; drop these BEFORE rolling back the phase 03 / 02 migrations, then delete
-- this version from supabase_migrations.schema_migrations):
--   drop view public.kudos_feed, public.kudos_spotlight_receivers, public.kudos_my_stats, public.kudos_recent_gifts,
--     public.kudos_filter_departments;

-- 1. One row per kudos: card text, both sides' public profile, hashtags, heart count and the caller's two flags.
--    hashtag_ids (uuid[]) serves PostgREST's `cs` filter; hashtags (jsonb) the chips; both in name order, never null.
create view public.kudos_feed with (security_invoker = false) as
select k.id,
       k.sender_id,
       k.receiver_id,
       k.title,
       k.content,
       k.created_at,
       s.full_name       as sender_name,
       r.full_name       as receiver_name,
       s.department_code as sender_department,
       r.department_code as receiver_department,
       s.title_badge     as sender_title_badge,
       r.title_badge     as receiver_title_badge,
       (select count(*) from public.kudos x where x.receiver_id = k.sender_id)::int   as sender_kudos_received,
       (select count(*) from public.kudos x where x.receiver_id = k.receiver_id)::int as receiver_kudos_received,
       coalesce((select array_agg(h.id order by h.name, h.id)
                   from public.kudos_hashtags kh join public.hashtags h on h.id = kh.hashtag_id
                  where kh.kudos_id = k.id), '{}'::uuid[]) as hashtag_ids,
       coalesce((select jsonb_agg(jsonb_build_object('id', h.id, 'name', h.name) order by h.name, h.id)
                   from public.kudos_hashtags kh join public.hashtags h on h.id = kh.hashtag_id
                  where kh.kudos_id = k.id), '[]'::jsonb) as hashtags,
       (select count(*) from public.kudos_hearts hh where hh.kudos_id = k.id)::int as hearts_count,
       exists (select 1 from public.kudos_hearts hh
                where hh.kudos_id = k.id and hh.user_id = (select auth.uid())) as hearted_by_me,
       coalesce(lower(s.email) = (select lower(nullif(auth.jwt() ->> 'email', ''))), false) as sent_by_me
  from public.kudos k
  join public.sunners s on s.id = k.sender_id
  join public.sunners r on r.id = k.receiver_id;

-- 2. One row per receiver (Spotlight names); the client keeps the 100 with the latest kudos.
create view public.kudos_spotlight_receivers with (security_invoker = false) as
select r.id               as receiver_id,
       r.full_name        as receiver_name,
       count(*)::int      as kudos_count,
       max(k.created_at)  as last_kudos_at
  from public.kudos k
  join public.sunners r on r.id = k.receiver_id
 group by r.id;

-- 3. The caller's own numbers, exactly one row.
create view public.kudos_my_stats with (security_invoker = false) as
with me as (
  select s.id
    from public.sunners s
   where lower(s.email) = (select lower(nullif(auth.jwt() ->> 'email', '')))
)
select (select count(*) from public.kudos k where k.receiver_id in (select id from me))::int as kudos_received,
       (select count(*) from public.kudos k where k.sender_id in (select id from me))::int   as kudos_sent,
       (select coalesce(sum(hh.weight), 0)
          from public.kudos_hearts hh join public.kudos k on k.id = hh.kudos_id
         where k.sender_id in (select id from me))::int                                      as hearts_received,
       (select count(*) from public.secret_boxes b
         where b.sunner_id in (select id from me) and b.opened_at is not null)::int          as boxes_opened,
       (select count(*) from public.secret_boxes b
         where b.sunner_id in (select id from me) and b.opened_at is null)::int              as boxes_unopened,
       exists (select 1 from public.special_days d
                where d.day = (now() at time zone 'Asia/Ho_Chi_Minh')::date)                 as is_special_day;

-- 4. Opened Secret Boxes of every sunner (the "10 SUNNER NHẬN QUÀ MỚI NHẤT" list; the client keeps the newest 10).
create view public.kudos_recent_gifts with (security_invoker = false) as
select b.opened_at,
       b.gift_name_vn,
       b.gift_name_en,
       b.gift_name_ja,
       s.full_name as sunner_name
  from public.secret_boxes b
  join public.sunners s on s.id = b.sunner_id
 where b.opened_at is not null;

-- 5. Department filter options: each sunner department once, no other sunners column.
create view public.kudos_filter_departments with (security_invoker = false) as
select distinct s.department_code
  from public.sunners s;

comment on view public.kudos_feed is
  'Kudos cards (F005/F006), owner rights: no email, no user_id; hearts as hearts_count + the caller''s hearted_by_me / sent_by_me.';
comment on view public.kudos_spotlight_receivers is
  'One row per kudos receiver for the Spotlight board (F005), owner rights; no email.';
comment on view public.kudos_my_stats is
  'The caller''s Kudos stats (F005/F006), owner rights, always one row (zeros when the JWT email matches no sunner).';
comment on view public.kudos_recent_gifts is
  'Opened Secret Boxes of every sunner with the opener''s name (F005), owner rights; no email.';
comment on view public.kudos_filter_departments is
  'Distinct sunner department codes for the Kudos department filter (F005), owner rights.';

-- 6. Grants. Supabase's default privileges give anon and authenticated ALL on every new relation in public, views
--    included, so revoke explicitly; SELECT goes back to authenticated only. anon is refused with 42501, and a write
--    through a view (which would run with the owner's rights and skip RLS) is refused before it starts.
revoke all on table public.kudos_feed, public.kudos_spotlight_receivers, public.kudos_my_stats,
  public.kudos_recent_gifts, public.kudos_filter_departments from anon, authenticated;
grant select on table public.kudos_feed, public.kudos_spotlight_receivers, public.kudos_my_stats,
  public.kudos_recent_gifts, public.kudos_filter_departments to authenticated;
