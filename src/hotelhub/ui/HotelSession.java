package hotelhub.ui;

import hotelhub.booking.BookingService;
import hotelhub.command.CommandHistory;
import hotelhub.operations.AuditLog;
import hotelhub.operations.HousekeepingService;
import hotelhub.operations.ReportService;

record HotelSession(BookingService bookings, HousekeepingService housekeeping,
                    ReportService reports, CommandHistory history, AuditLog audit) {}
