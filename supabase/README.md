# Supabase activation setup

The Android client calls `POST /functions/v1/activation`. The function validates
the caller's Supabase access token, calls the `activation_license` SQL function,
and signs the returned license for verification by the app. Trial usage is
counted once per synchronized `operation_id`.

## Database and function deployment

Enable Anonymous Sign-ins in the Supabase project's Auth settings. The Android
app creates and securely stores an anonymous session in the background; users
do not need to create an account or sign in to start the trial.

1. Apply `migrations/20261221000000_activation_licenses.sql` in the Supabase SQL
   editor, or apply it with the Supabase CLI.
2. Deploy `functions/activation` with the Supabase CLI.
3. Set the Edge Function secrets `SUPABASE_URL`, `SUPABASE_PUBLISHABLE_KEY` (or
   the legacy `SUPABASE_ANON_KEY`), and
   `LICENSE_PRIVATE_JWK`. The private JWK must be the RSA private key whose
   public `n` and `e` values are placed in the Android app.
4. Create an authenticated Supabase user for the administrator, then insert that
   user's Auth UUID into `public.app_license_admins` from the SQL editor:

   ```sql
   insert into public.app_license_admins (user_id)
   values ('ADMIN_AUTH_USER_UUID')
   on conflict (user_id) do nothing;
   ```

Typical CLI commands (run from a linked Supabase project):

```sh
supabase db push
supabase secrets set SUPABASE_URL=https://YOUR_PROJECT.supabase.co \
  SUPABASE_PUBLISHABLE_KEY=YOUR_PUBLIC_KEY \
  LICENSE_PRIVATE_JWK='FULL_RSA_PRIVATE_JWK_JSON'
supabase functions deploy activation
```

The first successful activation request creates a 250-operation trial bound to
that user's first device. The admin app can then inspect licenses and grant a
subscription, for example:

```sql
select *
from public.admin_set_license_by_device(
  'ANDROID_ID',
  'active',
  now() + interval '1 year'
);
```

The separate admin app can use `admin_list_licenses()` and
`admin_set_license_by_device(...)` with an administrator's normal Supabase
access token. Never ship a service-role key or the RSA private key in either
Android app. The SQL functions enforce the administrator allow-list. The
`sync_records` table is created by the migration and is private per Supabase
user; `apply_sync_operation` checks the device license and counts each trial
operation inside the same database transaction as the sync write.

## Android build values

The existing root `build.gradle.kts` reads these values from environment
variables or the untracked `local.properties` file in the project root:

```properties
SUPABASE_URL=https://YOUR_PROJECT.supabase.co
SUPABASE_PUBLISHABLE_KEY=YOUR_PUBLIC_KEY
LICENSE_PUBLIC_JWK={"kty":"RSA","n":"PUBLIC_MODULUS_BASE64URL","e":"AQAB"}
```

`SUPABASE_PUBLISHABLE_KEY` (or legacy `SUPABASE_ANON_KEY`) and
`LICENSE_PUBLIC_JWK` are public client values. Keep
`LICENSE_PRIVATE_JWK` exclusively in Supabase Edge Function secrets. Do not
commit `local.properties`.

The Android Actions workflow reads `SUPABASE_URL`, `SUPABASE_PUBLISHABLE_KEY`
(or `SUPABASE_ANON_KEY`), and `LICENSE_PUBLIC_JWK` from repository Actions
secrets when building the APK. The build still succeeds without them, but
cloud activation and synchronization remain unavailable until they are set.

## Trial counting

The Android sync worker sends an `operation_id` to the activation function
after a successful sync operation. The SQL function records each ID once, so
retries do not charge the same synced operation twice. Local-only trial usage
is also tracked on-device to enforce the limit while offline; server-side
counting remains authoritative when operations synchronize.
