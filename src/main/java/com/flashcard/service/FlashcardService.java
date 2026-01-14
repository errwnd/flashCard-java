package com.flashcard.service;

import com.flashcard.dto.FlashcardResponse;
import org.springframework.web.multipart.MultipartFile;

public interface FlashcardService {
    FlashcardResponse generateFlashcards(MultipartFile file, String apiKey) throws Exception;
}
