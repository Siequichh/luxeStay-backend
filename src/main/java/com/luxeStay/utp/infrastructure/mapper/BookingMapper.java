package com.luxeStay.utp.infrastructure.mapper;

import com.luxeStay.utp.application.dto.booking.BookingResponse;
import com.luxeStay.utp.domain.entity.Booking;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface BookingMapper {

    @Mapping(target = "status",      expression = "java(booking.getStatus().name())")
    @Mapping(target = "bookingType", expression = "java(booking.getBookingType().name())")
    @Mapping(source = "room.roomNumber",   target = "roomNumber")
    @Mapping(source = "roomType.name",     target = "roomTypeName")
    @Mapping(source = "room.hotel.name",   target = "hotelName")
    @Mapping(target = "guestName",
             expression = "java(booking.getGuestDetail() != null "
                        + "? booking.getGuestDetail().getFirstName() + \" \" + booking.getGuestDetail().getLastName() "
                        + ": null)")
    @Mapping(target = "guestEmail",
             expression = "java(booking.getGuestDetail() != null "
                        + "? booking.getGuestDetail().getEmail() "
                        + ": null)")
    @Mapping(target = "guestPhone",
             expression = "java(booking.getGuestDetail() != null "
                        + "? booking.getGuestDetail().getPhone() "
                        + ": null)")
    @Mapping(target = "qrAvailable", expression = "java(false)")
    BookingResponse toDto(Booking booking);
}
