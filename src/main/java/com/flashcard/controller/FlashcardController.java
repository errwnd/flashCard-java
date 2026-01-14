package com.flashcard.controller;

import com.flashcard.dto.FlashcardResponse;
import com.flashcard.service.FlashcardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class FlashcardController {

    @Autowired
    private FlashcardService flashcardService;

    @PostMapping("/upload")
    public ResponseEntity<FlashcardResponse> uploadPdf(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "api_key", required = false) String apiKey) {
        
        try {
            FlashcardResponse response = flashcardService.generateFlashcards(file, apiKey);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.ok(new FlashcardResponse(e.getMessage()));
        }
    }
}
