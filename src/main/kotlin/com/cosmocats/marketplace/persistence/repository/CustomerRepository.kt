package com.cosmocats.marketplace.persistence.repository

import com.cosmocats.marketplace.persistence.entity.CustomerEntity
import org.springframework.data.jpa.repository.JpaRepository

interface CustomerRepository : JpaRepository<CustomerEntity, Long> {
    fun findByEmail(email: String): CustomerEntity?
}
