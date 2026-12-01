package com.cosmocats.marketplace.service

import java.util.UUID

class ProductNotFoundException(id: UUID) : ResourceNotFoundException("Product '$id' was not found")
