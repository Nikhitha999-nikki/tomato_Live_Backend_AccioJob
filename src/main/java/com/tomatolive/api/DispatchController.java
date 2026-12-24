package com.tomatolive.api;

import com.tomatolive.domain.DispatchOffer;
import com.tomatolive.domain.OfferStatus;
import com.tomatolive.repository.DispatchOfferRepository;
import com.tomatolive.service.DispatchService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/riders")
public class DispatchController {
    private final DispatchService dispatchService;
    private final DispatchOfferRepository offerRepository;

    public DispatchController(DispatchService dispatchService,
                              DispatchOfferRepository offerRepository) {
        this.dispatchService = dispatchService;
        this.offerRepository = offerRepository;
    }

    @GetMapping("/{id}/offers")
    @PreAuthorize("hasRole('RIDER')")
    public Map<String, List<Map<String, String>>> offers(@PathVariable String id,
                                                          Authentication authentication) {
        if (!authentication.getName().equals(id)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Cannot view another rider offers");
        }
        List<Map<String, String>> offers = offerRepository
                .findByRiderIdAndStatus(id, OfferStatus.PENDING)
                .stream()
                .map(offer -> Map.of(
                        "offer_id", offer.getId(),
                        "order_id", offer.getOrderId()))
                .toList();
        return Map.of("offers", offers);
    }

    @PostMapping("/{id}/offers/{offerId}/accept")
    @PreAuthorize("hasRole('RIDER')")
    public Map<String, String> accept(@PathVariable String id,
                                      @PathVariable String offerId,
                                      Authentication authentication) {
        if (!authentication.getName().equals(id)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Cannot accept another rider offer");
        }
        DispatchOffer offer = dispatchService.accept(id, offerId);
        return Map.of(
                "offer_id", offer.getId(),
                "order_id", offer.getOrderId(),
                "rider_id", offer.getRiderId(),
                "status", "accepted");
    }
}
