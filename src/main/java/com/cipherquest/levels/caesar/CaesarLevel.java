package com.cipherquest.levels.caesar;

import com.cipherquest.levels.BaseLevel;
import com.cipherquest.levels.ChallengeDefinition;

public class CaesarLevel extends BaseLevel {

    private final ChallengeDefinition challenge;
    private String ciphertext;
    private String expectedPlaintext;
    private int shift;

    public CaesarLevel(int checkpointId) {
        this(checkpointId, ChallengeDefinition.load(1));
    }

    public CaesarLevel(int checkpointId, ChallengeDefinition challenge) {
        super(checkpointId);
        this.challenge = challenge;
    }

    @Override
    public void loadChallenge() {
        loadCommonFields(challenge);
        ciphertext = challenge.required("ciphertext");
        expectedPlaintext = challenge.required("answer");
        shift = Integer.parseInt(challenge.required("shift"));
    }

    @Override
    public boolean checkAnswer(String input) {
        recordAttempt();
        return input != null && input.trim().equalsIgnoreCase(expectedPlaintext);
    }

    @Override
    public ScreenType getScreenType() {
        return ScreenType.PASSKEY;
    }

    public String getCiphertext() {
        return ciphertext;
    }

    public int getShift() {
        return shift;
    }
}
