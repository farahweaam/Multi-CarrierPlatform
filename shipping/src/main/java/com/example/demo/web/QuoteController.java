package com.example.demo.web;

import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.model.Address;
import com.example.demo.model.ParcelDimensions;
import com.example.demo.model.QuoteBreakdown;
import com.example.demo.model.Shipment;
import com.example.demo.model.User;
import com.example.demo.service.AuthService;
import com.example.demo.service.QuoteService;
import com.example.demo.store.DataStore;
import com.example.demo.model.Role;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;

@RestController // tells springboot that this class should be sent requests and is going to
                // respond
@RequestMapping("/api/quotes") // combines all the class endpoints under this url
public class QuoteController {

    record QuoteRequest(
            String customerEmail,
            String senderAddressId,
            String recipientAddressId,
            double weightKg,
            String service,
            List<String> contents,
            ParcelDimensions dimensions,
            double price,
            String courierName,
            boolean insured,
            boolean fragile,
            boolean fastDelivery,
            boolean cashOnDelivery) {
    }

    private final QuoteService quoteService;
    private final AuthService authService;
    private final DataStore dataStore = DataStore.getInstance();

    public QuoteController(
            QuoteService quoteService,
            AuthService authService) {
        this.quoteService = quoteService;
        this.authService = authService;
    }

    @PostMapping("/calculate")
    public QuoteBreakdown calculateQuote(
            @RequestHeader("X-Token") String token,
            @RequestBody QuoteRequest request) {

        User user = authService.currentUser(token);

        if (request.senderAddressId() == null || request.senderAddressId().isBlank()
                || request.recipientAddressId() == null || request.recipientAddressId().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Both sender and recipient address IDs are required");
        }

        Address senderAddress = dataStore.addresses.get(
                request.senderAddressId());

        Address recipientAddress = dataStore.addresses.get(
                request.recipientAddressId());

        if (senderAddress == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Sender address not found");
        }

        if (recipientAddress == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Recipient address not found");
        }

        if (!"SENDER".equals(senderAddress.type())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid sender address");
        }

        if (!"RECIPIENT".equals(recipientAddress.type())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid recipient address");
        }

        if (!user.email().equalsIgnoreCase(senderAddress.ownerEmail())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot use this sender address");
        }

        if (user.role() != Role.ADMIN &&
                user.role() != Role.MERCHANT) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot use recipient addresses");
        }

        if (request.customerEmail() == null || request.customerEmail().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Customer email is required");
        }

        boolean customerExists = dataStore.users.values().stream()
                .anyMatch(customer -> customer.email().equalsIgnoreCase(request.customerEmail())
                        && customer.role() == Role.CUSTOMER);

        if (!customerExists) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Customer does not exist");
        }

        Shipment shipment = new Shipment(
                "TEMP",
                null,
                user.email(),
                request.customerEmail(),
                request.senderAddressId(),
                request.recipientAddressId(),
                request.weightKg(),
                request.service(),
                request.contents(),
                request.dimensions(),
                request.price(),
                request.courierName(),
                0.0);

        return quoteService.calculateQuote(
                user,
                shipment,
                request.courierName(),
                request.insured(),
                request.fragile(),
                request.fastDelivery(),
                request.cashOnDelivery());
    }
}
