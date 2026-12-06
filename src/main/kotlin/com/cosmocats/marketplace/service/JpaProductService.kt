package com.cosmocats.marketplace.service

import com.cosmocats.marketplace.api.dto.PagedResponse
import com.cosmocats.marketplace.api.dto.ProductCreateRequest
import com.cosmocats.marketplace.api.dto.ProductResponse
import com.cosmocats.marketplace.api.dto.ProductSummaryResponse
import com.cosmocats.marketplace.api.dto.ProductUpdateRequest
import com.cosmocats.marketplace.api.mapper.ProductMapper
import com.cosmocats.marketplace.persistence.entity.CategoryEntity
import com.cosmocats.marketplace.persistence.entity.ProductEntity
import com.cosmocats.marketplace.persistence.repository.CategoryRepository
import com.cosmocats.marketplace.persistence.repository.ProductRepository
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
@Transactional(readOnly = true)
class JpaProductService(
    private val productRepository: ProductRepository,
    private val categoryRepository: CategoryRepository,
    private val mapper: ProductMapper
) : ProductService {
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    override fun create(request: ProductCreateRequest): ProductResponse {
        val category = findCategory(request.categoryId)
        val saved = productRepository.save(mapper.toEntity(request, category))
        return mapper.toDto(saved)
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    override fun getById(id: UUID): ProductResponse = mapper.toDto(findProduct(id))

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    override fun getAll(page: Int, size: Int): PagedResponse<ProductResponse> {
        if (page < 0) throw InvalidPaginationException("Page must be greater than or equal to 0")
        if (size <= 0) throw InvalidPaginationException("Size must be greater than 0")
        val pageable = PageRequest.of(page, size, Sort.by("createdAt", "id"))
        val result = productRepository.findAll(pageable)
        return PagedResponse(
            content = result.content.map(mapper::toDto),
            page = result.number,
            size = result.size,
            totalElements = result.totalElements,
            totalPages = result.totalPages
        )
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    override fun searchByName(query: String): List<ProductSummaryResponse> =
        productRepository.searchSummaryByName(query).map {
            ProductSummaryResponse(it.id, it.name, it.price, it.categoryName)
        }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    override fun update(id: UUID, request: ProductUpdateRequest): ProductResponse {
        val product = findProduct(id)
        product.name = request.name
        product.description = request.description
        product.price = request.price
        product.category = findCategory(request.categoryId)
        product.stock = request.stock
        return mapper.toDto(productRepository.save(product))
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    override fun delete(id: UUID) {
        val product = findProduct(id)
        productRepository.delete(product)
    }

    private fun findProduct(id: UUID): ProductEntity =
        productRepository.findByPublicId(id) ?: throw ProductNotFoundException(id)

    private fun findCategory(id: UUID): CategoryEntity =
        categoryRepository.findByPublicId(id) ?: throw CategoryNotFoundException(id)
}
