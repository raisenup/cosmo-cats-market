package com.cosmocats.marketplace.service

import java.util.UUID

class CategoryNotFoundException(id: UUID) : ResourceNotFoundException("Category '$id' was not found")
