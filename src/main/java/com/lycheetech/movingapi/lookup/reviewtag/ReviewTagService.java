package com.lycheetech.movingapi.lookup.reviewtag;

import com.lycheetech.movingapi.lookup.reviewtag.dto.ReviewTagResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewTagService {

    private final ReviewTagRepository repository;

    public List<ReviewTagResponse> findAll() {
        return repository.findAllByIsActiveTrue().stream()
                .map(this::toResponse)
                .toList();
    }

    private ReviewTagResponse toResponse(ReviewTag entity) {
        return ReviewTagResponse.builder()
                .id(entity.getId())
                .code(entity.getCode())
                .label(entity.getLabel())
                .sentiment(entity.getSentiment().name())
                .build();
    }
}
