package hotelhub.operations;

import java.math.BigDecimal;
import java.time.YearMonth;

public record MonthlyReport(YearMonth month, long bookedNights, long roomNights,
                            BigDecimal occupancyPercent, BigDecimal revenue) {
    public String text() {
        return "Monthly report " + month + "\nBooked room-nights: " + bookedNights + "/" + roomNights
                + "\nOccupancy: " + occupancyPercent.toPlainString() + "%"
                + "\nRevenue: " + revenue.toPlainString() + "\n";
    }
}
