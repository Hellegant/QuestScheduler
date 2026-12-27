package quest;


public final class BalancedStrategy implements PlanningStrategy {
    @Override public String name() { return "Равномерная нагрузка"; }

    @Override public long score(PlanningContext c) {
        return c.dailyLoadMinutes() * 10_000L
                + c.daysFromStart() * 100L
                + c.startMinuteOfDay();
    }
}
