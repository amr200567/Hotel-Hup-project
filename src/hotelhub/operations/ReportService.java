package hotelhub.operations;

import hotelhub.booking.Booking;
import hotelhub.domain.DateRange;
import hotelhub.domain.HotelException;
import hotelhub.repository.Repository;
import hotelhub.room.Room;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;

public final class ReportService {
    private final Repository<Room> rooms;
    private final Repository<Booking> bookings;

    public ReportService(Repository<Room> rooms, Repository<Booking> bookings) {
        this.rooms = rooms;
        this.bookings = bookings;
    }

    public MonthlyReport generate(YearMonth month) {
        DateRange period = new DateRange(month.atDay(1), month.plusMonths(1).atDay(1));
        long capacity = (long) rooms.all().size() * month.lengthOfMonth();
        long booked = 0;
        BigDecimal revenue = new BigDecimal("0.00");
        for (Booking booking : bookings.all()) {
            if (booking.reportable()) {
                booked += booking.dates().overlappingNights(period);
                if (YearMonth.from(booking.dates().start()).equals(month)) {
                    revenue = revenue.add(booking.total().amount());
                }
            }
            var refund = booking.refund().filter(value -> YearMonth.from(value.date()).equals(month));
            if (refund.isPresent()) revenue = revenue.subtract(refund.get().amount().amount());
        }
        BigDecimal occupancy = capacity == 0 ? new BigDecimal("0.00")
                : BigDecimal.valueOf(booked).movePointRight(2)
                    .divide(BigDecimal.valueOf(capacity), 2, RoundingMode.HALF_UP);
        return new MonthlyReport(month, booked, capacity, occupancy, revenue);
    }

    public void export(MonthlyReport report, Path destination) {
        try {
            Files.writeString(destination, report.text());
        } catch (IOException error) {
            throw new HotelException("Could not export report to " + destination + ". " + error.getMessage(), error);
        }
    }
}
