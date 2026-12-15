-- LOCAL DEVELOPMENT ONLY. Makes every account that has signed in to the local stack a sunner, so it can open the
-- Write Kudo recipient picker and send Kudos (both answer sunners only: kudos_recipient_options, send_kudos).
-- Run after signing in once on the device:
--   docker exec -i supabase_db_backend psql -U postgres < backend/supabase/snippets/link-signed-in-accounts-to-sunners.sql
-- Anonymous accounts and accounts already matching a sunner (lower(email), any case) are left alone; safe to rerun.
-- A db reset drops the link with the account: sign in again, then rerun.

insert into public.sunners (full_name, department_code, email)
select coalesce(nullif(trim(u.raw_user_meta_data ->> 'full_name'), ''),
                nullif(trim(u.raw_user_meta_data ->> 'name'), ''),
                split_part(u.email, '@', 1)),
       'CEVC1',
       u.email
  from auth.users u
 where u.email is not null
   and u.email ~ '\S'
   and not coalesce(u.is_anonymous, false)
   and not exists (select 1 from public.sunners s where lower(s.email) = lower(u.email))
on conflict do nothing
returning full_name, department_code;
