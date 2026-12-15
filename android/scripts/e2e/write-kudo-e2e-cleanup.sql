-- Write Kudo E2E cleanup (phase 08): removes the Kudos that one run of WriteKudoE2ETest sent. run-e2e-on-device.sh runs it
-- twice: after the run's checks and from its EXIT trap, before kudos-e2e-cleanup.sql. Idempotent: a second run finds no row.
-- Argument: -v e2e_marker=E2E-<run id>. Only Kudos sent by the sunner the E2E fixture is linked to, and only titles that
-- start with this run's marker (which also covers the cancel test's E2E-<run id>-cancel).
-- Storage objects are NOT removed here: direct deletes from storage.objects are blocked by the trigger
-- storage.protect_objects_delete ("use the Storage API"), so the script deletes the objects through the Storage API first,
-- while the rows still name them. kudos_images, kudos_hashtags and kudos_hearts go with their kudos (ON DELETE CASCADE).
set client_min_messages = warning;

delete from public.kudos k
 using public.sunners s
 where s.id = md5('kudos-seed:sunner:xuan_nhat')::uuid
   and k.sender_id = s.id
   and starts_with(k.title, :'e2e_marker');
