public final class AppointmentWorkerTest {
    public static void main(String[] args) {
        AppointmentWorker.Appointment due = new AppointmentWorker.Appointment("a-1", true, true, false);
        AppointmentWorker.Appointment cancelled = new AppointmentWorker.Appointment("a-2", true, true, true);
        if (!AppointmentWorker.shouldNotify(due)) throw new AssertionError("confirmed due appointment should notify");
        if (AppointmentWorker.shouldNotify(cancelled)) throw new AssertionError("cancelled appointment must stay quiet");
        System.out.println("AppointmentWorkerTest passed");
    }
}
