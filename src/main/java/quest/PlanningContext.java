package quest;





public record PlanningContext(
        long daysFromStart,
        int dailyLoadMinutes,
        int taskLoadMinutes,
        int startMinuteOfDay) {
}
