package com.umadjo.api.domain.canteen.mapper;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public final class CanteenDescriptions {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private CanteenDescriptions() {
    }

    public static String canteen(String canteenName) {
        return "Cantina — " + canteenName;
    }

    public static String fiadoPaid(String debtorName, String canteenName, LocalDate canteenDate) {
        return "Fiado pago — %s (%s · %s)".formatted(debtorName, canteenName, DATE.format(canteenDate));
    }

    public static String fiadosPaid(String debtorName, int count) {
        return "Fiado pago — %s (%d fiados)".formatted(debtorName, count);
    }
}
