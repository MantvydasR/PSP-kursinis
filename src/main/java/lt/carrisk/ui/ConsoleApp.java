package lt.carrisk.ui;

import lt.carrisk.domain.Car;
import lt.carrisk.domain.CarEvaluation;
import lt.carrisk.domain.Defect;
import lt.carrisk.domain.DefectCategory;
import lt.carrisk.domain.DefectSeverity;
import lt.carrisk.domain.InvalidCarDataException;
import lt.carrisk.domain.RiskAssessment;
import lt.carrisk.domain.ServiceHistory;
import lt.carrisk.repository.InMemoryEvaluationRepository;
import lt.carrisk.rules.AgeRule;
import lt.carrisk.rules.DefectRule;
import lt.carrisk.rules.MileageRule;
import lt.carrisk.rules.ServiceHistoryRule;
import lt.carrisk.service.CarDataValidator;
import lt.carrisk.service.CarEvaluationService;
import lt.carrisk.service.EvaluationNotFoundException;
import lt.carrisk.service.RiskAssessmentService;
import lt.carrisk.tenant.Tenant;
import lt.carrisk.tenant.TenantRegistry;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class ConsoleApp {

    private final CarEvaluationService service;
    private final Scanner scanner = new Scanner(System.in);
    private Tenant currentTenant;

    public ConsoleApp(CarEvaluationService service) {
        this.service = service;
    }

    public static void main(String[] args) {
        Clock clock = Clock.systemDefaultZone();
        RiskAssessmentService assessmentService = new RiskAssessmentService(
                new CarDataValidator(clock),
                List.of(new MileageRule(), new AgeRule(clock), new ServiceHistoryRule(), new DefectRule()));
        CarEvaluationService service = new CarEvaluationService(
                assessmentService, new InMemoryEvaluationRepository(), clock);

        SampleDataLoader.load(service);
        new ConsoleApp(service).run();
    }

    private void run() {
        System.out.println("=== Naudoto automobilio pirkimo rizikos vertinimas ===");
        selectTenant();

        while (true) {
            printMenu();
            switch (scanner.nextLine().trim()) {
                case "1" -> evaluateNewCar();
                case "2" -> listEvaluations();
                case "3" -> showEvaluation();
                case "4" -> deleteEvaluation();
                case "5" -> selectTenant();
                case "0" -> {
                    System.out.println("Viso gero!");
                    return;
                }
                default -> System.out.println("Nežinomas pasirinkimas.");
            }
        }
    }

    private void printMenu() {
        System.out.println();
        System.out.println("Klientas: " + currentTenant.name());
        System.out.println("1 - Įvertinti naują automobilį");
        System.out.println("2 - Mano vertinimų sąrašas");
        System.out.println("3 - Peržiūrėti vertinimą pagal ID");
        System.out.println("4 - Ištrinti vertinimą pagal ID");
        System.out.println("5 - Pakeisti klientą");
        System.out.println("0 - Išeiti");
        System.out.print("> ");
    }

    private void selectTenant() {
        List<Tenant> tenants = TenantRegistry.all();
        System.out.println("Pasirinkite klientą:");
        for (int i = 0; i < tenants.size(); i++) {
            System.out.println((i + 1) + " - " + tenants.get(i).name());
        }
        int choice = readIntInRange("> ", 1, tenants.size());
        currentTenant = tenants.get(choice - 1);
    }

    private void evaluateNewCar() {
        System.out.println("Įveskite automobilio duomenis:");
        String make = readLine("Markė: ");
        String model = readLine("Modelis: ");
        Integer year = readOptionalInt("Pagaminimo metai: ");
        Integer mileage = readOptionalInt("Rida (km): ");
        Double price = readOptionalDouble("Kaina (EUR): ");
        ServiceHistory history = readServiceHistory();
        List<Defect> defects = readDefects();

        Car car = new Car(make, model, year, mileage, price, history, defects);
        try {
            CarEvaluation evaluation = service.evaluateAndSave(currentTenant.id(), car);
            System.out.println("Vertinimas išsaugotas (ID " + evaluation.id() + ").");
            printAssessment(evaluation.assessment());
        } catch (InvalidCarDataException e) {
            System.out.println("Vertinimas neatliktas. Klaidos:");
            e.errors().forEach(error -> System.out.println("  - " + error));
        }
    }

    private void listEvaluations() {
        List<CarEvaluation> evaluations = service.listEvaluations(currentTenant.id());
        if (evaluations.isEmpty()) {
            System.out.println("Vertinimų nėra.");
            return;
        }
        evaluations.forEach(e -> System.out.printf("ID: %d | %-30s | balas: %d | rizika: %s%n",
                e.id(), e.car().displayName(), e.assessment().score(), e.assessment().level().label()));
    }

    private void showEvaluation() {
        long id = readIntInRange("Vertinimo ID: ", 1, Integer.MAX_VALUE);
        try {
            CarEvaluation evaluation = service.getEvaluation(currentTenant.id(), id);
            System.out.println(evaluation.car().displayName() + ", " + evaluation.car().mileageKm() + " km");
            printAssessment(evaluation.assessment());
        } catch (EvaluationNotFoundException e) {
            System.out.println(e.getMessage());
        }
    }

    private void deleteEvaluation() {
        long id = readIntInRange("Vertinimo ID: ", 1, Integer.MAX_VALUE);
        try {
            service.deleteEvaluation(currentTenant.id(), id);
            System.out.println("Vertinimas #" + id + " ištrintas.");
        } catch (EvaluationNotFoundException e) {
            System.out.println(e.getMessage());
        }
    }

    private void printAssessment(RiskAssessment assessment) {
        System.out.println("Rizikos balas: " + assessment.score());
        System.out.println("Rizikos lygis: " + assessment.level().label());
        if (assessment.reasons().isEmpty()) {
            System.out.println("Reikšmingų rizikų nenustatyta.");
        } else {
            System.out.println("Priežastys:");
            assessment.reasons().forEach(reason -> System.out.println("  - " + reason));
        }
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    private Integer readOptionalInt(String prompt) {
        String input = readLine(prompt);
        try {
            return input.isEmpty() ? null : Integer.parseInt(input);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Double readOptionalDouble(String prompt) {
        String input = readLine(prompt).replace(',', '.');
        try {
            return input.isEmpty() ? null : Double.parseDouble(input);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private int readIntInRange(String prompt, int min, int max) {
        while (true) {
            Integer value = readOptionalInt(prompt);
            if (value != null && value >= min && value <= max) {
                return value;
            }
            System.out.println("Įveskite skaičių nuo " + min + " iki " + max + ".");
        }
    }

    private ServiceHistory readServiceHistory() {
        ServiceHistory[] options = ServiceHistory.values();
        System.out.println("Serviso istorija:");
        for (int i = 0; i < options.length; i++) {
            System.out.println("  " + (i + 1) + " - " + options[i].label());
        }
        return options[readIntInRange("> ", 1, options.length) - 1];
    }

    private List<Defect> readDefects() {
        System.out.println("Defektai pagal kategorijas:");
        System.out.println("  0 - nėra");
        for (DefectSeverity severity : DefectSeverity.values()) {
            System.out.println("  " + severity.level() + " - " + severity.label() + " (" + severity.description() + ")");
        }

        List<Defect> defects = new ArrayList<>();
        for (DefectCategory category : DefectCategory.values()) {
            int level = readIntInRange("  " + category.label() + ": ", 0, DefectSeverity.values().length);
            if (level > 0) {
                defects.add(new Defect(category, DefectSeverity.fromLevel(level)));
            }
        }
        return defects;
    }
}