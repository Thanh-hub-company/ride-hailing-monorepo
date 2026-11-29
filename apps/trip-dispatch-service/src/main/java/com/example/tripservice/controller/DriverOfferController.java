package com.example.tripservice.controller;

import com.example.commonsecurity.annotation.CurrentUser;
import com.example.commonsecurity.model.UserPrincipal;
import com.example.tripservice.dto.PendingOfferResponse;
import com.example.tripservice.service.TripService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/driver/offers")
public class DriverOfferController {

    private final TripService tripService;

    public DriverOfferController(TripService tripService) {
        this.tripService = tripService;
    }

    @GetMapping("/pending")
    public ResponseEntity<List<PendingOfferResponse>> pendingOffers(@CurrentUser UserPrincipal currentUser) {
        return ResponseEntity.ok(tripService.getPendingOffers(currentUser.getUserId()));
    }
}
