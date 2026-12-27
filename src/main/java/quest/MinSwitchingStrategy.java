package quest;


public final class MinSwitchingStrategy implements PlanningStrategy {
    @Override public String name() { return "Минимум переключений"; }

    @Override public long score(PlanningContext c) {
        return (c.taskLoadMinutes() > 0 ? 0 : 100_000L)
                + (c.dailyLoadMinutes() > 0 && c.taskLoadMinutes() == 0 ? 10_000L : 0)
                + c.daysFromStart() * 2_000L
                + c.startMinuteOfDay();
    }
}
