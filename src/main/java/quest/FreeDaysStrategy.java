package quest;


public final class FreeDaysStrategy implements PlanningStrategy {
    @Override public String name() { return "Свободные дни"; }

    @Override public long score(PlanningContext c) {
        return (c.dailyLoadMinutes() > 0 ? 0 : 100_000L)
                + c.daysFromStart() * 2_000L
                + c.startMinuteOfDay();
    }
}
