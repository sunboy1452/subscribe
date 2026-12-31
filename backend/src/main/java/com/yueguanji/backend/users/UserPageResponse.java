package com.yueguanji.backend.users;

import java.util.List;

public record UserPageResponse(List<UserResponse> data, Meta meta) {
    public record Meta(
            int page,
            int pageSize,
            long total,
            int totalPages,
            long enabled,
            long disabled,
            long ordinaryUsers,
            long systemUsers,
            long orderingMerchants,
            long reservationMerchants) {}
}
