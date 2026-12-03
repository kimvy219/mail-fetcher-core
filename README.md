# mail-fetcher-core

A service that reads mailboxes (IMAP/POP3) on a Quartz schedule. Each **mail job** is declared in YAML and picks a **processor** to handle its mail. The core takes care of the shared concerns: connection, checkpoints, per-mail error handling, server-side archiving, notifications, archive cleanup and the management REST API. This is a rewrite of the core of `dpp/jobs/mail-fetcher`; DFS logic will be added later as a plugin.

Stack: Java 21, Spring Boot 3.5, Quartz (JDBC store, cluster), MySQL + Liquibase, Angus Mail (Jakarta Mail 2.1).

## Processing flow

```
Quartz trigger ─► MailFetchQuartzJob (job data holds only jobName)
  └─ MailFetchJobRunner: connect ─► each folder ─► window of mails after the checkpoint
       └─ MailHandlingService, for each mail:
            1. the job's processor: RuleChain ─► AttachmentHandler ─► output
               ─► ProcessingResult (SUCCEEDED | REJECTED(code) | FAILED | SKIPPED)
            2. publish MailProcessedEvent ─► NotificationListener (bounce/alert), TrackingListener
            3. ServerArchiveService: move the mail to <folder>/<SUCCEED|FAIL_BUSINESS|FAIL_TECHNICAL>/<yyyyMMdd>
            4. save the checkpoint (after EVERY mail)
```

| Outcome | Archive | Notification |
|---|---|---|
| SUCCEEDED | SUCCEED | – |
| REJECTED (rejected by a rule or handler) | FAIL_BUSINESS | bounce according to `reject-code` |
| FAILED (any exception) | FAIL_TECHNICAL | technical alert |
| SKIPPED | left in the inbox | – |

- A failing mail does not block the mailbox: that mail is marked FAILED and the checkpoint keeps moving forward.
- If the connection is lost, the run stops. The checkpoint stays at the last mail that was fully processed, so the next run re-reads the mail that was in progress.
- On shutdown, a running job stops after the current mail.
- If a folder's UIDVALIDITY changes, the folder is re-read from the beginning (a WARN is logged).

## Running locally

Requires MySQL (the schema is created automatically by Liquibase) and JDK 21.

```powershell
$env:JAVA_HOME="$HOME\.jdks\graalvm-jdk-21.0.7"
$env:DB_URL="jdbc:mysql://localhost:3306/mail_fetcher"; $env:DB_USERNAME="..."; $env:DB_PASSWORD="..."
$env:DFS_IMAP_USER="..."; $env:DFS_IMAP_PASSWORD="..."; $env:MAILFETCHER_API_KEY="..."
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

A complete example configuration for one job is in [application-local.yml](src/main/resources/application-local.yml). Passwords and keys are never written in the YAML: use `${ENV_VAR}` placeholders, or, for local development, the git-ignored `application-secret.yml` in the project root (not under `src/`, so it is never packaged into the jar). `application-local.yml` imports it and references its keys, e.g. `password: ${dfs.imap.password}`; the keys currently used are `db.password` and `dfs.imap.password` (and `pdf.imap.password` for the `pdf-only` job). Start the service from the project root so `./application-secret.yml` is found; a missing key stops the startup with a "Could not resolve placeholder" error.

Restart the service when you change the list of jobs. On startup:
- The configuration is validated. If anything is wrong the service does not start, and the log lists every error.
- Quartz is synchronized with the YAML: new jobs are added, changed crons are updated, and jobs that were removed or set to `enabled: false` are unscheduled. A job that is PAUSED stays PAUSED.

## Build and test

```powershell
.\mvnw.cmd verify
.\mvnw.cmd test "-Dtest=RuleChainTest"
```

Tests need neither MySQL nor a real mail server: they use H2 (MODE=MySQL) and GreenMail (an in-memory IMAP server). `MailFetcherIntegrationTest` runs the whole service, including Liquibase, Quartz JDBC, mail processing, archiving, notifications, cleanup and the API.

## Management REST API

Every request must carry the header `X-API-Key: <mailfetcher.management.api-key>`. If no key is configured the API is closed (returns 503).

| Method | Path | |
|---|---|---|
| GET | `/api/jobs` | list of jobs, trigger state, previous/next run |
| GET | `/api/jobs/{name}` | a single job |
| POST | `/api/jobs/{name}/pause` · `/resume` | stored in the Quartz DB, applies to every node, survives restarts |
| POST | `/api/jobs/{name}/trigger` | runs immediately through Quartz, never overlaps a run that is in progress |
| GET | `/api/jobs/{name}/checkpoints` | the last processed UID of each folder |

## Extending

| To add | How |
|---|---|
| A new job type | Create a `@Component` that extends `AbstractMailProcessor<S>`, returning `type()` and `settingsType()`, and write the settings class `S` (Lombok + Bean Validation). A job uses it through `processor.type: <type>`; the `processor.settings` section is bound to `S` and validated at startup. |
| A new rule | Write a class that implements `MailRule` and register a `MailRuleFactory` bean (see `BuiltinRules`). A job uses it through `processor.rules[].type`. |
| New file handling (e.g. PDF validation) | Write a `@Component` that implements `AttachmentHandler`. Throw `AttachmentRejectedException(code, ...)` when a file is invalid. A job uses it through `processor.handlers.<ext>: <type>`. |
| A new protocol | Add a constant to `MailProtocol` and write a `MailSourceProvider` bean. |
| Tracking or metrics | Write a `MailTracker` bean. |
| A different notification channel | Write a `Notifier` bean marked `@Primary`. |

## DFS plugin (`processor.type: dfs`)

Ported from DPP's `MailProcessorDfs`, in the package `com.sgh.mailfetcher.plugins.dfs`. A complete example configuration (including the 7 bounce codes) is in [application-local.yml](src/main/resources/application-local.yml).

1. **Master data**: enabled by setting `settings.master-data.enabled: true`. A mail with a CSV file is treated as master data. The CSV is written to `master-data.output-dir` under its **original name**; if a file with the same name already exists, the new file replaces it (written to a temp file and then renamed in a single step). For this kind of mail, the rules and the PDF checks are skipped. The result is **SUCCEEDED** (DPP used FAIL_BUSINESS).
2. **Invoices**:
   - The rule chain runs: no attachment / no PDF / PDF mixed with other files.
   - **Every** PDF is checked before any file is written: special characters in the name (only the characters in `pdf.special-characters`; DPP always adds `&`), empty file, password-protected, unreadable. The first failing PDF decides the bounce code (`Mai_contains_pdf_but_pdf_…`, keeping DPP's spelling mistake as is).
   - If everything is valid, the files are saved the same way as `attachment-collector`: `data/<emailName>/`, `park/…/<emailName>.eml`, then `signal/<emailName>.fetched` (its content is the sender's address).

The processor only decides how a mail is handled. It must **not** move, delete or flag mails on the server; the core does that according to the outcome.

## Notes

- On a dev machine, the `mvnw` script run in Git Bash may fail to download Maven because of an SSL certificate error. Use `mvnw.cmd` in PowerShell, or run the Maven 3.9 copy in `~/.m2/wrapper/dists` directly.
- The first run of a folder (no checkpoint yet) reads **every** mail currently in the folder. If the inbox still holds many old mails, set `source.max-mails-per-run`.
- Archiving supports IMAP only. With POP3, mails are left untouched on the server and the checkpoint is the mail's sequence number (message number).
