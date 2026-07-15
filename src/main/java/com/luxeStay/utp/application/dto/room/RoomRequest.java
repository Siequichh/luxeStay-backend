package com.luxeStay.utp.application.dto.room;

import com.luxeStay.utp.domain.enumerate.RoomStatus;
import jakarta.validation.constraints.*;

public record RoomRequest(

        @NotBlank @Size(max = 10)
        String roomNumber,

        @NotNull @Min(0) @Max(200)
        Short floor,

        RoomStatus status,

        @NotNull
        Long roomTypeId,

        String notes
) {}
