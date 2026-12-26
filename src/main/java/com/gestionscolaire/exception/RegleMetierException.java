package com.gestionscolaire.exception;

public class RegleMetierException extends RuntimeException {

    private final String champ;

    public RegleMetierException(String champ, String message) {
        super(message);
        this.champ = champ;
    }

    public String getChamp() {
        return champ;
    }
}
