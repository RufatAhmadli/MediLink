package az.healthtrail.records.result;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Where lab-service's outbox delivers published results. Private network only: the gateway has no route to
 * {@code /internal}. Answers 201 for a new result and 200 for one it already has, so lab marks both as sent.
 */
@RestController
@RequestMapping("/internal/lab-results")
@RequiredArgsConstructor
public class InternalLabResultController {

    private final LabResultInbox inbox;

    @PostMapping
    public ResponseEntity<Void> receive(@Valid @RequestBody LabResultMessage message,
                                        @RequestHeader("X-Event-Id") @NotBlank String eventId) {
        return ResponseEntity.status(inbox.receive(message, eventId) ? HttpStatus.CREATED : HttpStatus.OK).build();
    }
}
