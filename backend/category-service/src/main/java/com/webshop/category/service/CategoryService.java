package com.webshop.category.service;

import com.webshop.category.dto.CategoryDto;
import com.webshop.category.entity.Category;
import com.webshop.category.exception.ResourceNotFoundException;
import com.webshop.category.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository repository;

    public List<CategoryDto> findAll() {
        return repository.findAll().stream().map(this::toDto).collect(Collectors.toList());
    }

    public CategoryDto findById(Long id) {
        return toDto(getById(id));
    }

    @Transactional
    public CategoryDto create(String name, String description) {
        if (repository.existsByName(name)) {
            throw new IllegalArgumentException("Category with name '" + name + "' already exists");
        }
        Category category = Category.builder().name(name).description(description).build();
        return toDto(repository.save(category));
    }

    @Transactional
    public CategoryDto update(Long id, String name, String description) {
        Category category = getById(id);
        category.setName(name);
        category.setDescription(description);
        return toDto(repository.save(category));
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(getById(id));
    }

    private Category getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + id));
    }

    private CategoryDto toDto(Category c) {
        return CategoryDto.builder()
                .id(c.getId())
                .name(c.getName())
                .description(c.getDescription())
                .build();
    }
}
