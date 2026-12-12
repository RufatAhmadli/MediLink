package az.healthtrail.shared.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

/** Thrown when a requested record does not exist. Spring turns it into a 404 ProblemDetail response. */
public class NotFoundException extends ErrorResponseException {

    public NotFoundException(String what, String id) {
        super(HttpStatus.NOT_FOUND, ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND,
                "%s '%s' was not found".formatted(what, id)), null);
    }
}
