package com.cosmocats.marketplace.api.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class CategoryRequest(
    @field:NotBlank
    @field:Size(min = 2, max = 120)
    val name: String,
    @field:NotBlank
    @field:Size(min = 2, max = 50)
    val code: String
)
