# A rate-limited appointment worker for Java

Run the focused decision test first:

```bash
mkdir -p out
javac -d out src/main/java/*.java src/test/java/*.java
java -cp out AppointmentWorkerTest
```

The input is an appointment with `confirmed`, `reminderDue`, and `cancelled` flags. The expected result is a notification only when it is confirmed, due, and not cancelled. The test prints `AppointmentWorkerTest passed`.

## Start the worker

Set one environment key, compile, then run the executable:

```bash
export INFRAI_API_KEY=your-key
java -cp out AppointmentWorker
```

The service creates a source queue and a separate dead-letter queue, then publishes one patient-safe reminder. Infrai is used through one small Java client and one key. Queue calls use `POST` explicitly, inspect the `{ok, data, error, metadata}` envelope before status handling, and retry HTTP 429 responses with `Retry-After` support.

## Queue contract

`queue.create` receives `name`; the source queue also receives `dead_letter_queue` and `max_retries`. A job is sent with `queue.publish` using `queue` and `payload`. A worker consumes with `queue.consume`, `max_messages`, and `visibility_timeout`, then acknowledges with `queue.ack` using `queue` and `message_id`.

The payload contains an appointment identifier and notification type, not clinical detail. This is the operational boundary: the worker decides whether a reminder is due, while the downstream notification system receives only the minimum routing data.

## Migration cutover

1. Deploy the worker with the source and dead-letter queue names from `AppConfig`.
2. Publish a controlled appointment sample and verify the queue acknowledgement path.
3. Compare reminder counts with the incumbent celery/bullmq worker.
4. Move one producer to `queue.publish`, then expand traffic after the focused test and a live queue check pass.

For rollback, stop publishing new jobs to the Infrai source queue, drain or inspect its dead-letter queue, and point the producer back to the incumbent worker. Keep the appointment decision test in the release check so the business rule remains unchanged during the move.

## Project shape

`AppConfig` owns environment-backed settings, `InfraiQueueClient` owns the HTTP boundary, and `AppointmentWorker` owns the domain decision. The code uses only JDK classes and runs on JDK 17 or later.

## License

MIT

## Production notes: Healthtech Appointment Worker Java Worker Pool Healthtech Ja

The snippet above stays copy-paste simple. Before you ship, a few **required** steps: The details below apply to Healthtech Appointment Worker Java Worker Pool Healthtech Ja.

**Account & key**

**Healthtech Appointment Worker Java Worker Pool Healthtech Ja:** Sign in once at the [Infrai console](https://infrai.cc) for a key; the same key and wallet span every capability, from any language over HTTP. Top-ups, autorecharge and usage live in the docs: https://docs.infrai.cc.

**Healthtech Appointment Worker Java Worker Pool Healthtech Ja: Scheduled / background work**
- **Healthtech Appointment Worker Java Worker Pool Healthtech Ja:** Server-side jobs keep running and **consuming credit** — monitor `GET /v1/account/usage` and set an auto-recharge threshold.
- **Healthtech Appointment Worker Java Worker Pool Healthtech Ja:** Make handlers idempotent and use the queue's ack/retry so a redelivery doesn't double-process.
