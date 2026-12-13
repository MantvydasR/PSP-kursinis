package lt.carrisk.service;

import lt.carrisk.domain.Car;
import lt.carrisk.domain.CarEvaluation;
import lt.carrisk.domain.Defect;
import lt.carrisk.domain.InspectionDetails;
import lt.carrisk.domain.RiskAssessment;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class ReportGenerator {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String NOT_SPECIFIED = "–";
    private static final String NL = "\r\n";

    public String generate(CarEvaluation evaluation, String organizationName) {
        Car car = evaluation.car();
        RiskAssessment assessment = evaluation.assessment();
        InspectionDetails details = evaluation.details();

        StringBuilder text = new StringBuilder();
        text.append("AUTOMOBILIO PIRKIMO RIZIKOS VERTINIMO ATASKAITA").append(NL);
        text.append("===============================================").append(NL);
        line(text, "Ataskaitos Nr.", String.valueOf(evaluation.id()));
        line(text, "Organizacija", organizationName);
        line(text, "Vertintojas", details.inspectorName());
        line(text, "Data", evaluation.createdAt().format(DATE_FORMAT));
        line(text, "Klientas", details.clientName());
        line(text, "Valst. Nr. / VIN", details.vehicleId());

        section(text, "AUTOMOBILIS");
        line(text, "Markė ir modelis", car.make() + " " + car.model());
        line(text, "Pagaminimo metai", String.valueOf(car.year()));
        line(text, "Rida", car.mileageKm() + " km");
        line(text, "Kaina", car.priceEur() == null ? null : String.format(Locale.ROOT, "%.2f EUR", car.priceEur()));
        line(text, "Serviso istorija", car.serviceHistory().label());
        line(text, "Defektai", car.defects().isEmpty() ? "nenustatyta"
                : car.defects().stream().map(Defect::describe).collect(Collectors.joining(", ")));

        section(text, "REZULTATAS");
        line(text, "Rizikos balas", assessment.score() + " tšk.");
        line(text, "Rizikos lygis", assessment.level().label().toUpperCase(Locale.forLanguageTag("lt")));

        numberedList(text, "Priežastys", assessment.reasons(), "reikšmingų rizikų nenustatyta");
        numberedList(text, "Rekomendacijos", assessment.recommendations(), "papildomų patikrinimų nereikia");

        text.append(NL).append("Vertintojo pastabos:").append(NL);
        text.append("  ").append(details.notes().isEmpty() ? NOT_SPECIFIED : details.notes()).append(NL);

        text.append(NL).append("Vertinimas atliktas pagal organizacijos \"").append(organizationName)
                .append("\" taisykles ir apžiūros metu nustatytus duomenis.").append(NL)
                .append("Tai nėra privalomosios techninės apžiūros išvada.").append(NL);
        return text.toString();
    }

    private static void section(StringBuilder text, String title) {
        text.append(NL).append(title).append(NL).append("-".repeat(title.length())).append(NL);
    }

    private static void line(StringBuilder text, String label, String value) {
        String shown = value == null || value.isBlank() ? NOT_SPECIFIED : value;
        text.append(String.format("%-18s %s", label + ":", shown)).append(NL);
    }

    private static void numberedList(StringBuilder text, String title, List<String> items, String whenEmpty) {
        text.append(NL).append(title).append(":").append(NL);
        if (items.isEmpty()) {
            text.append("  ").append(whenEmpty).append(NL);
            return;
        }
        for (int i = 0; i < items.size(); i++) {
            text.append("  ").append(i + 1).append(". ").append(items.get(i)).append(NL);
        }
    }
}
