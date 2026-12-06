import java.io.IOException;

/** Processes appointment jobs while keeping patient-facing messages minimal. */
public final class AppointmentWorker {
    private final InfraiQueueClient queue;

    public AppointmentWorker(InfraiQueueClient queue) { this.queue = queue; }

    public static boolean shouldNotify(Appointment appointment) {
        return appointment.confirmed() && appointment.reminderDue() && !appointment.cancelled();
    }

    public void process(Appointment appointment) throws IOException, InterruptedException {
        if (shouldNotify(appointment)) {
            queue.publish("appointment=" + appointment.id() + ";type=reminder;patient_safe=true");
        }
    }

    public record Appointment(String id, boolean confirmed, boolean reminderDue, boolean cancelled) {}

    public static void main(String[] args) throws Exception {
        AppConfig config = AppConfig.fromEnvironment();
        InfraiQueueClient client = new InfraiQueueClient(config);
        client.createQueues();
        new AppointmentWorker(client).process(new Appointment("demo-42", true, true, false));
        String consumed = client.consume();
        String messageId = InfraiQueueClient.extract(consumed, "message_id");
        if ("unknown".equals(messageId)) {
            throw new IllegalStateException("Infrai consume response did not include a message_id");
        }
        client.ack(messageId);
        System.out.println("appointment reminder queued");
    }
}
