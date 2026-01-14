package com.flashcard.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class FlashcardResponse {
    
    private List<String> cards;
    private String error;

    public FlashcardResponse() {}

    public FlashcardResponse(List<String> cards) {
        this.cards = cards;
    }

    public FlashcardResponse(String error) {
        this.error = error;
    }

    public List<String> getCards() {
        return cards;
    }

    public void setCards(List<String> cards) {
        this.cards = cards;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }
}
