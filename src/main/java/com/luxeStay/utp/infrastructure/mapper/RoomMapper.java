package com.luxeStay.utp.infrastructure.mapper;

import com.luxeStay.utp.application.dto.room.RoomResponse;
import com.luxeStay.utp.domain.entity.Room;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface RoomMapper {

    @Mapping(source = "room.id",                       target = "roomId")
    @Mapping(source = "room.roomNumber",               target = "roomNumber")
    @Mapping(source = "room.floor",                    target = "floor")
    @Mapping(target = "status",                        expression = "java(room.getStatus().name())")
    @Mapping(source = "room.roomType.id",              target = "roomTypeId")
    @Mapping(source = "room.roomType.name",            target = "roomTypeName")
    @Mapping(target = "category",                      expression = "java(room.getRoomType().getCategory().name())")
    @Mapping(target = "categoryDisplay",               expression = "java(room.getRoomType().getCategory().getDisplayName())")
    @Mapping(source = "room.roomType.maxGuests",       target = "maxGuests")
    @Mapping(source = "room.roomType.areaSqm",         target = "areaSqm")
    @Mapping(source = "room.roomType.basePriceNight",  target = "basePriceNight")
    @Mapping(source = "room.roomType.basePriceHour",   target = "basePriceHour")
    @Mapping(source = "room.roomType.allowsVelocity",  target = "allowsVelocity")
    @Mapping(source = "room.roomType.thumbnailUrl",    target = "thumbnailUrl")
    @Mapping(source = "room.hotel.id",                 target = "hotelId")
    @Mapping(source = "room.hotel.name",               target = "hotelName")
    @Mapping(source = "room.hotel.ubigeo.districtName",target = "hotelDistrict")
    @Mapping(source = "room.hotel.address",            target = "hotelAddress")
    @Mapping(source = "room.hotel.latitude",           target = "latitude")
    @Mapping(source = "room.hotel.longitude",          target = "longitude")
    @Mapping(source = "room.hotel.starRating",         target = "starRating")
    @Mapping(source = "amenities",                     target = "amenities")
    @Mapping(source = "tags",                          target = "tags")
    @Mapping(source = "description",                   target = "description")
    @Mapping(source = "images",                        target = "images")
    RoomResponse toDto(Room room, List<String> amenities, List<String> tags,
                       String description, List<String> images);
}
