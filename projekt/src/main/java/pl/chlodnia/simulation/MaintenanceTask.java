package pl.chlodnia.simulation;

import pl.chlodnia.model.TaskType;
import pl.chlodnia.model.ZoneId;

/**
 * Bazowe zadanie serwisowe FROSTNET. Gracz może je wykonać ręcznie (mini-gra)
 * albo wysłać technika z {@link CrewManager}, który postępuje z pracą w czasie.
 * <p>
 * Wzorzec Metoda Szablonowa: {@link #resolveManually()} i {@link #advanceByCrew(double, double)}
 * są wspólne, a konkretną naprawę wykonuje {@link #applyFix()} w podklasie.
 */
public abstract class MaintenanceTask {

    private final String id;
    private final TaskType type;
    private final ZoneId zoneId;
    private final String targetObjectId;
    private double progress;          // 0.0 – 1.0
    private boolean assignedToCrew;
    private boolean completed;
    private boolean cancelled;
    private String relatedEventId;    // zdarzenie zamykane po wykonaniu taska

    protected MaintenanceTask(String id, TaskType type, ZoneId zoneId, String targetObjectId) {
        this.id = id;
        this.type = type;
        this.zoneId = zoneId;
        this.targetObjectId = targetObjectId;
    }

    /** Natychmiastowe wykonanie przez gracza (po zaliczeniu mini-gry). */
    public final void resolveManually() {
        if (!isOpen()) {
            return;
        }
        complete();
    }

    /**
     * Postęp pracy technika.
     *
     * @param deltaSeconds krok czasowy
     * @param speedFactor  mnożnik wydajności ekipy (np. 1.5 przy nadgodzinach)
     * @return true, jeśli task został właśnie ukończony
     */
    public boolean advanceByCrew(double deltaSeconds, double speedFactor) {
        if (!assignedToCrew || !isOpen() || deltaSeconds <= 0) {
            return false;
        }
        progress = Math.min(1.0, progress + deltaSeconds * speedFactor / type.getCrewDurationSeconds());
        if (progress >= 1.0) {
            complete();
            return true;
        }
        return false;
    }

    private void complete() {
        applyFix();
        progress = 1.0;
        completed = true;
    }

    /** Anulowanie taska, gdy problem zniknął w inny sposób (np. gracz sam zamknął drzwi). */
    public void cancel() {
        if (!completed) {
            cancelled = true;
        }
    }

    /** Właściwa naprawa obiektu docelowego. */
    protected abstract void applyFix();

    /** Czy usterka, której dotyczy task, nadal występuje. */
    public abstract boolean isProblemPresent();

    /** Opis dla panelu inspektora / mini-gry. */
    public abstract String getDescription();

    public boolean isOpen() { return !completed && !cancelled; }
    public String getId() { return id; }
    public TaskType getType() { return type; }
    public ZoneId getZoneId() { return zoneId; }
    public String getTargetObjectId() { return targetObjectId; }
    public double getProgress() { return progress; }
    public boolean isAssignedToCrew() { return assignedToCrew; }
    void setAssignedToCrew(boolean assignedToCrew) { this.assignedToCrew = assignedToCrew; }
    public boolean isCompleted() { return completed; }
    public boolean isCancelled() { return cancelled; }
    public String getRelatedEventId() { return relatedEventId; }
    public void setRelatedEventId(String relatedEventId) { this.relatedEventId = relatedEventId; }

    @Override
    public String toString() {
        return String.format("%s %s [%s] %.0f%%", type.getIcon(), type.getLabel(), targetObjectId, progress * 100);
    }
}
