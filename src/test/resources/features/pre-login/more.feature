@pre_login @more
Feature: More popup flows

  Background:
    When User executes goal "prepare pre-login more popup"

  Rule: More popup display

    @sheet_pre_login_happyflow @sheet_pre_login_ui_check @sheet_pre_login_validation @sheet_pre_login_unhappyflow @tc_pl_10 @tc_pl_11 @tc_pl_12 @tc_pl_13 @tc_pl_14 @tc_pl_15 @tc_pl_16 @tc_ui_2 @tc_ui_4 @tc_ui_22 @tc_ui_25 @tc_ui_26 @tc_ui_27 @tc_ui_28 @case_pre_login_happyflow_tc_pl_10 @case_pre_login_happyflow_tc_pl_11 @case_pre_login_happyflow_tc_pl_12 @case_pre_login_happyflow_tc_pl_13 @case_pre_login_happyflow_tc_pl_14 @case_pre_login_happyflow_tc_pl_15 @case_pre_login_happyflow_tc_pl_16 @case_pre_login_ui_check_tc_ui_2 @case_pre_login_ui_check_tc_ui_4 @case_pre_login_ui_check_tc_ui_22 @case_pre_login_ui_check_tc_ui_25 @case_pre_login_ui_check_tc_ui_26 @case_pre_login_ui_check_tc_ui_27 @case_pre_login_ui_check_tc_ui_28 @case_pre_login_validation_tc_ui_2 @case_pre_login_validation_tc_ui_4 @case_pre_login_unhappyflow_tc_pl_11 @case_pre_login_unhappyflow_tc_pl_12 @case_pre_login_unhappyflow_tc_pl_13 @regression
    Scenario: Verify More popup shows 4 quick action buttons
      Then User achieves goal "confirm more quick actions are visible"

    @sheet_pre_login_validation @tc_ui_5 @case_pre_login_validation_tc_ui_5 @manual_import @cross
    Scenario: Verify Exchange Rate quick action is visible in More popup
      Then User achieves goal "confirm more exchange rate quick action is visible"

    @sheet_pre_login_validation @tc_ui_6 @case_pre_login_validation_tc_ui_6 @manual_import @cross
    Scenario: Verify Calculator quick action is visible in More popup
      Then User achieves goal "confirm more calculator quick action is visible"

    @sheet_pre_login_validation @tc_ui_7 @case_pre_login_validation_tc_ui_7 @manual_import @cross
    Scenario: Verify Locate Us quick action is visible in More popup
      Then User achieves goal "confirm more locate us quick action is visible"

    @sheet_pre_login_validation @tc_ui_8 @case_pre_login_validation_tc_ui_8 @manual_import @cross
    Scenario: Verify About Us quick action is visible in More popup
      Then User achieves goal "confirm more about us quick action is visible"

  Rule: About Us

    # Curated manual import:
    # - TC_PL_06: Verify content hiển thị ở màn hình About us
    # - Verify "About Us" screen
    # - Kiểm tra Button "About us"
    @sheet_pre_login_happyflow @sheet_pre_login_ui_check @tc_pl_06 @tc_ui_2 @tc_ui_22 @case_pre_login_happyflow_tc_pl_06 @case_pre_login_ui_check_tc_ui_22 @manual_import @smoke
    Scenario: Verify About Us screen
      Then User achieves goal "confirm about us opens externally"

  Rule: Exchange Rate

    @sheet_pre_login_happyflow @sheet_pre_login_ui_check @tc_pl_15 @tc_pl_25 @tc_ui_27 @case_pre_login_happyflow_tc_pl_15 @case_pre_login_happyflow_tc_pl_25 @case_pre_login_ui_check_tc_ui_27 @regression
    Scenario: Verify Exchange Rate list shows Currency Buy Sell columns
      Then User achieves goal "confirm exchange rate screen is visible"

    # Curated manual import:
    # - UI FX list
    @sheet_pre_login_ui_check @tc_ui_34 @case_pre_login_ui_check_tc_ui_34 @regression
    Scenario: Verify Exchange Rate search is visible
      Then User achieves goal "confirm exchange rate search is visible"

    # Curated manual import:
    # - FX Search >10 ký tự
    # - Validation FX search alphabet + space
    @sheet_pre_login_unhappyflow @sheet_pre_login_validation @tc_pl_24 @tc_ui_13 @case_pre_login_unhappyflow_tc_pl_24 @case_pre_login_validation_tc_ui_13 @cross
    Scenario: Verify Exchange Rate search accepts keyword input
      Then User achieves goal "confirm exchange rate search accepts input"

    @sheet_pre_login_happyflow @tc_pl_26 @case_pre_login_happyflow_tc_pl_26 @regression
    Scenario: Verify Exchange Rate conversion screen opens with Buy Sell tabs
      Then User achieves goal "confirm exchange rate conversion screen is accessible"

    # Curated manual import:
    # - Verify Convert BUY/SELL
    @sheet_pre_login_happyflow @tc_pl_26 @case_pre_login_happyflow_tc_pl_26 @manual_import @regression
    Scenario: Verify Exchange Rate buy tab is selected by default on convert screen
      Then User achieves goal "confirm exchange rate buy tab is selected by default"

    # Curated manual import:
    # - Verify Convert BUY/SELL
    @sheet_pre_login_happyflow @tc_pl_26 @case_pre_login_happyflow_tc_pl_26 @tc_pl_15 @tc_pl_25 @tc_ui_27 @tc_ui_34 @case_pre_login_happyflow_tc_pl_15 @case_pre_login_happyflow_tc_pl_25 @case_pre_login_ui_check_tc_ui_27 @case_pre_login_ui_check_tc_ui_34 @manual_import @smoke
    Scenario: Verify Exchange Rate sell tab can be selected on convert screen
      Then User achieves goal "confirm exchange rate sell tab is accessible"

    @sheet_pre_login_unhappyflow @tc_pl_23 @case_pre_login_unhappyflow_tc_pl_23 @full
    Scenario: Verify Exchange Rate shows offline error when network is unavailable
      Then User achieves goal "confirm exchange rate api fail shows error"

  Rule: Calculator

    @sheet_pre_login_happyflow @tc_pl_11 @tc_pl_13 @tc_pl_21 @tc_pl_23 @case_pre_login_happyflow_tc_pl_11 @case_pre_login_happyflow_tc_pl_13 @case_pre_login_happyflow_tc_pl_21 @case_pre_login_happyflow_tc_pl_23 @regression
    Scenario: Verify Calculator screen is visible from More popup
      Then User achieves goal "confirm calculator screen is visible"

    @sheet_pre_login_happyflow @tc_pl_22 @case_pre_login_happyflow_tc_pl_22 @tc_pl_11 @tc_pl_13 @case_pre_login_happyflow_tc_pl_11 @case_pre_login_happyflow_tc_pl_13 @smoke
    Scenario: Verify Calculator loans tab is accessible
      Then User achieves goal "confirm calculator loans tab is accessible"

    @sheet_pre_login_happyflow @sheet_pre_login_ui_check @tc_pl_24 @tc_ui_32 @tc_ui_33 @case_pre_login_happyflow_tc_pl_24 @case_pre_login_ui_check_tc_ui_32 @case_pre_login_ui_check_tc_ui_33 @regression
    Scenario: Verify Calculator controls stay visible for loan and fixed-deposit flows
      Then User achieves goal "confirm calculator controls are visible"

    # Curated manual import:
    # - Verify màn hình Fixed Deposit Calculator after click on reset button
    @sheet_pre_login_happyflow @sheet_pre_login_ui_check @tc_pl_12 @tc_pl_14 @case_pre_login_happyflow_tc_pl_12 @case_pre_login_happyflow_tc_pl_14 @manual_import @regression
    Scenario: Verify Calculator reset control is available
      Then User achieves goal "confirm calculator reset action is available"

    # Curated manual import:
    # - Verify màn hình Fixed Deposit Calculator after click on reset button
    @sheet_pre_login_happyflow @sheet_pre_login_ui_check @tc_pl_12 @tc_pl_14 @case_pre_login_happyflow_tc_pl_12 @case_pre_login_happyflow_tc_pl_14 @tc_pl_11 @tc_pl_13 @tc_pl_24 @tc_ui_32 @tc_ui_33 @case_pre_login_happyflow_tc_pl_11 @case_pre_login_happyflow_tc_pl_13 @case_pre_login_happyflow_tc_pl_24 @case_pre_login_ui_check_tc_ui_32 @case_pre_login_ui_check_tc_ui_33 @manual_import @smoke
    Scenario: Verify Calculator reset restores the default state
      Then User achieves goal "confirm calculator reset restores defaults"

    # Curated manual import:
    # - API fail khi Calculate
    @sheet_pre_login_unhappyflow @tc_pl_21 @case_pre_login_unhappyflow_tc_pl_21 @manual_import @full
    Scenario: Verify Calculator calculate action keeps the screen stable
      Then User achieves goal "confirm calculator calculate action keeps screen stable"

    # Curated manual import:
    # - Loan Amount > max
    @sheet_pre_login_unhappyflow @tc_pl_19 @case_pre_login_unhappyflow_tc_pl_19 @manual_import @full
    Scenario: Verify Calculator large loan amount still opens a result screen
      Then User achieves goal "confirm calculator large loan amount still shows result"

    # Curated manual import:
    # - NTB click Open Deposit
    @sheet_pre_login_unhappyflow @tc_pl_22 @case_pre_login_unhappyflow_tc_pl_22 @manual_import @cross
    Scenario: Verify Calculator result offers Open Deposit call-to-action
      Then User achieves goal "confirm calculator result offers open deposit cta"

    # Curated manual import:
    # - Validation Loan Amount numeric only
    @sheet_pre_login_validation @tc_ui_10 @case_pre_login_validation_tc_ui_10 @case_pre_login_unhappyflow_tc_pl_09 @manual_import @cross
    Scenario: Verify Calculator loan amount field accepts numeric input only
      Then User achieves goal "confirm calculator loan amount input is numeric only"

    # Curated manual import:
    # - Validation Tenure 1-60
    @sheet_pre_login_validation @tc_ui_11 @case_pre_login_validation_tc_ui_11 @manual_import @cross
    Scenario: Verify Calculator tenure stays within the supported range
      Then User achieves goal "confirm calculator tenure stays within supported range"

    # Curated manual import:
    # - Validation FD interest numeric
    @sheet_pre_login_validation @tc_ui_12 @case_pre_login_validation_tc_ui_12 @case_pre_login_unhappyflow_tc_pl_10 @case_pre_login_unhappyflow_tc_pl_20 @manual_import @cross
    Scenario: Verify Fixed Deposit interest field accepts numeric input only
      Then User achieves goal "confirm fixed-deposit interest input is numeric only"

  Rule: Locate Us

    @sheet_pre_login_happyflow @tc_pl_16 @tc_pl_27 @case_pre_login_happyflow_tc_pl_16 @case_pre_login_happyflow_tc_pl_27 @regression
    Scenario: Verify Locate Us map screen is visible
      Then User achieves goal "confirm locate us screen is visible"

    # Curated manual import:
    # - GPS tắt
    # - TC_PL_14: Verify màn hình error khi location not enable
    @sheet_pre_login_unhappyflow @tc_pl_14 @tc_pl_25 @case_pre_login_unhappyflow_tc_pl_14 @case_pre_login_unhappyflow_tc_pl_25 @manual_import @full
    Scenario: Verify Locate Us requests device location when GPS is off
      Then User achieves goal "confirm locate us requests device location when gps is off"

    @sheet_pre_login_happyflow @tc_pl_28 @case_pre_login_happyflow_tc_pl_28 @regression
    Scenario: Verify Locate Us filters are visible
      Then User achieves goal "confirm locate us filters are visible"

    # Curated manual import:
    # - UI map layout
    @sheet_pre_login_ui_check @tc_ui_35 @case_pre_login_ui_check_tc_ui_35 @tc_pl_16 @tc_pl_27 @case_pre_login_happyflow_tc_pl_16 @case_pre_login_happyflow_tc_pl_27 @manual_import @smoke
    Scenario: Verify Locate Us map controls are visible
      Then User achieves goal "confirm locate us map controls are visible"

    # Curated manual import:
    # - Validation Locate search
    @sheet_pre_login_validation @tc_ui_14 @case_pre_login_validation_tc_ui_14 @manual_import @cross
    Scenario: Verify Locate Us search accepts keyword input
      Then User achieves goal "confirm locate us search accepts input"

    @sheet_pre_login_happyflow @tc_pl_28 @case_pre_login_happyflow_tc_pl_28 @manual_import @regression
    Scenario: Verify Locate Us branch filter is accessible
      Then User achieves goal "confirm locate us branch filter is accessible"

    @sheet_pre_login_happyflow @tc_pl_28 @case_pre_login_happyflow_tc_pl_28 @tc_pl_16 @tc_pl_27 @case_pre_login_happyflow_tc_pl_16 @case_pre_login_happyflow_tc_pl_27 @manual_import @smoke
    Scenario: Verify Locate Us branch filter keeps the screen stable
      Then User achieves goal "confirm locate us branch filter keeps screen stable"
