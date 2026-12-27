package quest;





public interface PlanningStrategy {

    String name();


    long score(PlanningContext context);
}
