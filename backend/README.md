# Backend — local Supabase

Local Supabase stack for the Android app. Sign-in is Google only (email/password is disabled), and
any Google account may sign in: there is no domain restriction. With no gate, every Google user
reaches Home, so an authorization layer is needed before the app holds real data.

## Before you start

1. Start OrbStack (or Docker Desktop) first.
2. The Supabase CLI calls `docker`. OrbStack does not put it on `PATH`, so add it in every shell:
   ```bash
   export PATH="/Applications/OrbStack.app/Contents/MacOS/xbin:$PATH"
   ```
3. Create the env file once, then put your Google **Web** client ID and secret in it:
   ```bash
   cp .env.example .env   # .env is gitignored; never commit real values
   ```
   Supabase CLI 3.4.0 reads `backend/.env` by itself. A variable already exported in your shell
   takes precedence over the file.

## Commands (run from `backend/`)

```bash
supabase start                       # start the stack; prints local URLs and keys
supabase status                      # show local URLs and keys again
supabase db reset                    # recreate the DB and re-apply supabase/migrations
supabase test db                     # pgTAP tests in supabase/tests/database; none yet, so it exits 1 (NOTESTS)
supabase stop                        # stop the stack (data is kept)
```

After editing `supabase/config.jsonc` or `.env`, run `supabase stop && supabase start`.
