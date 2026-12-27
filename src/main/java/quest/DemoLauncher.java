package quest;

import static quest.Model.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;


public final class DemoLauncher {
    private DemoLauncher() {}

    static State createProfile(LocalDateTime now) {
        State s = new State();
        s.dailyLimit = 300;
        s.breakMinutes = 15;
        s.reserve = 30;
        for (DayRule r : s.rules) {
            r.enabled = true;
            r.start = "09:00";
            r.end = "21:00";
            r.limit = 300;
        }
        LocalDate day = now.toLocalDate();
        addTask(s, "Лабораторная по сетям", day.plusDays(3), 240, 2, 3, 120);
        addTask(s, "Подготовить доклад", day.plusDays(4), 180, 1, 2, 90);
        addTask(s, "Повторить материал к зачёту", day.plusDays(5), 120, 0, 1, 60);
        Event e = new Event();
        e.title = "Фиксированное занятие";
        e.date = day.plusDays(1).toString();
        e.start = "11:00";
        e.end = "12:30";
        s.events.add(e);
        return s;
    }

    private static void addTask(State s, String title, LocalDate deadline,
                                int minutes, int difficulty, int priority, int maxBlock) {
        Task t = new Task();
        t.title = title;
        t.deadline = deadline.atTime(20, 0).toString();
        t.estimate = minutes;
        t.difficulty = difficulty;
        t.priority = priority;
        t.minBlock = 30;
        t.maxBlock = maxBlock;
        t.description = "Демонстрационная задача";
        s.tasks.add(t);
    }

    public static void main(String[] args) throws Exception {
        Path profile = Files.createTempDirectory("questscheduler-demo-").resolve("state.json");
        JsonStore.save(profile, createProfile(LocalDateTime.now()));
        App.main(new String[] {profile.toString()});
    }
}
