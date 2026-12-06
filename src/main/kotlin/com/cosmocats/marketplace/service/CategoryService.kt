package com.cosmocats.marketplace.service

import com.cosmocats.marketplace.api.dto.CategoryRequest
import com.cosmocats.marketplace.api.dto.CategoryResponse
import com.cosmocats.marketplace.api.mapper.ProductMapper
import com.cosmocats.marketplace.persistence.entity.CategoryEntity
import com.cosmocats.marketplace.persistence.repository.CategoryRepository
import org.springframework.data.domain.Sort
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
@Transactional(readOnly = true)
class CategoryService(
    private val categoryRepository: CategoryRepository,
    private val mapper: ProductMapper
) {
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    fun create(request: CategoryRequest): CategoryResponse {
        if (categoryRepository.existsByCode(request.code)) {
            throw DuplicateResourceException("Category with code '${request.code}' already exists")
        }
        val saved = categoryRepository.save(CategoryEntity(name = request.name, code = request.code))
        return mapper.toCategoryDto(saved)
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    fun getAll(): List<CategoryResponse> =
        categoryRepository.findAll(Sort.by("id")).map(mapper::toCategoryDto)

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    fun getById(id: UUID): CategoryResponse = mapper.toCategoryDto(findCategory(id))

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    fun update(id: UUID, request: CategoryRequest): CategoryResponse {
        val category = findCategory(id)
        val existingByCode = categoryRepository.findByCode(request.code)
        if (existingByCode != null && existingByCode.publicId != id) {
            throw DuplicateResourceException("Category with code '${request.code}' already exists")
        }
        category.name = request.name
        category.code = request.code
        return mapper.toCategoryDto(categoryRepository.save(category))
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    fun delete(id: UUID) {
        categoryRepository.delete(findCategory(id))
    }

    private fun findCategory(id: UUID): CategoryEntity =
        categoryRepository.findByPublicId(id) ?: throw CategoryNotFoundException(id)
}
