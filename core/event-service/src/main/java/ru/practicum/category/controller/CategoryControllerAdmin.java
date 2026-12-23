package ru.practicum.category.controller;

import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.practicum.category.service.CategoryService;
import ru.practicum.category.dto.CategoryResponseDto;
import ru.practicum.category.dto.NewCategoryDto;
import ru.practicum.category.dto.UpdateCategoryDto;
import ru.practicum.util.ApiPath;

@RestController
@Slf4j
@RequiredArgsConstructor
@RequestMapping(ApiPath.ADMIN + ApiPath.CATEGORIES)
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CategoryControllerAdmin {
    CategoryService categoryService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponseDto createCategory(@Valid @RequestBody NewCategoryDto newCategoryDto) {
        log.info("Creating new category with name {}", newCategoryDto.getName());
        return categoryService.addCategoryAdmin(newCategoryDto);
    }

    @PatchMapping(ApiPath.CAT_ID)
    public CategoryResponseDto updateCategory(
            @PathVariable Long catId,
            @Valid @RequestBody UpdateCategoryDto updateCategoryDto) {
        log.info("Updating category with id: {}", catId);
        return categoryService.updateCategoryAdmin(catId, updateCategoryDto);
    }

    @DeleteMapping(ApiPath.CAT_ID)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable Long catId) {
        log.info("Deleting category with id: {}", catId);
        categoryService.deleteCategoryAdmin(catId);
    }
}