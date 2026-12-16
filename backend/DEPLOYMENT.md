# Backend configuration

## Local development

The default Spring profile is `dev`. It retains the local MySQL database URL,
schema updates, SQL logging, and localhost frontend origins. Set the database
username and password in the shell or your local secret manager before starting
the backend. For an existing local MySQL setup using the root account, set
`DB_USERNAME=root` locally; the application does not supply that default.

The backend also requires `JWT_SECRET` in every runtime profile. Provide a
Base64-encoded random key that decodes to at least 32 bytes. Do not store real
credentials in source files or commit local environment files.

## Production

Activate the production profile with `SPRING_PROFILES_ACTIVE=prod`. Configure
all of the following through the deployment environment or secret manager:

| Variable | Required value |
| --- | --- |
| `DB_URL` | JDBC URL for the production MySQL database |
| `DB_USERNAME` | Least-privilege MySQL application account |
| `DB_PASSWORD` | Password for that account |
| `JWT_SECRET` | Base64-encoded random key decoding to at least 32 bytes |
| `CORS_ALLOWED_ORIGINS` | Comma-separated exact frontend origins, including scheme and port where applicable |

The production profile validates the existing schema, disables SQL statement
logging, and requires exact configured CORS origins. Use MySQL/InnoDB tables.
Apply any required schema changes through an approved migration process before
deployment; the application will not update the production schema automatically.

The last-active-administrator protection uses a transaction-scoped
`PESSIMISTIC_WRITE` query over enabled administrator rows. Hibernate maps this to
a locking read for MySQL/InnoDB. The automated concurrency test uses H2 and does
not constitute verification against a production MySQL server.

The frontend's Vite proxy is development-only. Production hosting must route
the frontend API path to this backend and set `VITE_API_BASE_URL` appropriately
when building the frontend.
