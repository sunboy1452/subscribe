package com.yueguanji.backend.products;

public record DishLikeState(long productId, long likeCount, boolean liked) {}
