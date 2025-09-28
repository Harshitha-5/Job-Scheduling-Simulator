package Backend;
import java.util.*;

/**
 * JobScheduler implements the Greedy Algorithm for Job Scheduling
 * 
 * Algorithm:
 * 1. Sort jobs by profit in descending order
 * 2. For each job, assign it to the latest available time slot within its deadline
 * 3. Calculate total profit from scheduled jobs
 */
public class JobScheduler {
    
    /**
     * Schedule jobs using greedy algorithm
     * @param jobs List of jobs to schedule
     * @return SchedulingResult containing scheduled and unscheduled jobs with total profit
     */
    public static SchedulingResult scheduleJobs(List<Job> jobs) {
        if (jobs == null || jobs.isEmpty()) {
            return new SchedulingResult(new ArrayList<>(), new ArrayList<>(), 0.0);
        }

        // Create copies of jobs to avoid modifying original list
        List<Job> jobsCopy = new ArrayList<>();
        for (Job job : jobs) {
            jobsCopy.add(new Job(job.getName(), job.getDeadline(), job.getProfit()));
        }

        // Step 1: Sort jobs by profit in descending order
        Collections.sort(jobsCopy, (a, b) -> Double.compare(b.getProfit(), a.getProfit()));

        // Find maximum deadline to determine time slots needed
        int maxDeadline = jobsCopy.stream()
                                 .mapToInt(Job::getDeadline)
                                 .max()
                                 .orElse(0);

        // Step 2: Create time slot array (1-indexed, 0 means empty)
        boolean[] timeSlots = new boolean[maxDeadline + 1];
        List<Job> scheduledJobs = new ArrayList<>();
        List<Job> unscheduledJobs = new ArrayList<>();
        double totalProfit = 0.0;

        // Step 3: For each job, try to assign to latest available slot within deadline
        for (Job job : jobsCopy) {
            boolean scheduled = false;
            
            // Try to schedule from latest possible slot down to slot 1
            for (int slot = Math.min(job.getDeadline(), maxDeadline); slot >= 1; slot--) {
                if (!timeSlots[slot]) {
                    // Slot is available
                    timeSlots[slot] = true;
                    job.setTimeSlot(slot);
                    scheduledJobs.add(job);
                    totalProfit += job.getProfit();
                    scheduled = true;
                    break;
                }
            }
            
            if (!scheduled) {
                unscheduledJobs.add(job);
            }
        }

        // Sort scheduled jobs by time slot for better presentation
        Collections.sort(scheduledJobs, (a, b) -> Integer.compare(a.getTimeSlot(), b.getTimeSlot()));

        return new SchedulingResult(scheduledJobs, unscheduledJobs, totalProfit);
    }

    /**
     * Validate job input data
     * @param jobs List of jobs to validate
     * @throws IllegalArgumentException if validation fails
     */
    public static void validateJobs(List<Job> jobs) throws IllegalArgumentException {
        if (jobs == null) {
            throw new IllegalArgumentException("Jobs list cannot be null");
        }

        Set<String> jobNames = new HashSet<>();
        
        for (int i = 0; i < jobs.size(); i++) {
            Job job = jobs.get(i);
            
            if (job == null) {
                throw new IllegalArgumentException("Job at index " + i + " is null");
            }
            
            if (job.getName() == null || job.getName().trim().isEmpty()) {
                throw new IllegalArgumentException("Job at index " + i + " has invalid name");
            }
            
            if (job.getDeadline() < 1) {
                throw new IllegalArgumentException("Job '" + job.getName() + "' has invalid deadline: " + job.getDeadline());
            }
            
            if (job.getProfit() < 0) {
                throw new IllegalArgumentException("Job '" + job.getName() + "' has negative profit: " + job.getProfit());
            }
            
            // Check for duplicate names
            String normalizedName = job.getName().trim().toLowerCase();
            if (jobNames.contains(normalizedName)) {
                throw new IllegalArgumentException("Duplicate job name: " + job.getName());
            }
            jobNames.add(normalizedName);
        }
    }

    /**
     * Result class to hold scheduling results
     */
    public static class SchedulingResult {
        private final List<Job> scheduledJobs;
        private final List<Job> unscheduledJobs;
        private final double totalProfit;

        public SchedulingResult(List<Job> scheduledJobs, List<Job> unscheduledJobs, double totalProfit) {
            this.scheduledJobs = scheduledJobs;
            this.unscheduledJobs = unscheduledJobs;
            this.totalProfit = totalProfit;
        }

        public List<Job> getScheduledJobs() {
            return scheduledJobs;
        }

        public List<Job> getUnscheduledJobs() {
            return unscheduledJobs;
        }

        public double getTotalProfit() {
            return totalProfit;
        }

        @Override
        public String toString() {
            return String.format("SchedulingResult{scheduledJobs=%d, unscheduledJobs=%d, totalProfit=%.2f}", 
                               scheduledJobs.size(), unscheduledJobs.size(), totalProfit);
        }
    }
}