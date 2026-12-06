package pl.chlodnia.service;

import pl.chlodnia.model.EventSeverity;
import pl.chlodnia.model.WarehouseEvent;
import pl.chlodnia.model.WarehouseEventType;
import pl.chlodnia.model.ZoneId;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

/**
 * Serwis zarządzający historią zdarzeń i aktywnych alarmów chłodni.
 * Przechowuje ograniczoną liczbę wpisów, zapewniając thread-safety
 * oraz zaawansowane filtrowanie dla panelu audytowego.
 */
public class EventHistoryService {

    public static final int MAX_HISTORY_CAPACITY = 150;
    private final List<WarehouseEvent> events = new CopyOnWriteArrayList<>();

    /**
     * Rejestruje nowe zdarzenie, dbając o nieprzekraczanie maksymalnego limitu pamięci.
     */
    public synchronized void addEvent(WarehouseEvent event) {
        events.add(0, event); // Najnowsze na początku listy
        while (events.size() > MAX_HISTORY_CAPACITY) {
            events.remove(events.size() - 1);
        }
    }

    /**
     * Oznacza aktywne zdarzenie danego typu w danej strefie jako rozwiązane.
     */
    public synchronized void resolveMatchingEvent(WarehouseEventType type, ZoneId zoneId) {
        for (WarehouseEvent evt : events) {
            if (evt.isActive() && evt.getType() == type && (zoneId == null || evt.getZoneId() == zoneId)) {
                evt.resolve();
            }
        }
    }

    public synchronized void acknowledgeEvent(String eventId) {
        for (WarehouseEvent evt : events) {
            if (evt.getId().equals(eventId)) {
                evt.acknowledge();
                break;
            }
        }
    }

    public List<WarehouseEvent> getAllEvents() {
        return Collections.unmodifiableList(events);
    }

    public List<WarehouseEvent> getActiveEvents() {
        return events.stream()
                .filter(WarehouseEvent::isActive)
                .collect(Collectors.toList());
    }

    public int getActiveAlarmCount() {
        int count = 0;
        for (WarehouseEvent evt : events) {
            if (evt.isActive() && (evt.getSeverity() == EventSeverity.WARNING ||
                                   evt.getSeverity() == EventSeverity.CRITICAL ||
                                   evt.getSeverity() == EventSeverity.EMERGENCY)) {
                count++;
            }
        }
        return count;
    }

    public double getTotalPenalties() {
        double sum = 0.0;
        for (WarehouseEvent evt : events) {
            sum += evt.getPenaltyAccumulated();
        }
        return sum;
    }

    /**
     * Wielokryterialne filtrowanie historii zdarzeń.
     */
    public List<WarehouseEvent> filterEvents(EventSeverity severity, ZoneId zoneId,
                                            WarehouseEventType type, Boolean activeOnly, String search) {
        return events.stream()
                .filter(e -> severity == null || e.getSeverity() == severity)
                .filter(e -> zoneId == null || e.getZoneId() == zoneId)
                .filter(e -> type == null || e.getType() == type)
                .filter(e -> activeOnly == null || !activeOnly || e.isActive())
                .filter(e -> {
                    if (search == null || search.trim().isEmpty()) return true;
                    String s = search.toLowerCase();
                    return e.getTitle().toLowerCase().contains(s) ||
                           e.getDescription().toLowerCase().contains(s) ||
                           (e.getTargetObjectId() != null && e.getTargetObjectId().toLowerCase().contains(s));
                })
                .collect(Collectors.toList());
    }

    public WarehouseEvent getEventById(String id) {
        for (WarehouseEvent evt : events) {
            if (evt.getId().equals(id)) return evt;
        }
        return null;
    }

    public void clear() {
        events.clear();
    }
}
