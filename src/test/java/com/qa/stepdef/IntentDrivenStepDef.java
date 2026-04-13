package com.qa.stepdef;

import com.qa.intent.IntentExecutor;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

public class IntentDrivenStepDef {
    private final IntentExecutor intentExecutor = new IntentExecutor();

    @When("User executes intent {string}")
    public void executeIntent(String intent) {
        intentExecutor.execute(intent);
    }

    @Then("Verify intent {string}")
    public void verifyIntent(String intent) {
        intentExecutor.verify(intent);
    }
}
