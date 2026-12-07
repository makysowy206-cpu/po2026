package pl.chlodnia.simulation;

import pl.chlodnia.model.TaskType;

import java.util.ArrayList;
import java.util.List;

/**
 * Zarządza ekipą techników i listą otwartych tasków serwisowych.
 * Jeden technik realizuje jeden task; po ukończeniu wraca do puli dostępnych.
 */
public class CrewManager {

    public static final int DEFAULT_TECHNICIANS = 4;

    private int totalTechnicians;
    private int availableTechnicians;
    private double efficiency = 1.0;
    private final List<MaintenanceTask> activeTasks = new ArrayList<>();

    public CrewManager() {
        this(DEFAULT_TECHNICIANS);
    }

    public CrewManager(int technicians) {
        if (technicians < 0) {
            throw new IllegalArgumentException("Liczba techników nie może być ujemna");
        }
        this.totalTechnicians = technicians;
        this.availableTechnicians = technicians;
    }

    public synchronized void addTask(MaintenanceTask task) {
        activeTasks.add(task);
    }

    /** Czy istnieje już otwarty task danego typu dla obiektu (zapobiega duplikatom). */
    public synchronized boolean hasOpenTask(TaskType type, String targetObjectId) {
        return findOpenTask(type, targetObjectId) != null;
    }

    public synchronized MaintenanceTask findOpenTask(TaskType type, String targetObjectId) {
        for (MaintenanceTask t : activeTasks) {
            if (t.isOpen() && t.getType() == type && t.getTargetObjectId().equals(targetObjectId)) {
                return t;
            }
        }
        return null;
    }

    /** Wysyła wolnego technika do taska. */
    public synchronized boolean assignCrewToTask(MaintenanceTask task) {
        if (task == null || !task.isOpen() || task.isAssignedToCrew()
                || availableTechnicians <= 0 || !activeTasks.contains(task)) {
            return false;
        }
        availableTechnicians--;
        task.setAssignedToCrew(true);
        return true;
    }

    /** Ręczne wykonanie taska przez gracza; zwalnia technika, jeśli był przydzielony. */
    public synchronized boolean resolveManually(MaintenanceTask task) {
        if (task == null || !task.isOpen()) {
            return false;
        }
        task.resolveManually();
        release(task);
        return true;
    }

    /**
     * Postęp prac techników. Taski, których problem zniknął sam, są anulowane.
     *
     * @return taski ukończone przez ekipę w tym takcie
     */
    public synchronized List<MaintenanceTask> updateTasks(double deltaSeconds, double speedMultiplier) {
        List<MaintenanceTask> finished = new ArrayList<>();
        for (MaintenanceTask task : new ArrayList<>(activeTasks)) {
            if (!task.isOpen()) {
                release(task);
                continue;
            }
            if (!task.isProblemPresent()) {
                task.cancel();
                release(task);
                continue;
            }
            if (task.advanceByCrew(deltaSeconds, efficiency * speedMultiplier)) {
                finished.add(task);
                release(task);
            }
        }
        return finished;
    }

    private void release(MaintenanceTask task) {
        if (activeTasks.remove(task) && task.isAssignedToCrew()) {
            availableTechnicians = Math.min(totalTechnicians, availableTechnicians + 1);
        }
    }

    /** Ustawia skład załogi na starcie gry (gdy nie ma jeszcze przydzielonych tasków). */
    public synchronized void resetTeam(int technicians) {
        if (technicians < 0) throw new IllegalArgumentException("Liczba techników nie może być ujemna");
        int busy = totalTechnicians - availableTechnicians;
        totalTechnicians = Math.max(technicians, busy);
        availableTechnicians = totalTechnicians - busy;
    }

    public synchronized void hireTechnician() {
        totalTechnicians++;
        availableTechnicians++;
    }

    public synchronized List<MaintenanceTask> getActiveTasks() { return new ArrayList<>(activeTasks); }
    public synchronized int getTotalTechnicians() { return totalTechnicians; }
    public synchronized int getAvailableTechnicians() { return availableTechnicians; }
    public synchronized double getEfficiency() { return efficiency; }
    public synchronized void setEfficiency(double efficiency) { this.efficiency = Math.max(0.1, efficiency); }
}
