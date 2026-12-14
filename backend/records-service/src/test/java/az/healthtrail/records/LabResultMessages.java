package az.healthtrail.records;

/** Test messages in the same JSON lab-service's outbox sends (its LabResultMessage). */
public final class LabResultMessages {

    private LabResultMessages() {
    }

    /** HbA1c 7.2 (HIGH) and glucose 5.1 (NORMAL) from Nur Lab, issued 2026-12-14T08:30:00.123Z. */
    public static String message(String reportId, String patientId) {
        return """
                {"reportId":"%s","patientId":"%s","labId":"lab-nur","performerId":"ls-nur",
                 "performerName":"Sabina Guliyeva","testIds":["hba1c","glucose"],"issuedAt":"2026-12-14T08:30:00.123Z",
                 "observations":[
                   {"loinc":"4548-4","name":"HbA1c (glycated hemoglobin)","value":7.2,"unit":"%%","refLow":4.0,"refHigh":5.6,"interpretation":"HIGH"},
                   {"loinc":"2345-7","name":"Glucose, fasting","value":5.1,"unit":"mmol/L","refLow":3.9,"refHigh":5.5,"interpretation":"NORMAL"}],
                 "signature":"c2lnbmF0dXJl","signingKeyId":"a1b2c3d4e5f60718"}""".formatted(reportId, patientId);
    }
}
