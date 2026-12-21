package ru.practicum.compilations.controller;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ru.practicum.compilations.dto.CompilationDto;
import ru.practicum.compilations.service.PublicCompilationService;
import ru.practicum.util.ApiPath;

import java.util.List;


@RestController
@RequestMapping(ApiPath.COMPILATIONS)
@Slf4j
@Validated
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PublicCompilationController {
    PublicCompilationService publicCompilationService;

    @GetMapping
    public List<CompilationDto> getCompilations(@RequestParam (required = false) Boolean pinned,
                                                @RequestParam(defaultValue = "0") Integer from,
                                                @RequestParam(defaultValue = "10") Integer size) {
        log.info("Запрос на получение подборок событий");
        return publicCompilationService.getCompilations(pinned, from, size);
    }

    @GetMapping(ApiPath.COMP_ID)
    public CompilationDto getCompilationById(@PathVariable Long compId) {
        log.info("Запрос на получение подбороки событий по id {}", compId);
        return publicCompilationService.getCompilationById(compId);
    }
}
