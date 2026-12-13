package com.creditsandpayments.credits.controller;

import com.creditsandpayments.credits.controller.request.SubmitCreditApplicationRequest;
import com.creditsandpayments.credits.controller.response.CreditApplicationResponse;
import com.creditsandpayments.credits.model.CreditApplication;
import com.creditsandpayments.credits.service.CreditApplicationService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Credit application API.
 *
 * <p>Every response that returns an application carries its version as the {@code ETag},
 * so a client can send it back in {@code If-Match} when it changes the application.</p>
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
        CreditApplication application = service.findById(id);
        return ResponseEntity.ok()
                .eTag(eTagOf(application))
                .body(CreditApplicationResponse.from(application));
    }

    /**
     * The version as an entity tag; Spring adds the quotes, so version 1 travels as {@code "1"}.
     */
    static String eTagOf(CreditApplication application) {
        return String.valueOf(application.version());
    }
}
