package com.creditsandpayments.credits.controller;

import com.creditsandpayments.credits.controller.request.SubmitCreditApplicationRequest;
import com.creditsandpayments.credits.controller.request.UpdateTermsRequest;
import com.creditsandpayments.credits.controller.response.CreditApplicationResponse;
import com.creditsandpayments.credits.model.CreditApplication;
import com.creditsandpayments.credits.service.CreditApplicationService;
import com.creditsandpayments.credits.service.exception.ApplicationVersionMismatchException;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Credit application API.
 *
 * <p>Every response that returns an application carries its version as the {@code ETag}.
 * Changes that depend on what the client read (approve, reject, new terms) require that
 * {@code ETag} back in {@code If-Match}; cancelling does not.</p>
 */
@RestController
@RequestMapping("/credits/applications")
public class CreditApplicationController {

    private final CreditApplicationService service;

    public CreditApplicationController(CreditApplicationService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<CreditApplicationResponse> submit(
            @Valid @RequestBody SubmitCreditApplicationRequest request) {
        CreditApplication application = service.submit(
                request.customerId(), request.amount(), request.termMonths());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(application.id())
                .toUri();
        return ResponseEntity.created(location)
                .eTag(eTagOf(application))
                .body(CreditApplicationResponse.from(application));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CreditApplicationResponse> findById(@PathVariable UUID id) {
        return withETag(service.findById(id));
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<CreditApplicationResponse> approve(
            @PathVariable UUID id,
            @RequestHeader(value = HttpHeaders.IF_MATCH, required = false) String ifMatch) {
        return withETag(service.approve(id, expectedVersion(id, ifMatch)));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<CreditApplicationResponse> reject(
            @PathVariable UUID id,
            @RequestHeader(value = HttpHeaders.IF_MATCH, required = false) String ifMatch) {
        return withETag(service.reject(id, expectedVersion(id, ifMatch)));
    }

    @PutMapping("/{id}/terms")
    public ResponseEntity<CreditApplicationResponse> updateTerms(
            @PathVariable UUID id,
            @RequestHeader(value = HttpHeaders.IF_MATCH, required = false) String ifMatch,
            @Valid @RequestBody UpdateTermsRequest request) {
        return withETag(service.updateTerms(
                id, expectedVersion(id, ifMatch), request.amount(), request.termMonths()));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<CreditApplicationResponse> cancel(@PathVariable UUID id) {
        return withETag(service.cancel(id));
    }

    /**
     * The version as an entity tag; Spring adds the quotes, so version 1 travels as {@code "1"}.
     */
    static String eTagOf(CreditApplication application) {
        return String.valueOf(application.version());
    }

    /**
     * The version the client read, from the ETag it sends back: {@code "1"} → 1.
     *
     * @throws MissingIfMatchException             if the header is missing (428)
     * @throws ApplicationVersionMismatchException if the header cannot match any version (412)
     */
    static int expectedVersion(UUID id, String ifMatch) {
        if (ifMatch == null) {
            throw new MissingIfMatchException(id);
        }
        String tag = ifMatch.strip();
        if (tag.length() > 2 && tag.startsWith("\"") && tag.endsWith("\"")) {
            try {
                return Integer.parseInt(tag.substring(1, tag.length() - 1));
            } catch (NumberFormatException ignored) {
                // falls through: it cannot match any version
            }
        }
        throw new ApplicationVersionMismatchException(
                "If-Match " + ifMatch + " does not match any version of credit application " + id);
    }

    private static ResponseEntity<CreditApplicationResponse> withETag(CreditApplication application) {
        return ResponseEntity.ok()
                .eTag(eTagOf(application))
                .body(CreditApplicationResponse.from(application));
    }
}
