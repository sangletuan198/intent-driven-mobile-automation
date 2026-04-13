package com.qa.intent;

import java.util.List;

public class GoalExecutor {
    private final IntentPlanner intentPlanner = new IntentPlanner();
    private final IntentExecutor intentExecutor = new IntentExecutor();
    private final IntentLibraryRepository intentLibraryRepository = new IntentLibraryRepository();

    public void executeGoal(String goal) {
        if (intentLibraryRepository.containsIntent(goal)) {
            intentExecutor.execute(goal);
            return;
        }

        List<String> intents = intentPlanner.plan(goal);
        for (String intent : intents) {
            intentExecutor.execute(intent);
        }
    }
}
