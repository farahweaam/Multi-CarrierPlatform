package com.example.demo.notification;

import com.example.demo.model.*;
import org.springframework.stereotype.Component;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class CustomerNotifier implements ShipmentObserver {
    public record Notification(String email, String message, boolean exception, Instant time) {}
    private final List<Notification> sent = new CopyOnWriteArrayList<>();

    public void onStatusChanged(Shipment s, String note) {
        sent.add(new Notification(s.customerEmail(),
                "Shipment " + s.id() + " is now " + s.status() + ": " + note,
                s.status() == ShipmentStatus.EXCEPTION, Instant.now()));
    }

    public List<Notification> forEmail(String email) {
        return sent.stream().filter(n -> n.email().equals(email)).toList();
    }
}
