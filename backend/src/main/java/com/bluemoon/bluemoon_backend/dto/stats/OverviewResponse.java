package com.bluemoon.bluemoon_backend.dto.stats;

/** Tổng quan: số căn, số hộ, số nhân khẩu theo trạng thái. */
public record OverviewResponse(
    long vacantApartments,
    long occupiedApartments,
    long activeHouseholds,
    long movedOutHouseholds,
    long permanentResidents,
    long temporaryResidents,
    long absentResidents,
    long movedOutResidents
){}
