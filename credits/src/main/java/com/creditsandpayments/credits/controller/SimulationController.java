package com.creditsandpayments.credits.controller;

import com.creditsandpayments.credits.controller.request.SimulationRequest;
import com.creditsandpayments.credits.controller.response.SimulationResponse;
import com.creditsandpayments.credits.service.Simulation;
import com.creditsandpayments.credits.service.SimulationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Loan simulation API. Returns 200: a simulation is calculated, not persisted.
 */
@RestController
@RequestMapping("/credits/simulations")
public class SimulationController {

    private final SimulationService simulationService;

    public SimulationController(SimulationService simulationService) {
        this.simulationService = simulationService;
    }

    @PostMapping
    public ResponseEntity<SimulationResponse> simulate(@Valid @RequestBody SimulationRequest request) {
        Simulation simulation = simulationService.simulate(
                request.customerId(), request.amount(), request.termMonths());
        return ResponseEntity.ok(SimulationResponse.from(simulation));
    }
}
