package quest;
import static quest.Model.*;
import java.time.*;
import java.util.*;


public final class Planner {

    private static final PlanningStrategy DEFAULT_STRATEGY = new FreeDaysStrategy();
    private static final List<PlanningStrategy> AVAILABLE_STRATEGIES = List.of(
            DEFAULT_STRATEGY, new BalancedStrategy(), new MinSwitchingStrategy());
    public static final String[] STRATEGIES = AVAILABLE_STRATEGIES.stream()
            .map(PlanningStrategy::name).toArray(String[]::new);

    public static PlanningStrategy strategyFor(String name) {
        return AVAILABLE_STRATEGIES.stream()
                .filter(strategy -> strategy.name().equals(name))
                .findFirst().orElse(DEFAULT_STRATEGY);
    }
    public record Plan(List<Block> blocks,List<String> warnings) { public boolean feasible(){return warnings.isEmpty();} }
    public record Window(LocalDateTime start,LocalDateTime end){}
    private record Choice(LocalDateTime start,int duration,long score){}

    public static Plan generate(State s, LocalDateTime now, String strategy, List<Obligation> extra) {
        return generateWithStrategy(s, now, strategyFor(strategy), extra);
    }


    public static Plan generateWithStrategy(State s, LocalDateTime now,
                                            PlanningStrategy strategy, List<Obligation> extra) {
        Objects.requireNonNull(strategy, "strategy");
        LocalDate first=now.toLocalDate(),last=first.plusDays(14); List<Block> kept=new ArrayList<>(),added=new ArrayList<>();List<String>warnings=new ArrayList<>();
        for(Block b:s.blocks)if(b.active()||b.status.equals("DONE")||b.status.equals("CANCELLED"))kept.add(b);
        List<Obligation> rules=new ArrayList<>(s.obligations.stream().filter(o->o.type.equals("WEEKLY")&&o.status.equals("ACTIVE")).toList());rules.addAll(extra);
        List<Task> tasks=s.tasks.stream().filter(t->!t.completed&&!t.deleted).sorted(Comparator.comparing((Task t)->dt(t.deadline)).thenComparing(t->-t.priority)).toList();
        for(Task t:tasks){LocalDateTime deadline=dt(t.deadline);for(Obligation o:rules)if(o.taskIds.contains(t.id)){LocalDateTime cutoff=o.kind.equals("FREE_DAY")?LocalDate.parse(o.period).plusDays(o.target-1).atStartOfDay():LocalDate.parse(o.expires).atStartOfDay();deadline=min(deadline,cutoff);}if(!deadline.isAfter(now)){warnings.add(t.title+": дедлайн уже истёк; укажите новый срок или завершите вручную.");continue;}
            LocalDateTime cursor=now.withSecond(0).withNano(0);if(cursor.isBefore(now))cursor=cursor.plusMinutes(1);
            List<Stage> parts=t.stages.isEmpty()?Collections.singletonList(null):t.stages.stream().filter(x->!x.done).toList();
            for(Stage part:parts){String sid=part==null?"":part.id;int estimate=part==null?t.estimate:part.estimate;
                int actual=kept.stream().filter(b->b.taskId.equals(t.id)&&b.stageId.equals(sid)).mapToInt(b->b.actual(now)).sum();
                int pending=kept.stream().filter(b->b.taskId.equals(t.id)&&b.stageId.equals(sid)&&b.active()).mapToInt(b->Math.max(0,b.planned()-b.actual(now))).sum();
                for(Block b:kept)if(b.taskId.equals(t.id)&&b.stageId.equals(sid)&&b.active())cursor=max(cursor,dt(b.end).plusMinutes(s.breakMinutes));int remaining=Math.max(0,estimate-actual-pending);if(remaining==0)continue;
                while(remaining>0){Choice best=null;List<Block> occupied=new ArrayList<>(kept);occupied.addAll(added);
                    for(LocalDate d=cursor.toLocalDate();d.isBefore(last)&&!d.isAfter(deadline.toLocalDate());d=d.plusDays(1)){
                        DayRule r=s.rules.get(d.getDayOfWeek().getValue()-1);if(!r.enabled)continue;int limit=Math.min(s.dailyLimit,r.limit);LocalDateTime begin=d.atTime(LocalTime.parse(r.start)),end=d.atTime(LocalTime.parse(r.end)).minusMinutes(s.reserve);
                        for(Obligation o:rules)if(d.compareTo(LocalDate.parse(o.period))>=0&&d.compareTo(LocalDate.parse(o.expires))<0){if(o.kind.equals("FREE_DAY")&&d.getDayOfWeek().getValue()==o.target)limit=0;if(o.kind.equals("CUTOFF"))end=min(end,d.atStartOfDay().plusMinutes(o.target));if(o.kind.equals("CAP"))limit=Math.min(limit,o.target);}
                        begin=max(begin,cursor);end=min(end,deadline);if(!begin.isBefore(end))continue;
                        int load=0,taskLoad=0;List<Window> busy=windows(s,d);for(Block b:occupied){if(b.status.equals("CANCELLED"))continue;LocalDateTime bs=dt(b.start),be=dt(b.end);if(b.active()){be=max(be,now.plusMinutes(1));}if(bs.toLocalDate().equals(d)){load+=b.planned();if(b.taskId.equals(t.id))taskLoad+=b.planned();}if(bs.isBefore(end)&&be.isAfter(begin))busy.add(new Window(bs.minusMinutes(s.breakMinutes),be.plusMinutes(s.breakMinutes)));}
                        int cap=Math.min(limit-load,t.dailyMax>0?t.dailyMax-taskLoad:Integer.MAX_VALUE);if(cap<=0)continue;
                        for(Window slot:free(begin,end,busy)){int available=Math.min(cap,(int)Duration.between(slot.start,slot.end).toMinutes());int duration=t.split?Math.min(Math.min(t.maxBlock,available),remaining):remaining;
                            if(duration>available||duration<=0)continue;int left=remaining-duration;if(t.split&&left>0&&left<t.minBlock){int revised=remaining-t.minBlock;if(revised>=t.minBlock&&revised<=available&&revised<=t.maxBlock)duration=revised;else continue;}if(t.split&&duration<t.minBlock&&remaining>t.minBlock)continue;
                            long days = ChronoUnitDays(first, d);
                            PlanningContext context = new PlanningContext(
                                    days, load, taskLoad,
                                    slot.start.toLocalTime().toSecondOfDay() / 60);
                            long score = strategy.score(context);
                            if(best==null||score<best.score)best=new Choice(slot.start,duration,score);
                        }
                    }
                    if(best==null){if(deadline.isBefore(last.atStartOfDay()))warnings.add(t.title+(part==null?"":" / "+part.title)+": не помещается "+remaining+" мин до срока.");else warnings.add(t.title+": "+remaining+" мин остаётся за пределами горизонта.");break;}
                    Block b=new Block();b.taskId=t.id;b.stageId=sid;b.start=best.start.toString();b.end=best.start.plusMinutes(best.duration).toString();added.add(b);remaining-=best.duration;

                    cursor=best.start.plusMinutes(best.duration+s.breakMinutes);
                }
                if(remaining>0)break;
            }
        }
        added.sort(Comparator.comparing(b->b.start));return new Plan(added,warnings);
    }
    private static long ChronoUnitDays(LocalDate a,LocalDate b){return java.time.temporal.ChronoUnit.DAYS.between(a,b);}
    static LocalDateTime min(LocalDateTime a,LocalDateTime b){return a.isBefore(b)?a:b;}static LocalDateTime max(LocalDateTime a,LocalDateTime b){return a.isAfter(b)?a:b;}
    static List<Window> windows(State s,LocalDate d){List<Window>w=new ArrayList<>();for(Event e:s.events)if(occurs(e,d))w.add(new Window(d.atTime(LocalTime.parse(e.start)),d.atTime(LocalTime.parse(e.end))));for(Unavailable u:s.unavailable)if(dt(u.start).isBefore(d.plusDays(1).atStartOfDay())&&dt(u.end).isAfter(d.atStartOfDay()))w.add(new Window(dt(u.start),dt(u.end)));return w;}
    public static boolean occurs(Event e,LocalDate d){LocalDate origin=LocalDate.parse(e.date);return !e.excluded.contains(d.toString())&&(d.equals(origin)||e.weekly&&!d.isBefore(origin)&&d.getDayOfWeek()==origin.getDayOfWeek());}
    static List<Window> free(LocalDateTime begin,LocalDateTime end,List<Window> busy){List<Window> out=new ArrayList<>();busy.sort(Comparator.comparing(Window::start));LocalDateTime cur=begin;for(Window b:busy){if(!b.end.isAfter(cur))continue;if(!b.start.isBefore(end))break;if(b.start.isAfter(cur))out.add(new Window(cur,min(b.start,end)));cur=max(cur,b.end);if(!cur.isBefore(end))break;}if(cur.isBefore(end))out.add(new Window(cur,end));return out;}
    public static void apply(State s,Plan p){for(Block b:s.blocks)if(b.status.equals("PLANNED"))b.status="REPLACED";s.blocks.addAll(p.blocks);}
}
