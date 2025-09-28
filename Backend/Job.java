package Backend;
public class Job {
    private String name;
    private int deadline;
    private double profit;
    private int timeSlot; // Assigned time slot (0 means unscheduled)

    public Job(String name, int deadline, double profit) {
        this.name = name;
        this.deadline = deadline;
        this.profit = profit;
        this.timeSlot = 0; // Initially unscheduled
    }

    // Getters
    public String getName() {
        return name;
    }

    public int getDeadline() {
        return deadline;
    }

    public double getProfit() {
        return profit;
    }

    public int getTimeSlot() {
        return timeSlot;
    }

    // Setters
    public void setName(String name) {
        this.name = name;
    }

    public void setDeadline(int deadline) {
        this.deadline = deadline;
    }

    public void setProfit(double profit) {
        this.profit = profit;
    }

    public void setTimeSlot(int timeSlot) {
        this.timeSlot = timeSlot;
    }

    @Override
    public String toString() {
        return String.format("Job{name='%s', deadline=%d, profit=%.2f, timeSlot=%d}", 
                           name, deadline, profit, timeSlot);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Job job = (Job) obj;
        return deadline == job.deadline && 
               Double.compare(job.profit, profit) == 0 && 
               name.equals(job.name);
    }

    @Override
    public int hashCode() {
        return name.hashCode() + Integer.hashCode(deadline) + Double.hashCode(profit);
    }
}