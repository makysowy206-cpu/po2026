package pl.chlodnia.simulation;

import pl.chlodnia.model.ZoneId;

import java.util.List;

/**
 * Katalog dyrektyw dostępnych w Księdze. Każda dyrektywa jest osobną podklasą
 * {@link Directive} (polimorfizm {@code applyEffect}).
 */
public final class Directives {

    private Directives() {}

    public static List<Directive> defaultSet() {
        return List.of(
                new PharmaPriority(),
                new OvertimeShifts(),
                new EnergyRationing(),
                new EmergencyHiring(),
                new SpoiledGoodsDisposal()
        );
    }

    /** Rdzeń kieruje nadwyżkę chłodu w pierwszej kolejności do chłodni leków. */
    public static class PharmaPriority extends Directive {
        public static final String ID = "DIR_GDP_PRIORITY";
        public PharmaPriority() {
            super(ID, "Priorytet Farmaceutyczny GDP",
                    "Rdzeń kieruje chłód najpierw do Chłodni Leków. Klienci farmaceutyczni są zadowoleni, reszta magazynu odczuje różnicę.",
                    +6.0, +4.0);
        }
        @Override
        public void applyEffect(SimulationEngine engine) {
            engine.setPriorityZone(ZoneId.PHARMA_COLD);
        }
    }

    /** Technicy pracują szybciej, ale rośnie napięcie w załodze. */
    public static class OvertimeShifts extends Directive {
        public static final String ID = "DIR_OVERTIME";
        public static final double EFFICIENCY = 1.5;
        public OvertimeShifts() {
            super(ID, "Nadgodziny ekip technicznych",
                    "Technicy pracują o 50% szybciej. Zmęczona załoga podnosi poziom Kryzysu.",
                    +2.0, +6.0);
        }
        @Override
        public void applyEffect(SimulationEngine engine) {
            engine.getCrewManager().setEfficiency(EFFICIENCY);
        }
    }

    /** Tańsza energia kosztem limitu mocy Rdzenia. */
    public static class EnergyRationing extends Directive {
        public static final String ID = "DIR_ENERGY_RATIONING";
        public static final int POWER_CAP = 3;
        public static final double PRICE_MULTIPLIER = 0.7;
        public EnergyRationing() {
            super(ID, "Racjonowanie energii",
                    "Moc Rdzenia ograniczona do poziomu 3, energia tańsza o 30%. Sieć się stabilizuje, klienci martwią się o chłód.",
                    -4.0, -6.0);
        }
        @Override
        public void applyEffect(SimulationEngine engine) {
            engine.getMap().getFrostCore().setPowerCap(POWER_CAP);
            engine.setEnergyPriceMultiplier(PRICE_MULTIPLIER);
        }
    }

    /** Dodatkowy technik za jednorazową opłatę. */
    public static class EmergencyHiring extends Directive {
        public static final String ID = "DIR_HIRE_TECH";
        public static final double COST_PLN = 6000.0;
        public EmergencyHiring() {
            super(ID, "Zatrudnienie technika awaryjnego",
                    "Do załogi dołącza 1 technik. Koszt: 6000 PLN.",
                    +1.0, +2.0);
        }
        @Override
        public void applyEffect(SimulationEngine engine) {
            engine.getCrewManager().hireTechnician();
            engine.adjustBudget(-COST_PLN);
        }
    }

    /** Usunięcie zepsutego towaru — mniejsze ryzyko sanitarne. */
    public static class SpoiledGoodsDisposal extends Directive {
        public static final String ID = "DIR_DISPOSAL";
        public static final double COST_PLN = 1500.0;
        public SpoiledGoodsDisposal() {
            super(ID, "Utylizacja zepsutego towaru",
                    "Wszystkie zepsute i niezdatne partie trafiają do utylizacji. Koszt: 1500 PLN.",
                    +4.0, -5.0);
        }
        @Override
        public void applyEffect(SimulationEngine engine) {
            engine.disposeSpoiledProducts();
            engine.adjustBudget(-COST_PLN);
        }
    }
}
