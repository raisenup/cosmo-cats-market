package com.cosmocats.marketplace.service

class InsufficientStockException(
    productName: String,
    requested: Int,
    available: Int
) : RuntimeException("Insufficient stock for '$productName': requested $requested, available $available")
