package lt.carrisk.domain;

public record InspectionDetails(String clientName, String vehicleId, String notes, String inspectorName) {

    public static final InspectionDetails EMPTY = new InspectionDetails("", "", "", "");

    public InspectionDetails {
        clientName = clean(clientName);
        vehicleId = clean(vehicleId);
        notes = clean(notes);
        inspectorName = clean(inspectorName);
    }

    private static String clean(String text) {
        return text == null ? "" : text.trim();
    }
}
