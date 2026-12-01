package com.cosmocats.marketplace.service

class OrderNotFoundException(orderNumber: String) : ResourceNotFoundException("Order '$orderNumber' was not found")
