package az.healthtrail.identity.account;

import org.jspecify.annotations.Nullable;

/**
 * The person behind a login, whatever their role.
 *
 * @param id             patient, practitioner or lab staff id ({@code pt-…}, {@code pr-…}, {@code ls-…})
 * @param organizationId the clinic of a doctor or the lab of lab staff; empty for patients
 */
public record Person(String id, String name, @Nullable String organizationId) {
}
