package com.qa.stepdef;

import com.qa.intent.GoalExecutor;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;

public class GoalDrivenStepDef {
    private final GoalExecutor goalExecutor = new GoalExecutor();

    @Given("User executes goal {string}")
    public void runGoalStep(String goal) {
        goalExecutor.executeGoal(goal);
    }

    @Then("User achieves goal {string}")
    public void achieveGoal(String goal) {
        goalExecutor.executeGoal(goal);
    }
}
