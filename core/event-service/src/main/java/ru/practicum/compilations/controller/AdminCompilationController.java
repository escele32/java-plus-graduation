package ru.practicum.compilations.controller;


import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ru.practicum.compilations.dto.CompilationDto;
import ru.practicum.compilations.dto.NewCompilationDto;
import ru.practicum.compilations.dto.UpdateCompilationDto;
import ru.practicum.compilations.service.AdminCompilationService;
import ru.practicum.util.ApiPath;

@RestController
@RequestMapping(ApiPath.ADMIN + ApiPath.COMPILATIONS)
@Slf4j
@Validated
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AdminCompilationController {
    AdminCompilationService adminCompilationService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CompilationDto createCompilation(@RequestBody @Valid NewCompilationDto newCompilationDto) {
        log.info("Запрос на добавление новой подборки событий {}", newCompilationDto);
        return adminCompilationService.createCompilation(newCompilationDto);
    }

    @PatchMapping(ApiPath.COMP_ID)
    public CompilationDto updateCompilation(@PathVariable Long compId,
                                            @RequestBody @Valid UpdateCompilationDto updateCompilationDto) {
        log.info("Запрос на обновление подборки событий {} по id {}", updateCompilationDto, compId);
        return adminCompilationService.updateCompilation(compId, updateCompilationDto);
    }

    @DeleteMapping(ApiPath.COMP_ID)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCompilation(@PathVariable Long compId) {
        log.info("Запрос на удаление подборки событий по id {}", compId);
        adminCompilationService.deleteCompilation(compId);
    }
}
