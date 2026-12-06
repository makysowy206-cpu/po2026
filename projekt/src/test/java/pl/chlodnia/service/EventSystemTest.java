package pl.chlodnia.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.chlodnia.model.*;
import pl.chlodnia.simulation.SimulationEngine;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class EventSystemTest {

    private WarehouseMap map;
    private EventHistoryService historyService;
    private SimulationEngine engine;

    @BeforeEach
    public void setUp() {
        map = new WarehouseMap();
        historyService = new EventHistoryService();
        engine = new SimulationEngine(map, historyService);
    }

    @Test
    @DisplayName("Pozostawienie otwartej śluzy powyżej 30s generuje zdarzenie DOOR_OPEN_TOO_LONG, a zamknięcie je rozwiązuje")
    public void testEventGenerationOnDoorOpenTooLong() {
        StorageZone freezer = map.getZoneById(ZoneId.FREEZER);
        Door door = freezer.getDoors().get(0);

        door.setOpen(true);

        // Krok 1: 15 sekund otwarcia - brak alarmu (jeszcze w normie)
        engine.advanceSimulation(15.0);
        assertFalse(door.getOpenDurationSeconds() >= 30.0);
        assertTrue(historyService.filterEvents(null, null, WarehouseEventType.DOOR_OPEN_TOO_LONG, true, null).isEmpty());

        // Krok 2: kolejne 20 sekund (łącznie 35s) - wygenerowanie alarmu
        engine.advanceSimulation(20.0);
        assertTrue(door.getOpenDurationSeconds() >= 30.0);

        List<WarehouseEvent> doorEvents = historyService.filterEvents(null, null, WarehouseEventType.DOOR_OPEN_TOO_LONG, true, null);
        assertEquals(1, doorEvents.size(), "Powinno powstać dokładnie jedno aktywne zdarzenie otwartej śluzy");

        // Krok 3: Zamknięcie śluzy
        door.setOpen(false);
        engine.advanceSimulation(1.0);

        assertFalse(doorEvents.get(0).isActive(), "Po zamknięciu drzwi poprzedni alarm powinien zostać rozwiązany");
        List<WarehouseEvent> securedEvents = historyService.filterEvents(null, null, WarehouseEventType.DOOR_SECURED, null, null);
        assertEquals(1, securedEvents.size(), "Powinno zostać zarejestrowane zdarzenie uszczelnienia śluzy");
    }

    @Test
    @DisplayName("Brak duplikowania tego samego alarmu w kolejnych krokach symulacji")
    public void testNoDuplicateAlarmSpam() {
        StorageZone deep = map.getZoneById(ZoneId.DEEP_FREEZE);
        CoolingUnit chiller = deep.getCoolingUnits().get(0);

        // Wywołanie awarii agregatu
        chiller.setDeviceStatus(DeviceStatus.DAMAGED);

        // Wykonujemy 10 kroków symulacji
        for (int i = 0; i < 10; i++) {
            engine.advanceSimulation(5.0);
        }

        List<WarehouseEvent> failures = historyService.filterEvents(null, null, WarehouseEventType.COOLING_UNIT_FAILURE, true, null);
        assertEquals(1, failures.size(), "Nawet po 10 cyklach symulacji awaria agregatu musi figurować jako 1 aktywny alarm");
    }

    @Test
    @DisplayName("Ignorowanie alarmu nalicza straty finansowe i uszczupla budżet")
    public void testConsequencesOfIgnoringAlarms() {
        double initialBudget = engine.getBudget();

        StorageZone pharma = map.getZoneById(ZoneId.PHARMA_COLD);
        CoolingUnit unit = pharma.getCoolingUnits().get(0);
        unit.setDeviceStatus(DeviceStatus.DAMAGED); // Awaria krytyczna agregatu

        // Czas upływa bez reakcji gracza (60 sekund)
        engine.advanceSimulation(60.0);

        assertTrue(engine.getTotalLosses() > 0.0, "Trwający alarm powinien generować straty finansowe");
        assertTrue(engine.getBudget() < initialBudget, "Budżet powinien zostać uszczuplony o naliczone kary");

        WarehouseEvent failureEvt = historyService.filterEvents(null, null, WarehouseEventType.COOLING_UNIT_FAILURE, true, null).get(0);
        assertTrue(failureEvt.getPenaltyAccumulated() > 0.0);
    }

    @Test
    @DisplayName("Potwierdzenie alarmu przez gracza zmienia status acknowledged")
    public void testEventAcknowledgmentAndPlayerReaction() {
        WarehouseEvent evt = new WarehouseEvent(
                "TEST-01", WarehouseEventType.TEMPERATURE_OUT_OF_BOUNDS, EventSeverity.WARNING,
                1, "10:00:00", ZoneId.FOOD_COLD, null, "Test", "Test desc"
        );
        historyService.addEvent(evt);

        assertFalse(evt.isAcknowledged());
        historyService.acknowledgeEvent("TEST-01");
        assertTrue(evt.isAcknowledged(), "Po reakcji gracza status zdarzenia powinien zostać oznaczony jako potwierdzony");
    }

    @Test
    @DisplayName("Filtrowanie wielokryterialne i limit pamięci historii zdarzeń (MAX_HISTORY_CAPACITY)")
    public void testEventHistoryFilteringAndCapacityLimit() {
        historyService.clear();

        // Dodanie 200 zdarzeń
        for (int i = 0; i < 200; i++) {
            EventSeverity sev = (i % 2 == 0) ? EventSeverity.INFO : EventSeverity.CRITICAL;
            ZoneId z = (i % 3 == 0) ? ZoneId.FREEZER : ZoneId.PHARMA_COLD;
            WarehouseEvent e = new WarehouseEvent("E-" + i, WarehouseEventType.TEMPERATURE_OUT_OF_BOUNDS, sev,
                    1, "12:00:00", z, null, "Zdarzenie " + i, "Opis " + i);
            historyService.addEvent(e);
        }

        // Sprawdzenie ograniczenia rozmiaru
        assertEquals(EventHistoryService.MAX_HISTORY_CAPACITY, historyService.getAllEvents().size(),
                "Historia zdarzeń nie może przekroczyć ustalonego limitu 150 wpisów");

        // Sprawdzenie filtrowania po ważności
        List<WarehouseEvent> criticals = historyService.filterEvents(EventSeverity.CRITICAL, null, null, null, null);
        assertFalse(criticals.isEmpty());
        for (WarehouseEvent e : criticals) {
            assertEquals(EventSeverity.CRITICAL, e.getSeverity());
        }

        // Sprawdzenie filtrowania po strefie
        List<WarehouseEvent> freezerEvents = historyService.filterEvents(null, ZoneId.FREEZER, null, null, null);
        assertFalse(freezerEvents.isEmpty());
        for (WarehouseEvent e : freezerEvents) {
            assertEquals(ZoneId.FREEZER, e.getZoneId());
        }
    }
}
