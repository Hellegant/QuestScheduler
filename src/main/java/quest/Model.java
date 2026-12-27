package quest;

import java.time.*;
import java.util.*;


public final class Model {
    private Model() {}
    public static String id(){return UUID.randomUUID().toString();}
    public static LocalDateTime dt(String s){return LocalDateTime.parse(s);}
    public static String now(){return LocalDateTime.now().withNano(0).toString();}
    public static int minutes(String a,String b){return Math.max(0,(int)Duration.between(dt(a),dt(b)).toMinutes());}
    public static int reward(int difficulty){return new int[]{20,40,70,100}[difficulty];}
    public static class State {
        public int version=1, reputation=50;
        public double xp=0;
        public String strategy="Свободные дни";
        public ArrayList<Task> tasks=new ArrayList<>();
        public ArrayList<Event> events=new ArrayList<>();
        public ArrayList<Block> blocks=new ArrayList<>();
        public ArrayList<Unavailable> unavailable=new ArrayList<>();
        public ArrayList<DayRule> rules=new ArrayList<>();
        public ArrayList<Obligation> obligations=new ArrayList<>();
        public ArrayList<Log> logs=new ArrayList<>();
        public ArrayList<String> unlocked=new ArrayList<>();
        public ArrayList<Reference> references=new ArrayList<>();
        public ArrayList<WeekReport> reports=new ArrayList<>();
        public int dailyLimit=300, breakMinutes=15, reserve=30;
        public State(){for(int i=1;i<=7;i++){DayRule r=new DayRule();r.day=i;r.enabled=i<=5;rules.add(r);}}
    }
    public static class Task {
        public String id=Model.id(), title="", description="", category="Учёба", deadline="", completedAt="", createdAt=now();
        public int difficulty=1,priority=2, estimate=60,minBlock=30,maxBlock=120,dailyMax=0;
        public boolean split=true, completed=false, deleted=false, overduePenalty=false, forceMajeure=false;
        public double basePaid=0;
        public ArrayList<Stage> stages=new ArrayList<>();
    }
    public static class Stage {
        public String id=Model.id(), title="", completedAt="";
        public int estimate=60; public boolean done=false;
    }
    public static class Event {
        public String id=Model.id(),title="", date=LocalDate.now().toString(),start="09:00",end="10:30";
        public boolean weekly=false;
        public ArrayList<String> excluded=new ArrayList<>();
    }
    public static class DayRule {public int day=1,limit=300;public boolean enabled=true;public String start="09:00",end="21:00";}
    public static class Unavailable {public String id=Model.id(),start="",end="",reason="";}
    public static class Interval {public String start="",end="";public Interval(){}public Interval(String s){start=s;}}
    public static class Block {
        public String id=Model.id(),taskId="",stageId="",start="",end="",actualStart="",actualEnd="",status="PLANNED";
        public ArrayList<Interval> intervals=new ArrayList<>();
        public int planned(){return minutes(start,end);}
        public int actual(LocalDateTime now){return intervals.stream().mapToInt(i->minutes(i.start,i.end.isEmpty()?now.toString():i.end)).sum();}
        public boolean active(){return status.equals("RUNNING")||status.equals("PAUSED");}
    }
    public static class Obligation {
        public String id=Model.id(),type="DAILY",kind="",title="",description="",period="",expires="",status="OFFERED",acceptedAt="",taskId="";
        public int xp=20, target=0;
        public ArrayList<String> taskIds=new ArrayList<>(),blockIds=new ArrayList<>();
    }
    public static class Log {public String date=now(),text="",kind="",taskId=""; public double xp=0;public int rep=0;}
    public static class WeekReport {public String week="";public int done=0,late=0,planned=0,actual=0,previousActual=0,repChange=0;public double xp=0;}
    public static class Reference {public String title="",group="",year="",source="",method="";public double hours=0;}
    public static Task task(State s,String id){return s.tasks.stream().filter(t->t.id.equals(id)).findFirst().orElseThrow();}
    public static Stage stage(Task t,String id){return t.stages.stream().filter(x->x.id.equals(id)).findFirst().orElseThrow();}
    public static String name(State s,Block b){Task t=task(s,b.taskId);return t.title+(b.stageId.isEmpty()?"":" / "+t.stages.stream().filter(x->x.id.equals(b.stageId)).map(x->x.title).findFirst().orElse("этап"));}
    public static int level(double xp){int l=1;while(xp>=100+50*(l-1)){xp-=100+50*(l-1);l++;}return l;}
    public static double inLevel(double xp){int l=1;while(xp>=100+50*(l-1)){xp-=100+50*(l-1);l++;}return xp;}
    public static String rank(int l){return l<5?"Новичок":l<10?"Организатор":l<20?"Стратег":l<35?"Эксперт":l<50?"Мастер":"Грандмастер";}
    public static int bonus(int r){return r>=90?10:r>=80?5:r>=60?2:r>50?1:0;}
    public static LocalDate monday(LocalDate d){return d.minusDays(d.getDayOfWeek().getValue()-1);}
    public static String fmt(double v){return Math.abs(v-Math.rint(v))<0.00001?String.format(Locale.ROOT,"%.0f",v):String.format(Locale.ROOT,"%.2f",v);}
}
