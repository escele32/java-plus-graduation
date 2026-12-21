package ru.practicum.compilations.service;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.compilations.dto.CompilationDto;
import ru.practicum.compilations.entity.Compilation;
import ru.practicum.compilations.repository.CompilationRepository;
import ru.practicum.event.enums.EventState;
import ru.practicum.event.services.EventService;
import ru.practicum.exception.NotFoundException;
import ru.practicum.exception.ValidationException;

import java.util.List;

import static java.lang.String.format;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PublicCompilationService {
    CompilationRepository compilationRepository;
    EventService eventService;

    private Compilation validationCompilationById(Long compilationId) {
        if (compilationId == null) {
            log.warn("Id удаляемой подборки событий не может быть null");
            throw new ValidationException("Id удаляемой подборки событий не может быть null");
        }
        return compilationRepository.findById(compilationId).orElseThrow(() -> {
            log.warn("Подборки событий с id {} не существует", compilationId);
            throw new NotFoundException(format("Подборки событий с id %d не существует", compilationId));
        });
    }

    private CompilationDto toDto(Compilation compilation) {
        return new CompilationDto(
                compilation.getId(),
                compilation.getTitle(),
                compilation.getPinned(),
                eventService.toShortDtos(compilation.getEvents().stream()
                        .filter(event -> event.getState() == EventState.PUBLISHED)
                        .toList())
        );
    }

    public List<CompilationDto> getCompilations(Boolean pinned, Integer from, Integer size) {
        PageRequest pageRequest = PageRequest.of(
                from / Math.max(1, size),
                Math.max(1, size),
                Sort.by("id"));
        Page<Compilation> compilations = pinned == null
                ? compilationRepository.findAll(pageRequest)
                : compilationRepository.findByPinned(pinned, pageRequest);
        return compilations.stream().map(this::toDto).toList();
    }

    public CompilationDto getCompilationById(Long compilationId) {
        return toDto(validationCompilationById(compilationId));
    }
}
