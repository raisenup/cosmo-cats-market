package com.cosmocats.marketplace.persistence

import com.cosmocats.marketplace.TestcontainersConfiguration
import com.cosmocats.marketplace.persistence.entity.CategoryEntity
import com.cosmocats.marketplace.persistence.entity.CustomerEntity
import com.cosmocats.marketplace.persistence.entity.ProductEntity
import com.cosmocats.marketplace.persistence.repository.CategoryRepository
import com.cosmocats.marketplace.persistence.repository.CustomerRepository
import com.cosmocats.marketplace.persistence.repository.ProductRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase
import org.springframework.context.annotation.Import
import org.springframework.dao.DataIntegrityViolationException
import java.math.BigDecimal

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration::class)
class ProductRepositoryIT {
    @Autowired
    private lateinit var categoryRepository: CategoryRepository

    @Autowired
    private lateinit var productRepository: ProductRepository

    @Autowired
    private lateinit var customerRepository: CustomerRepository

    @Test
    fun `category save persists entity and generates id from sequence`() {
        val saved = categoryRepository.saveAndFlush(CategoryEntity(name = "Nebula toys", code = "TOY"))

        assertNotNull(saved.id)
        assertEquals("Nebula toys", categoryRepository.findByPublicId(saved.publicId)?.name)
    }

    @Test
    fun `category update persists modified name`() {
        val saved = categoryRepository.saveAndFlush(CategoryEntity(name = "Nebula toys", code = "TOY"))

        saved.name = "Updated nebula toys"
        categoryRepository.saveAndFlush(saved)

        assertEquals("Updated nebula toys", categoryRepository.findByPublicId(saved.publicId)?.name)
    }

    @Test
    fun `category delete removes persisted entity`() {
        val saved = categoryRepository.saveAndFlush(CategoryEntity(name = "Nebula toys", code = "TOY"))

        categoryRepository.delete(saved)
        categoryRepository.flush()

        assertNull(categoryRepository.findByPublicId(saved.publicId))
    }

    @Test
    fun `product name must be unique within the same category`() {
        val category = categoryRepository.findByCode("YARN")!!
        productRepository.saveAndFlush(
            ProductEntity("Star silk yarn", "Weightless cosmic yarn.", BigDecimal("29.99"), category, 10)
        )

        assertThrows(DataIntegrityViolationException::class.java) {
            productRepository.saveAndFlush(
                ProductEntity("Star silk yarn", "Duplicate in same category.", BigDecimal("35.00"), category, 5)
            )
        }
    }

    @Test
    fun `same product name is allowed in different categories`() {
        val yarn = categoryRepository.findByCode("YARN")!!
        val treats = categoryRepository.findByCode("TREAT")!!

        val first = productRepository.saveAndFlush(
            ProductEntity("Orbit special", "Orbit yarn bundle.", BigDecimal("19.99"), yarn, 8)
        )
        val second = productRepository.saveAndFlush(
            ProductEntity("Orbit special", "Orbit treat pack.", BigDecimal("9.99"), treats, 20)
        )

        assertNotNull(first.id)
        assertNotNull(second.id)
    }

    @Test
    fun `customer email unique constraint rejects duplicates`() {
        customerRepository.saveAndFlush(CustomerEntity(email = "astro@cosmocats.space", fullName = "Astro Cat"))

        assertThrows(DataIntegrityViolationException::class.java) {
            customerRepository.saveAndFlush(CustomerEntity(email = "astro@cosmocats.space", fullName = "Clone Cat"))
        }
    }

    @Test
    fun `searchSummaryByName returns ordered JPQL projection matching query`() {
        val yarn = categoryRepository.findByCode("YARN")!!
        val treats = categoryRepository.findByCode("TREAT")!!
        productRepository.saveAndFlush(ProductEntity("Nebula wool", "Soft nebula wool.", BigDecimal("31.00"), yarn, 10))
        productRepository.saveAndFlush(ProductEntity("Cosmic nebula milk", "Tasty milk.", BigDecimal("11.50"), treats, 15))
        productRepository.saveAndFlush(ProductEntity("Star laser", "Bright laser.", BigDecimal("15.00"), yarn, 4))

        val summaries = productRepository.searchSummaryByName("nebula")

        assertEquals(2, summaries.size)
        assertEquals("Cosmic nebula milk", summaries[0].name)
        assertEquals("Galactic treats", summaries[0].categoryName)
        assertEquals("Nebula wool", summaries[1].name)
        assertEquals("Cosmic yarns", summaries[1].categoryName)
    }
}
