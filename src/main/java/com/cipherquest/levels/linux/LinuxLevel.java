package com.cipherquest.levels.linux;

import com.cipherquest.levels.BaseLevel;
import com.cipherquest.levels.ChallengeDefinition;

public class LinuxLevel extends BaseLevel implements AutoCloseable {

    private final VirtualTerminal terminal;
    private final ChallengeDefinition challenge;

    public LinuxLevel(int checkpointId) {
        this(checkpointId, ChallengeDefinition.load(2));
    }

    public LinuxLevel(int checkpointId, ChallengeDefinition challenge) {
        super(checkpointId);
        this.challenge = challenge;
        this.terminal = new VirtualTerminal(challenge);
    }

    @Override
    public void loadChallenge() {
        loadCommonFields(challenge);
        terminal.reset();
    }

    @Override
    public boolean checkAnswer(String input) {
        recordAttempt();
        terminal.execute(input);
        return terminal.isTargetExecuted();
    }

    @Override
    public String getSuccessFeedback() {
        return terminal.getLastOutput();
    }

    @Override
    public String getFailureFeedback() {
        return terminal.getLastOutput();
    }

    @Override
    public ScreenType getScreenType() {
        return ScreenType.TERMINAL;
    }

    public VirtualTerminal getTerminal() {
        return terminal;
    }

    @Override
    public void close() {
        terminal.close();
    }
}
